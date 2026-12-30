package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.remote.ApiErrorHelper
import com.pawonrisra.app.data.remote.ApiException
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.dto.AdminUserDto
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.ApiMessageResponse
import com.pawonrisra.app.data.remote.dto.CreateAdminUserRequest
import com.pawonrisra.app.data.remote.dto.UpdateUserStatusRequest
import retrofit2.Response

class UserRepository(private val apiService: ApiService) {

    suspend fun getUsers(search: String? = null): Result<List<AdminUserDto>> = safeUnwrap {
        apiService.getUsers(search = search?.trim()?.takeIf { it.isNotBlank() })
    }

    suspend fun createAdminUser(
        name: String,
        email: String,
        password: String
    ): Result<String?> = safeAction {
        apiService.createAdminUser(
            CreateAdminUserRequest(
                name = name.trim(),
                email = email.trim(),
                password = password
            )
        )
    }

    suspend fun updateUserStatus(
        userId: Int,
        status: String
    ): Result<String?> = safeAction {
        apiService.updateUserStatus(
            id = userId,
            request = UpdateUserStatusRequest(status = status)
        )
    }

    suspend fun deleteUser(userId: Int): Result<String?> = safeMessage {
        apiService.deleteUser(userId)
    }

    private suspend fun <T> safeUnwrap(
        call: suspend () -> Response<ApiDataResponse<T>>
    ): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body.data)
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

    private suspend fun <T> safeAction(
        call: suspend () -> Response<ApiDataResponse<T>>
    ): Result<String?> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                Result.success(response.body()?.message)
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

    private suspend fun safeMessage(
        call: suspend () -> Response<ApiMessageResponse>
    ): Result<String?> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                Result.success(response.body()?.message)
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
}