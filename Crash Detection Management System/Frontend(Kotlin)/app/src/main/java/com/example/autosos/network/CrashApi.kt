package com.example.autosos.network

import android.annotation.SuppressLint
import com.example.autosos.data.CrashEvent
import com.example.autosos.data.UserProfile
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class EmergencyRequest(
    val crash: CrashEvent,
    val user: UserProfile? = null
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class HospitalInfo(
    val name: String? = null,
    val address: String? = null,
    val distanceKm: Double = 0.0,
    val phone: String? = null,
    val email: String? = null,
    val website: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class EmergencyResponse(
    val success: Boolean = false,
    val message: String = "",
    val hospitalFound: Boolean = false,
    val hospital: HospitalInfo? = null,
    val notificationSent: Boolean = false,
    val notificationStatus: String = "",
    val emailSentTo: String? = null,
    val usedFallbackEmail: Boolean = false,
    val error: String? = null
)

object CrashApi {

    private const val BASE_URL = KtorClient.BASE_URL

    suspend fun sendCrash(request: EmergencyRequest): EmergencyResponse {
        return KtorClient.client.post("$BASE_URL/api/crash") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }
}
