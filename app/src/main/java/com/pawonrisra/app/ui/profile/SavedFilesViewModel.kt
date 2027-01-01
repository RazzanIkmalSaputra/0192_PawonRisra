package com.pawonrisra.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.local.FileStorageHelper
import com.pawonrisra.app.data.local.LocalFileCategory
import com.pawonrisra.app.data.local.SavedLocalFile
import com.pawonrisra.app.ui.util.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavedFilesUiState(
    val allFiles: List<SavedLocalFile> = emptyList(),
    val selectedCategory: LocalFileCategory? = null,
    val isLoading: Boolean = false,
    val previewFile: SavedLocalFile? = null,
    val deletingFile: SavedLocalFile? = null,
    val errorMessage: UiText? = null,
    val successMessage: UiText? = null
) {
    val visibleFiles: List<SavedLocalFile>
        get() = if (selectedCategory == null) {
            allFiles
        } else {
            allFiles.filter { it.category == selectedCategory }
        }
}

class SavedFilesViewModel(
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavedFilesUiState())
    val uiState: StateFlow<SavedFilesUiState> = _uiState.asStateFlow()

    fun loadFiles(
        showLoading: Boolean = true,
        resetMessages: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = if (showLoading) true else it.isLoading,
                    errorMessage = if (resetMessages) null else it.errorMessage
                )
            }
            try {
                val files = fileStorageHelper.listSavedFiles()
                _uiState.update { it.copy(allFiles = files, isLoading = false) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = UiText.Resource(R.string.saved_files_error_load)
                    )
                }
            }
        }
    }

    fun selectCategoryFilter(category: LocalFileCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun openPreview(item: SavedLocalFile) {
        _uiState.update { it.copy(previewFile = item) }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewFile = null) }
    }

    fun requestDelete(item: SavedLocalFile) {
        _uiState.update { it.copy(deletingFile = item) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deletingFile = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deletingFile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingFile = null) }
            val result = fileStorageHelper.deleteSavedFile(target.file)
            result.fold(
                onSuccess = { deleted ->
                    if (deleted) {
                        _uiState.update {
                            it.copy(
                                previewFile = if (
                                    it.previewFile?.file?.absolutePath == target.file.absolutePath
                                ) {
                                    null
                                } else {
                                    it.previewFile
                                },
                                successMessage = UiText.Resource(R.string.saved_files_deleted_success)
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(errorMessage = UiText.Resource(R.string.saved_files_error_delete))
                        }
                    }
                    loadFiles(showLoading = false, resetMessages = false)
                },
                onFailure = {
                    _uiState.update {
                        it.copy(errorMessage = UiText.Resource(R.string.saved_files_error_delete))
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun clearState() {
        _uiState.value = SavedFilesUiState()
    }
}

class SavedFilesViewModelFactory(
    private val fileStorageHelper: FileStorageHelper
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SavedFilesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SavedFilesViewModel(fileStorageHelper) as T
        }
        throw IllegalArgumentException(ERROR_UNKNOWN_VIEWMODEL)
    }

    companion object {
        private const val ERROR_UNKNOWN_VIEWMODEL = "Unknown ViewModel class"
    }
}