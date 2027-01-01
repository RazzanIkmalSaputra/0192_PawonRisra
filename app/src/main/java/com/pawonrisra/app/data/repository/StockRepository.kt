package com.pawonrisra.app.data.repository

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.pawonrisra.app.data.remote.ApiErrorHelper
import com.pawonrisra.app.data.remote.ApiException
import com.pawonrisra.app.data.remote.ApiService
import com.pawonrisra.app.data.remote.dto.ApiDataResponse
import com.pawonrisra.app.data.remote.dto.ApiMessageResponse
import com.pawonrisra.app.data.remote.dto.CreateStockMovementRequest
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.remote.dto.StockMovementDto
import com.pawonrisra.app.data.remote.dto.StockOverviewResult
import com.pawonrisra.app.data.remote.dto.StockProductSummaryDto
import com.pawonrisra.app.data.remote.dto.UpdateStockMovementRequest
import retrofit2.Response

class StockRepository(private val apiService: ApiService) {

    suspend fun getStockMovements(search: String? = null): Result<StockOverviewResult> {
        return try {
            val response = apiService.getStockMovements(
                search = search?.trim()?.takeIf { it.isNotBlank() }
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(parseStockOverview(body.data))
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

    suspend fun createStockMovement(
        productId: Int,
        type: String,
        quantity: Int,
        notes: String?,
        extraAttributes: Map<String, String>?
    ): Result<String?> = safeAction {
        apiService.createStockMovement(
            CreateStockMovementRequest(
                productId = productId,
                type = type,
                quantity = quantity,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                extraAttributes = extraAttributes?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun updateStockMovement(
        id: Int,
        notes: String?,
        minStock: Int?
    ): Result<String?> = safeAction {
        apiService.updateStockMovement(
            id = id,
            request = UpdateStockMovementRequest(
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                minStock = minStock
            )
        )
    }

    suspend fun deleteStockMovement(id: Int): Result<String?> = safeMessage {
        apiService.deleteStockMovement(id)
    }

    private suspend fun safeAction(
        call: suspend () -> Response<ApiDataResponse<JsonElement>>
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

    private fun parseStockOverview(element: JsonElement?): StockOverviewResult {
        if (element == null || element.isJsonNull) return StockOverviewResult()
        if (element.isJsonArray) {
            return StockOverviewResult(movements = parseMovementsArray(element.asJsonArray))
        }
        if (element.isJsonObject) {
            val obj = element.asJsonObject
            val movementsArray = obj.optArray("movements", "stock_movements", "history", "items")
            val productsArray = obj.optArray("products", "stocks", "stock_summary")
            return StockOverviewResult(
                products = productsArray?.let(::parseProductsArray).orEmpty(),
                movements = movementsArray?.let(::parseMovementsArray).orEmpty()
            )
        }
        return StockOverviewResult()
    }

    private fun parseMovementsArray(array: JsonArray): List<StockMovementDto> =
        array.mapNotNull { item ->
            if (!item.isJsonObject) return@mapNotNull null
            val obj = item.asJsonObject
            val id = obj.optInt("id") ?: return@mapNotNull null
            val productObj = obj.optObject("product", "Product")
            val productId = obj.optInt("product_id", "productId")
                ?: productObj?.optInt("id")
                ?: 0
            val productName = obj.optString("product_name", "productName")
                ?: productObj?.optString("name")
            StockMovementDto(
                id = id,
                productId = productId,
                productName = productName,
                type = obj.optString("type").orEmpty(),
                quantity = obj.optInt("quantity") ?: 0,
                notes = obj.optString("notes"),
                extraAttributes = obj.optAttributes("extra_attributes", "extraAttributes"),
                createdAt = obj.optString("created_at", "createdAt")
            )
        }

    private fun parseProductsArray(array: JsonArray): List<StockProductSummaryDto> =
        array.mapNotNull { item ->
            if (!item.isJsonObject) return@mapNotNull null
            val obj = item.asJsonObject
            val id = obj.optInt("id") ?: return@mapNotNull null
            val categoryObj = obj.optObject("category", "Category")
            StockProductSummaryDto(
                id = id,
                name = obj.optString("name").orEmpty(),
                stock = obj.optInt("stock") ?: 0,
                minStock = obj.optInt("min_stock", "minStock") ?: ProductDto.DEFAULT_MIN_STOCK,
                categoryName = obj.optString("category_name", "categoryName")
                    ?: categoryObj?.optString("name")
            )
        }

    private fun JsonObject.optArray(vararg keys: String): JsonArray? {
        for (key in keys) {
            val value = get(key)
            if (value != null && value.isJsonArray) return value.asJsonArray
        }
        return null
    }

    private fun JsonObject.optObject(vararg keys: String): JsonObject? {
        for (key in keys) {
            val value = get(key)
            if (value != null && value.isJsonObject) return value.asJsonObject
        }
        return null
    }

    private fun JsonObject.optString(vararg keys: String): String? {
        for (key in keys) {
            val value = get(key)
            if (value != null && value.isJsonPrimitive) {
                val text = value.asString
                if (text.isNotBlank()) return text
            }
        }
        return null
    }

    private fun JsonObject.optInt(vararg keys: String): Int? {
        for (key in keys) {
            val value = get(key)
            if (value != null && value.isJsonPrimitive) {
                val parsed = runCatching { value.asInt }.getOrNull()
                    ?: value.asString.toIntOrNull()
                if (parsed != null) return parsed
            }
        }
        return null
    }

    private fun JsonObject.optAttributes(vararg keys: String): Map<String, String>? {
        for (key in keys) {
            val value = get(key) ?: continue
            if (value.isJsonNull) continue
            val obj = when {
                value.isJsonObject -> value.asJsonObject
                value.isJsonPrimitive && value.asJsonPrimitive.isString -> {
                    runCatching { JsonParser.parseString(value.asString) }
                        .getOrNull()
                        ?.takeIf { it.isJsonObject }
                        ?.asJsonObject
                }
                else -> null
            } ?: continue
            val map = linkedMapOf<String, String>()
            for ((k, v) in obj.entrySet()) {
                if (!v.isJsonNull) {
                    map[k] = if (v.isJsonPrimitive) v.asString else v.toString()
                }
            }
            if (map.isNotEmpty()) return map
        }
        return null
    }
}