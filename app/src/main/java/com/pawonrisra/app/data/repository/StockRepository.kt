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

    companion object {
        private const val EMPTY_TEXT = ""
        private const val DEFAULT_INT = 0
        private const val KEY_MOVEMENTS = "movements"
        private const val KEY_STOCK_MOVEMENTS = "stock_movements"
        private const val KEY_HISTORY = "history"
        private const val KEY_ITEMS = "items"
        private const val KEY_PRODUCTS = "products"
        private const val KEY_STOCKS = "stocks"
        private const val KEY_STOCK_SUMMARY = "stock_summary"
        private const val KEY_ID = "id"
        private const val KEY_PRODUCT = "product"
        private const val KEY_PRODUCT_CAPITAL = "Product"
        private const val KEY_PRODUCT_ID = "product_id"
        private const val KEY_PRODUCT_ID_CAMEL = "productId"
        private const val KEY_PRODUCT_NAME = "product_name"
        private const val KEY_PRODUCT_NAME_CAMEL = "productName"
        private const val KEY_NAME = "name"
        private const val KEY_TYPE = "type"
        private const val KEY_QUANTITY = "quantity"
        private const val KEY_NOTES = "notes"
        private const val KEY_EXTRA_ATTRIBUTES = "extra_attributes"
        private const val KEY_EXTRA_ATTRIBUTES_CAMEL = "extraAttributes"
        private const val KEY_CREATED_AT = "created_at"
        private const val KEY_CREATED_AT_CAMEL = "createdAt"
        private const val KEY_CATEGORY = "category"
        private const val KEY_CATEGORY_CAPITAL = "Category"
        private const val KEY_STOCK = "stock"
        private const val KEY_MIN_STOCK = "min_stock"
        private const val KEY_MIN_STOCK_CAMEL = "minStock"
        private const val KEY_CATEGORY_NAME = "category_name"
        private const val KEY_CATEGORY_NAME_CAMEL = "categoryName"
    }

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
                notes = notes?.trim() ?: EMPTY_TEXT,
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
            val movementsArray = obj.optArray(
                KEY_MOVEMENTS,
                KEY_STOCK_MOVEMENTS,
                KEY_HISTORY,
                KEY_ITEMS
            )
            val productsArray = obj.optArray(
                KEY_PRODUCTS,
                KEY_STOCKS,
                KEY_STOCK_SUMMARY
            )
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
            val id = obj.optInt(KEY_ID) ?: return@mapNotNull null
            val productObj = obj.optObject(KEY_PRODUCT, KEY_PRODUCT_CAPITAL)
            val productId = obj.optInt(KEY_PRODUCT_ID, KEY_PRODUCT_ID_CAMEL)
                ?: productObj?.optInt(KEY_ID)
                ?: DEFAULT_INT
            val productName = obj.optString(KEY_PRODUCT_NAME, KEY_PRODUCT_NAME_CAMEL)
                ?: productObj?.optString(KEY_NAME)
            StockMovementDto(
                id = id,
                productId = productId,
                productName = productName,
                type = obj.optString(KEY_TYPE).orEmpty(),
                quantity = obj.optInt(KEY_QUANTITY) ?: DEFAULT_INT,
                notes = obj.optString(KEY_NOTES),
                extraAttributes = obj.optAttributes(KEY_EXTRA_ATTRIBUTES, KEY_EXTRA_ATTRIBUTES_CAMEL),
                createdAt = obj.optString(KEY_CREATED_AT, KEY_CREATED_AT_CAMEL)
            )
        }

    private fun parseProductsArray(array: JsonArray): List<StockProductSummaryDto> =
        array.mapNotNull { item ->
            if (!item.isJsonObject) return@mapNotNull null
            val obj = item.asJsonObject
            val id = obj.optInt(KEY_ID) ?: return@mapNotNull null
            val categoryObj = obj.optObject(KEY_CATEGORY, KEY_CATEGORY_CAPITAL)
            StockProductSummaryDto(
                id = id,
                name = obj.optString(KEY_NAME).orEmpty(),
                stock = obj.optInt(KEY_STOCK) ?: DEFAULT_INT,
                minStock = obj.optInt(KEY_MIN_STOCK, KEY_MIN_STOCK_CAMEL) ?: ProductDto.DEFAULT_MIN_STOCK,
                categoryName = obj.optString(KEY_CATEGORY_NAME, KEY_CATEGORY_NAME_CAMEL)
                    ?: categoryObj?.optString(KEY_NAME)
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