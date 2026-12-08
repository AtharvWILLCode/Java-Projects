package com.example.autosos.network

import com.example.autosos.data.UserProfile
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*

object UserApi {

    suspend fun saveUser(user: UserProfile): UserProfile {
        return KtorClient.client.post(
            "${KtorClient.BASE_URL}/api/users"
        ) {
            contentType(ContentType.Application.Json)
            setBody(user)
        }.body()
    }
}
