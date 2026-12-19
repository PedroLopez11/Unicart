package com.familia.listacompra.ui.session

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.familia.listacompra.R
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.messageRes

/** Se ve mientras se comprueba la sesión y, si eso falla, explica el motivo. */
@Composable
fun StartScreen(session: SessionState, onRetry: () -> Unit, onSignOut: () -> Unit) {
    if (session is SessionState.Failed) {
        CenteredMessage(
            text = stringResource(session.error.messageRes()),
            modifier = Modifier.safeDrawingPadding(),
        ) {
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            TextButton(onClick = onSignOut) { Text(stringResource(R.string.sign_out)) }
        }
    } else {
        LoadingBox()
    }
}
