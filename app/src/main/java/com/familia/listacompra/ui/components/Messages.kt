package com.familia.listacompra.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.familia.listacompra.R
import com.familia.listacompra.data.AppError

@StringRes
fun AppError.messageRes(): Int = when (this) {
    AppError.NETWORK -> R.string.error_network
    AppError.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
    AppError.EMAIL_IN_USE -> R.string.error_email_in_use
    AppError.WEAK_PASSWORD -> R.string.error_weak_password
    AppError.TOO_MANY_REQUESTS -> R.string.error_too_many_requests
    AppError.INVITE_NOT_FOUND -> R.string.error_invite_not_found
    AppError.PERMISSION_DENIED -> R.string.error_permission_denied
    AppError.NOT_FOUND -> R.string.error_not_found
    AppError.DUPLICATE_PRODUCT -> R.string.error_duplicate_product
    AppError.UNKNOWN -> R.string.error_unknown
}

/** Muestra [error] en un aviso inferior y llama a [onShown] cuando desaparece. */
@Composable
fun ErrorSnackbarEffect(
    error: AppError?,
    hostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val message = error?.let { stringResource(it.messageRes()) }
    LaunchedEffect(error) {
        if (message != null) {
            hostState.showSnackbar(message)
            onShown()
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/** Mensaje centrado a pantalla completa, con título y acciones opcionales. */
@Composable
fun CenteredMessage(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (title != null) {
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        actions()
    }
}
