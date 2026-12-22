package com.familia.listacompra.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.model.Supermarkets
import com.familia.listacompra.data.model.toProduct
import com.familia.listacompra.data.repository.ProductRepository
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

data class ProductsUiState(
    val isLoading: Boolean = true,
    val products: List<Product> = emptyList(),
    val error: AppError? = null,
) {
    val supermarkets: List<String> = Supermarkets.suggestions(products)
}

/** Catálogo de productos guardados de la familia. */
@HiltViewModel(assistedFactory = ProductsViewModel.Factory::class)
class ProductsViewModel @AssistedInject constructor(
    @Assisted private val familyId: String,
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<ProductsUiState> = combine(
        productRepository.observeProducts(familyId).reportingErrors(errors, fallback = emptyList()),
        errors,
    ) { products, error ->
        ProductsUiState(isLoading = false, products = products, error = error)
    }.stateIn(viewModelScope, WhileUiSubscribed, ProductsUiState())

    /** Indica si ya hay otro producto igual, sin contar el que se edita. */
    fun isDuplicate(editing: Product?, form: ProductForm): Boolean =
        isDuplicate(form.toProduct(editing))

    /** Crea un producto, o modifica [editing] si se indica. No permite repetidos. */
    fun saveProduct(editing: Product?, form: ProductForm) {
        val product = form.toProduct(editing)
        if (isDuplicate(product)) {
            errors.value = AppError.DUPLICATE_PRODUCT
            return
        }
        launchReportingErrors(errors) { productRepository.saveProduct(familyId, product) }
    }

    private fun isDuplicate(product: Product): Boolean =
        uiState.value.products.any { it.id != product.id && it.isSameAs(product) }

    private fun ProductForm.toProduct(editing: Product?): Product {
        // Sin contar el que se edita, para poder corregir cómo se escribió su supermercado.
        val others = uiState.value.products.filter { it.id != editing?.id }
        return toProduct(
            id = editing?.id ?: UUID.randomUUID().toString(),
            knownSupermarkets = Supermarkets.suggestions(others),
        )
    }

    fun deleteProduct(product: Product) {
        launchReportingErrors(errors) { productRepository.deleteProduct(familyId, product.id) }
    }

    fun onErrorShown() {
        errors.value = null
    }

    @AssistedFactory
    interface Factory {
        fun create(familyId: String): ProductsViewModel
    }
}
