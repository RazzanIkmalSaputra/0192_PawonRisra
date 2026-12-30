package com.pawonrisra.app.data.remote

import com.google.gson.JsonElement
import com.pawonrisra.app.data.remote.dto.AdminUserDto
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.ApiMessageResponse
import com.pawonrisra.app.data.remote.dto.AuthResponse
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.CategoryRequest
import com.pawonrisra.app.data.remote.dto.CreateAdminUserRequest
import com.pawonrisra.app.data.remote.dto.CreateOrderRequest
import com.pawonrisra.app.data.remote.dto.CreateStockMovementRequest
import com.pawonrisra.app.data.remote.dto.LoginRequest
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.remote.dto.RefreshResponse
import com.pawonrisra.app.data.remote.dto.RefreshTokenRequest
import com.pawonrisra.app.data.remote.dto.RegisterRequest
import com.pawonrisra.app.data.remote.dto.RegisterResponse
import com.pawonrisra.app.data.remote.dto.UpdateOrderStatusRequest
import com.pawonrisra.app.data.remote.dto.UpdateStockMovementRequest
import com.pawonrisra.app.data.remote.dto.UpdateUserStatusRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // --- AUTH ---
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshResponse>

    // --- CATEGORIES ---
    @GET("categories")
    suspend fun getCategories(
        @Query("search") search: String? = null
    ): Response<ApiDataResponse<List<CategoryDto>>>

    @POST("categories")
    suspend fun createCategory(
        @Body request: CategoryRequest
    ): Response<ApiDataResponse<CategoryDto>>

    @PUT("categories/{id}")
    suspend fun updateCategory(
        @Path("id") id: Int,
        @Body request: CategoryRequest
    ): Response<ApiDataResponse<CategoryDto>>

    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Int): Response<ApiMessageResponse>

    // --- PRODUCTS ---
    @GET("products")
    suspend fun getProducts(
        @Query("category_id") categoryId: Int? = null,
        @Query("search") search: String? = null
    ): Response<ApiDataResponse<List<ProductDto>>>

    @Multipart
    @POST("products")
    suspend fun createProduct(
        @Part("category_id") categoryId: RequestBody,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part("min_stock") minStock: RequestBody? = null,
        @Part("attributes") attributes: RequestBody? = null,
        @Part image: MultipartBody.Part? = null
    ): Response<ApiDataResponse<ProductDto>>

    @Multipart
    @PUT("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: Int,
        @Part("category_id") categoryId: RequestBody,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part("min_stock") minStock: RequestBody? = null,
        @Part("attributes") attributes: RequestBody? = null,
        @Part image: MultipartBody.Part? = null
    ): Response<ApiDataResponse<ProductDto>>

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: Int): Response<ApiMessageResponse>

    // --- ORDERS ---
    @GET("orders")
    suspend fun getAllOrders(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null
    ): Response<ApiDataResponse<List<OrderDto>>>

    @GET("orders/my")
    suspend fun getMyOrders(
        @Query("search") search: String? = null
    ): Response<ApiDataResponse<List<OrderDto>>>

    @POST("orders")
    suspend fun createOrder(
        @Body request: CreateOrderRequest
    ): Response<ApiDataResponse<OrderDto>>

    @Multipart
    @POST("orders/{id}/payment-proof")
    suspend fun uploadPaymentProof(
        @Path("id") id: Int,
        @Part paymentProof: MultipartBody.Part
    ): Response<ApiDataResponse<OrderDto>>

    @PUT("orders/{id}/cancel")
    suspend fun cancelOrder(
        @Path("id") id: Int
    ): Response<ApiDataResponse<OrderDto>>

    @PUT("orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") id: Int,
        @Body request: UpdateOrderStatusRequest
    ): Response<ApiDataResponse<OrderDto>>

    @DELETE("orders/{id}")
    suspend fun deleteOrder(
        @Path("id") id: Int
    ): Response<ApiMessageResponse>

    // --- STOCK MOVEMENTS (ADMIN) ---
    @GET("stock-movements")
    suspend fun getStockMovements(
        @Query("search") search: String? = null
    ): Response<ApiDataResponse<JsonElement>>

    @POST("stock-movements")
    suspend fun createStockMovement(
        @Body request: CreateStockMovementRequest
    ): Response<ApiDataResponse<JsonElement>>

    @PUT("stock-movements/{id}")
    suspend fun updateStockMovement(
        @Path("id") id: Int,
        @Body request: UpdateStockMovementRequest
    ): Response<ApiDataResponse<JsonElement>>

    @DELETE("stock-movements/{id}")
    suspend fun deleteStockMovement(
        @Path("id") id: Int
    ): Response<ApiMessageResponse>

    // --- USERS (ADMIN) ---
    @GET("users")
    suspend fun getUsers(
        @Query("search") search: String? = null
    ): Response<ApiDataResponse<List<AdminUserDto>>>

    @POST("users")
    suspend fun createAdminUser(
        @Body request: CreateAdminUserRequest
    ): Response<ApiDataResponse<AdminUserDto>>

    @PUT("users/{id}")
    suspend fun updateUserStatus(
        @Path("id") id: Int,
        @Body request: UpdateUserStatusRequest
    ): Response<ApiDataResponse<AdminUserDto>>

    @DELETE("users/{id}")
    suspend fun deleteUser(
        @Path("id") id: Int
    ): Response<ApiMessageResponse>
}