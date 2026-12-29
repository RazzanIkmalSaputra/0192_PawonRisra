package com.pawonrisra.app.data.remote.dto

import com.google.gson.annotations.SerializedName

object StockMovementType {
    const val IN = "MASUK"
    const val OUT = "KELUAR"
}

data class CreateStockMovementRequest(
    @SerializedName("product_id")
    val productId: Int,
    @SerializedName("type")
    val type: String,
    @SerializedName("quantity")
    val quantity: Int,
    @SerializedName("notes")
    val notes: String? = null,
    @SerializedName("extra_attributes")
    val extraAttributes: Map<String, String>? = null
)

data class UpdateStockMovementRequest(
    @SerializedName("notes")
    val notes: String? = null,
    @SerializedName("min_stock")
    val minStock: Int? = null
)

data class StockMovementDto(
    val id: Int,
    val productId: Int,
    val productName: String? = null,
    val type: String,
    val quantity: Int,
    val notes: String? = null,
    val extraAttributes: Map<String, String>? = null,
    val createdAt: String? = null
)

data class StockProductSummaryDto(
    val id: Int,
    val name: String,
    val stock: Int,
    val minStock: Int,
    val categoryName: String? = null
)

data class StockOverviewResult(
    val products: List<StockProductSummaryDto> = emptyList(),
    val movements: List<StockMovementDto> = emptyList()
)