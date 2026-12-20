package com.familia.listacompra.data.repository

import com.familia.listacompra.data.model.ProductForm

/** Busca los datos de un producto en un catálogo público a partir de su código de barras. */
interface ProductLookupRepository {
    /**
     * Devuelve los datos encontrados, que pueden estar incompletos, o null si el catálogo no
     * conoce el código. Lanza una `AppException` si no se ha podido consultar.
     */
    suspend fun findByBarcode(barcode: String): ProductForm?
}
