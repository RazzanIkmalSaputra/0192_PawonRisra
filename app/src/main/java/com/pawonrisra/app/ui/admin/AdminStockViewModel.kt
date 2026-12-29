package com.pawonrisra.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.StockMovementDto
import com.pawonrisra.app.data.remote.dto.StockMovementType
import com.pawonrisra.app.data.remote.dto.StockProductSummaryDto
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.data.repository.StockRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminStockUiState(
    val products: List<StockProductSummaryDto> = emptyList(),
    val allProducts: List<StockProductSummaryDto> = emptyList(),
    val movements: List<StockMovementDto> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val deletingMovementId: Int? = null,
    val showAddDialog: Boolean = false,
    val selectedProductId: Int? = null,
    val selectedType: String = StockMovementType.IN,
    val quantityInput: String = "",
    val notesInput: String = "",
    val extraAttributes: List<KeyValueInput> = emptyList(),
    val editingMovement: StockMovementDto? = null,
    val editNotesInput: String = "",
    val editMinStockInput: String = "",
    val deletingMovement: StockMovementDto? = null,
    val formErrorMessage: UiText? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class AdminStockViewModel(
    private val stockRepository: StockRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminStockUiState())
    val uiState: StateFlow<AdminStockUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var nextAttrId = 1L

    fun loadStockData(search: String = _uiState.value.searchQuery) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, searchQuery = search, errorMessage = null) }

            val stockDeferred = async { stockRepository.getStockMovements(search = search) }
            val catalogDeferred = async { catalogRepository.getProducts(search = null) }

            val stockResult = stockDeferred.await()
            val catalogResult = catalogDeferred.await()

            var allProducts = _uiState.value.allProducts
            var filteredProducts = _uiState.value.products
            var movements = _uiState.value.movements
            var firstError: UiText? = null

            catalogResult.onSuccess { list ->
                allProducts = list.map { product ->
                    StockProductSummaryDto(
                        id = product.id,
                        name = product.name,
                        stock = product.stock,
                        minStock = product.minStock,
                        categoryName = product.category?.name
                    )
                }
            }.onFailure { err ->
                firstError = err.toUiText(R.string.error_product_load)
            }

            stockResult.fold(
                onSuccess = { overview ->
                    movements = overview.movements
                    filteredProducts = if (overview.products.isNotEmpty()) {
                        overview.products
                    } else {
                        val q = search.trim()
                        if (q.isEmpty()) {
                            allProducts
                        } else {
                            allProducts.filter {
                                it.name.contains(q, ignoreCase = true) ||
                                        it.categoryName.orEmpty().contains(q, ignoreCase = true)
                            }
                        }
                    }
                },
                onFailure = { err ->
                    firstError = err.toUiText(R.string.error_stock_load)
                    val q = search.trim()
                    filteredProducts = if (q.isEmpty()) {
                        allProducts
                    } else {
                        allProducts.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                    it.categoryName.orEmpty().contains(q, ignoreCase = true)
                        }
                    }
                }
            )

            _uiState.update {
                it.copy(
                    allProducts = allProducts,
                    products = filteredProducts,
                    movements = movements,
                    isLoading = false,
                    errorMessage = firstError
                )
            }
        }
    }

    fun openAddDialog() {
        _uiState.update {
            it.copy(
                showAddDialog = true,
                selectedProductId = it.allProducts.firstOrNull()?.id,
                selectedType = StockMovementType.IN,
                quantityInput = "",
                notesInput = "",
                extraAttributes = emptyList(),
                formErrorMessage = null
            )
        }
    }

    fun dismissAddDialog() {
        _uiState.update { it.copy(showAddDialog = false, formErrorMessage = null) }
    }

    fun selectProduct(productId: Int) {
        _uiState.update { it.copy(selectedProductId = productId, formErrorMessage = null) }
    }

    fun selectMovementType(type: String) {
        _uiState.update { it.copy(selectedType = type, formErrorMessage = null) }
    }

    fun updateQuantity(value: String) {
        _uiState.update { it.copy(quantityInput = value, formErrorMessage = null) }
    }

    fun updateNotes(value: String) {
        _uiState.update { it.copy(notesInput = value) }
    }

    fun addAttributeRow() {
        val newRow = KeyValueInput(id = nextAttrId++)
        _uiState.update { it.copy(extraAttributes = it.extraAttributes + newRow) }
    }

    fun updateAttributeRow(id: Long, key: String, value: String) {
        _uiState.update { state ->
            state.copy(
                extraAttributes = state.extraAttributes.map {
                    if (it.id == id) it.copy(key = key, value = value) else it
                },
                formErrorMessage = null
            )
        }
    }

    fun removeAttributeRow(id: Long) {
        _uiState.update { state ->
            state.copy(extraAttributes = state.extraAttributes.filterNot { it.id == id })
        }
    }

    fun saveNewMovement() {
        val state = _uiState.value
        val product = state.allProducts.find { it.id == state.selectedProductId }
        if (product == null) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_stock_product_empty)) }
            return
        }
        val qty = state.quantityInput.trim().toIntOrNull()
        if (qty == null || qty <= 0) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_stock_qty_invalid)) }
            return
        }
        if (state.selectedType == StockMovementType.OUT && qty > product.stock) {
            _uiState.update {
                it.copy(
                    formErrorMessage = UiText.Resource(R.string.error_stock_out_exceeded, product.stock)
                )
            }
            return
        }

        val parsedAttrs = linkedMapOf<String, String>()
        for (row in state.extraAttributes) {
            val k = row.key.trim()
            val v = row.value.trim()
            when {
                k.isEmpty() && v.isEmpty() -> continue
                k.isEmpty() -> {
                    _uiState.update {
                        it.copy(formErrorMessage = UiText.Resource(R.string.error_attribute_key_empty))
                    }
                    return
                }
                v.isEmpty() -> {
                    _uiState.update {
                        it.copy(formErrorMessage = UiText.Resource(R.string.error_attribute_value_empty))
                    }
                    return
                }
                else -> parsedAttrs[k] = v
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formErrorMessage = null) }
            val result = stockRepository.createStockMovement(
                productId = product.id,
                type = state.selectedType,
                quantity = qty,
                notes = state.notesInput,
                extraAttributes = parsedAttrs.takeIf { it.isNotEmpty() }
            )
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_stock_create)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showAddDialog = false,
                            successMessage = successText
                        )
                    }
                    loadStockData()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            formErrorMessage = err.toUiText(R.string.error_stock_create)
                        )
                    }
                }
            )
        }
    }

    fun openEditDialog(movement: StockMovementDto) {
        val currentMinStock = _uiState.value.allProducts
            .find { it.id == movement.productId }
            ?.minStock
        _uiState.update {
            it.copy(
                editingMovement = movement,
                editNotesInput = movement.notes.orEmpty(),
                editMinStockInput = currentMinStock?.toString().orEmpty(),
                formErrorMessage = null
            )
        }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(editingMovement = null, formErrorMessage = null) }
    }

    fun updateEditNotes(value: String) {
        _uiState.update { it.copy(editNotesInput = value) }
    }

    fun updateEditMinStock(value: String) {
        _uiState.update { it.copy(editMinStockInput = value, formErrorMessage = null) }
    }

    fun saveEditedMovement() {
        val state = _uiState.value
        val target = state.editingMovement ?: return
        val rawMinStock = state.editMinStockInput.trim()
        val minStock = if (rawMinStock.isEmpty()) {
            null
        } else {
            val parsed = rawMinStock.toIntOrNull()
            if (parsed == null || parsed < 0) {
                _uiState.update {
                    it.copy(formErrorMessage = UiText.Resource(R.string.error_product_min_stock_invalid))
                }
                return
            }
            parsed
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formErrorMessage = null) }
            val result = stockRepository.updateStockMovement(
                id = target.id,
                notes = state.editNotesInput,
                minStock = minStock
            )
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_stock_update)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            editingMovement = null,
                            successMessage = successText
                        )
                    }
                    loadStockData()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            formErrorMessage = err.toUiText(R.string.error_stock_update)
                        )
                    }
                }
            )
        }
    }

    fun requestDeleteMovement(movement: StockMovementDto) {
        _uiState.update { it.copy(deletingMovement = movement) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deletingMovement = null) }
    }

    fun confirmDeleteMovement() {
        val target = _uiState.value.deletingMovement ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingMovement = null, deletingMovementId = target.id) }
            val result = stockRepository.deleteStockMovement(target.id)
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_stock_delete)
                    _uiState.update { it.copy(deletingMovementId = null, successMessage = successText) }
                    loadStockData()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            deletingMovementId = null,
                            errorMessage = err.toUiText(R.string.error_stock_delete)
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun clearState() {
        loadJob?.cancel()
        _uiState.value = AdminStockUiState()
    }
}

class AdminStockViewModelFactory(
    private val stockRepository: StockRepository,
    private val catalogRepository: CatalogRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminStockViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminStockViewModel(stockRepository, catalogRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}