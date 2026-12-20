package com.pawonrisra.app.data.remote


import com.pawonrisra.app.data.remote.dto.AuthResponse
import com.pawonrisra.app.data.remote.dto.LoginRequest
import com.pawonrisra.app.data.remote.dto.RefreshResponse
import com.pawonrisra.app.data.remote.dto.RefreshTokenRequest
import com.pawonrisra.app.data.remote.dto.RegisterRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshResponse>
}