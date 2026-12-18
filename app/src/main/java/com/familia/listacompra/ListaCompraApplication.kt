package com.familia.listacompra

import android.app.Application
import com.familia.listacompra.data.AppContainer
import com.familia.listacompra.data.FirebaseAppContainer
import com.google.firebase.FirebaseApp

class ListaCompraApplication : Application() {

    /** Null mientras el proyecto no tenga google-services.json. */
    val container: AppContainer? by lazy {
        if (FirebaseApp.getApps(this).isEmpty()) null else FirebaseAppContainer()
    }
}
