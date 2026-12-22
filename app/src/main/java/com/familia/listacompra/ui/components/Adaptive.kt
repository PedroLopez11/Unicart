package com.familia.listacompra.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

// Adaptación al tamaño de la ventana, que en pantalla dividida es menor que el del dispositivo.

/** Ancho a partir del cual Material Design deja de considerar que es un móvil en vertical. */
private val WIDE_WINDOW_MIN_WIDTH = 600.dp

private val READABLE_MAX_WIDTH = 600.dp

/** Indica si es una tableta, un plegable abierto o un móvil en horizontal. */
@Composable
fun isWideWindow(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } >= WIDE_WINDOW_MIN_WIDTH
}

/** Ocupa todo el ancho en un móvil; en pantallas mayores lo limita y centra el contenido. */
fun Modifier.readableWidth(): Modifier =
    fillMaxWidth()
        .wrapContentWidth()
        .widthIn(max = READABLE_MAX_WIDTH)
        .fillMaxWidth()
