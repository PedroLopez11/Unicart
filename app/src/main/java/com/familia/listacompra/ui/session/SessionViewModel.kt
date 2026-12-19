package com.familia.listacompra.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.User
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.toAppError
import com.familia.listacompra.ui.WhileUiSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class NoFamily(val user: User) : SessionState
    data class Ready(val user: User, val familyId: String) : SessionState
    data class Failed(val error: AppError) : SessionState
}

/** Decide qué parte de la app corresponde mostrar según la sesión y la familia del usuario. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val familyRepository: FamilyRepository,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)

    val state: StateFlow<SessionState> = attempt
        .flatMapLatest { observeSession() }
        .stateIn(viewModelScope, WhileUiSubscribed, SessionState.Loading)

    fun retry() = attempt.update { it + 1 }

    fun signOut() = authRepository.signOut()

    private fun observeSession(): Flow<SessionState> =
        authRepository.currentUser.flatMapLatest { user ->
            if (user == null) flowOf(SessionState.SignedOut) else observeUserFamily(user)
        }

    private fun observeUserFamily(user: User): Flow<SessionState> =
        familyRepository.observeFamilyId(user.id)
            .map<String?, SessionState> { familyId ->
                if (familyId == null) SessionState.NoFamily(user)
                else SessionState.Ready(user, familyId)
            }
            .onStart { emit(SessionState.Loading) }
            .catch { emit(SessionState.Failed(it.toAppError())) }
}
