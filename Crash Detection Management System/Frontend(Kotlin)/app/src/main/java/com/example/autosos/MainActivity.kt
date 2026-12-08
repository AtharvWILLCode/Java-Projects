package com.example.autosos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.autosos.data.AppDatabase
import com.example.autosos.data.CrashData
import com.example.autosos.data.CrashEvent
import com.example.autosos.data.UserViewModel
import com.example.autosos.data.VehicleManager
import com.example.autosos.network.CrashApi
import com.example.autosos.network.EmergencyRequest
import com.example.autosos.screens.CrashAlertScreen
import com.example.autosos.screens.HomeScreen
import com.example.autosos.service.CrashDetectionService
import com.example.autosos.ui.theme.AutoSosTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.telephony.SmsManager
import kotlinx.coroutines.flow.firstOrNull

class MainActivity : ComponentActivity() {

    private lateinit var db: AppDatabase
    private lateinit var userViewModel: UserViewModel
    private val networkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Crash alert state
    private val showCrashAlertState = mutableStateOf(false)

    // Permission launcher
    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->

            val allGranted = results.values.all { it }

            if (!allGranted) {
                Log.w("PERMISSIONS", "Some permissions were denied")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = AppDatabase.getDatabase(applicationContext)
        userViewModel = UserViewModel(db.userDao())

        enableEdgeToEdge()

        // Handle crash if Activity launched from service
        if (intent.getBooleanExtra("CRASH", false)) {
            showCrashAlertState.value = true
        }

        // Request permissions
        requestRequiredPermissions()

        // Compose UI
        setContent {
            AutoSosTheme {
                val savedUser by userViewModel.user.collectAsState(initial = null)

                if (showCrashAlertState.value) {

                    CrashAlertScreen(
                        userProfile = savedUser,
                        onCancel = {
                            showCrashAlertState.value = false
                            stopAlarmAndService()
                        },

                        onTimeout = {
                            networkScope.launch {

                                val savedUser = userViewModel.getLatestUser()

                                // 1. Send SMS to saved emergency contact
                                sendEmergencySms()

                                // 2. Send crash information to Spring Boot
                                sendCrashToBackend(
                                    lat = CrashData.latitude.value,
                                    lng = CrashData.longitude.value,
                                    speed = CrashData.speedKmph.value
                                )

                                // 3. Initiate emergency call
                                withContext(Dispatchers.Main) {
                                    callEmergency()

                                    showCrashAlertState.value = false
                                }
                            }
                        }
                    )

                } else {
                    HomeScreen(userViewModel = userViewModel)
                }
            }
        }
    }

    override fun onDestroy() {
        networkScope.cancel()
        super.onDestroy()
    }

    // Handle new Intent from CrashDetectionService
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        if (intent.getBooleanExtra("CRASH", false)) {
            showCrashAlertState.value = true
        }
    }

    // Stop alarm and crash detection service
    private fun stopAlarmAndService() {
        try {
            stopService(
                Intent(this, CrashDetectionService::class.java)
            )
        } catch (e: Exception) {
            Log.e("CRASH_SERVICE", e.toString())
        }
    }

    // Required permissions
    private fun getRequiredPermissions(): List<String> {

        val permissions = mutableListOf<String>()

        // Phone permission
        permissions.add(Manifest.permission.CALL_PHONE)

        // Location permissions
        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)

        // Notification permission - Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        return permissions
    }

    // Request permissions
    private fun requestRequiredPermissions() {

        val permissions = getRequiredPermissions()

        val notGranted = permissions.filter { permission ->
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isNotEmpty()) {
            permissionLauncher.launch(notGranted.toTypedArray())
        }
    }

    // Check permissions
    private fun hasAllPermissions(): Boolean {

        val permissions = getRequiredPermissions()

        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // Emergency call
    private fun callEmergency() {
        lifecycleScope.launch {
            val user = userViewModel.user.firstOrNull()

            val emergencyContact = user?.emergencyContact

            if (emergencyContact.isNullOrBlank()) {
                Log.e("EMERGENCY_CALL", "Emergency contact not found")
                return@launch
            }

            val callIntent = Intent(
                Intent.ACTION_CALL,
                Uri.parse("tel:$emergencyContact")
            )

            if (ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.CALL_PHONE
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    startActivity(callIntent)
                } catch (e: Exception) {
                    Log.e("EMERGENCY_CALL", "Call failed", e)
                }
            } else {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(Manifest.permission.CALL_PHONE),
                    101
                )
            }
        }
    }

    // Retrieve Room profile and send complete emergency request asynchronously
    private fun sendCrashToBackend(
        lat: Double,
        lng: Double,
        speed: Double
    ) {
        networkScope.launch {
            try {
                val savedUser = userViewModel.getLatestUser()
                val vehicleId = savedUser?.vehicleId?.takeIf { it.isNotBlank() }
                    ?: VehicleManager.getVehicleId(this@MainActivity)

                val crash = CrashEvent(
                    vehicleId = vehicleId,
                    latitude = lat,
                    longitude = lng,
                    speed = speed,
                    timestamp = System.currentTimeMillis()
                )

                val request = EmergencyRequest(
                    crash = crash,
                    user = savedUser
                )

                val response = CrashApi.sendCrash(request)
                Log.d(
                    "CRASH_API",
                    "Emergency response: success=${response.success}, " +
                        "hospital=${response.hospital?.name}, " +
                        "status=${response.notificationStatus}, " +
                        "sentTo=${response.emailSentTo}, " +
                        "error=${response.error}"
                )

                val toastMessage = when {
                    response.notificationSent ->
                        "Hospital alert sent to ${response.hospital?.name ?: "nearest hospital"}"
                    response.hospitalFound ->
                        "Nearest hospital: ${response.hospital?.name}, email not sent (${response.notificationStatus})"
                    else ->
                        "Hospital lookup failed: ${response.error ?: response.message}"
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(applicationContext, toastMessage, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("CRASH_API", "Failed to send emergency request", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        applicationContext,
                        "Failed to reach emergency backend: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }


    private val SMS_PERMISSION_REQUEST = 102

    private var pendingEmergencySms: Pair<String, String>? = null

    private fun sendEmergencySms() {
        lifecycleScope.launch {
            try {
                // Get saved profile from Room
                val user = userViewModel.user.firstOrNull()

                val contact = user?.emergencyContact
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }

                if (contact == null) {
                    Log.e("EMERGENCY_SMS", "Emergency contact not found")
                    return@launch
                }

                val latitude = CrashData.latitude.value
                val longitude = CrashData.longitude.value
                val speed = CrashData.speedKmph.value

                val location = if (latitude != 0.0 && longitude != 0.0) {
                    "https://maps.google.com/?q=$latitude,$longitude"
                } else {
                    "GPS location unavailable"
                }

                val message = """
                AUTOSOS CRASH ALERT!

                Name: ${user.name}
                Blood Group: ${user.bloodGroup}
                Emergency Contact: ${user.emergencyContact}

                Medical Conditions: ${user.medicalConditions}
                Allergies: ${user.allergies}

                Crash Location: $location
                Speed: $speed km/h

                Please contact the user immediately.
                This is an automated student project test alert.
            """.trimIndent()

                // Check SMS permission
                if (ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.SEND_SMS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    pendingEmergencySms = Pair(contact, message)

                    ActivityCompat.requestPermissions(
                        this@MainActivity,
                        arrayOf(Manifest.permission.SEND_SMS),
                        SMS_PERMISSION_REQUEST
                    )

                    return@launch
                }

                sendSmsNow(contact, message)

            } catch (e: Exception) {
                Log.e("EMERGENCY_SMS", "Failed to prepare SMS", e)
            }
        }
    }

    private fun sendSmsNow(number: String, message: String) {
        try {
            val smsManager = getSystemService(SmsManager::class.java)
            val parts = smsManager.divideMessage(message)

            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(
                    number,
                    null,
                    parts,
                    null,
                    null
                )
            } else {
                smsManager.sendTextMessage(
                    number,
                    null,
                    message,
                    null,
                    null
                )
            }

            Log.d("EMERGENCY_SMS", "SMS submitted to $number")

        } catch (e: Exception) {
            Log.e("EMERGENCY_SMS", "SMS sending failed", e)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == SMS_PERMISSION_REQUEST) {
            val pending = pendingEmergencySms
            pendingEmergencySms = null

            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED &&
                pending != null
            ) {
                sendSmsNow(pending.first, pending.second)
            } else {
                Log.e("EMERGENCY_SMS", "SMS permission denied")
            }
        }
    }

}
