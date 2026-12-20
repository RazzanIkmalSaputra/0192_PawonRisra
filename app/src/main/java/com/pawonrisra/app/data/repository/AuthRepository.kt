package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.remote.dto.AuthResponse
import com.pawonrisra.app.data.remote.dto.LoginRequest
import com.pawonrisra.app.data.remote.dto.RegisterRequest
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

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
            if (response.isSuccessful && response.body() != null) {
                val auth = response.body()!!
                tokenManager.saveSession(
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken,
                    role = auth.user.role,
                    name = auth.user.name,
                    email = auth.user.email
                )
                RetrofitClient.setToken(auth.accessToken)
                Result.success(auth)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string(), "Login gagal")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak dapat terhubung ke server: ${e.localizedMessage}"))
        }
    }

    suspend fun register(name: String, email: String, password: String): Result<AuthResponse> {
        return try {
            val response = apiService.register(RegisterRequest(name.trim(), email.trim(), password))
            if (response.isSuccessful && response.body() != null) {
                val auth = response.body()!!
                tokenManager.saveSession(
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken,
                    role = auth.user.role,
                    name = auth.user.name,
                    email = auth.user.email
                )
                RetrofitClient.setToken(auth.accessToken)
                Result.success(auth)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string(), "Registrasi gagal")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak dapat terhubung ke server: ${e.localizedMessage}"))
        }
    }

    suspend fun logout() {
        tokenManager.clearSession()
        RetrofitClient.setToken(null)
    }

    private fun parseErrorMessage(errorBody: String?, fallback: String): String {
        return try {
            if (errorBody.isNullOrBlank()) fallback
            else JSONObject(errorBody).optString("message", fallback)
        } catch (_: Exception) {
            fallback
        }
    }
}