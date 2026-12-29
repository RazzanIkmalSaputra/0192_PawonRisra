package com.pawonrisra.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.OrderStatus
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.data.repository.OrderRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val totalRevenue: Double = 0.0,
    val activeOrdersCount: Int = 0,
    val lowStockCount: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null
)

class AdminDashboardViewModel(
    private val orderRepository: OrderRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val ordersDeferred = async { orderRepository.getAllOrders() }
            val productsDeferred = async { catalogRepository.getProducts() }

            val ordersResult = ordersDeferred.await()
            val productsResult = productsDeferred.await()

            var revenue = _uiState.value.totalRevenue
            var activeOrders = _uiState.value.activeOrdersCount
            var lowStock = _uiState.value.lowStockCount
            var firstError: UiText? = null

            ordersResult.fold(
                onSuccess = { orders ->
                    revenue = orders
                        .filter { it.status.equals(OrderStatus.COMPLETED, ignoreCase = true) }
                        .sumOf { it.totalAmount }
                    activeOrders = orders.count {
                        it.status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) ||
                                it.status.equals(OrderStatus.PROCESSING, ignoreCase = true)
                    }
                },
                onFailure = { err ->
                    firstError = err.toUiText(R.string.error_orders_load)
                }
            )

            productsResult.fold(
                onSuccess = { products ->
                    lowStock = products.count { it.stock <= it.minStock }
                },
                onFailure = { err ->
                    if (firstError == null) {
                        firstError = err.toUiText(R.string.error_product_load)
                    }
                }
            )

            _uiState.update {
                it.copy(
                    totalRevenue = revenue,
                    activeOrdersCount = activeOrders,
                    lowStockCount = lowStock,
                    isLoading = false,
                    errorMessage = firstError
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearState() {
        _uiState.value = AdminDashboardUiState()
    }
}

class AdminDashboardViewModelFactory(
    private val orderRepository: OrderRepository,
    private val catalogRepository: CatalogRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminDashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminDashboardViewModel(orderRepository, catalogRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}