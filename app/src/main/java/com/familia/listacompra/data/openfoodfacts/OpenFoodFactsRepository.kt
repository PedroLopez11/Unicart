package com.familia.listacompra.data.openfoodfacts

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.repository.ProductLookupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val DEFAULT_BASE_URL = "https://world.openfoodfacts.org"
private const val TIMEOUT_MILLIS = 8_000
private const val HTTP_TOO_MANY_REQUESTS = 429

/**
 * Consulta la API de Open Food Facts, un catálogo libre que mantienen voluntarios. Solo se envía
 * el código de barras, ningún dato del usuario.
 */
class OpenFoodFactsRepository(
    private val baseUrl: String = DEFAULT_BASE_URL,
) : ProductLookupRepository {

    // La respuesta trae más campos de los que usamos.
    private val json = Json { ignoreUnknownKeys = true }

    // La petición bloquea el hilo hasta que llega la respuesta: no puede ir en el principal.
    override suspend fun findByBarcode(barcode: String): ProductForm? =
        withContext(Dispatchers.IO) {
            try {
                download(barcode)?.let { body ->
                    json.decodeFromString<ProductResponse>(body).product?.toForm(barcode)
                }
            } catch (e: IOException) {
                throw AppException(AppError.NETWORK, e)
            } catch (e: SerializationException) {
                throw AppException(AppError.UNKNOWN, e)
            }
        }

    /** El JSON del producto, o null si no existe. */
    private fun download(barcode: String): String? {
        val fields = "product_name_es,product_name,brands,categories_tags"
        val url = URL("$baseUrl/api/v3/product/$barcode?fields=$fields")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            // Open Food Facts pide que cada aplicación se identifique.
            connection.setRequestProperty("User-Agent", "Unicart/1.0 (Android)")
            return when (connection.responseCode) {
                HttpURLConnection.HTTP_OK ->
                    connection.inputStream.bufferedReader().use { it.readText() }
                HttpURLConnection.HTTP_NOT_FOUND -> null
                HTTP_TOO_MANY_REQUESTS -> throw AppException(AppError.TOO_MANY_REQUESTS)
                else -> throw AppException(AppError.UNKNOWN)
            }
        } finally {
            connection.disconnect()
        }
    }
}
