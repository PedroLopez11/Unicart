package com.familia.listacompra.data.openfoodfacts

import com.familia.listacompra.data.model.MAX_NAME_LENGTH
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.model.normalized
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Respuesta de Open Food Facts, con la misma forma que su JSON. Los datos los escriben
 * voluntarios, así que cualquier campo puede faltar.
 */
@Serializable
data class ProductResponse(val product: ProductData? = null)

@Serializable
data class ProductData(
    @SerialName("product_name_es") val spanishName: String? = null,
    @SerialName("product_name") val name: String? = null,
    /** Una o varias marcas separadas por comas. */
    val brands: String? = null,
    /** De la más general a la más concreta, como `en:dairies`, `en:yogurts`. */
    @SerialName("categories_tags") val categories: List<String>? = null,
)

private const val MERCADONA = "Mercadona"
private const val HACENDADO = "Hacendado"

/** Comienzo habitual del código de los productos propios de Mercadona. */
private const val MERCADONA_BARCODE_PREFIX = "8480000"

/**
 * Traduce los datos de Open Food Facts a los nuestros.
 *
 * El supermercado se deja vacío salvo en lo que es de Mercadona: allí solo consta dónde se ha
 * visto el producto, no que sea exclusivo.
 */
fun ProductData.toForm(barcode: String): ProductForm {
    val form = ProductForm(
        name = listOf(spanishName, name).firstOrNull { !it.isNullOrBlank() }.cleaned(),
        brand = brands?.split(',')?.firstOrNull { it.isNotBlank() }.cleaned(),
        category = categoryFromTags(categories.orEmpty()),
        barcode = barcode,
    )
    return when (form.brand.normalized()) {
        HACENDADO.normalized() -> form.copy(brand = HACENDADO, supermarket = MERCADONA)
        // Hay quien escribe la cadena en lugar de la marca. Suele ser Hacendado, pero también
        // fruta o pan sin marca: sin el código de sus productos propios no se da por hecho.
        MERCADONA.normalized() -> form.copy(
            brand = if (barcode.startsWith(MERCADONA_BARCODE_PREFIX)) HACENDADO else "",
            supermarket = MERCADONA,
        )
        else -> form
    }
}

private fun String?.cleaned(): String = orEmpty().trim().take(MAX_NAME_LENGTH)
