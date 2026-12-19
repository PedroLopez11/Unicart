package com.familia.listacompra.ui.products

import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductCategory

/** Datos de un producto tal como se escriben en el formulario; un texto vacío es «sin indicar». */
data class ProductForm(
    val name: String,
    val supermarket: String = "",
    val brand: String = "",
    val category: ProductCategory = ProductCategory.OTHER,
    val barcode: String = "",
)

fun Product.toForm() = ProductForm(
    name = name,
    supermarket = supermarket.orEmpty(),
    brand = brand.orEmpty(),
    category = category,
    barcode = barcode.orEmpty(),
)
