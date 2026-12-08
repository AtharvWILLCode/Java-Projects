package com.example.autosos.service

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.*
import androidx.core.app.NotificationCompat
import com.example.autosos.R
import com.example.autosos.data.CrashData
import com.google.android.gms.location.*
import kotlin.math.abs
import kotlin.math.sqrt
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.autosos.MainActivity

class CrashDetectionService : Service(), SensorEventListener {

    // --- SYSTEM ---
    private var sensorManager: SensorManager? = null
    private var fusedClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null
    private var mediaPlayer: MediaPlayer? = null
    private val alarmHandler = Handler(Looper.getMainLooper())



    // --- SENSORS ---
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null


    // --- LOGIC ---
    private var lastSpeed = 0.0
    private var lastSpeedTime = 0L
    private var highGForce = false
    private var unstableRotation = false
    private var crashTriggered = false

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreate() {
        super.onCreate()

        // 🔒 Permission check (mandatory)
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }


        // 🔔 Foreground service (CRITICAL)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    1,
                    createNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                createNotificationChannel()
                startForeground(
                    1,
                    createNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )

            }
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
            return
        }

        // --- SENSOR SETUP ---
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager

        if (sensorManager == null) {
            stopSelf()
            return
        }

        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        gyroscope?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }

        // --- LOCATION ---
        try {
            fusedClient = LocationServices.getFusedLocationProviderClient(this)
            startLocationUpdates()
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        // 🔧 DEBUG TEST CRASH
        if (intent?.getBooleanExtra("TEST_CRASH", false) == true) {
            triggerTestCrash()
        }

        return START_STICKY
    }

    // ---------------- LOCATION ----------------

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L
        ).build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->

                    // ✅ SAVE GPS GLOBALLY
                    CrashData.latitude.value = location.latitude
                    CrashData.longitude.value = location.longitude

                    val speed = location.speed * 3.6
                    CrashData.speedKmph.value = speed

                    detectSuddenStop(speed)
                }
            }
        }


        try {
            fusedClient?.lastLocation?.addOnSuccessListener { location ->
                if (location != null) {
                    CrashData.latitude.value = location.latitude
                    CrashData.longitude.value = location.longitude
                    CrashData.speedKmph.value = location.speed * 3.6
                }
            }
            fusedClient?.requestLocationUpdates(
                request,
                locationCallback!!,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
            stopSelf()
        }
    }

    // ---------------- CRASH LOGIC ----------------

    private fun detectSuddenStop(currentSpeed: Double) {
        val now = System.currentTimeMillis()
        val diffSeconds = (now - lastSpeedTime) / 1000.0

        if (
            lastSpeed > 60 &&
            currentSpeed < 10 &&
            diffSeconds <= 2 &&
            highGForce &&
            unstableRotation &&
            !crashTriggered
        ) {
            crashTriggered = true
            triggerCrash()
        }

        lastSpeed = currentSpeed
        lastSpeedTime = now
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                val gForce = sqrt(
                    event.values[0] * event.values[0] +
                            event.values[1] * event.values[1] +
                            event.values[2] * event.values[2]
                ) / SensorManager.GRAVITY_EARTH

                highGForce = gForce > 3.0
            }

            Sensor.TYPE_GYROSCOPE -> {
                val rotation =
                    abs(event.values[0]) +
                            abs(event.values[1]) +
                            abs(event.values[2])

                unstableRotation = rotation > 5.0
                CrashData.gyroUnstable.value = unstableRotation
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // ---------------- CRASH HANDLER ----------------

    private fun triggerCrash() {

        if (mediaPlayer != null) return   // prevent double alarm

        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )

            mediaPlayer = MediaPlayer.create(this, R.raw.alarm_siren)
            if (mediaPlayer == null) {
                Log.e("ALARM", "MediaPlayer is NULL")
                return
            }

            mediaPlayer?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                start()
            }

            // ⏱ stop after 15 sec
            alarmHandler.postDelayed({
                stopAlarm()
            }, 15_000)

        } catch (e: Exception) {
            e.printStackTrace()
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra("CRASH", true)
        }
        startActivity(intent)
    }



    // 🔧 DEBUG ONLY
    private fun triggerTestCrash() {

        // Don't trigger another test while the previous alarm is active
        if (mediaPlayer != null) {
            Log.w("CRASH_TEST", "Previous crash simulation is still active")
            return
        }

        // Reset crash state for a new simulation
        crashTriggered = false

        highGForce = true
        unstableRotation = true
        lastSpeed = 80.0
        lastSpeedTime = System.currentTimeMillis() - 1000

        Log.d("CRASH_TEST", "Simulating crash...")

        detectSuddenStop(5.0)
    }

    // ---------------- CLEANUP ----------------

    override fun onDestroy() {

        // 🔊 Stop alarm safely
        stopAlarm()

        // 🧭 Sensors
        sensorManager?.unregisterListener(this)

        // 📍 Location updates
        locationCallback?.let {
            try {
                fusedClient?.removeLocationUpdates(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        super.onDestroy()
    }


    override fun onBind(intent: Intent?): IBinder? = null

    // ---------------- NOTIFICATION ----------------

    private fun createNotification(): Notification {
        val channelId = "autosossvc"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "AutoSOS",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("AutoSOS Active")
            .setContentText("Monitoring driving safety")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "autosossvc",
                "AutoSOS",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    private fun stopAlarm() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            alarmHandler.removeCallbacksAndMessages(null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }




}




