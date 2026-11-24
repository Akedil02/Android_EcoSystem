package com.example.ecosystem.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.example.ecosystem.data.repository.FirebaseAccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AccountCreationUiState {
    data object Idle : AccountCreationUiState
    data object Loading : AccountCreationUiState
    data class Success(val email: String) : AccountCreationUiState
    data class Error(val message: String) : AccountCreationUiState
}

class AccountCreationViewModel(
    private val accountRepository: FirebaseAccountRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<AccountCreationUiState>(AccountCreationUiState.Idle)
    val uiState: StateFlow<AccountCreationUiState> = _uiState.asStateFlow()

    fun createAccount(email: String, password: String) {
        val normalizedEmail = email.trim()
        if (normalizedEmail.isBlank() || !normalizedEmail.contains('@')) {
            _uiState.value = AccountCreationUiState.Error("Enter a valid university email address.")
            return
        }
        if (password.length < 6) {
            _uiState.value = AccountCreationUiState.Error("Password must be at least 6 characters.")
            return
        }

        _uiState.value = AccountCreationUiState.Loading
        accountRepository.createAccount(
            email = normalizedEmail,
            password = password,
            onSuccess = { createdEmail ->
                _uiState.value = AccountCreationUiState.Success(createdEmail)
            },
            onError = { message ->
                _uiState.value = AccountCreationUiState.Error(message)
            }
        )
    }
}
