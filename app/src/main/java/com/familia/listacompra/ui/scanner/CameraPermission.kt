package com.familia.listacompra.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.familia.listacompra.R

/**
 * Muestra [content] solo si hay permiso para usar la cámara. Lo pide al entrar y, si se deniega,
 * explica para qué sirve y ofrece volver a pedirlo.
 */
@Composable
fun RequireCameraPermission(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var isGranted by remember { mutableStateOf(context.hasCameraPermission()) }
    var wasRequested by rememberSaveable { mutableStateOf(false) }
    // Tras denegarlo dos veces Android ya no muestra el diálogo: solo queda ir a los ajustes.
    var isBlocked by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isGranted = granted
        isBlocked = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.CAMERA,
            )
    }

    LaunchedEffect(Unit) {
        if (!isGranted && !wasRequested) {
            wasRequested = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }
    // Al volver de los ajustes el permiso puede haber cambiado.
    LifecycleResumeEffect(context) {
        isGranted = context.hasCameraPermission()
        onPauseOrDispose { }
    }

    when {
        isGranted -> content()
        isBlocked -> PermissionMessage(
            text = stringResource(R.string.scanner_permission_settings_text),
            buttonLabel = stringResource(R.string.scanner_open_settings),
            onClick = { context.openAppSettings() },
            modifier = modifier,
        )
        else -> PermissionMessage(
            text = stringResource(R.string.scanner_permission_text),
            buttonLabel = stringResource(R.string.scanner_allow_camera),
            onClick = { launcher.launch(Manifest.permission.CAMERA) },
            modifier = modifier,
        )
    }
}

@Composable
private fun PermissionMessage(
    text: String,
    buttonLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center)
        Button(onClick = onClick) { Text(buttonLabel) }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
}
