package com.familia.listacompra

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.ui.ListaCompraApp
import com.familia.listacompra.ui.theme.ListaCompraTheme
import com.familia.listacompra.ui.theme.ThemeViewModel
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Sin google-services.json no hay ninguna FirebaseApp y los repositorios fallarían.
        val isFirebaseConfigured = FirebaseApp.getApps(this).isNotEmpty()
        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(isDark) { setSystemBarsStyle(isDark) }
            ListaCompraTheme(isDark) {
                ListaCompraApp(isFirebaseConfigured)
            }
        }
    }

    /** Adapta los iconos de las barras del sistema al tema de la app, no al del móvil. */
    private fun setSystemBarsStyle(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
