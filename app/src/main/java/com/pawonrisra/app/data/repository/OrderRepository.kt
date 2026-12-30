package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.remote.ApiErrorHelper
import com.pawonrisra.app.data.remote.ApiException
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.ApiMessageResponse
import com.pawonrisra.app.data.remote.dto.CreateOrderRequest
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.OrderItemRequest
import com.pawonrisra.app.data.remote.dto.UpdateOrderStatusRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import java.io.File

class OrderRepository(private val apiService: ApiService) {

    companion object {
        private const val PART_PAYMENT_PROOF = "payment_proof"
    }

    suspend fun getAllOrders(
        search: String? = null,
        status: String? = null
    ): Result<List<OrderDto>> = safeUnwrap {
        apiService.getAllOrders(
            search = search?.trim()?.takeIf { it.isNotBlank() },
            status = status?.trim()?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun getMyOrders(search: String? = null): Result<List<OrderDto>> =
        safeUnwrap {
            apiService.getMyOrders(search = search?.trim()?.takeIf { it.isNotBlank() })
        }

    suspend fun createOrder(
        shippingAddress: String,
        extraAttributes: Map<String, String>?,
        items: List<OrderItemRequest>
    ): Result<OrderDto> = safeUnwrap {
        apiService.createOrder(
            CreateOrderRequest(
                shippingAddress = shippingAddress.trim(),
                extraAttributes = extraAttributes?.takeIf { it.isNotEmpty() },
                items = items
            )
        )
    }

    suspend fun uploadPaymentProof(
        orderId: Int,
        file: File,
        mimeType: String
    ): Result<String?> = safeAction {
        val requestBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData(PART_PAYMENT_PROOF, file.name, requestBody)
        apiService.uploadPaymentProof(orderId, part)
    }

    suspend fun cancelOrder(orderId: Int): Result<String?> = safeAction {
        apiService.cancelOrder(orderId)
    }

    suspend fun updateOrderStatus(
        orderId: Int,
        status: String
    ): Result<String?> = safeAction {
        apiService.updateOrderStatus(
            id = orderId,
            request = UpdateOrderStatusRequest(status = status)
        )
    }

    suspend fun deleteOrder(orderId: Int): Result<String?> = safeMessage {
        apiService.deleteOrder(orderId)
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