package com.familia.listacompra.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.repository.FamilyRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FamilySetupUiState(
    val isLoading: Boolean = false,
    val error: AppError? = null,
)

/** Crear una familia o unirse a una existente. Después, SessionViewModel cambia de pantalla. */
@HiltViewModel(assistedFactory = FamilySetupViewModel.Factory::class)
class FamilySetupViewModel @AssistedInject constructor(
    @Assisted private val userId: String,
    private val familyRepository: FamilyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilySetupUiState())
    val uiState: StateFlow<FamilySetupUiState> = _uiState.asStateFlow()

    fun createFamily(userName: String, familyName: String) = submit {
        familyRepository.createFamily(familyName.trim(), userId, userName.trim())
    }

    fun joinFamily(userName: String, inviteCode: String) = submit {
        familyRepository.joinFamily(inviteCode, userId, userName.trim())
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun submit(action: suspend () -> Unit) {
        if (_uiState.value.isLoading) return
        _uiState.value = FamilySetupUiState(isLoading = true)
        viewModelScope.launch {
            _uiState.value = try {
                action()
                FamilySetupUiState()
            } catch (e: AppException) {
                FamilySetupUiState(error = e.error)
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(userId: String): FamilySetupViewModel
    }
}
