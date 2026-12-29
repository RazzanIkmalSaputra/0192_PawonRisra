package com.pawonrisra.app.ui.util

import java.text.NumberFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val ORDER_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", ID_LOCALE)

fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(ID_LOCALE).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return formatter.format(amount)
}

fun formatOrderDate(rawIsoDate: String?): String? {
    if (rawIsoDate.isNullOrBlank()) return null
    val instant = try {
        Instant.parse(rawIsoDate)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(rawIsoDate).toInstant()
        } catch (_: Exception) {
            return rawIsoDate
        }
    }
    return instant.atZone(ZoneId.systemDefault()).format(ORDER_DATE_FORMATTER)
}