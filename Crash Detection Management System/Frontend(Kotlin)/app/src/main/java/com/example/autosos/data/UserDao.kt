package com.example.autosos.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow


@Dao
interface UserDao {

    @Insert
    suspend fun insertUser(user: UserProfile)

    @Query("SELECT * FROM user_info")
    fun getAllUsers(): Flow<List<UserProfile>>

    @Query("SELECT * FROM user_info ORDER BY id DESC LIMIT 1")
    fun getUser(): Flow<UserProfile?>

    @Query("SELECT * FROM user_info ORDER BY id DESC LIMIT 1")
    suspend fun getLatestUser(): UserProfile?

    @Query("DELETE FROM user_info")
    suspend fun deleteAll()

    @Transaction
    suspend fun saveSingleUser(profile: UserProfile) {
        deleteAll()
        insertUser(profile)
    }
}