package com.pawonrisra.app.data.remote.dto


import com.google.gson.annotations.SerializedName

data class CategoryDto(
    val id: Int,
    val name: String,
    val description: String? = null
)

data class CategoryRequest(
    val name: String,
    val description: String? = null
)

data class ProductDto(
    val id: Int,
    @SerializedName("category_id")
    val categoryId: Int,
    val name: String,
    val description: String? = null,
    val price: Double,
    val stock: Int,
    @SerializedName("image_url")
    val imageUrl: String? = null,
    @SerializedName("is_active")
    val isActive: Boolean = true,
    val category: CategoryDto? = null
)

data class ApiMessageResponse(
    val message: String
)