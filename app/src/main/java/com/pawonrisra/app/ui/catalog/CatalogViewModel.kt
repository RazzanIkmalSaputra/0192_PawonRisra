package com.pawonrisra.app.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.repository.CatalogRepository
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
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class CatalogViewModel(private val repository: CatalogRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
        loadProducts()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getCategories()
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, categories = it) },
                    onFailure = { state.copy(isLoading = false, errorMessage = it.message) }
                )
            }
        }
    }

    fun loadProducts(
        categoryId: Int? = _uiState.value.selectedCategoryId,
        search: String = _uiState.value.searchQuery
    ) {
        viewModelScope.launch {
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
                    onFailure = { state.copy(isLoading = false, errorMessage = it.message) }
                )
            }
        }
    }

    fun loadProductDetail(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getProductById(id)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, selectedProduct = it) },
                    onFailure = { state.copy(isLoading = false, errorMessage = it.message) }
                )
            }
        }
    }

    fun addCategory(name: String, description: String?) {
        if (name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Nama kategori wajib diisi") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = repository.createCategory(name, description)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Kategori berhasil ditambahkan") }
                    loadCategories()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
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
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    loadCategories()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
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
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    loadProducts()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}

class CatalogViewModelFactory(private val repository: CatalogRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CatalogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CatalogViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}