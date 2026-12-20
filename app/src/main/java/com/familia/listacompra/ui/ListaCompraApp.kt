package com.familia.listacompra.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.familia.listacompra.R
import com.familia.listacompra.notifications.NewsTarget
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.navigation.NavigationWrapper

/** Raíz de la interfaz. Sin Firebase configurado solo explica cómo activarlo. */
@Composable
fun ListaCompraApp(
    isFirebaseConfigured: Boolean,
    newsTarget: NewsTarget?,
    onNewsOpened: () -> Unit,
) {
    Surface {
        if (isFirebaseConfigured) {
            NavigationWrapper(newsTarget, onNewsOpened)
        } else {
            CenteredMessage(
                title = stringResource(R.string.not_configured_title),
                text = stringResource(R.string.not_configured_text),
            )
        }
    }
}
