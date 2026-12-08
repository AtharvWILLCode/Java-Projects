package com.example.autosos.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.autosos.data.CrashData
import com.example.autosos.data.UserViewModel
import com.example.autosos.service.CrashDetectionService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(userViewModel: UserViewModel) {

    val context = LocalContext.current

    // REAL DATA
    val speed by CrashData.speedKmph.collectAsState()
    val gyroUnstable by CrashData.gyroUnstable.collectAsState()
    val savedUser by userViewModel.user.collectAsState(initial = null)

    // Service state (UI only)
    var serviceRunning by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    // Pulse animation for active state
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val speedProgress = (speed / 120).coerceIn(0.0, 1.0).toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0F))
    ) {

        // Subtle background grid / texture effect
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = Color(0xFF1A1A2E)
            val step = 48.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.5f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.5f)
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ── TOP BAR ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "AUTO",
                        fontSize = 11.sp,
                        letterSpacing = 4.sp,
                        color = Color(0xFFEF4444),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SOS",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 2.sp
                    )
                }

                // Status pill
                Box(
                    modifier = Modifier
                        .background(
                            color = if (serviceRunning) Color(0xFF14532D) else Color(0xFF1C1C1C),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (serviceRunning) Color(0xFF22C55E) else Color(0xFF333333),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    color = if (serviceRunning)
                                        Color(0xFF22C55E).copy(alpha = if (serviceRunning) pulseAlpha else 1f)
                                    else Color(0xFF555555),
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = if (serviceRunning) "ACTIVE" else "OFFLINE",
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (serviceRunning) Color(0xFF22C55E) else Color(0xFF555555)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── POWER BUTTON ─────────────────────────────────────────
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                // Outer glow ring
                if (serviceRunning) {
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF22C55E).copy(alpha = 0.15f * pulseAlpha),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                }
                // Ring border
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .background(Color.Transparent, CircleShape)
                        .border(
                            width = 2.dp,
                            color = if (serviceRunning) Color(0xFF22C55E).copy(alpha = 0.4f) else Color(0xFF2A2A2A),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingActionButton(
                        onClick = {
                            val intent = Intent(context, CrashDetectionService::class.java)
                            if (!serviceRunning) {
                                if (!hasLocationPermission(context)) {
                                    Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
                                    return@FloatingActionButton
                                }
                                if (Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    Toast.makeText(context, "Enable notification permission", Toast.LENGTH_SHORT).show()
                                    return@FloatingActionButton
                                }
                                try {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                                        context.startForegroundService(intent)
                                    else context.startService(intent)
                                    serviceRunning = true
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    Toast.makeText(context, "Unable to start service", Toast.LENGTH_SHORT).show()
                                    serviceRunning = false
                                }
                            } else {
                                try { context.stopService(intent) } catch (_: Exception) {}
                                serviceRunning = false
                            }
                        },
                        shape = CircleShape,
                        containerColor = if (serviceRunning) Color(0xFF166534) else Color(0xFF7F1D1D),
                        modifier = Modifier.size(100.dp),
                        elevation = FloatingActionButtonDefaults.elevation(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.PowerSettingsNew,
                            contentDescription = "Power",
                            tint = if (serviceRunning) Color(0xFF4ADE80) else Color(0xFFF87171),
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
            }

            Text(
                text = if (serviceRunning) "Monitoring Active" else "Tap to Start Monitoring",
                fontSize = 13.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (serviceRunning) Color(0xFF4ADE80) else Color(0xFF555555)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // ── MAIN CONTENT CARDS ────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // SPEED CARD
                DarkInfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = Color(0xFF60A5FA),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "SPEED",
                                    fontSize = 10.sp,
                                    letterSpacing = 2.sp,
                                    color = Color(0xFF60A5FA),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${speed.toInt()}",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    lineHeight = 52.sp
                                )
                                Text(
                                    text = " km/h",
                                    fontSize = 14.sp,
                                    color = Color(0xFF555555),
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                            }
                        }

                        // Circular speed indicator
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(72.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = speedProgress,
                                modifier = Modifier.fillMaxSize(),
                                color = when {
                                    speedProgress > 0.8f -> Color(0xFFEF4444)
                                    speedProgress > 0.5f -> Color(0xFFF59E0B)
                                    else -> Color(0xFF60A5FA)
                                },
                                trackColor = Color(0xFF1E1E2E),
                                strokeWidth = 6.dp
                            )
                            Text(
                                text = "${(speedProgress * 100).toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF888888)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Speed bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color(0xFF1E1E2E), RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(speedProgress)
                                .height(4.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF3B82F6), Color(0xFF60A5FA))
                                    ),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0", fontSize = 10.sp, color = Color(0xFF444444))
                        Text("60", fontSize = 10.sp, color = Color(0xFF444444))
                        Text("120", fontSize = 10.sp, color = Color(0xFF444444))
                    }
                }

                // GYRO CARD
                DarkInfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Sensors,
                                    contentDescription = null,
                                    tint = if (gyroUnstable) Color(0xFFEF4444) else Color(0xFF34D399),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "GYROSCOPE",
                                    fontSize = 10.sp,
                                    letterSpacing = 2.sp,
                                    color = if (gyroUnstable) Color(0xFFEF4444) else Color(0xFF34D399),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (gyroUnstable) "Unstable Movement\nDetected" else "Vehicle Stable",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 24.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    color = if (gyroUnstable) Color(0xFF7F1D1D) else Color(0xFF14532D),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (gyroUnstable) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (gyroUnstable) Color(0xFFF87171) else Color(0xFF4ADE80),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // USER PROFILE CARD

// USER PROFILE CARD
                DarkInfoCard(onClick = { showProfileDialog = true }) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(16.dp)
                            )

                            Text(
                                text = "USER PROFILE",
                                fontSize = 10.sp,
                                letterSpacing = 2.sp,
                                color = Color(0xFFA78BFA),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "Edit profile",
                            tint = Color(0xFF444444),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (savedUser == null) {

                        Text(
                            text = "No profile saved. Tap here to create your profile.",
                            fontSize = 13.sp,
                            color = Color(0xFF888888)
                        )

                    } else {

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                            StyledProfileRow(
                                label = "Full Name",
                                value = savedUser?.name?.ifBlank { "Not set" } ?: "Not set",
                                icon = Icons.Filled.Badge
                            )

                            HorizontalDivider(color = Color(0xFF1E1E2E))

                            StyledProfileRow(
                                label = "Blood Group",
                                value = savedUser?.bloodGroup?.ifBlank { "Not set" } ?: "Not set",
                                icon = Icons.Filled.Bloodtype
                            )

                            HorizontalDivider(color = Color(0xFF1E1E2E))

                            StyledProfileRow(
                                label = "Emergency Contact",
                                value = savedUser?.emergencyContact?.ifBlank { "Not set" } ?: "Not set",
                                icon = Icons.Filled.Phone
                            )

                            HorizontalDivider(color = Color(0xFF1E1E2E))

                            StyledProfileRow(
                                label = "Medical Conditions",
                                value = savedUser?.medicalConditions?.ifBlank { "None" } ?: "None",
                                icon = Icons.Filled.Warning
                            )

                            HorizontalDivider(color = Color(0xFF1E1E2E))

                            StyledProfileRow(
                                label = "Allergies",
                                value = savedUser?.allergies?.ifBlank { "None" } ?: "None",
                                icon = Icons.Filled.Warning
                            )

                            HorizontalDivider(color = Color(0xFF1E1E2E))

                            StyledProfileRow(
                                label = "Vehicle ID",
                                value = savedUser?.vehicleId?.ifBlank { "Not set" } ?: "Not set",
                                icon = Icons.Filled.Badge
                            )
                        }
                    }
                }


                // DEBUG TEST CRASH BUTTON
                OutlinedButton(
                    onClick = {
                        val intent = Intent(context, CrashDetectionService::class.java).apply {
                            putExtra("TEST_CRASH", true)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                            context.startForegroundService(intent)
                        else context.startService(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF7F1D1D)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF7F1D1D).copy(alpha = 0.15f)
                    )
                ) {
                    Icon(
                        Icons.Filled.BugReport,
                        contentDescription = null,
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIMULATE CRASH  [DEBUG]",
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = Color(0xFFF87171),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showProfileDialog) {
        ProfileFormDialog(
            onDismiss = { showProfileDialog = false },
            onSave = { profile ->

                // Room Database is the local source of truth (no backend DB storage)
                userViewModel.saveUser(profile)

                Toast.makeText(
                    context,
                    "Profile saved locally",
                    Toast.LENGTH_SHORT
                ).show()

                showProfileDialog = false
            }
        )
    }
}

/* ─────────────────── REUSABLE UI ─────────────────── */

@Composable
private fun DarkInfoCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111118)),
        border = BorderStroke(1.dp, Color(0xFF1E1E2E)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
private fun StyledProfileRow(label: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF444466),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                color = Color(0xFF666688),
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFCCCCDD)
        )
    }
}

/* ─────────────────── PERMISSION ─────────────────── */

private fun hasLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}