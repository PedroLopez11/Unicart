package com.familia.listacompra.data.firebase

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.Family
import com.familia.listacompra.data.model.FamilyMember
import com.familia.listacompra.data.model.normalized
import com.familia.listacompra.data.repository.FamilyRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/**
 * Documentos que usa:
 * - `users/{userId}`: `familyId`
 * - `families/{familyId}`: `name`, `inviteCode` y `members` (mapa de id de usuario a nombre)
 * - `invites/{código}`: `familyId`
 *
 * Las escrituras son transacciones porque tocan varios documentos a la vez y porque, al
 * contrario que las escrituras normales, fallan sin conexión en lugar de quedar pendientes.
 */
class FirestoreFamilyRepository(private val firestore: FirebaseFirestore) : FamilyRepository {

    private val users = firestore.collection("users")
    private val invites = firestore.collection("invites")

    override fun observeFamilyId(userId: String): Flow<String?> =
        users.document(userId)
            .snapshotFlow(MetadataChanges.INCLUDE)
            // Sin conexión, "no existe" solo significa que no está en la copia local.
            .filter { it.exists() || !it.metadata.isFromCache }
            .map { it.getString("familyId") }
            .distinctUntilChanged()

    override fun observeFamily(familyId: String): Flow<Family?> =
        firestore.familyDocument(familyId).snapshotFlow().map { it.toFamily() }

    override suspend fun fetchFamily(familyId: String): Family? = firebaseCall {
        firestore.familyDocument(familyId).get(Source.SERVER).await().toFamily()
    }

    override suspend fun createFamily(familyName: String, userId: String, userName: String) {
        val familyRef = firestore.collection("families").document()
        val code = newInviteCode()
        val inviteRef = invites.document(code)
        firebaseCall {
            val created = firestore.runTransaction { transaction ->
                if (transaction.get(inviteRef).exists()) return@runTransaction false
                transaction.set(
                    familyRef,
                    mapOf(
                        "name" to familyName,
                        "inviteCode" to code,
                        "members" to mapOf(userId to userName),
                    ),
                )
                transaction.set(inviteRef, mapOf("familyId" to familyRef.id))
                transaction.set(users.document(userId), mapOf("familyId" to familyRef.id))
                true
            }.await()
            // Código repetido: casi imposible, y basta con volver a intentarlo.
            if (!created) throw AppException(AppError.UNKNOWN)
        }
    }

    override suspend fun joinFamily(inviteCode: String, userId: String, userName: String) {
        // Se descarta lo que no sean letras o cifras: una "/" rompería la ruta del documento.
        val code = inviteCode.normalized().uppercase().filter { it in CODE_ALPHABET }
        if (code.length != CODE_LENGTH) throw AppException(AppError.INVITE_NOT_FOUND)
        val inviteRef = invites.document(code)
        firebaseCall {
            val joined = firestore.runTransaction { transaction ->
                val familyId = transaction.get(inviteRef).getString("familyId")
                    ?: return@runTransaction false
                transaction.update(firestore.familyDocument(familyId), "members.$userId", userName)
                transaction.set(users.document(userId), mapOf("familyId" to familyId))
                true
            }.await()
            if (!joined) throw AppException(AppError.INVITE_NOT_FOUND)
        }
    }

    override suspend fun leaveFamily(familyId: String, userId: String) {
        firebaseCall {
            firestore.runTransaction { transaction ->
                transaction.update(
                    firestore.familyDocument(familyId),
                    "members.$userId",
                    FieldValue.delete(),
                )
                transaction.set(users.document(userId), mapOf("familyId" to null))
                null
            }.await()
        }
    }

    private fun DocumentSnapshot.toFamily(): Family? {
        if (!exists()) return null
        val members = (get("members") as? Map<*, *>).orEmpty()
        return Family(
            id = id,
            name = getString("name").orEmpty(),
            inviteCode = getString("inviteCode").orEmpty(),
            members = members
                .map { (id, name) -> FamilyMember(id.toString(), name.toString()) }
                .sortedBy { it.name.normalized() },
        )
    }

    private fun newInviteCode(): String {
        val random = SecureRandom()
        return String(CharArray(CODE_LENGTH) { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] })
    }

    private companion object {
        const val CODE_LENGTH = 8

        /** Sin 0/O ni 1/I/L, que se confunden al dictar el código. */
        const val CODE_ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    }
}
