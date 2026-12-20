package com.familia.listacompra.data.model

/** Novedad de la familia de la que se avisa con una notificación. */
sealed interface FamilyNews {
    val familyId: String

    /** @property creatorName null si no se sabe quién la creó o ya no está en la familia. */
    data class NewList(
        override val familyId: String,
        val listId: String,
        val listName: String,
        val creatorName: String?,
    ) : FamilyNews

    data class NewMember(
        override val familyId: String,
        val memberId: String,
        val memberName: String,
    ) : FamilyNews
}

/** Listas y miembros que este móvil ya conoce. Lo que no esté aquí es una novedad. */
data class FamilySnapshot(
    val familyId: String,
    val listIds: Set<String>,
    val memberIds: Set<String>,
)
