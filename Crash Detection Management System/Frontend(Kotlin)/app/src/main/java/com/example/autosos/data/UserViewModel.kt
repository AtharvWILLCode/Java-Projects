package com.example.autosos.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class UserViewModel(
    private val userDao: UserDao
) : ViewModel() {

    val allUsers = userDao.getAllUsers()

    val user = userDao.getUser()

    suspend fun getLatestUser(): UserProfile? {
        return userDao.getLatestUser()
    }

    fun saveUser(profile: UserProfile) {
        viewModelScope.launch {
            userDao.saveSingleUser(profile)
        }
    }

    fun deleteAllUsers() {
        viewModelScope.launch {
            userDao.deleteAll()
        }
    }
}