package com.familia.listacompra.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

/** Guarda los ajustes en un archivo del móvil mediante DataStore. */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> = dataStore.data
        // Si el archivo no se puede leer, se usan los valores por defecto.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { preferences ->
            ThemeMode.entries.find { it.name == preferences[THEME_MODE] } ?: ThemeMode.SYSTEM
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        try {
            dataStore.edit { it[THEME_MODE] = mode.name }
        } catch (e: IOException) {
            throw AppException(AppError.UNKNOWN, e)
        }
    }
}
