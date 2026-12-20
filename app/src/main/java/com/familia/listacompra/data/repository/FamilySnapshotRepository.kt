package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.FamilySnapshot

/** Recuerda en este móvil lo que ya se conoce de la familia, para detectar novedades. */
interface FamilySnapshotRepository {
    /** Null si todavía no se ha guardado nada. */
    suspend fun load(): FamilySnapshot?

    /** Con null se olvida todo y la próxima comprobación empieza de cero. */
    suspend fun save(snapshot: FamilySnapshot?)

    /**
     * Da por conocido lo que el usuario ya ha visto en la app, para no avisarle después. No hace
     * nada si no hay nada guardado de [familyId].
     */
    suspend fun markSeen(
        familyId: String,
        listIds: Set<String> = emptySet(),
        memberIds: Set<String> = emptySet(),
    )
}
