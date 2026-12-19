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

/** Al entrar con éxito cambia la sesión y la navegación pasa sola a la pantalla siguiente. */
@Composable
fun LoginScreen(
    onGoToRegister: (email: String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    // Con remember, para que la contraseña no acabe en el estado guardado por el sistema.
    var password by remember { mutableStateOf("") }

    AuthForm(
        title = stringResource(R.string.sign_in),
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
        onSubmit = { viewModel.signIn(email, password) },
    ) {
        TextButton(onClick = { onGoToRegister(email) }, enabled = !uiState.isLoading) {
            Text(stringResource(R.string.go_to_register))
        }
        TextButton(
            onClick = { viewModel.sendPasswordReset(email) },
            enabled = !uiState.isLoading && email.isNotBlank(),
        ) { Text(stringResource(R.string.forgot_password)) }
    }
}
