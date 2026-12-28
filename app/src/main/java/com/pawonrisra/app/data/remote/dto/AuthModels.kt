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

data class RegisterResponse(
    val message: String,
    val data: UserDto? = null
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

data class AuthResponse(
    val message: String? = null,
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("refresh_token")
    val refreshToken: String,
    val role: String? = null,
    val user: UserDto
)

data class RefreshResponse(
    val message: String? = null,
    @SerializedName("access_token")
    val accessToken: String
)