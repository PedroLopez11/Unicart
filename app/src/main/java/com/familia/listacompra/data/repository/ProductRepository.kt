package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.Product
import kotlinx.coroutines.flow.Flow

/**
 * Catálogo de productos guardados de la familia.
 *
 * Los cambios se aplican al momento en el móvil, pero las funciones `suspend` no terminan hasta
 * que el servidor los confirma. Sin cobertura eso puede tardar, así que no hay que hacer esperar
 * a la interfaz ni encadenar otra escritura detrás.
 */
interface ProductRepository {
    fun observeProducts(familyId: String): Flow<List<Product>>

    /** Crea el producto o reemplaza el que tenga el mismo id. */
    suspend fun saveProduct(familyId: String, product: Product)

    suspend fun deleteProduct(familyId: String, productId: String)
}
