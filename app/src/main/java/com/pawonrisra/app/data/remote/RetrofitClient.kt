package com.pawonrisra.app.data.remote

import com.pawonrisra.app.BuildConfig
import com.pawonrisra.app.data.local.TokenManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val HEADER_AUTHORIZATION = "Authorization"
    private const val TOKEN_PREFIX = "Bearer "
    private const val API_SUFFIX = "api/"
    private const val HTTP_PREFIX = "http://"
    private const val HTTPS_PREFIX = "https://"
    private const val PATH_SEPARATOR = "/"
    private const val TIMEOUT_SECONDS = 30L

    val BASE_URL: String = BuildConfig.BASE_URL

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    @Volatile
    private var authToken: String? = null

    @Volatile
    private var tokenAuthenticator: TokenAuthenticator? = null

    fun getToken(): String? = authToken

    fun setToken(token: String?) {
        authToken = token
    }

    fun configure(tokenManager: TokenManager) {
        if (tokenAuthenticator != null) return
        synchronized(this) {
            if (tokenAuthenticator != null) return

            val refreshClient = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()

            val refreshApi = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(refreshClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)

            tokenAuthenticator = TokenAuthenticator(
                tokenManager = tokenManager,
                refreshApiService = refreshApi,
                onSessionExpired = { _sessionExpired.tryEmit(Unit) }
            )
        }
    }

    fun buildImageUrl(imageUrl: String?): String? {
        if (imageUrl.isNullOrBlank()) return null
        if (imageUrl.startsWith(HTTP_PREFIX) || imageUrl.startsWith(HTTPS_PREFIX)) return imageUrl
        val hostBase = BASE_URL.removeSuffix(API_SUFFIX).trimEnd('/')
        val normalizedPath = if (imageUrl.startsWith(PATH_SEPARATOR)) imageUrl else "$PATH_SEPARATOR$imageUrl"
        return "$hostBase$normalizedPath"
    }

    private val authInterceptor = Interceptor { chain ->
        val requestBuilder = chain.request().newBuilder()
        authToken?.let { token ->
            requestBuilder.addHeader(HEADER_AUTHORIZATION, "$TOKEN_PREFIX$token")
        }
        chain.proceed(requestBuilder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .authenticator { route, response ->
            tokenAuthenticator?.authenticate(route, response)
        }
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}