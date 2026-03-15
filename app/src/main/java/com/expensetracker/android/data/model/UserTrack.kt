package com.expensetracker.android.data.model

data class UserTrack(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val registrationDate: String = "",
    val lastLogin: String = "",
    val lastLogout: String = "",
    val isOnline: Boolean = false,
    val lastAction: String = ""
)
