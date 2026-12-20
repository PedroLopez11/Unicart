package com.familia.listacompra

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.notifications.NewsTarget
import com.familia.listacompra.notifications.toNewsTarget
import com.familia.listacompra.ui.ListaCompraApp
import com.familia.listacompra.ui.theme.ListaCompraTheme
import com.familia.listacompra.ui.theme.ThemeViewModel
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Notificación que se ha tocado, hasta que se abre su pantalla. */
    private var newsTarget by mutableStateOf<NewsTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Al girar el móvil se repite el mismo intent: solo cuenta la primera vez.
        if (savedInstanceState == null) newsTarget = intent.toNewsTarget()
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
                ListaCompraApp(
                    isFirebaseConfigured = isFirebaseConfigured,
                    newsTarget = newsTarget,
                    onNewsOpened = { newsTarget = null },
                )
            }
        }
    }

    /** Se ha tocado una notificación con la app ya abierta. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.toNewsTarget()?.let { newsTarget = it }
    }

    /** Adapta los iconos de las barras del sistema al tema de la app, no al del móvil. */
    private fun setSystemBarsStyle(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
