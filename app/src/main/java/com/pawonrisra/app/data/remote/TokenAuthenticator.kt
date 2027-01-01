package com.pawonrisra.app.data.remote

import com.pawonrisra.app.data.local.TokenManager
import com.pawonrisra.app.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokenManager: TokenManager,
    private val refreshApiService: ApiService,
    private val onSessionExpired: () -> Unit
) : Authenticator {

    companion object {
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val TOKEN_PREFIX = "Bearer "
        private const val PATH_LOGIN = "auth/login"
        private const val PATH_REGISTER = "auth/register"
        private const val PATH_REFRESH = "auth/refresh"
        private const val MAX_RETRY_COUNT = 2
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_FORBIDDEN = 403
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path.contains(PATH_LOGIN) ||
            path.contains(PATH_REGISTER) ||
            path.contains(PATH_REFRESH)
        ) {
            return null
        }

        if (responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        synchronized(this) {
            val currentToken = RetrofitClient.getToken()
            val requestAuth = response.request.header(HEADER_AUTHORIZATION)

            if (!currentToken.isNullOrBlank() && requestAuth != "$TOKEN_PREFIX$currentToken") {
                return response.request.newBuilder()
                    .header(HEADER_AUTHORIZATION, "$TOKEN_PREFIX$currentToken")
                    .build()
            }

            val savedRefreshToken = runBlocking { tokenManager.refreshToken.first() }
            if (savedRefreshToken.isNullOrBlank()) {
                if (!currentToken.isNullOrBlank()) {
                    expireSession()
                }
                return null
            }

            val refreshResult = runBlocking {
                try {
                    Result.success(
                        refreshApiService.refreshToken(RefreshTokenRequest(savedRefreshToken))
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            val refreshResponse = refreshResult.getOrNull() ?: return null
            val newAccessToken = refreshResponse.body()?.accessToken

            return when {
                refreshResponse.isSuccessful && !newAccessToken.isNullOrBlank() -> {
                    runBlocking { tokenManager.updateAccessToken(newAccessToken) }
                    RetrofitClient.setToken(newAccessToken)
                    response.request.newBuilder()
                        .header(HEADER_AUTHORIZATION, "$TOKEN_PREFIX$newAccessToken")
                        .build()
                }
                refreshResponse.code() == HTTP_UNAUTHORIZED ||
                        refreshResponse.code() == HTTP_FORBIDDEN -> {
                    expireSession()
                    null
                }
                else -> null
            }
        }
    }

    private fun expireSession() {
        runBlocking { tokenManager.clearSession() }
        RetrofitClient.setToken(null)
        onSessionExpired()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}