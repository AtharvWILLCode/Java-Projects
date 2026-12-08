package com.example.autosos.data

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class CrashEvent(
    val vehicleId: String,
    val latitude: Double,
    val longitude: Double,
    val speed: Double,
    val timestamp: Long
)

