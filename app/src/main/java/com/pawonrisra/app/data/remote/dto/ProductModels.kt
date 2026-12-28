package com.pawonrisra.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ApiMessageResponse(
    val message: String
)

data class ApiDataResponse<T>(
    val message: String? = null,
    val data: T
)

data class CategoryDto(
    val id: Int,
    val name: String,
    val description: String? = null,
    @SerializedName("extra_attributes")
    val extraAttributes: Any? = null
)

data class CategoryRequest(
    val name: String,
    val description: String? = null,
    @SerializedName("extra_attributes")
    val extraAttributes: Any? = null
)

data class ProductAttributeDto(
    val id: Int? = null,
    @SerializedName("attribute_key")
    val attributeKey: String,
    @SerializedName("attribute_value")
    val attributeValue: String
)

data class ProductDto(
    val id: Int,
    @SerializedName("category_id")
    val categoryId: Int,
    val name: String,
    val description: String? = null,
    val price: Double,
    val stock: Int,
    @SerializedName("min_stock")
    val minStock: Int = DEFAULT_MIN_STOCK,
    @SerializedName("image_url")
    val imageUrl: String? = null,
    val category: CategoryDto? = null,
    val attributes: List<ProductAttributeDto> = emptyList()
) {
    companion object {
        // Sesuai Kamus Data SRS: products.min_stock INT NOT NULL DEFAULT 5
        const val DEFAULT_MIN_STOCK = 5
    }
}