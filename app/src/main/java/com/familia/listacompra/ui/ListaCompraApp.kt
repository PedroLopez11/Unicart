package com.familia.listacompra.ui

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familia.listacompra.R
import com.familia.listacompra.data.AppContainer
import com.familia.listacompra.ui.auth.AuthScreen
import com.familia.listacompra.ui.auth.AuthViewModel
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.messageRes
import com.familia.listacompra.ui.family.FamilySetupScreen
import com.familia.listacompra.ui.family.FamilySetupViewModel
import com.familia.listacompra.ui.session.SessionState
import com.familia.listacompra.ui.session.SessionViewModel

/** Raíz de la interfaz. [container] es null si Firebase aún no está configurado. */
@Composable
fun ListaCompraApp(container: AppContainer?) {
    Surface {
        if (container == null) {
            CenteredMessage(
                title = stringResource(R.string.not_configured_title),
                text = stringResource(R.string.not_configured_text),
            )
        } else {
            SessionContent(container)
        }
    }
}

@Composable
private fun SessionContent(container: AppContainer) {
    val sessionViewModel = viewModel {
        SessionViewModel(container.authRepository, container.familyRepository)
    }
    val session by sessionViewModel.state.collectAsStateWithLifecycle()

    when (val current = session) {
        SessionState.Loading -> LoadingBox()
        SessionState.SignedOut -> AuthScreen(
            viewModel { AuthViewModel(container.authRepository) },
        )
        is SessionState.NoFamily -> FamilySetupScreen(
            viewModel = viewModel(key = "setup-${current.user.id}") {
                FamilySetupViewModel(current.user.id, container.familyRepository)
            },
            onSignOut = sessionViewModel::signOut,
        )
        is SessionState.Ready -> key(current.user.id, current.familyId) {
            MainNavigation(
                container = container,
                userId = current.user.id,
                familyId = current.familyId,
                onSignOut = sessionViewModel::signOut,
            )
        }
        is SessionState.Failed -> CenteredMessage(
            text = stringResource(current.error.messageRes()),
            modifier = Modifier.safeDrawingPadding(),
        ) {
            Button(onClick = sessionViewModel::retry) { Text(stringResource(R.string.retry)) }
            TextButton(onClick = sessionViewModel::signOut) {
                Text(stringResource(R.string.sign_out))
            }
        }
    }
}
