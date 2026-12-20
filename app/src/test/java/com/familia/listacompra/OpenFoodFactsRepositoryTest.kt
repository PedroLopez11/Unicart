package com.familia.listacompra

import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.openfoodfacts.ProductData
import com.familia.listacompra.data.openfoodfacts.toForm
import org.junit.Assert.assertEquals
import org.junit.Test

/** Comprueba cómo se traducen los datos de Open Food Facts a los nuestros. */
class OpenFoodFactsRepositoryTest {

    @Test
    fun `los campos que faltan quedan vacíos`() {
        assertEquals(ProductForm(name = "", barcode = "1"), ProductData().toForm("1"))
    }

    @Test
    fun `sin nombre en español usa el general`() {
        val data = ProductData(spanishName = " ", name = " Oat milk ", brands = " , Alpro")

        assertEquals(ProductForm("Oat milk", brand = "Alpro", barcode = "1"), data.toForm("1"))
    }

    @Test
    fun `la categoría más concreta manda, salvo en los congelados`() {
        fun categoryOf(vararg tags: String) =
            ProductData(categories = tags.toList()).toForm("1").category

        assertEquals(ProductCategory.DAIRY_AND_EGGS, categoryOf("en:desserts", "en:yogurts"))
        assertEquals(ProductCategory.FROZEN, categoryOf("en:frozen-foods", "en:vegetables"))
        assertEquals(ProductCategory.OTHER, categoryOf("es:algo-desconocido"))
    }

    @Test
    fun `lo de Hacendado es exclusivo de Mercadona`() {
        val expected = ProductForm("", "Mercadona", "Hacendado", barcode = "8480000109057")

        assertEquals(expected, ProductData(brands = "Hacendado").toForm("8480000109057"))
        assertEquals(expected, ProductData(brands = "hacendado, MERCADONA").toForm("8480000109057"))
    }

    @Test
    fun `la marca Mercadona es Hacendado si el código es de sus productos propios`() {
        val form = ProductData(brands = "MERCADONA").toForm("8480000608727")

        assertEquals("Hacendado", form.brand)
        assertEquals("Mercadona", form.supermarket)
    }

    @Test
    fun `la marca Mercadona con otro código queda vacía`() {
        val form = ProductData(brands = "mercadona").toForm("8402001020414")

        assertEquals("", form.brand)
        assertEquals("Mercadona", form.supermarket)
    }

    @Test
    fun `si otra marca va primero no se toca`() {
        val form = ProductData(brands = "Delisano, Mercadona").toForm("8480000109057")

        assertEquals("Delisano", form.brand)
        assertEquals("", form.supermarket)
    }

    // Tests de la consulta, comentados porque Android Studio marca en rojo HttpServer: es de Java
    // de escritorio, no de Android. Gradle sí los compila. Para ejecutarlos, descomenta desde aquí
    // hasta el final y añade estos imports:
    //
    // import com.familia.listacompra.data.AppError
    // import com.familia.listacompra.data.AppException
    // import com.familia.listacompra.data.openfoodfacts.OpenFoodFactsRepository
    // import com.sun.net.httpserver.HttpServer
    // import java.net.InetAddress
    // import java.net.InetSocketAddress
    // import kotlinx.coroutines.runBlocking
    // import org.junit.After
    // import org.junit.Assert.assertNull
    // import org.junit.Assert.assertThrows
    //
    // private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    // private val repository = OpenFoodFactsRepository("http://127.0.0.1:${server.address.port}")
    // private var requestedPath: String? = null
    //
    // @After
    // fun stopServer() = server.stop(0)
    //
    // private fun respond(status: Int, body: String) {
    //     server.createContext("/") { exchange ->
    //         requestedPath = exchange.requestURI.path
    //         val bytes = body.toByteArray()
    //         exchange.sendResponseHeaders(status, bytes.size.toLong())
    //         exchange.responseBody.use { it.write(bytes) }
    //     }
    //     server.start()
    // }
    //
    // private fun find(barcode: String) = runBlocking { repository.findByBarcode(barcode) }
    //
    // private fun assertFailsWith(error: AppError) {
    //     assertEquals(error, assertThrows(AppException::class.java) { find("1") }.error)
    // }
    //
    // @Test
    // fun `convierte el JSON en un formulario`() {
    //     respond(
    //         200,
    //         """
    //         {"code":"3017620422003","errors":[],"product":{"brands":"Ferrero, Nutella",
    //         "categories_tags":["en:breakfasts","en:desserts","en:spreads","en:sweet-spreads",
    //         "fr:pates-a-tartiner"],"code":"3017620422003","product_name":"Nutella spread",
    //         "product_name_es":"Nutella"},"status":"success","warnings":[]}
    //         """,
    //     )
    //
    //     assertEquals(
    //         ProductForm(
    //             name = "Nutella",
    //             supermarket = "",
    //             brand = "Ferrero",
    //             category = ProductCategory.PANTRY,
    //             barcode = "3017620422003",
    //         ),
    //         find("3017620422003"),
    //     )
    //     assertEquals("/api/v3/product/3017620422003", requestedPath)
    // }
    //
    // @Test
    // fun `un 404 significa que no existe, no que haya fallado`() {
    //     respond(404, """{"status":"failure"}""")
    //     assertNull(find("1"))
    // }
    //
    // @Test
    // fun `distingue los fallos del servicio`() {
    //     respond(429, "")
    //     assertFailsWith(AppError.TOO_MANY_REQUESTS)
    // }
    //
    // @Test
    // fun `una respuesta que no es JSON no cierra la app`() {
    //     respond(200, "<html>Mantenimiento</html>")
    //     assertFailsWith(AppError.UNKNOWN)
    // }
    //
    // @Test
    // fun `sin servidor es un fallo de red`() {
    //     // No se arranca y se libera el puerto: nadie responde.
    //     server.stop(0)
    //     assertFailsWith(AppError.NETWORK)
    // }
}
