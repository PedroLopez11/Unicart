package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.ui.lists.ShoppingListViewModel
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
class ShoppingListViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val milk = Product("milk", "Leche")
    private val hummus = Product("hummus", "Hummus", "Mercadona")
    private val lists = FakeShoppingListRepository()
    private val products = FakeProductRepository(milk, hummus)

    private fun TestScope.createViewModel(): ShoppingListViewModel {
        val viewModel =
            ShoppingListViewModel("family", FakeShoppingListRepository.LIST_ID, lists, products)
        backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun test(block: TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) { block() }

    @Test
    fun `agrupa los pendientes por supermercado con los no exclusivos primero`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(hummus)
        viewModel.addProduct(milk)

        val groups = viewModel.uiState.value.pendingGroups
        assertEquals(listOf(null, "Mercadona"), groups.map { it.supermarket })
        assertEquals(listOf("Leche", "Hummus"), groups.flatMap { it.items }.map { it.name })
    }

    @Test
    fun `volver a añadir un producto suma una unidad en lugar de duplicarlo`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(milk)
        viewModel.addProduct(milk)

        assertEquals(2, viewModel.uiState.value.items.single().quantity)
    }

    @Test
    fun `añadir un producto ya comprado lo deja pendiente con una unidad`() = test {
        lists.items.value = listOf(ShoppingItem("milk", "Leche", quantity = 3, isChecked = true))
        val viewModel = createViewModel()
        viewModel.addProduct(milk)

        val item = viewModel.uiState.value.items.single()
        assertFalse(item.isChecked)
        assertEquals(1, item.quantity)
    }

    @Test
    fun `un producto nuevo se guarda y se añade aunque no haya cobertura`() = test {
        products.isOffline = true
        val viewModel = createViewModel()
        viewModel.addNewProduct(" Pan ", "mercadona", saveForLater = true)

        val saved = products.products.value.single { it.name == "Pan" }
        val item = viewModel.uiState.value.items.single()
        assertEquals("Mercadona", saved.supermarket)
        assertEquals(saved.id, item.id)
    }

    @Test
    fun `un producto que no se quiere guardar solo aparece en la lista`() = test {
        val viewModel = createViewModel()
        viewModel.addNewProduct("Velas", "", saveForLater = false)

        val item = viewModel.uiState.value.items.single()
        assertEquals("Velas", item.name)
        assertNull(item.supermarket)
        assertEquals(listOf(milk, hummus), products.products.value)
    }

    @Test
    fun `escribir un producto ya guardado reutiliza el existente`() = test {
        val viewModel = createViewModel()
        viewModel.addNewProduct("leche", "", saveForLater = true)

        assertEquals("milk", viewModel.uiState.value.items.single().id)
        assertEquals(2, products.products.value.size)
    }

    @Test
    fun `los cambios del catálogo se ven en la lista y borrarlo no quita la línea`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(milk)
        products.products.value = listOf(milk.copy(supermarket = "Lidl"))
        assertEquals("Lidl", viewModel.uiState.value.items.single().supermarket)

        products.products.value = emptyList()
        assertEquals("Leche", viewModel.uiState.value.items.single().name)
    }

    @Test
    fun `la línea guarda la marca y la categoría del producto`() = test {
        val yogurt = Product(
            id = "yogurt",
            name = "Yogur",
            brand = "Danone",
            category = ProductCategory.DAIRY_AND_EGGS,
        )
        val viewModel = createViewModel()
        viewModel.addProduct(yogurt)

        // Se mira lo guardado: el producto no está en el catálogo, como si se hubiera borrado.
        val item = lists.items.value.single()
        assertEquals("Danone", item.brand)
        assertEquals(ProductCategory.DAIRY_AND_EGGS, item.category)
    }

    @Test
    fun `cambiar la marca en el catálogo conserva la cantidad y lo comprado`() = test {
        lists.items.value = listOf(ShoppingItem("milk", "Leche", quantity = 3, isChecked = true))
        products.products.value =
            listOf(milk.copy(brand = "Pascual", category = ProductCategory.DAIRY_AND_EGGS))
        val viewModel = createViewModel()

        assertEquals(
            ShoppingItem(
                id = "milk",
                name = "Leche",
                brand = "Pascual",
                category = ProductCategory.DAIRY_AND_EGGS,
                quantity = 3,
                isChecked = true,
            ),
            viewModel.uiState.value.items.single(),
        )
    }

    @Test
    fun `la cantidad no baja de uno`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(milk)
        viewModel.changeQuantity(viewModel.uiState.value.items.single(), -1)

        assertEquals(1, viewModel.uiState.value.items.single().quantity)
    }

    @Test
    fun `quitar lo comprado conserva lo pendiente`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(milk)
        viewModel.addProduct(hummus)
        viewModel.setChecked(viewModel.uiState.value.items.first { it.id == "milk" }, true)
        viewModel.deleteCheckedItems()

        assertEquals(listOf("hummus"), viewModel.uiState.value.items.map { it.id })
    }

    @Test
    fun `avisa si otra persona borra la lista`() = test {
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.isDeleted)
        lists.lists.value = emptyList()

        assertTrue(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun `un error al guardar se muestra hasta que se ha leído`() = test {
        val viewModel = createViewModel()
        viewModel.addProduct(milk)
        lists.failure = AppError.PERMISSION_DENIED
        viewModel.setChecked(viewModel.uiState.value.items.single(), true)
        assertEquals(AppError.PERMISSION_DENIED, viewModel.uiState.value.error)

        viewModel.onErrorShown()
        assertNull(viewModel.uiState.value.error)
    }
}
