package com.familia.listacompra.data

/** Errores que la interfaz sabe explicar. El resto de capas no conoce las excepciones de Firebase. */
enum class AppError {
    NETWORK,
    INVALID_CREDENTIALS,
    EMAIL_IN_USE,
    WEAK_PASSWORD,
    TOO_MANY_REQUESTS,
    INVITE_NOT_FOUND,
    PERMISSION_DENIED,
    NOT_FOUND,
    DUPLICATE_PRODUCT,
    UNKNOWN,
}

class AppException(val error: AppError, cause: Throwable? = null) : Exception(error.name, cause)

fun Throwable.toAppError(): AppError = (this as? AppException)?.error ?: AppError.UNKNOWN
