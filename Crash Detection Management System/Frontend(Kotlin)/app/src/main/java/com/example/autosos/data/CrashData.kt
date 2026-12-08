package com.example.autosos.data



import kotlinx.coroutines.flow.MutableStateFlow

object CrashData {

    // real GPS speed (km/h)
    val speedKmph = MutableStateFlow(0.0)

    // gyro instability
    val gyroUnstable = MutableStateFlow(false)
    val latitude = MutableStateFlow(0.0)
    val longitude = MutableStateFlow(0.0)
}
