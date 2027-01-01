package com.pawonrisra.app.ui.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val ORDER_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", ID_LOCALE)
private val SHORT_DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy", ID_LOCALE)

fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(ID_LOCALE).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return formatter.format(amount)
}

fun formatOrderDate(rawIsoDate: String?): String? {
    if (rawIsoDate.isNullOrBlank()) return null
    val instant = parseIsoInstant(rawIsoDate.trim()) ?: return rawIsoDate
    return instant.atZone(ZoneId.systemDefault()).format(ORDER_DATE_FORMATTER)
}

fun formatShortDate(rawIsoDate: String?): String? {
    val cleaned = rawIsoDate?.trim()?.takeIf { it.isNotBlank() } ?: return null
    parseIsoInstant(cleaned)?.let {
        return it.atZone(ZoneId.systemDefault()).format(SHORT_DATE_FORMATTER)
    }
    return runCatching { LocalDate.parse(cleaned).format(SHORT_DATE_FORMATTER) }
        .getOrNull()
        ?: cleaned.substringBefore("T").substringBefore(" ")
}

fun formatFileDate(millis: Long): String {
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(ORDER_DATE_FORMATTER)
}

private fun parseIsoInstant(rawIsoDate: String): Instant? {
    return try {
        Instant.parse(rawIsoDate)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(rawIsoDate).toInstant()
        } catch (_: Exception) {
            null
        }
    }
}