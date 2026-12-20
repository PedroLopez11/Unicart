package com.familia.listacompra.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.ProductForm
import com.familia.listacompra.data.model.Supermarkets
import com.familia.listacompra.data.model.toProduct
import com.familia.listacompra.data.repository.ProductLookupRepository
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/** Paso en el que está el escáner. La cámara solo funciona en [Scanning]. */
sealed interface ScannerStep {
    data object Scanning : ScannerStep

    data object Searching : ScannerStep

    /** Con los datos por revisar; [origin] indica de dónde han salido. */
    data class Reviewing(val form: ProductForm, val origin: FormOrigin) : ScannerStep

    data class Saved(val productName: String) : ScannerStep

    data class AlreadySaved(val productName: String) : ScannerStep

    /** Revisión cancelada. No se vuelve solo a la cámara porque leería otra vez el mismo código. */
    data object Discarded : ScannerStep
}

enum class FormOrigin {
    /** Encontrado en Open Food Facts. */
    FOUND,

    /** Open Food Facts no conoce el código. */
    NOT_FOUND,

    /** No se ha podido consultar, por ejemplo sin conexión. */
    LOOKUP_FAILED,

    /** Etiqueta que imprime la tienda, como la de la carne al peso. */
    IN_STORE_LABEL,
}

data class ScannerUiState(
    val step: ScannerStep = ScannerStep.Scanning,
    val supermarkets: List<String> = emptyList(),
    val error: AppError? = null,
)

/** Del código leído por la cámara al producto guardado, siempre con la revisión del usuario. */
@HiltViewModel(assistedFactory = ScannerViewModel.Factory::class)
class ScannerViewModel @AssistedInject constructor(
    @Assisted private val familyId: String,
    private val productRepository: ProductRepository,
    private val lookupRepository: ProductLookupRepository,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)
    private val step = MutableStateFlow<ScannerStep>(ScannerStep.Scanning)

    /** Productos de la familia, o null mientras se cargan. */
    private val products = productRepository.observeProducts(familyId)
        .reportingErrors(errors, fallback = emptyList())
        .stateIn(viewModelScope, WhileUiSubscribed, null)

    val uiState: StateFlow<ScannerUiState> = combine(
        step,
        products,
        errors,
    ) { step, products, error ->
        ScannerUiState(step, Supermarkets.suggestions(products.orEmpty()), error)
    }.stateIn(viewModelScope, WhileUiSubscribed, ScannerUiState())

    /** La cámara puede leer el mismo código varias veces seguidas: solo cuenta la primera. */
    fun onBarcodeDetected(barcode: String) {
        if (step.value != ScannerStep.Scanning) return
        step.value = ScannerStep.Searching
        viewModelScope.launch {
            val existing = products.filterNotNull().first().find { it.barcode == barcode }
            step.value = when {
                existing != null -> ScannerStep.AlreadySaved(existing.name)
                // Puede incluir el peso o el precio y cambiar cada vez: no sirve para identificar.
                barcode.isInStoreLabel() ->
                    ScannerStep.Reviewing(ProductForm(name = ""), FormOrigin.IN_STORE_LABEL)
                else -> lookUp(barcode)
            }
        }
    }

    private suspend fun lookUp(barcode: String): ScannerStep {
        // Si no hay datos se escriben a mano, pero el código ya no hay que teclearlo.
        val blankForm = ProductForm(name = "", barcode = barcode)
        return try {
            lookupRepository.findByBarcode(barcode)
                ?.let { ScannerStep.Reviewing(it, FormOrigin.FOUND) }
                ?: ScannerStep.Reviewing(blankForm, FormOrigin.NOT_FOUND)
        } catch (_: AppException) {
            ScannerStep.Reviewing(blankForm, FormOrigin.LOOKUP_FAILED)
        }
    }

    /** Guarda el producto revisado, salvo que ya haya otro igual. */
    fun saveProduct(form: ProductForm) {
        val saved = products.value.orEmpty()
        val product = form.toProduct(UUID.randomUUID().toString(), Supermarkets.suggestions(saved))
        val existing = saved.find { it.isSameAs(product) }
        if (existing != null) {
            step.value = ScannerStep.AlreadySaved(existing.name)
            return
        }
        step.value = ScannerStep.Saved(product.name)
        launchReportingErrors(errors) { productRepository.saveProduct(familyId, product) }
    }

    /** El formulario se cierra al cancelar y también después de guardar. */
    fun onReviewClosed() {
        if (step.value is ScannerStep.Reviewing) step.value = ScannerStep.Discarded
    }

    fun scanAgain() {
        step.value = ScannerStep.Scanning
    }

    fun onErrorShown() {
        errors.value = null
    }

    @AssistedFactory
    interface Factory {
        fun create(familyId: String): ScannerViewModel
    }
}

/** Los EAN-13 que empiezan por 2 están reservados para el uso interno de cada tienda. */
private fun String.isInStoreLabel(): Boolean = length == 13 && startsWith('2')
