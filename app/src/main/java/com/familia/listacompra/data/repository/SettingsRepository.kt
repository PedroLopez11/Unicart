package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Ajustes propios de este móvil: no se comparten con la familia. */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}
