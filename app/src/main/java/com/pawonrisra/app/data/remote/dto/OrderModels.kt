package com.pawonrisra.app.data.remote.dto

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
