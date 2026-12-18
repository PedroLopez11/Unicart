package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.ui.components.matching
import com.familia.listacompra.ui.products.ProductsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        viewModel.saveProduct(null, "Arroz", "  ")

        assertNull(repository.products.value.single { it.name == "Arroz" }.supermarket)
    }

    @Test
    fun `no permite repetir nombre y supermercado`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, "yogur", "LIDL")

        assertEquals(AppError.DUPLICATE_PRODUCT, viewModel.uiState.value.error)
        assertEquals(listOf(yogurt), repository.products.value)
    }

    @Test
    fun `permite el mismo producto en otro supermercado`() = test {
        val viewModel = createViewModel()
        viewModel.saveProduct(null, "Yogur", "Mercadona")

        assertEquals(2, repository.products.value.size)
    }

    @Test
    fun `editar conserva el id y permite corregir cómo se escribió el supermercado`() = test {
        val typo = Product("bread", "Pan", "horno ana")
        repository.products.value = listOf(yogurt, typo)
        val viewModel = createViewModel()
        viewModel.saveProduct(typo, "Pan", "Horno Ana")

        assertEquals(
            Product("bread", "Pan", "Horno Ana"),
            repository.products.value.single { it.id == "bread" },
        )
    }

    @Test
    fun `la búsqueda ignora tildes y mayúsculas y mira también el supermercado`() {
        val products = listOf(Product("1", "Jamón"), yogurt)

        assertEquals(listOf("Jamón"), products.matching("JAMON").map { it.name })
        assertEquals(listOf("Yogur"), products.matching("lidl").map { it.name })
    }
}
