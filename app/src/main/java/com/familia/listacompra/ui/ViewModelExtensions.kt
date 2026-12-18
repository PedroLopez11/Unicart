package com.familia.listacompra.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.toAppError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Mantiene la escucha unos segundos sin pantalla, para no repetirla al girar el móvil. */
internal val WhileUiSubscribed = SharingStarted.WhileSubscribed(5_000)

/** Lanza una operación y, si falla, deja el motivo en [errors]. */
internal fun ViewModel.launchReportingErrors(
    errors: MutableStateFlow<AppError?>,
    block: suspend () -> Unit,
): Job = viewModelScope.launch {
    try {
        block()
    } catch (e: AppException) {
        errors.value = e.error
    }
}

/** Si el flujo falla, deja el motivo en [errors] y emite [fallback] en lugar de cerrar la app. */
internal fun <T> Flow<T>.reportingErrors(
    errors: MutableStateFlow<AppError?>,
    fallback: T,
): Flow<T> = catch {
    errors.value = it.toAppError()
    emit(fallback)
}
