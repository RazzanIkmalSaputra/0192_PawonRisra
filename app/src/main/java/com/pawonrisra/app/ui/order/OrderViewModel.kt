package com.pawonrisra.app.ui.order

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.local.FileStorageHelper
import com.pawonrisra.app.data.local.FileTooLargeException
import com.pawonrisra.app.data.local.InvalidImageFormatException
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.OrderItemRequest
import com.pawonrisra.app.data.remote.dto.OrderStatus
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.repository.OrderRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CartItem(
    val product: ProductDto,
    val quantity: Int
)

data class ExtraAttributeInput(
    val id: Long,
    val key: String = "",
    val value: String = ""
)

data class OrderUiState(
    val cartItems: List<CartItem> = emptyList(),
    val shippingAddress: String = "",
    val extraAttributes: List<ExtraAttributeInput> = emptyList(),
    val orders: List<OrderDto> = emptyList(),
    val searchQuery: String = "",
    val isLoadingOrders: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val uploadingOrderId: Int? = null,
    val cancellingOrderId: Int? = null,
    val orderCreatedSuccess: Boolean = false,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
) {
    val totalCartCount: Int get() = cartItems.sumOf { it.quantity }
    val cartTotalAmount: Double get() = cartItems.sumOf { it.product.price * it.quantity }
}

class OrderViewModel(
    private val repository: OrderRepository,
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderUiState())
    val uiState: StateFlow<OrderUiState> = _uiState.asStateFlow()

    private var ordersJob: Job? = null
    private var nextAttributeId = 1L

    fun addToCart(product: ProductDto) {
        if (product.stock <= 0) {
            _uiState.update {
                it.copy(errorMessage = UiText.Resource(R.string.error_product_out_of_stock))
            }
            return
        }

        _uiState.update { state ->
            val existing = state.cartItems.find { it.product.id == product.id }
            if (existing != null) {
                if (existing.quantity >= product.stock) {
                    state.copy(
                        errorMessage = UiText.Resource(R.string.error_cart_stock_limit, product.stock)
                    )
                } else {
                    val updated = state.cartItems.map {
                        if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it
                    }
                    state.copy(
                        cartItems = updated,
                        errorMessage = null,
                        successMessage = UiText.Resource(R.string.success_cart_added, product.name)
                    )
                }
            } else {
                state.copy(
                    cartItems = state.cartItems + CartItem(product = product, quantity = 1),
                    errorMessage = null,
                    successMessage = UiText.Resource(R.string.success_cart_added, product.name)
                )
            }
        }
    }

    fun incrementCartItem(productId: Int) {
        _uiState.update { state ->
            val target = state.cartItems.find { it.product.id == productId } ?: return@update state
            if (target.quantity >= target.product.stock) {
                return@update state.copy(
                    errorMessage = UiText.Resource(R.string.error_cart_stock_limit, target.product.stock)
                )
            }
            val updated = state.cartItems.map {
                if (it.product.id == productId) it.copy(quantity = it.quantity + 1) else it
            }
            state.copy(cartItems = updated, errorMessage = null)
        }
    }

    fun decrementCartItem(productId: Int) {
        _uiState.update { state ->
            val updated = state.cartItems.map {
                if (it.product.id == productId && it.quantity > 1) {
                    it.copy(quantity = it.quantity - 1)
                } else {
                    it
                }
            }
            state.copy(cartItems = updated, errorMessage = null)
        }
    }

    fun removeCartItem(productId: Int) {
        _uiState.update { state ->
            state.copy(
                cartItems = state.cartItems.filterNot { it.product.id == productId },
                errorMessage = null
            )
        }
    }

    fun updateShippingAddress(address: String) {
        _uiState.update { it.copy(shippingAddress = address) }
    }

    fun addExtraAttributeRow() {
        val newRow = ExtraAttributeInput(id = nextAttributeId++)
        _uiState.update { it.copy(extraAttributes = it.extraAttributes + newRow) }
    }

    fun updateExtraAttribute(id: Long, key: String, value: String) {
        _uiState.update { state ->
            state.copy(
                extraAttributes = state.extraAttributes.map {
                    if (it.id == id) it.copy(key = key, value = value) else it
                }
            )
        }
    }

    fun removeExtraAttributeRow(id: Long) {
        _uiState.update { state ->
            state.copy(extraAttributes = state.extraAttributes.filterNot { it.id == id })
        }
    }

    fun submitOrder() {
        if (_uiState.value.isSubmittingOrder) return
        val state = _uiState.value
        if (state.cartItems.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = UiText.Resource(R.string.error_cart_empty))
            }
            return
        }
        if (state.shippingAddress.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = UiText.Resource(R.string.error_shipping_address_empty))
            }
            return
        }
        val overStockItem = state.cartItems.firstOrNull { it.quantity > it.product.stock }
        if (overStockItem != null) {
            _uiState.update {
                it.copy(
                    errorMessage = UiText.Resource(
                        R.string.error_cart_stock_exceeded,
                        overStockItem.product.name,
                        overStockItem.product.stock
                    )
                )
            }
            return
        }

        val parsedAttributes = linkedMapOf<String, String>()
        for (row in state.extraAttributes) {
            val k = row.key.trim()
            val v = row.value.trim()
            when {
                k.isEmpty() && v.isEmpty() -> continue
                k.isEmpty() -> {
                    _uiState.update {
                        it.copy(errorMessage = UiText.Resource(R.string.error_attribute_key_empty))
                    }
                    return
                }
                v.isEmpty() -> {
                    _uiState.update {
                        it.copy(errorMessage = UiText.Resource(R.string.error_attribute_value_empty))
                    }
                    return
                }
                else -> parsedAttributes[k] = v
            }
        }

        val items = state.cartItems.map {
            OrderItemRequest(productId = it.product.id, quantity = it.quantity)
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmittingOrder = true, errorMessage = null, successMessage = null)
            }
            val result = repository.createOrder(
                shippingAddress = state.shippingAddress.trim(),
                extraAttributes = parsedAttributes.takeIf { it.isNotEmpty() },
                items = items
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            cartItems = emptyList(),
                            shippingAddress = "",
                            extraAttributes = emptyList(),
                            searchQuery = "",
                            isSubmittingOrder = false,
                            orderCreatedSuccess = true,
                            successMessage = UiText.Resource(R.string.success_order_created)
                        )
                    }
                    loadMyOrders(search = "")
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            errorMessage = err.toUiText(R.string.error_order_create)
                        )
                    }
                }
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        ordersJob?.cancel()
        ordersJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            fetchMyOrders(query)
        }
    }

    fun loadMyOrders(search: String = _uiState.value.searchQuery) {
        ordersJob?.cancel()
        ordersJob = viewModelScope.launch {
            _uiState.update { it.copy(searchQuery = search) }
            fetchMyOrders(search)
        }
    }

    private suspend fun fetchMyOrders(search: String) {
        _uiState.update {
            it.copy(isLoadingOrders = true, errorMessage = null)
        }
        val result = repository.getMyOrders(search = search)
        _uiState.update { state ->
            result.fold(
                onSuccess = { state.copy(isLoadingOrders = false, orders = it) },
                onFailure = { err ->
                    state.copy(
                        isLoadingOrders = false,
                        errorMessage = err.toUiText(R.string.error_orders_load)
                    )
                }
            )
        }
    }

    fun uploadPaymentProof(orderId: Int, imageUri: Uri) {
        if (_uiState.value.uploadingOrderId != null || _uiState.value.cancellingOrderId != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(uploadingOrderId = orderId, errorMessage = null, successMessage = null)
            }

            var savedFile: File? = null
            try {
                val saveResult = fileStorageHelper.savePaymentProofCopy(orderId, imageUri)
                savedFile = saveResult.getOrElse { err ->
                    val msg = when (err) {
                        is InvalidImageFormatException -> UiText.Resource(R.string.error_payment_proof_format)
                        is FileTooLargeException -> UiText.Resource(R.string.error_image_too_large)
                        else -> UiText.Resource(R.string.error_payment_proof_save)
                    }
                    _uiState.update { it.copy(uploadingOrderId = null, errorMessage = msg) }
                    return@launch
                }

                val mimeType = fileStorageHelper.getImageMimeType(savedFile)
                val uploadResult = repository.uploadPaymentProof(orderId, savedFile, mimeType)
                uploadResult.fold(
                    onSuccess = { msg ->
                        val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                            ?: UiText.Resource(R.string.success_payment_proof_upload)
                        _uiState.update {
                            it.copy(uploadingOrderId = null, successMessage = successText)
                        }
                        loadMyOrders()
                    },
                    onFailure = { err ->
                        fileStorageHelper.deleteSavedFile(savedFile)
                        _uiState.update {
                            it.copy(
                                uploadingOrderId = null,
                                errorMessage = err.toUiText(R.string.error_payment_proof_upload)
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                savedFile?.let { file ->
                    withContext(NonCancellable) {
                        fileStorageHelper.deleteSavedFile(file)
                    }
                }
                throw e
            } catch (e: Exception) {
                savedFile?.let { fileStorageHelper.deleteSavedFile(it) }
                _uiState.update {
                    it.copy(
                        uploadingOrderId = null,
                        errorMessage = e.toUiText(R.string.error_payment_proof_upload)
                    )
                }
            }
        }
    }

    fun cancelOrder(order: OrderDto) {
        if (_uiState.value.uploadingOrderId != null || _uiState.value.cancellingOrderId != null) return
        if (!order.status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true)) {
            _uiState.update {
                it.copy(errorMessage = UiText.Resource(R.string.error_order_cancel_status))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(cancellingOrderId = order.id, errorMessage = null, successMessage = null)
            }
            val result = repository.cancelOrder(order.id)
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_order_cancel)
                    _uiState.update {
                        it.copy(cancellingOrderId = null, successMessage = successText)
                    }
                    loadMyOrders()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            cancellingOrderId = null,
                            errorMessage = err.toUiText(R.string.error_order_cancel)
                        )
                    }
                }
            )
        }
    }

    fun consumeOrderCreated() {
        _uiState.update { it.copy(orderCreatedSuccess = false) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun clearState() {
        ordersJob?.cancel()
        _uiState.value = OrderUiState()
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L
    }
}

class OrderViewModelFactory(
    private val repository: OrderRepository,
    private val fileStorageHelper: FileStorageHelper
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OrderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return OrderViewModel(repository, fileStorageHelper) as T
        }
        throw IllegalArgumentException(ERROR_UNKNOWN_VIEWMODEL)
    }

    companion object {
        private const val ERROR_UNKNOWN_VIEWMODEL = "Unknown ViewModel class"
    }
}