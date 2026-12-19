package com.familia.listacompra.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val isResetEmailSent: Boolean = false,
)

/** Inicio de sesión y registro. Al terminar bien, SessionViewModel cambia de pantalla. */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) = submit {
        authRepository.signIn(email.trim(), password)
        AuthUiState()
    }

    fun register(email: String, password: String) = submit {
        authRepository.register(email.trim(), password)
        AuthUiState()
    }

    fun sendPasswordReset(email: String) = submit {
        authRepository.sendPasswordReset(email.trim())
        AuthUiState(isResetEmailSent = true)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, isResetEmailSent = false)
    }

    private fun submit(action: suspend () -> AuthUiState) {
        if (_uiState.value.isLoading) return
        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            _uiState.value = try {
                action()
            } catch (e: AppException) {
                AuthUiState(error = e.error)
            }
        }
    }
}
