package com.familia.listacompra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.familia.listacompra.ui.ListaCompraApp
import com.familia.listacompra.ui.theme.ListaCompraTheme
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
            ListaCompraTheme {
                ListaCompraApp(isFirebaseConfigured)
            }
        }
    }
}
