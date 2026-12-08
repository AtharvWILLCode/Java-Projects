package com.example.autosos.data

import android.content.Context
import java.util.UUID

object VehicleManager {

    fun getVehicleId(context: Context): String {
        val prefs = context.getSharedPreferences("autososs", Context.MODE_PRIVATE)
        var id = prefs.getString("vehicle_id", null)

        if (id == null) {
            id = UUID.randomUUID().toString()
            prefs.edit().putString("vehicle_id", id).apply()
        }
        return id
    }
}
