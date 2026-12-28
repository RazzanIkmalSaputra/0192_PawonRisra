package com.pawonrisra.app.data.remote

import org.json.JSONObject

class ApiException(
    val serverMessage: String? = null,
    val isNetworkError: Boolean = false,
    val detail: String? = null
) : Exception(serverMessage ?: detail)

object ApiErrorHelper {
    private const val MESSAGE_KEY = "message"

    fun parseServerMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            JSONObject(errorBody).optString(MESSAGE_KEY).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}