package com.familia.listacompra.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.data.model.Supermarkets
import com.familia.listacompra.data.model.normalized
import com.familia.listacompra.data.repository.ProductRepository
import com.familia.listacompra.data.repository.ShoppingListRepository
import com.familia.listacompra.ui.WhileUiSubscribed
import com.familia.listacompra.ui.launchReportingErrors
import com.familia.listacompra.ui.reportingErrors
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** Productos pendientes de un mismo supermercado; null agrupa los que valen para cualquiera. */
data class SupermarketGroup(
    val supermarket: String?,
    val items: List<ShoppingItem>,
)

data class ShoppingListUiState(
    val isLoading: Boolean = true,
    val listName: String = "",
    /** La lista ya no existe, normalmente porque la ha borrado otra persona. */
    val isDeleted: Boolean = false,
    val items: List<ShoppingItem> = emptyList(),
    val products: List<Product> = emptyList(),
    val error: AppError? = null,
) {
    val pendingGroups: List<SupermarketGroup> = items
        .filterNot { it.isChecked }
        .groupBy { it.supermarket }
        .map { (supermarket, items) -> SupermarketGroup(supermarket, items) }
        .sortedWith(compareBy(nullsFirst()) { it.supermarket?.normalized() })

    val checkedItems: List<ShoppingItem> = items.filter { it.isChecked }

    val supermarkets: List<String> = Supermarkets.suggestions(products)
}

/** Contenido de una lista y los productos guardados que se le pueden añadir. */
@HiltViewModel(assistedFactory = ShoppingListViewModel.Factory::class)
class ShoppingListViewModel @AssistedInject constructor(
    @Assisted("familyId") private val familyId: String,
    @Assisted("listId") private val listId: String,
    private val listRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<ShoppingListUiState> = combine(
        listRepository.observeList(familyId, listId).reportingErrors(errors, fallback = null),
        listRepository.observeItems(familyId, listId)
            .reportingErrors(errors, fallback = emptyList()),
        productRepository.observeProducts(familyId)
            .reportingErrors(errors, fallback = emptyList()),
        errors,
    ) { list, items, products, error ->
        ShoppingListUiState(
            isLoading = false,
            listName = list?.name.orEmpty(),
            isDeleted = list == null && error == null,
            items = items.withCurrentProductData(products),
            products = products,
            error = error,
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, ShoppingListUiState())

    /** Añade un producto guardado; si ya estaba pendiente en la lista, suma una unidad. */
    fun addProduct(product: Product) {
        val existing = uiState.value.items.find { it.id == product.id }
        if (existing != null && !existing.isChecked) {
            changeQuantity(existing, 1)
        } else {
            saveItem(product.toShoppingItem())
        }
    }

    /**
     * Añade a la lista un producto escrito a mano. Con [saveForLater] lo guarda además en el
     * catálogo, salvo que ya hubiera uno igual, en cuyo caso usa ese.
     */
    fun addNewProduct(name: String, supermarket: String, saveForLater: Boolean) {
        val state = uiState.value
        val product = Product(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            supermarket = Supermarkets.resolve(supermarket, state.supermarkets),
        )
        val saved = state.products.find { it.isSameAs(product) }
        if (saved != null) {
            addProduct(saved)
            return
        }
        // Dos operaciones independientes: sin cobertura, la primera no termina hasta recuperarla.
        if (saveForLater) {
            launchReportingErrors(errors) { productRepository.saveProduct(familyId, product) }
        }
        saveItem(product.toShoppingItem())
    }

    fun setChecked(item: ShoppingItem, checked: Boolean) {
        launchReportingErrors(errors) {
            listRepository.setItemChecked(familyId, listId, item.id, checked)
        }
    }

    fun changeQuantity(item: ShoppingItem, delta: Int) {
        if (item.quantity + delta < 1) return
        launchReportingErrors(errors) {
            listRepository.changeItemQuantity(familyId, listId, item.id, delta)
        }
    }

    fun deleteItem(item: ShoppingItem) = deleteItems(listOf(item))

    fun deleteCheckedItems() = deleteItems(uiState.value.checkedItems)

    fun onErrorShown() {
        errors.value = null
    }

    private fun saveItem(item: ShoppingItem) {
        launchReportingErrors(errors) { listRepository.saveItem(familyId, listId, item) }
    }

    private fun deleteItems(items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        launchReportingErrors(errors) {
            listRepository.deleteItems(familyId, listId, items.map { it.id })
        }
    }

    /** Aplica a las líneas los cambios hechos en el catálogo después de añadirlas. */
    private fun List<ShoppingItem>.withCurrentProductData(
        products: List<Product>,
    ): List<ShoppingItem> {
        val productsById = products.associateBy { it.id }
        return map { item ->
            val product = productsById[item.id] ?: return@map item
            product.toShoppingItem().copy(quantity = item.quantity, isChecked = item.isChecked)
        }
    }

    private fun Product.toShoppingItem() = ShoppingItem(
        id = id,
        name = name,
        supermarket = supermarket,
        brand = brand,
        category = category,
    )

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("familyId") familyId: String,
            @Assisted("listId") listId: String,
        ): ShoppingListViewModel
    }
}
