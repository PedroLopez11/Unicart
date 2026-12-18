package com.familia.listacompra.data.model

import java.util.Date

/** Persona que ha iniciado sesión. */
data class User(
    val id: String,
    val email: String,
)

/** Grupo que comparte todas las listas y los productos guardados. */
data class Family(
    val id: String,
    val name: String,
    val inviteCode: String,
    val members: List<FamilyMember>,
)

data class FamilyMember(
    val id: String,
    val name: String,
)

/**
 * Producto guardado, reutilizable en cualquier lista.
 *
 * @property supermarket supermercado al que pertenece si es exclusivo, o null si se puede
 * comprar en cualquiera.
 */
data class Product(
    val id: String,
    val name: String,
    val supermarket: String? = null,
) {
    /** Mismo nombre y mismo supermercado, sin distinguir mayúsculas ni tildes. */
    fun isSameAs(other: Product): Boolean =
        name.normalized() == other.name.normalized() &&
            supermarket?.normalized() == other.supermarket?.normalized()
}

data class ShoppingList(
    val id: String,
    val name: String,
    val createdAt: Date? = null,
)

/**
 * Línea de una lista de la compra.
 *
 * Si procede de un producto guardado, [id] es el mismo que el del producto. Así, si dos personas
 * añaden "Leche" a la vez, ambas escriben el mismo documento y no aparece duplicada.
 * [name] y [supermarket] se copian para que la línea siga siendo legible si se borra el producto.
 */
data class ShoppingItem(
    val id: String,
    val name: String,
    val supermarket: String? = null,
    val quantity: Int = 1,
    val isChecked: Boolean = false,
)
