package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.ui.scanner.FormOrigin
import com.familia.listacompra.ui.scanner.ScannerStep
import com.familia.listacompra.ui.scanner.ScannerViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val BARCODE = "3017620422003"

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val products = FakeProductRepository()
    private val lookup = FakeProductLookupRepository()
    private val found = ProductForm("Nutella", brand = "Ferrero", barcode = BARCODE)

    private fun TestScope.createViewModel(): ScannerViewModel {
        val viewModel = ScannerViewModel("family", products, lookup)
        backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val ScannerViewModel.step get() = uiState.value.step

    private fun test(block: TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) { block() }

    @Test
    fun `un producto encontrado se revisa antes de guardarlo`() = test {
        lookup.result = found
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)

        assertEquals(ScannerStep.Reviewing(found, FormOrigin.FOUND), viewModel.step)
        assertTrue(products.products.value.isEmpty())

        viewModel.saveProduct(found.copy(name = "Crema de cacao"))
        viewModel.onReviewClosed()

        assertEquals(ScannerStep.Saved("Crema de cacao"), viewModel.step)
        val saved = products.products.value.single()
        assertEquals("Ferrero", saved.brand)
        assertEquals(BARCODE, saved.barcode)
    }

    @Test
    fun `si ya está guardado no se consulta internet`() = test {
        products.products.value = listOf(Product("1", "Nocilla", barcode = BARCODE))
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)

        assertEquals(ScannerStep.AlreadySaved("Nocilla"), viewModel.step)
        assertTrue(lookup.requested.isEmpty())
    }

    @Test
    fun `si no se encuentra se conserva el código`() = test {
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)

        assertEquals(
            ScannerStep.Reviewing(ProductForm("", barcode = BARCODE), FormOrigin.NOT_FOUND),
            viewModel.step,
        )
    }

    @Test
    fun `sin conexión también se puede rellenar a mano`() = test {
        lookup.failure = AppError.NETWORK
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)

        assertEquals(
            ScannerStep.Reviewing(ProductForm("", barcode = BARCODE), FormOrigin.LOOKUP_FAILED),
            viewModel.step,
        )
    }

    @Test
    fun `las etiquetas de la tienda ni se buscan ni se guardan`() = test {
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected("2012345012349")

        assertEquals(
            ScannerStep.Reviewing(ProductForm(""), FormOrigin.IN_STORE_LABEL),
            viewModel.step,
        )
        assertTrue(lookup.requested.isEmpty())
    }

    @Test
    fun `un código corto que empieza por 2 sí se busca`() = test {
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected("20005726")

        assertEquals(listOf("20005726"), lookup.requested)
    }

    @Test
    fun `leer varias veces el mismo código solo cuenta una`() = test {
        val viewModel = createViewModel()
        repeat(3) { viewModel.onBarcodeDetected(BARCODE) }

        assertEquals(listOf(BARCODE), lookup.requested)
    }

    @Test
    fun `no guarda un producto igual a otro`() = test {
        val existing = Product("1", "Nutella", brand = "Ferrero")
        products.products.value = listOf(existing)
        lookup.result = found
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)
        viewModel.saveProduct(found)

        assertEquals(ScannerStep.AlreadySaved("Nutella"), viewModel.step)
        assertEquals(listOf(existing), products.products.value)
    }

    @Test
    fun `al cancelar no se guarda y se puede escanear otro`() = test {
        lookup.result = found
        val viewModel = createViewModel()
        viewModel.onBarcodeDetected(BARCODE)
        viewModel.onReviewClosed()

        assertEquals(ScannerStep.Discarded, viewModel.step)
        assertTrue(products.products.value.isEmpty())

        viewModel.scanAgain()
        assertEquals(ScannerStep.Scanning, viewModel.step)
    }
}
