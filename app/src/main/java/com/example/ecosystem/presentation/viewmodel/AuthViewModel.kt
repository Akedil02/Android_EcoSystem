package com.example.ecosystem.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecosystem.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AuthUiState(isAuthenticated = authRepository.currentUserId != null)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun signIn(email: String, password: String) {
        authenticate(email, password, isSignUp = false)
    }

    fun signUp(email: String, password: String) {
        authenticate(email, password, isSignUp = true)
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.value = AuthUiState(isAuthenticated = false)
    }

    private fun authenticate(email: String, password: String, isSignUp: Boolean) {
        if (_uiState.value.isLoading || _uiState.value.isAuthenticated) return
        val normalizedEmail = email.trim()
        if (normalizedEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS
                .matcher(normalizedEmail).matches()
        ) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = "Enter a valid email address."
            )
            return
        }
        if (password.isBlank() || (isSignUp && password.length < 6)) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = if (isSignUp) "Password must be at least 6 characters."
                else "Enter your password."
            )
            return
        }

        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            try {
                if (isSignUp) authRepository.signUp(normalizedEmail, password)
                else authRepository.signIn(normalizedEmail, password)
                _uiState.value = AuthUiState(isAuthenticated = true)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AuthUiState(errorMessage = exception.toUserMessage())
            }
        }
    }

    private fun Exception.toUserMessage(): String = when (this) {
        is FirebaseAuthWeakPasswordException -> "Use a password with at least 6 characters."
        is FirebaseAuthUserCollisionException -> "This email already has an account. Try signing in."
        is FirebaseAuthInvalidCredentialsException -> "Wrong email or password. Check your details and retry."
        is FirebaseAuthInvalidUserException -> "No account found for this email. Create an account first."
        is FirebaseNetworkException -> "No internet connection. Check your connection and retry."
        is FirebaseTooManyRequestsException -> "Too many attempts. Wait a little and try again."
        else -> "Something went wrong. Please try again."
    }
}
