package com.udeh.zuru.models

data class User(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val uid: String = "",
    val role: String = "",
    val photoUrl: String = "",
    val location: String = "",
    val phoneNumber: String = ""
)
