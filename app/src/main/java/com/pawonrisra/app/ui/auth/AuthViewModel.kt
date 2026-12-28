package com.pawonrisra.app.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pawonrisra.app.R
import com.pawonrisra.app.data.repository.AuthRepository
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.ValidationConstants
import com.pawonrisra.app.ui.util.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    data object Idle : AuthUiState()
    data object Loading : AuthUiState()
    data class LoginSuccess(val role: String, val name: String) : AuthUiState()
    data object RegisterSuccess : AuthUiState()
    data class Error(val message: UiText) : AuthUiState()
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val userRole = repository.userRole
    val userName = repository.userName

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error(UiText.Resource(R.string.error_login_empty))
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.login(email, password)
            _uiState.value = result.fold(
                onSuccess = {
                    val effectiveRole = it.role ?: it.user.role
                    AuthUiState.LoginSuccess(effectiveRole, it.user.name)
                },
                onFailure = { AuthUiState.Error(it.toUiText(R.string.error_login_failed)) }
            )
        }
    }

    fun register(name: String, email: String, password: String) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error(UiText.Resource(R.string.error_register_empty))
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _uiState.value = AuthUiState.Error(UiText.Resource(R.string.error_email_invalid))
            return
        }
        if (password.length < ValidationConstants.MIN_PASSWORD_LENGTH) {
            _uiState.value = AuthUiState.Error(
                UiText.Resource(R.string.error_password_min, ValidationConstants.MIN_PASSWORD_LENGTH)
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.register(name, email, password)
            _uiState.value = result.fold(
                onSuccess = { AuthUiState.RegisterSuccess },
                onFailure = { AuthUiState.Error(it.toUiText(R.string.error_register_failed)) }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState.Idle
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}

class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}