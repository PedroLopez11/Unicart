package com.familia.listacompra.data.model

/** Supermercados sugeridos al crear un producto. Se puede escribir cualquier otro. */
object Supermarkets {

    private val defaults =
        listOf("Mercadona", "Super Dumbo")

    /** Los habituales más los que la familia ya ha usado en sus productos, sin repetir. */
    fun suggestions(products: List<Product>): List<String> =
        (defaults + products.mapNotNull { it.supermarket })
            .distinctBy { it.normalized() }
            .sortedBy { it.normalized() }

    /**
     * Convierte lo que ha escrito el usuario en un supermercado: null si lo dejó vacío y, si ya
     * existe uno igual salvo por mayúsculas o tildes, ese mismo ("mercadona" -> "Mercadona").
     */
    fun resolve(input: String, known: List<String>): String? {
        val text = input.trim()
        if (text.isEmpty()) return null
        return known.firstOrNull { it.normalized() == text.normalized() } ?: text
    }
}
