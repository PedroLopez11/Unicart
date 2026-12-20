package com.familia.listacompra.ui.profile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.familia.listacompra.BuildConfig
import com.familia.listacompra.R

/**
 * Interruptor de los avisos. Solo aparece activado si además Android permite mostrarlos, porque
 * el permiso se puede retirar en cualquier momento desde los ajustes del móvil.
 */
@Composable
fun NotificationsSetting(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
) {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.canNotify()) }
    var wasDenied by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Con el permiso concedido, los avisos pueden seguir bloqueados en los ajustes.
        isAllowed = granted && context.canNotify()
        wasDenied = !isAllowed
        if (isAllowed) onEnabledChange(true)
    }
    // Al volver de los ajustes el permiso puede haber cambiado.
    LifecycleResumeEffect(context) {
        isAllowed = context.canNotify()
        if (isAllowed) wasDenied = false
        onPauseOrDispose { }
    }

    val isChecked = enabled && isAllowed
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = isChecked, role = Role.Switch) { checked ->
                    when {
                        !checked || isAllowed -> onEnabledChange(checked)
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        // Antes de Android 13 no hay permiso que pedir: solo los ajustes.
                        else -> wasDenied = true
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notifications),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.notifications_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // La pulsación la recibe la fila entera.
            Switch(checked = isChecked, onCheckedChange = null)
        }
        if (wasDenied) {
            Text(
                text = stringResource(R.string.notifications_denied),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = { context.openNotificationSettings() }) {
                Text(stringResource(R.string.open_settings))
            }
        }
        // Para probarlo sin esperar 15 minutos. No aparece en la versión final.
        if (BuildConfig.DEBUG && isChecked) {
            TextButton(onClick = onCheckNow) { Text(stringResource(R.string.notifications_check_now)) }
        }
    }
}

private fun Context.canNotify(): Boolean =
    NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}
