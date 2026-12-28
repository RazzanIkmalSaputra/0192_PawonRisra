package com.pawonrisra.app.data.repository

import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.CategoryRequest
import com.pawonrisra.app.data.remote.dto.ProductDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class CatalogRepository(private val apiService: ApiService) {

    // --- CATEGORIES ---
    suspend fun getCategories(search: String? = null): Result<List<CategoryDto>> =
        safeUnwrap("Gagal memuat kategori") {
            apiService.getCategories(search = search?.takeIf { it.isNotBlank() })
        }

    suspend fun createCategory(name: String, description: String?): Result<CategoryDto> =
        safeUnwrap("Gagal menambah kategori") {
            apiService.createCategory(CategoryRequest(name.trim(), description?.trim()))
        }

    suspend fun updateCategory(id: Int, name: String, description: String?): Result<CategoryDto> =
        safeUnwrap("Gagal memperbarui kategori") {
            apiService.updateCategory(id, CategoryRequest(name.trim(), description?.trim()))
        }

    suspend fun deleteCategory(id: Int): Result<String> {
        return try {
            val response = apiService.deleteCategory(id)
            if (response.isSuccessful) {
                Result.success(response.body()?.message ?: "Kategori berhasil dihapus")
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string(), "Gagal menghapus kategori")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak dapat terhubung ke server: ${e.localizedMessage}"))
        }
    }

    // --- PRODUCTS ---
    suspend fun getProducts(categoryId: Int? = null, search: String? = null): Result<List<ProductDto>> =
        safeUnwrap("Gagal memuat produk") {
            apiService.getProducts(categoryId = categoryId, search = search?.takeIf { it.isNotBlank() })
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
    ): Result<ProductDto> = safeUnwrap("Gagal menambah produk") {
        val textType = "text/plain".toMediaTypeOrNull()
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
    ): Result<ProductDto> = safeUnwrap("Gagal memperbarui produk") {
        val textType = "text/plain".toMediaTypeOrNull()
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

    suspend fun deleteProduct(id: Int): Result<String> {
        return try {
            val response = apiService.deleteProduct(id)
            if (response.isSuccessful) {
                Result.success(response.body()?.message ?: "Produk berhasil dihapus")
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string(), "Gagal menghapus produk")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak dapat terhubung ke server: ${e.localizedMessage}"))
        }
    }

    private suspend fun <T> safeUnwrap(
        fallbackError: String,
        call: suspend () -> retrofit2.Response<ApiDataResponse<T>>
    ): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string(), fallbackError)))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tidak dapat terhubung ke server: ${e.localizedMessage}"))
        }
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