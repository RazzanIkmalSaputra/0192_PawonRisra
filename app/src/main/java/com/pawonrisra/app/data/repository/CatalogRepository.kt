package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.remote.ApiErrorHelper
import com.pawonrisra.app.data.remote.ApiException
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.ApiMessageResponse
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.CategoryRequest
import com.pawonrisra.app.data.remote.dto.ProductDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response

class CatalogRepository(private val apiService: ApiService) {

    companion object {
        private const val MEDIA_TYPE_TEXT = "text/plain"
    }

    // --- CATEGORIES ---
    suspend fun getCategories(search: String? = null): Result<List<CategoryDto>> =
        safeUnwrap {
            apiService.getCategories(search = search?.trim()?.takeIf { it.isNotBlank() })
        }

    suspend fun createCategory(
        name: String,
        description: String?,
        extraAttributes: Map<String, String>? = null
    ): Result<CategoryDto> = safeUnwrap {
        apiService.createCategory(
            CategoryRequest(
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                extraAttributes = extraAttributes?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun updateCategory(
        id: Int,
        name: String,
        description: String?,
        extraAttributes: Map<String, String>? = null
    ): Result<CategoryDto> = safeUnwrap {
        apiService.updateCategory(
            id,
            CategoryRequest(
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                extraAttributes = extraAttributes ?: emptyMap<String, String>()
            )
        )
    }

    suspend fun deleteCategory(id: Int): Result<String?> = safeDelete {
        apiService.deleteCategory(id)
    }

    // --- PRODUCTS ---
    suspend fun getProducts(categoryId: Int? = null, search: String? = null): Result<List<ProductDto>> =
        safeUnwrap {
            apiService.getProducts(
                categoryId = categoryId,
                search = search?.trim()?.takeIf { it.isNotBlank() }
            )
        }

    suspend fun createProduct(
        categoryId: Int,
        name: String,
        description: String,
        price: Double,
        stock: Int,
        minStock: Int? = null,
        attributesJson: String? = null,
        imagePart: MultipartBody.Part? = null
    ): Result<ProductDto> = safeUnwrap {
        val textType = MEDIA_TYPE_TEXT.toMediaTypeOrNull()
        apiService.createProduct(
            categoryId = categoryId.toString().toRequestBody(textType),
            name = name.trim().toRequestBody(textType),
            description = description.trim().toRequestBody(textType),
            price = price.toString().toRequestBody(textType),
            stock = stock.toString().toRequestBody(textType),
            minStock = minStock?.toString()?.toRequestBody(textType),
            attributes = attributesJson?.toRequestBody(textType),
            image = imagePart
        )
    }

    suspend fun updateProduct(
        id: Int,
        categoryId: Int,
        name: String,
        description: String,
        price: Double,
        stock: Int,
        minStock: Int? = null,
        attributesJson: String? = null,
        imagePart: MultipartBody.Part? = null
    ): Result<ProductDto> = safeUnwrap {
        val textType = MEDIA_TYPE_TEXT.toMediaTypeOrNull()
        apiService.updateProduct(
            id = id,
            categoryId = categoryId.toString().toRequestBody(textType),
            name = name.trim().toRequestBody(textType),
            description = description.trim().toRequestBody(textType),
            price = price.toString().toRequestBody(textType),
            stock = stock.toString().toRequestBody(textType),
            minStock = minStock?.toString()?.toRequestBody(textType),
            attributes = attributesJson?.toRequestBody(textType),
            image = imagePart
        )
    }

    suspend fun deleteProduct(id: Int): Result<String?> = safeDelete {
        apiService.deleteProduct(id)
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

    private suspend fun safeDelete(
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