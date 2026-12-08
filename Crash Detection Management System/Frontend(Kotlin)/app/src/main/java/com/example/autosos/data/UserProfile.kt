package com.example.autosos.data

import kotlinx.serialization.Serializable




import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "user_info")
@Serializable
data class UserProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val vehicleId: String,
    val name: String,
    val bloodGroup: String,
    val emergencyContact: String,
    val medicalConditions: String,
    val allergies: String
)



