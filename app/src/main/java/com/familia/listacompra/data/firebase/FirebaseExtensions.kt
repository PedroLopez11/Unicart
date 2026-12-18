package com.familia.listacompra.data.firebase

import android.util.Log
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

internal fun FirebaseFirestore.familyDocument(familyId: String): DocumentReference =
    collection("families").document(familyId)

internal fun FirebaseFirestore.productsCollection(familyId: String): CollectionReference =
    familyDocument(familyId).collection("products")

internal fun FirebaseFirestore.listsCollection(familyId: String): CollectionReference =
    familyDocument(familyId).collection("lists")

/** Cambios de un documento en tiempo real. Falla con [AppException]. */
internal fun DocumentReference.snapshotFlow(
    metadataChanges: MetadataChanges = MetadataChanges.EXCLUDE,
): Flow<DocumentSnapshot> = callbackFlow {
    val registration = addSnapshotListener(metadataChanges) { snapshot, error ->
        if (error != null) close(error.toAppException()) else snapshot?.let { trySend(it) }
    }
    awaitClose { registration.remove() }
}.conflate()

/** Cambios de una consulta en tiempo real. Falla con [AppException]. */
internal fun Query.snapshotFlow(): Flow<QuerySnapshot> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) close(error.toAppException()) else snapshot?.let { trySend(it) }
    }
    awaitClose { registration.remove() }
}.conflate()

/** Ejecuta una operación de Firebase convirtiendo sus errores en [AppException]. */
internal suspend fun <T> firebaseCall(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: AppException) {
        throw e
    } catch (e: Exception) {
        throw e.toAppException()
    }

internal fun Exception.toAppException(): AppException {
    val error = when (this) {
        is FirebaseNetworkException -> AppError.NETWORK
        is FirebaseTooManyRequestsException -> AppError.TOO_MANY_REQUESTS
        // Hereda de FirebaseAuthInvalidCredentialsException: tiene que ir antes.
        is FirebaseAuthWeakPasswordException -> AppError.WEAK_PASSWORD
        is FirebaseAuthInvalidCredentialsException -> AppError.INVALID_CREDENTIALS
        is FirebaseAuthInvalidUserException -> AppError.INVALID_CREDENTIALS
        is FirebaseAuthUserCollisionException -> AppError.EMAIL_IN_USE
        is FirebaseFirestoreException -> when (code) {
            Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> AppError.NETWORK
            Code.PERMISSION_DENIED, Code.UNAUTHENTICATED -> AppError.PERMISSION_DENIED
            Code.NOT_FOUND -> AppError.NOT_FOUND
            else -> AppError.UNKNOWN
        }
        else -> AppError.UNKNOWN
    }
    // El usuario solo ve un mensaje genérico; el detalle queda en Logcat.
    Log.w("ListaCompra", "Error de Firebase: $error", this)
    return AppException(error, this)
}
