package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.ui.components.matching
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.ui.products.ProductsViewModel
import com.familia.listacompra.data.model.toForm
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val yogurt = Product("yogurt", "Yogur", "Lidl")
    private val repository = FakeProductRepository(yogurt)

    private fun TestScope.createViewModel(): ProductsViewModel {
        val viewModel = ProductsViewModel("family", repository)
        backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun test(block: TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) { block() }

    @Test
    fun `sin supermercado el producto vale para cualquiera`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, ProductForm("Arroz", supermarket = "  "))

        assertNull(repository.products.value.single { it.name == "Arroz" }.supermarket)
    }

    @Test
    fun `no permite repetir nombre y supermercado`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, ProductForm("yogur", supermarket = "LIDL"))

        assertEquals(AppError.DUPLICATE_PRODUCT, viewModel.uiState.value.error)
        assertEquals(listOf(yogurt), repository.products.value)
    }

    @Test
    fun `avisa de un repetido antes de guardar, pero no del que se edita`() = test {
        val viewModel = createViewModel()

        assertTrue(viewModel.isDuplicate(null, ProductForm("yogur", supermarket = "LIDL")))
        assertFalse(viewModel.isDuplicate(null, ProductForm("Arroz")))
        assertFalse(viewModel.isDuplicate(yogurt, yogurt.toForm()))
    }

    @Test
    fun `permite el mismo producto en otro supermercado`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, ProductForm("Yogur", supermarket = "Mercadona"))

        assertEquals(2, repository.products.value.size)
    }

    @Test
    fun `editar conserva el id y permite corregir cómo se escribió el supermercado`() = test {
        val typo = Product("bread", "Pan", "horno ana")
        repository.products.value = listOf(yogurt, typo)
        val viewModel = createViewModel()
        viewModel.saveProduct(typo, typo.toForm().copy(supermarket = "Horno Ana"))

        assertEquals(
            Product("bread", "Pan", "Horno Ana"),
            repository.products.value.single { it.id == "bread" },
        )
    }

    @Test
    fun `guarda la marca, la categoría y el código`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(
            null,
            ProductForm(
                name = "Leche",
                brand = " Hacendado ",
                category = ProductCategory.DAIRY_AND_EGGS,
                barcode = "8480000107411",
            ),
        )

        val saved = repository.products.value.single { it.name == "Leche" }
        assertEquals("Hacendado", saved.brand)
        assertEquals(ProductCategory.DAIRY_AND_EGGS, saved.category)
        assertEquals("8480000107411", saved.barcode)
    }

    @Test
    fun `la marca y el código vacíos se guardan sin indicar`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, ProductForm("Arroz", brand = " ", barcode = ""))

        val saved = repository.products.value.single { it.name == "Arroz" }
        assertNull(saved.brand)
        assertNull(saved.barcode)
    }

    @Test
    fun `no permite repetir un código de barras`() = test {
        val milk = Product("milk", "Leche", barcode = "8480000107411")
        repository.products.value = listOf(milk)
        val viewModel = createViewModel()
        viewModel.saveProduct(null, ProductForm("Leche entera", barcode = "8480000107411"))

        assertEquals(AppError.DUPLICATE_PRODUCT, viewModel.uiState.value.error)
        assertEquals(listOf(milk), repository.products.value)
    }

    @Test
    fun `la búsqueda ignora tildes y mayúsculas y mira también marca y supermercado`() {
        val products = listOf(Product("1", "Jamón", brand = "Campofrío"), yogurt)

        assertEquals(listOf("Jamón"), products.matching("JAMON").map { it.name })
        assertEquals(listOf("Jamón"), products.matching("campofrio").map { it.name })
        assertEquals(listOf("Yogur"), products.matching("lidl").map { it.name })
    }
}
