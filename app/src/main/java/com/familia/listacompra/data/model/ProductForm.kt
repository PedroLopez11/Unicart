package com.familia.listacompra.data.model

/**
 * Borrador de un producto: lo que se escribe en el formulario o se ha encontrado por su código de
 * barras. Todavía no está guardado, así que no tiene id; un texto vacío es «sin indicar».
 */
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

/** Producto listo para guardar, sin espacios sobrantes y con null en lo que no se indicó. */
fun ProductForm.toProduct(id: String, knownSupermarkets: List<String>) = Product(
    id = id,
    name = name.trim(),
    supermarket = Supermarkets.resolve(supermarket, knownSupermarkets),
    brand = brand.trim().ifEmpty { null },
    category = category,
    barcode = barcode.trim().ifEmpty { null },
)
