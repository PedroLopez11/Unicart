package com.familia.listacompra.data.model

/**
 * Sección del supermercado a la que pertenece un producto.
 *
 * En Firestore se guarda el nombre de la constante, así que cambiarlo dejaría en [OTHER] los
 * productos que ya lo usan.
 */
enum class ProductCategory {
    FRUIT_AND_VEGETABLES,
    MEAT,
    FISH,
    DAIRY_AND_EGGS,
    BAKERY,
    PANTRY,
    SNACKS_AND_SWEETS,
    DRINKS,
    FROZEN,
    PREPARED_MEALS,
    HYGIENE,
    CLEANING,
    OTHER,
    ;

    companion object {
        /** La categoría llamada [name], u [OTHER] si falta o esta versión no la conoce. */
        fun fromName(name: String?): ProductCategory = entries.find { it.name == name } ?: OTHER
    }
}
