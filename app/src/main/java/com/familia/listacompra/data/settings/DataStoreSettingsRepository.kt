package com.familia.listacompra.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val THEME_MODE = stringPreferencesKey("theme_mode")
private val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")

/** Guarda los ajustes en un archivo del móvil mediante DataStore. */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data
        // Si el archivo no se puede leer, se usan los valores por defecto.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    override val themeMode: Flow<ThemeMode> = preferences.map { preferences ->
        ThemeMode.entries.find { it.name == preferences[THEME_MODE] } ?: ThemeMode.SYSTEM
    }

    override val notificationsEnabled: Flow<Boolean> =
        preferences.map { it[NOTIFICATIONS_ENABLED] ?: false }

    override suspend fun setThemeMode(mode: ThemeMode) = edit { it[THEME_MODE] = mode.name }

    override suspend fun setNotificationsEnabled(enabled: Boolean) =
        edit { it[NOTIFICATIONS_ENABLED] = enabled }

    private suspend fun edit(change: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit { change(it) }
        } catch (e: IOException) {
            throw AppException(AppError.UNKNOWN, e)
        }
    }
}
