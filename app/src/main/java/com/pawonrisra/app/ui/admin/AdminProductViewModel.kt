package com.pawonrisra.app.ui.admin

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.pawonrisra.app.R
import com.pawonrisra.app.data.local.FileStorageHelper
import com.pawonrisra.app.data.local.FileTooLargeException
import com.pawonrisra.app.data.local.InvalidImageFormatException
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.remote.dto.ProductDto
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

data class AdminProductUiState(
    val products: List<ProductDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val deletingProductId: Int? = null,
    val showFormDialog: Boolean = false,
    val editingProduct: ProductDto? = null,
    val selectedCategoryId: Int? = null,
    val nameInput: String = "",
    val descriptionInput: String = "",
    val priceInput: String = "",
    val stockInput: String = "",
    val minStockInput: String = ProductDto.DEFAULT_MIN_STOCK.toString(),
    val selectedImageUri: Uri? = null,
    val selectedImageName: String? = null,
    val existingImageUrl: String? = null,
    val specs: List<KeyValueInput> = emptyList(),
    val deletingProduct: ProductDto? = null,
    val formErrorMessage: UiText? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class AdminProductViewModel(
    private val repository: CatalogRepository,
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    companion object {
        private const val PART_PRODUCT_IMAGE = "image"
        private const val JSON_ATTR_KEY = "attribute_key"
        private const val JSON_ATTR_VALUE = "attribute_value"
        private const val DECIMAL_SEPARATOR_COMMA = ","
        private const val DECIMAL_SEPARATOR_DOT = "."
    }

    private val _uiState = MutableStateFlow(AdminProductUiState())
    val uiState: StateFlow<AdminProductUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var nextSpecId = 1L

    fun loadInitialData() {
        loadCategories()
        loadProducts()
    }

    fun loadCategories() {
        viewModelScope.launch {
            val result = repository.getCategories()
            result.onSuccess { list ->
                _uiState.update { it.copy(categories = list) }
            }
        }
    }

    fun loadProducts(search: String = _uiState.value.searchQuery) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, searchQuery = search, errorMessage = null) }
            val result = repository.getProducts(search = search)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, products = it) },
                    onFailure = { err ->
                        state.copy(
                            isLoading = false,
                            errorMessage = err.toUiText(R.string.error_product_load)
                        )
                    }
                )
            }
        }
    }

    fun openAddDialog() {
        _uiState.update {
            it.copy(
                showFormDialog = true,
                editingProduct = null,
                selectedCategoryId = it.categories.firstOrNull()?.id,
                nameInput = "",
                descriptionInput = "",
                priceInput = "",
                stockInput = "",
                minStockInput = ProductDto.DEFAULT_MIN_STOCK.toString(),
                selectedImageUri = null,
                selectedImageName = null,
                existingImageUrl = null,
                specs = emptyList(),
                formErrorMessage = null
            )
        }
    }

    fun openEditDialog(product: ProductDto) {
        val priceText = if (product.price % 1.0 == 0.0) {
            product.price.toLong().toString()
        } else {
            product.price.toString()
        }
        val specRows = product.attributes.map { attr ->
            KeyValueInput(
                id = nextSpecId++,
                key = attr.attributeKey,
                value = attr.attributeValue
            )
        }
        _uiState.update {
            it.copy(
                showFormDialog = true,
                editingProduct = product,
                selectedCategoryId = product.categoryId,
                nameInput = product.name,
                descriptionInput = product.description.orEmpty(),
                priceInput = priceText,
                stockInput = product.stock.toString(),
                minStockInput = product.minStock.toString(),
                selectedImageUri = null,
                selectedImageName = null,
                existingImageUrl = product.imageUrl,
                specs = specRows,
                formErrorMessage = null
            )
        }
    }

    fun dismissFormDialog() {
        _uiState.update { it.copy(showFormDialog = false, editingProduct = null, formErrorMessage = null) }
    }

    fun selectCategory(categoryId: Int) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, formErrorMessage = null) }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(nameInput = value, formErrorMessage = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(descriptionInput = value) }
    }

    fun updatePrice(value: String) {
        _uiState.update { it.copy(priceInput = value, formErrorMessage = null) }
    }

    fun updateStock(value: String) {
        _uiState.update { it.copy(stockInput = value, formErrorMessage = null) }
    }

    fun updateMinStock(value: String) {
        _uiState.update { it.copy(minStockInput = value, formErrorMessage = null) }
    }

    fun onImageSelected(uri: Uri) {
        val displayName = fileStorageHelper.getFileName(uri) ?: uri.lastPathSegment
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                selectedImageName = displayName,
                formErrorMessage = null
            )
        }
    }

    fun addSpecRow() {
        val newRow = KeyValueInput(id = nextSpecId++)
        _uiState.update { it.copy(specs = it.specs + newRow) }
    }

    fun updateSpecRow(id: Long, key: String, value: String) {
        _uiState.update { state ->
            state.copy(
                specs = state.specs.map {
                    if (it.id == id) it.copy(key = key, value = value) else it
                },
                formErrorMessage = null
            )
        }
    }

    fun removeSpecRow(id: Long) {
        _uiState.update { state ->
            state.copy(specs = state.specs.filterNot { it.id == id })
        }
    }

    fun saveProduct() {
        val state = _uiState.value
        val categoryId = state.selectedCategoryId
        if (categoryId == null) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_product_category_empty)) }
            return
        }
        val name = state.nameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_product_name_empty)) }
            return
        }
        val price = state.priceInput.trim()
            .replace(DECIMAL_SEPARATOR_COMMA, DECIMAL_SEPARATOR_DOT)
            .toDoubleOrNull()
        if (price == null || price <= 0.0) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_product_price_invalid)) }
            return
        }
        val stock = state.stockInput.trim().toIntOrNull()
        if (stock == null || stock < 0) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_product_stock_invalid)) }
            return
        }
        val minStock = state.minStockInput.trim().toIntOrNull()
        if (minStock == null || minStock < 0) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_product_min_stock_invalid)) }
            return
        }

        val specArray = JsonArray()
        for (row in state.specs) {
            val k = row.key.trim()
            val v = row.value.trim()
            when {
                k.isEmpty() && v.isEmpty() -> continue
                k.isEmpty() -> {
                    _uiState.update {
                        it.copy(formErrorMessage = UiText.Resource(R.string.error_spec_key_empty))
                    }
                    return
                }
                v.isEmpty() -> {
                    _uiState.update {
                        it.copy(formErrorMessage = UiText.Resource(R.string.error_spec_value_empty))
                    }
                    return
                }
                else -> {
                    val obj = JsonObject()
                    obj.addProperty(JSON_ATTR_KEY, k)
                    obj.addProperty(JSON_ATTR_VALUE, v)
                    specArray.add(obj)
                }
            }
        }

        val editing = state.editingProduct
        val attributesJson = when {
            specArray.size() > 0 -> specArray.toString()
            editing != null -> specArray.toString()
            else -> null
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formErrorMessage = null) }

            var savedImageFile: File? = null
            try {
                val imagePart = state.selectedImageUri?.let { uri ->
                    val copyResult = fileStorageHelper.saveProductImageCopy(uri)
                    val savedFile = copyResult.getOrElse { err ->
                        val errRes = when (err) {
                            is InvalidImageFormatException -> R.string.error_product_image_format
                            is FileTooLargeException -> R.string.error_image_too_large
                            else -> R.string.error_product_image_save
                        }
                        _uiState.update {
                            it.copy(isSaving = false, formErrorMessage = UiText.Resource(errRes))
                        }
                        return@launch
                    }
                    savedImageFile = savedFile
                    val mimeType = fileStorageHelper.getImageMimeType(savedFile)
                    val requestBody = savedFile.asRequestBody(mimeType.toMediaTypeOrNull())
                    MultipartBody.Part.createFormData(PART_PRODUCT_IMAGE, savedFile.name, requestBody)
                }

                val result = if (editing == null) {
                    repository.createProduct(
                        categoryId = categoryId,
                        name = name,
                        description = state.descriptionInput,
                        price = price,
                        stock = stock,
                        minStock = minStock,
                        attributesJson = attributesJson,
                        imagePart = imagePart
                    )
                } else {
                    repository.updateProduct(
                        id = editing.id,
                        categoryId = categoryId,
                        name = name,
                        description = state.descriptionInput,
                        price = price,
                        stock = stock,
                        minStock = minStock,
                        attributesJson = attributesJson,
                        imagePart = imagePart
                    )
                }

                result.fold(
                    onSuccess = {
                        val successRes = if (editing == null) {
                            R.string.success_product_create
                        } else {
                            R.string.success_product_update
                        }
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                showFormDialog = false,
                                editingProduct = null,
                                selectedImageUri = null,
                                selectedImageName = null,
                                successMessage = UiText.Resource(successRes)
                            )
                        }
                        loadProducts()
                    },
                    onFailure = { err ->
                        savedImageFile?.let { fileStorageHelper.deleteSavedFile(it) }
                        val fallbackRes = if (editing == null) {
                            R.string.error_product_create
                        } else {
                            R.string.error_product_update
                        }
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                formErrorMessage = err.toUiText(fallbackRes)
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                savedImageFile?.let { file ->
                    withContext(NonCancellable) {
                        fileStorageHelper.deleteSavedFile(file)
                    }
                }
                throw e
            } catch (e: Exception) {
                savedImageFile?.let { fileStorageHelper.deleteSavedFile(it) }
                val fallbackRes = if (editing == null) {
                    R.string.error_product_create
                } else {
                    R.string.error_product_update
                }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        formErrorMessage = e.toUiText(fallbackRes)
                    )
                }
            }
        }
    }

    fun requestDeleteProduct(product: ProductDto) {
        _uiState.update { it.copy(deletingProduct = product) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deletingProduct = null) }
    }

    fun confirmDeleteProduct() {
        val target = _uiState.value.deletingProduct ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingProduct = null, deletingProductId = target.id) }
            val result = repository.deleteProduct(target.id)
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_product_delete)
                    _uiState.update { it.copy(deletingProductId = null, successMessage = successText) }
                    loadProducts()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            deletingProductId = null,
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
        loadJob?.cancel()
        _uiState.value = AdminProductUiState()
    }
}

class AdminProductViewModelFactory(
    private val repository: CatalogRepository,
    private val fileStorageHelper: FileStorageHelper
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminProductViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminProductViewModel(repository, fileStorageHelper) as T
        }
        throw IllegalArgumentException(ERROR_UNKNOWN_VIEWMODEL)
    }

    companion object {
        private const val ERROR_UNKNOWN_VIEWMODEL = "Unknown ViewModel class"
    }
}