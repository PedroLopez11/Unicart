package com.familia.listacompra.ui.auth

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R

/** Crea una cuenta. Como en [LoginScreen], al terminar es la sesión la que cambia de pantalla. */
@Composable
fun RegisterScreen(
    initialEmail: String,
    onGoToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    // Con remember, para que la contraseña no acabe en el estado guardado por el sistema.
    var password by remember { mutableStateOf("") }

    AuthForm(
        title = stringResource(R.string.register),
        uiState = uiState,
        email = email,
        onEmailChange = {
            email = it
            viewModel.clearMessages()
        },
        password = password,
        onPasswordChange = {
            password = it
            viewModel.clearMessages()
        },
        passwordHint = stringResource(R.string.password_hint),
        onSubmit = { viewModel.register(email, password) },
    ) {
        TextButton(onClick = onGoToLogin, enabled = !uiState.isLoading) {
            Text(stringResource(R.string.go_to_sign_in))
        }
    }
}
