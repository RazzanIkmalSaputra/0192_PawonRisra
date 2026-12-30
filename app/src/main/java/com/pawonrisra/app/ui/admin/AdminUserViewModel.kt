package com.pawonrisra.app.ui.admin

import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.AdminUserDto
import com.pawonrisra.app.data.repository.UserRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.ValidationConstants
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

sealed interface AdminUserMessage {
    data class Text(val value: String) : AdminUserMessage
    data class Res(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : AdminUserMessage
}

data class AdminUserUiState(
    val users: List<AdminUserDto> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isAddDialogVisible: Boolean = false,
    val addFormError: AdminUserMessage? = null,
    val addFormApiError: UiText? = null,
    val errorMessage: UiText? = null,
    val feedbackMessage: AdminUserMessage? = null
)

class AdminUserViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUserUiState())
    val uiState: StateFlow<AdminUserUiState> = _uiState.asStateFlow()

    private var usersJob: Job? = null

    fun loadUsers(
        search: String = _uiState.value.searchQuery,
        debounceMs: Long = 0L
    ) {
        usersJob?.cancel()
        usersJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs.milliseconds)
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            userRepository.getUsers(search = search)
                .onSuccess { list ->
                    _uiState.update { it.copy(users = list, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.toUiText(R.string.admin_users_error_load)
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadUsers(search = query, debounceMs = 300L)
    }

    fun showAddDialog() {
        _uiState.update {
            it.copy(isAddDialogVisible = true, addFormError = null, addFormApiError = null)
        }
    }

    fun dismissAddDialog() {
        _uiState.update {
            it.copy(isAddDialogVisible = false, addFormError = null, addFormApiError = null)
        }
    }

    fun createAdminUser(name: String, email: String, password: String) {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()

        val validationError = when {
            trimmedName.isBlank() ->
                AdminUserMessage.Res(R.string.admin_users_validation_name_required)
            !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() ->
                AdminUserMessage.Res(R.string.admin_users_validation_email_invalid)
            password.length < ValidationConstants.MIN_PASSWORD_LENGTH ->
                AdminUserMessage.Res(
                    R.string.admin_users_validation_password_min,
                    listOf(ValidationConstants.MIN_PASSWORD_LENGTH)
                )
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(addFormError = validationError, addFormApiError = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmitting = true, addFormError = null, addFormApiError = null)
            }
            userRepository.createAdminUser(trimmedName, trimmedEmail, password)
                .onSuccess { serverMsg ->
                    val message = serverMsg?.takeIf { it.isNotBlank() }
                        ?.let { AdminUserMessage.Text(it) }
                        ?: AdminUserMessage.Res(R.string.admin_users_created)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isAddDialogVisible = false,
                            feedbackMessage = message
                        )
                    }
                    loadUsers()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            addFormApiError = error.toUiText(R.string.admin_users_error_create)
                        )
                    }
                }
        }
    }

    fun updateUserStatus(user: AdminUserDto, newStatus: String, currentUserEmail: String) {
        if (isSelf(user, currentUserEmail)) {
            _uiState.update {
                it.copy(feedbackMessage = AdminUserMessage.Res(R.string.admin_users_self_action_blocked))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, feedbackMessage = null) }
            userRepository.updateUserStatus(user.id, newStatus)
                .onSuccess { serverMsg ->
                    val message = serverMsg?.takeIf { it.isNotBlank() }
                        ?.let { AdminUserMessage.Text(it) }
                        ?: AdminUserMessage.Res(R.string.admin_users_status_updated)
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = message) }
                    loadUsers()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.toUiText(R.string.admin_users_error_update)
                        )
                    }
                }
        }
    }

    fun deleteUser(user: AdminUserDto, currentUserEmail: String) {
        if (isSelf(user, currentUserEmail)) {
            _uiState.update {
                it.copy(feedbackMessage = AdminUserMessage.Res(R.string.admin_users_self_action_blocked))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, feedbackMessage = null) }
            userRepository.deleteUser(user.id)
                .onSuccess { serverMsg ->
                    val message = serverMsg?.takeIf { it.isNotBlank() }
                        ?.let { AdminUserMessage.Text(it) }
                        ?: AdminUserMessage.Res(R.string.admin_users_deleted)
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = message) }
                    loadUsers()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.toUiText(R.string.admin_users_error_delete)
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, feedbackMessage = null) }
    }

    fun clearState() {
        usersJob?.cancel()
        _uiState.value = AdminUserUiState()
    }

    private fun isSelf(user: AdminUserDto, currentUserEmail: String): Boolean {
        return currentUserEmail.isNotBlank() &&
                user.email.equals(currentUserEmail.trim(), ignoreCase = true)
    }
}

class AdminUserViewModelFactory(
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminUserViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminUserViewModel(userRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}