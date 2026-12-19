package com.familia.listacompra.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.data.repository.SettingsRepository
import com.familia.listacompra.ui.WhileUiSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Aspecto que debe tener toda la app. Se cambia desde el perfil. */
@HiltViewModel
class ThemeViewModel @Inject constructor(settingsRepository: SettingsRepository) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, WhileUiSubscribed, ThemeMode.SYSTEM)
}
