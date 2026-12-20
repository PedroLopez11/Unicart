package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Ajustes propios de este móvil: no se comparten con la familia. */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    /** Si el usuario quiere avisos de las novedades de la familia. */
    val notificationsEnabled: Flow<Boolean>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setNotificationsEnabled(enabled: Boolean)
}
