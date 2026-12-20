package com.pawonrisra.app.data.remote.dto


import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token")
    val refreshToken: String
)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val status: String? = null
)