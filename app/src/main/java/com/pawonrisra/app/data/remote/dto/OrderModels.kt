package com.pawonrisra.app.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName

object OrderStatus {
    // Sesuai Kamus Data SRS tabel orders.status
    const val PENDING_CONFIRMATION = "Menunggu Konfirmasi"
    const val PROCESSING = "Diproses"
    const val COMPLETED = "Selesai"
    const val CANCELLED = "Dibatalkan"
}

data class OrderItemRequest(
    @SerializedName("product_id")
    val productId: Int,
    val quantity: Int
)

data class CreateOrderRequest(
    @SerializedName("shipping_address")
    val shippingAddress: String,
    @SerializedName("extra_attributes")
    val extraAttributes: Map<String, String>? = null,
    val items: List<OrderItemRequest>
)

data class UpdateOrderStatusRequest(
    val status: String
)

data class OrderUserDto(
    val id: Int? = null,
    val name: String? = null,
    val email: String? = null
)

data class OrderProductDto(
    val id: Int? = null,
    val name: String,
    @SerializedName("image_url")
    val imageUrl: String? = null
)

data class OrderItemDto(
    val id: Int? = null,
    @SerializedName("order_id")
    val orderId: Int? = null,
    @SerializedName("product_id")
    val productId: Int,
    val quantity: Int,
    val price: Double,
    @SerializedName(value = "product", alternate = ["Product"])
    val product: OrderProductDto? = null
)

data class OrderDto(
    val id: Int,
    @SerializedName("user_id")
    val userId: Int? = null,
    @SerializedName("total_amount")
    val totalAmount: Double,
    @SerializedName("shipping_address")
    val shippingAddress: String,
    @SerializedName("payment_proof_url")
    val paymentProofUrl: String? = null,
    val status: String,
    @SerializedName("extra_attributes")
    val extraAttributes: JsonElement? = null,
    @SerializedName(value = "order_items", alternate = ["items"])
    val items: List<OrderItemDto> = emptyList(),
    @SerializedName(value = "created_at", alternate = ["createdAt"])
    val createdAt: String? = null,
    @SerializedName(value = "user", alternate = ["User"])
    val user: OrderUserDto? = null
)

fun JsonElement?.toDisplayPairs(): List<Pair<String, String>> {
    if (this == null || isJsonNull) return emptyList()
    val obj = when {
        isJsonObject -> asJsonObject
        isJsonPrimitive && asJsonPrimitive.isString -> {
            val raw = asString
            if (raw.isBlank()) return emptyList()
            try {
                JsonParser.parseString(raw).takeIf { it.isJsonObject }?.asJsonObject
            } catch (_: Exception) {
                null
            }
        }
        else -> null
    } ?: return emptyList()

    return obj.entrySet().mapNotNull { (key, value) ->
        if (key.isBlank() || value.isJsonNull) return@mapNotNull null
        val displayValue = if (value.isJsonPrimitive) value.asString else value.toString()
        if (displayValue.isBlank()) null else key to displayValue
    }
}