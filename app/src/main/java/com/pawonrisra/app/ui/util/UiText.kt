package com.pawonrisra.app.ui.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.ApiException

sealed class UiText {
    data class Dynamic(val value: String) : UiText()
    class Resource(
        @StringRes val resId: Int,
        vararg val args: Any
    ) : UiText()

    @Composable
    fun asString(): String = when (this) {
        is Dynamic -> value
        is Resource -> stringResource(resId, *args)
    }

    fun asString(context: Context): String = when (this) {
        is Dynamic -> value
        is Resource -> context.getString(resId, *args)
    }
}

fun Throwable.toUiText(@StringRes fallbackResId: Int): UiText {
    return when {
        this is ApiException && !serverMessage.isNullOrBlank() -> UiText.Dynamic(serverMessage)
        this is ApiException && isNetworkError -> {
            if (!detail.isNullOrBlank()) UiText.Resource(R.string.error_network_detail, detail)
            else UiText.Resource(R.string.error_network)
        }
        else -> UiText.Resource(fallbackResId)
    }
}