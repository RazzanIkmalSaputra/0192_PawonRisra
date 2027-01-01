package com.pawonrisra.app.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogUiState(
    val isLoading: Boolean = false,
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val selectedCategoryId: Int? = null,
    val searchQuery: String = "",
    val selectedProduct: ProductDto? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class CatalogViewModel(private val repository: CatalogRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    private var categoriesJob: Job? = null
    private var productsJob: Job? = null

    fun loadCategories(search: String? = null) {
        categoriesJob?.cancel()
        categoriesJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getCategories(search = search)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, categories = it) },
                    onFailure = {
                        state.copy(
                            isLoading = false,
                            errorMessage = it.toUiText(R.string.error_category_load)
                        )
                    }
                )
            }
        }
    }

    fun loadProducts(
        categoryId: Int? = _uiState.value.selectedCategoryId,
        search: String = _uiState.value.searchQuery
    ) {
        productsJob?.cancel()
        productsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    selectedCategoryId = categoryId,
                    searchQuery = search
                )
            }
            val result = repository.getProducts(categoryId = categoryId, search = search)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, products = it) },
                    onFailure = {
                        state.copy(
                            isLoading = false,
                            errorMessage = it.toUiText(R.string.error_product_load)
                        )
                    }
                )
            }
        }
    }

    fun selectProduct(product: ProductDto?) {
        _uiState.update { it.copy(selectedProduct = product) }
    }

    fun addCategory(name: String, description: String?) {
        if (name.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = UiText.Resource(R.string.error_category_name_empty))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.createCategory(name, description)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = UiText.Resource(R.string.success_category_create)
                        )
                    }
                    loadCategories()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.toUiText(R.string.error_category_create)
                        )
                    }
                }
            )
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.deleteCategory(id)
            result.fold(
                onSuccess = { msg ->
                    val message = msg?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_category_delete)
                    _uiState.update { it.copy(isLoading = false, successMessage = message) }
                    loadCategories()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.toUiText(R.string.error_category_delete)
                        )
                    }
                }
            )
        }
    }

    fun deleteProduct(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.deleteProduct(id)
            result.fold(
                onSuccess = { msg ->
                    val message = msg?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_product_delete)
                    _uiState.update { state ->
                        val updatedSelected = if (state.selectedProduct?.id == id) null else state.selectedProduct
                        state.copy(
                            isLoading = false,
                            selectedProduct = updatedSelected,
                            successMessage = message
                        )
                    }
                    loadProducts()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.toUiText(R.string.error_product_delete)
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
        categoriesJob?.cancel()
        productsJob?.cancel()
        _uiState.value = CatalogUiState()
    }
}

class CatalogViewModelFactory(private val repository: CatalogRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CatalogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CatalogViewModel(repository) as T
        }
        throw IllegalArgumentException(ERROR_UNKNOWN_VIEWMODEL)
    }

    companion object {
        private const val ERROR_UNKNOWN_VIEWMODEL = "Unknown ViewModel class"
    }
}