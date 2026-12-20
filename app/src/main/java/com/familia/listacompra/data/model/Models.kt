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
 * @property brand marca, o null si no se ha indicado.
 * @property category sección del supermercado en la que se encuentra.
 * @property barcode dígitos del código de barras (EAN o UPC), o null si no se conoce.
 */
data class Product(
    val id: String,
    val name: String,
    val supermarket: String? = null,
    val brand: String? = null,
    val category: ProductCategory = ProductCategory.OTHER,
    val barcode: String? = null,
) {
    /**
     * Indica si son el mismo producto, aunque tengan distinto [id].
     *
     * Si los dos tienen código de barras, decide el código: identifica el producto exacto y
     * distingue, por ejemplo, la leche de 1 L de la de 200 ml. Si falta alguno, se comparan el
     * nombre, la marca y el supermercado sin distinguir mayúsculas ni tildes. La categoría no
     * cuenta, porque solo sirve para clasificar.
     */
    fun isSameAs(other: Product): Boolean =
        if (barcode != null && other.barcode != null) {
            barcode == other.barcode
        } else {
            name.normalized() == other.name.normalized() &&
                brand?.normalized() == other.brand?.normalized() &&
                supermarket?.normalized() == other.supermarket?.normalized()
        }
}

/** @property createdBy id de quien la creó, o null si es anterior a que se guardara. */
data class ShoppingList(
    val id: String,
    val name: String,
    val createdAt: Date? = null,
    val createdBy: String? = null,
)

/**
 * Línea de una lista de la compra.
 *
 * Si procede de un producto guardado, [id] es el mismo que el del producto. Así, si dos personas
 * añaden "Leche" a la vez, ambas escriben el mismo documento y no aparece duplicada.
 * Los demás datos del producto se copian para que la línea siga completa si este se borra.
 */
data class ShoppingItem(
    val id: String,
    val name: String,
    val supermarket: String? = null,
    val brand: String? = null,
    val category: ProductCategory = ProductCategory.OTHER,
    val quantity: Int = 1,
    val isChecked: Boolean = false,
)
