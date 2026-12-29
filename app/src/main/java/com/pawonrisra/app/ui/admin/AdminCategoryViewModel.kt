package com.pawonrisra.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.CategoryDto
import com.pawonrisra.app.data.repository.CatalogRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminCategoryUiState(
    val categories: List<CategoryDto> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val deletingCategoryId: Int? = null,
    val showFormDialog: Boolean = false,
    val editingCategory: CategoryDto? = null,
    val nameInput: String = "",
    val descriptionInput: String = "",
    val extraAttributes: List<KeyValueInput> = emptyList(),
    val deletingCategory: CategoryDto? = null,
    val formErrorMessage: UiText? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
)

class AdminCategoryViewModel(
    private val repository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminCategoryUiState())
    val uiState: StateFlow<AdminCategoryUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var nextAttrId = 1L

    fun loadCategories(search: String = _uiState.value.searchQuery) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, searchQuery = search, errorMessage = null) }
            val result = repository.getCategories(search = search)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isLoading = false, categories = it) },
                    onFailure = { err ->
                        state.copy(
                            isLoading = false,
                            errorMessage = err.toUiText(R.string.error_category_load)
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
                editingCategory = null,
                nameInput = "",
                descriptionInput = "",
                extraAttributes = emptyList(),
                formErrorMessage = null
            )
        }
    }

    fun openEditDialog(category: CategoryDto) {
        val attrs = parseExtraAttributes(category.extraAttributes).map { (k, v) ->
            KeyValueInput(id = nextAttrId++, key = k, value = v)
        }
        _uiState.update {
            it.copy(
                showFormDialog = true,
                editingCategory = category,
                nameInput = category.name,
                descriptionInput = category.description.orEmpty(),
                extraAttributes = attrs,
                formErrorMessage = null
            )
        }
    }

    fun dismissFormDialog() {
        _uiState.update { it.copy(showFormDialog = false, editingCategory = null, formErrorMessage = null) }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(nameInput = value, formErrorMessage = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(descriptionInput = value) }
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

    fun saveCategory() {
        val state = _uiState.value
        val name = state.nameInput.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(formErrorMessage = UiText.Resource(R.string.error_category_name_empty)) }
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
            val editing = state.editingCategory
            val result = if (editing == null) {
                repository.createCategory(
                    name = name,
                    description = state.descriptionInput,
                    extraAttributes = parsedAttrs.takeIf { it.isNotEmpty() }
                )
            } else {
                repository.updateCategory(
                    id = editing.id,
                    name = name,
                    description = state.descriptionInput,
                    extraAttributes = parsedAttrs.takeIf { it.isNotEmpty() }
                )
            }

            result.fold(
                onSuccess = {
                    val successRes = if (editing == null) {
                        R.string.success_category_create
                    } else {
                        R.string.success_category_update
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showFormDialog = false,
                            editingCategory = null,
                            successMessage = UiText.Resource(successRes)
                        )
                    }
                    loadCategories()
                },
                onFailure = { err ->
                    val fallbackRes = if (editing == null) {
                        R.string.error_category_create
                    } else {
                        R.string.error_category_update
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            formErrorMessage = err.toUiText(fallbackRes)
                        )
                    }
                }
            )
        }
    }

    fun requestDeleteCategory(category: CategoryDto) {
        _uiState.update { it.copy(deletingCategory = category) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deletingCategory = null) }
    }

    fun confirmDeleteCategory() {
        val target = _uiState.value.deletingCategory ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingCategory = null, deletingCategoryId = target.id) }
            val result = repository.deleteCategory(target.id)
            result.fold(
                onSuccess = { msg ->
                    val successText = msg?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
                        ?: UiText.Resource(R.string.success_category_delete)
                    _uiState.update { it.copy(deletingCategoryId = null, successMessage = successText) }
                    loadCategories()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            deletingCategoryId = null,
                            errorMessage = err.toUiText(R.string.error_category_delete)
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
        _uiState.value = AdminCategoryUiState()
    }
}

class AdminCategoryViewModelFactory(
    private val repository: CatalogRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminCategoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminCategoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}