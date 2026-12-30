package com.pawonrisra.app.ui.admin

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.OrderStatus
import com.pawonrisra.app.data.repository.OrderRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

sealed interface AdminOrderMessage {
    data class Text(val value: String) : AdminOrderMessage
    data class Res(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : AdminOrderMessage
}

data class AdminOrderUiState(
    val orders: List<OrderDto> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: String? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: UiText? = null,
    val feedbackMessage: AdminOrderMessage? = null
)

class AdminOrderViewModel(
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminOrderUiState())
    val uiState: StateFlow<AdminOrderUiState> = _uiState.asStateFlow()

    private var ordersJob: Job? = null

    fun loadOrders(
        search: String = _uiState.value.searchQuery,
        status: String? = _uiState.value.selectedStatus,
        debounceMs: Long = 0L
    ) {
        ordersJob?.cancel()
        ordersJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs.milliseconds)
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            orderRepository.getAllOrders(search = search, status = status)
                .onSuccess { list ->
                    _uiState.update { it.copy(orders = list, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.toUiText(R.string.admin_orders_error_load)
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadOrders(search = query, status = _uiState.value.selectedStatus, debounceMs = 300L)
    }

    fun onSelectStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedStatus = status) }
        loadOrders(search = _uiState.value.searchQuery, status = status)
    }

    fun updateOrderStatus(order: OrderDto, newStatus: String) {
        if (!isTransitionAllowed(order.status, newStatus)) {
            _uiState.update {
                it.copy(feedbackMessage = AdminOrderMessage.Res(R.string.admin_orders_invalid_transition))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, feedbackMessage = null) }
            orderRepository.updateOrderStatus(order.id, newStatus)
                .onSuccess { serverMsg ->
                    val message = serverMsg?.takeIf { it.isNotBlank() }
                        ?.let { AdminOrderMessage.Text(it) }
                        ?: AdminOrderMessage.Res(
                            R.string.admin_orders_status_updated,
                            listOf(newStatus)
                        )
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = message) }
                    loadOrders()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.toUiText(R.string.admin_orders_error_update)
                        )
                    }
                }
        }
    }

    fun deleteOrder(order: OrderDto) {
        if (!order.status.equals(OrderStatus.CANCELLED, ignoreCase = true)) {
            _uiState.update {
                it.copy(feedbackMessage = AdminOrderMessage.Res(R.string.admin_orders_invalid_transition))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, feedbackMessage = null) }
            orderRepository.deleteOrder(order.id)
                .onSuccess { serverMsg ->
                    val message = serverMsg?.takeIf { it.isNotBlank() }
                        ?.let { AdminOrderMessage.Text(it) }
                        ?: AdminOrderMessage.Res(
                            R.string.admin_orders_deleted,
                            listOf(order.id)
                        )
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = message) }
                    loadOrders()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.toUiText(R.string.admin_orders_error_delete)
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, feedbackMessage = null) }
    }

    fun clearState() {
        ordersJob?.cancel()
        _uiState.value = AdminOrderUiState()
    }

    private fun isTransitionAllowed(from: String, to: String): Boolean {
        return when {
            from.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) ->
                to.equals(OrderStatus.PROCESSING, ignoreCase = true) ||
                        to.equals(OrderStatus.CANCELLED, ignoreCase = true)
            from.equals(OrderStatus.PROCESSING, ignoreCase = true) ->
                to.equals(OrderStatus.COMPLETED, ignoreCase = true) ||
                        to.equals(OrderStatus.CANCELLED, ignoreCase = true)
            else -> false
        }
    }
}

class AdminOrderViewModelFactory(
    private val orderRepository: OrderRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminOrderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminOrderViewModel(orderRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}