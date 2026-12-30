package com.pawonrisra.app.data.remote.dto

import com.google.gson.annotations.SerializedName

object UserStatus {
    const val ACTIVE = "Aktif"
    const val INACTIVE = "Nonaktif"
}

data class AdminUserDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String = "Customer",
    val status: String = UserStatus.ACTIVE,
    @SerializedName(value = "created_at", alternate = ["createdAt"])
    val createdAt: String? = null
)

data class CreateAdminUserRequest(
    val name: String,
    val email: String,
    val password: String
)

data class UpdateUserStatusRequest(
    val status: String
)