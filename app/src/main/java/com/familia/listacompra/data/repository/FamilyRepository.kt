package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.Family
import kotlinx.coroutines.flow.Flow

/** Las operaciones de escritura y [fetchFamily] necesitan conexión: sin ella fallan en vez de quedar en cola. */
interface FamilyRepository {
    /** Id de la familia del usuario, o null si todavía no pertenece a ninguna. */
    fun observeFamilyId(userId: String): Flow<String?>

    fun observeFamily(familyId: String): Flow<Family?>

    /** La familia tal como está ahora en el servidor, sin usar la copia local. */
    suspend fun fetchFamily(familyId: String): Family?

    suspend fun createFamily(familyName: String, userId: String, userName: String)

    suspend fun joinFamily(inviteCode: String, userId: String, userName: String)

    suspend fun leaveFamily(familyId: String, userId: String)
}
