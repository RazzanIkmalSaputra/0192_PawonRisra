package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.ApiErrorHelper
import com.pawonrisra.app.data.remote.ApiException
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.remote.dto.AuthResponse
import com.pawonrisra.app.data.remote.dto.LoginRequest
import com.pawonrisra.app.data.remote.dto.RegisterRequest
import com.pawonrisra.app.data.remote.dto.RegisterResponse
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) {
    val accessToken: Flow<String?> = tokenManager.accessToken
    val userRole: Flow<String?> = tokenManager.userRole
    val userName: Flow<String?> = tokenManager.userName

    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = apiService.login(LoginRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val effectiveRole = body.role ?: body.user.role
                tokenManager.saveSession(
                    accessToken = body.accessToken,
                    refreshToken = body.refreshToken,
                    role = effectiveRole,
                    name = body.user.name,
                    email = body.user.email
                )
                RetrofitClient.setToken(body.accessToken)
                Result.success(body)
            } else {
                Result.failure(
                    ApiException(
                        serverMessage = ApiErrorHelper.parseServerMessage(response.errorBody()?.string())
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(ApiException(isNetworkError = true, detail = e.localizedMessage))
        }
    }

    suspend fun register(name: String, email: String, password: String): Result<RegisterResponse> {
        return try {
            val response = apiService.register(RegisterRequest(name.trim(), email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(
                    ApiException(
                        serverMessage = ApiErrorHelper.parseServerMessage(response.errorBody()?.string())
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(ApiException(isNetworkError = true, detail = e.localizedMessage))
        }
    }

    suspend fun logout() {
        tokenManager.clearSession()
        RetrofitClient.setToken(null)
    }
}