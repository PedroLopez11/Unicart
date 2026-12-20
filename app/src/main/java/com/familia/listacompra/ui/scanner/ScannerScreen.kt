package com.familia.listacompra.ui.scanner

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.ErrorSnackbarEffect
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.ProductDialog

/** Lee un código de barras con la cámara, busca el producto y deja revisarlo antes de guardar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(viewModel: ScannerViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ErrorSnackbarEffect(uiState.error, snackbarHostState, viewModel::onErrorShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_barcode)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        // En los demás pasos la cámara desaparece de la pantalla, y con ello se apaga.
        when (val step = uiState.step) {
            ScannerStep.Scanning -> RequireCameraPermission(contentModifier) {
                CameraWithHint(viewModel::onBarcodeDetected, contentModifier)
            }
            ScannerStep.Searching -> LoadingBox(contentModifier)
            is ScannerStep.Reviewing -> ProductDialog(
                title = stringResource(R.string.new_product),
                supermarkets = uiState.supermarkets,
                initial = step.form,
                message = stringResource(step.origin.messageRes),
                onConfirm = { form, _ -> viewModel.saveProduct(form) },
                onDismiss = viewModel::onReviewClosed,
            )
            is ScannerStep.Saved -> ScanResult(
                title = stringResource(R.string.scanner_saved),
                text = step.productName,
                onScanAgain = viewModel::scanAgain,
                modifier = contentModifier,
            )
            is ScannerStep.AlreadySaved -> ScanResult(
                title = stringResource(R.string.scanner_already_saved),
                text = step.productName,
                onScanAgain = viewModel::scanAgain,
                modifier = contentModifier,
            )
            ScannerStep.Discarded -> ScanResult(
                title = null,
                text = stringResource(R.string.scanner_discarded),
                onScanAgain = viewModel::scanAgain,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun CameraWithHint(onBarcodeDetected: (String) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        BarcodeCamera(onBarcodeDetected, Modifier.fillMaxSize())
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            Text(
                text = stringResource(R.string.scanner_hint),
                modifier = Modifier.padding(16.dp, 12.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ScanResult(
    title: String?,
    text: String,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CenteredMessage(text = text, modifier = modifier, title = title) {
        Button(onClick = onScanAgain) { Text(stringResource(R.string.scan_again)) }
    }
}

@get:StringRes
private val FormOrigin.messageRes: Int
    get() = when (this) {
        FormOrigin.FOUND -> R.string.scanner_found
        FormOrigin.NOT_FOUND -> R.string.scanner_not_found
        FormOrigin.LOOKUP_FAILED -> R.string.scanner_lookup_failed
        FormOrigin.IN_STORE_LABEL -> R.string.scanner_in_store_label
    }
