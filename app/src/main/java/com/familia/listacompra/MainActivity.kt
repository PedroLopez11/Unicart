package com.familia.listacompra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.familia.listacompra.ui.ListaCompraApp
import com.familia.listacompra.ui.theme.ListaCompraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ListaCompraApplication).container
        setContent {
            ListaCompraTheme {
                ListaCompraApp(container)
            }
        }
    }
}
