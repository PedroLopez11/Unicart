package com.familia.listacompra.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.data.repository.AuthRepository
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.FamilySnapshotRepository
import com.familia.listacompra.data.repository.SettingsRepository
import com.familia.listacompra.notifications.FamilyNewsScheduler
import com.familia.listacompra.ui.WhileUiSubscribed
import com.familia.listacompra.ui.launchReportingErrors
import com.familia.listacompra.ui.reportingErrors
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val isLoading: Boolean = true,
    val email: String = "",
    val userName: String = "",
    val familyName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = false,
    val error: AppError? = null,
)

/** Datos del usuario y ajustes de la app. */
@HiltViewModel(assistedFactory = ProfileViewModel.Factory::class)
class ProfileViewModel @AssistedInject constructor(
    @Assisted("userId") private val userId: String,
    @Assisted("familyId") familyId: String,
    authRepository: AuthRepository,
    familyRepository: FamilyRepository,
    private val settingsRepository: SettingsRepository,
    private val snapshotRepository: FamilySnapshotRepository,
    private val newsScheduler: FamilyNewsScheduler,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.currentUser,
        familyRepository.observeFamily(familyId).reportingErrors(errors, fallback = null),
        settingsRepository.themeMode,
        settingsRepository.notificationsEnabled,
        errors,
    ) { user, family, themeMode, notificationsEnabled, error ->
        ProfileUiState(
            isLoading = false,
            email = user?.email.orEmpty(),
            userName = family?.members?.find { it.id == userId }?.name.orEmpty(),
            familyName = family?.name.orEmpty(),
            themeMode = themeMode,
            notificationsEnabled = notificationsEnabled,
            error = error,
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, ProfileUiState())

    fun setThemeMode(mode: ThemeMode) {
        launchReportingErrors(errors) { settingsRepository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        launchReportingErrors(errors) {
            if (enabled) {
                // Lo ocurrido mientras estaban desactivadas no se notifica.
                snapshotRepository.save(null)
                settingsRepository.setNotificationsEnabled(true)
                newsScheduler.start()
            } else {
                settingsRepository.setNotificationsEnabled(false)
                newsScheduler.stop()
            }
        }
    }

    fun checkNewsNow() = newsScheduler.checkNow()

    fun onErrorShown() {
        errors.value = null
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("userId") userId: String,
            @Assisted("familyId") familyId: String,
        ): ProfileViewModel
    }
}
