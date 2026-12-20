package com.familia.listacompra.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.ShoppingList
import com.familia.listacompra.data.repository.FamilySnapshotRepository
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ListsUiState(
    val isLoading: Boolean = true,
    val lists: List<ShoppingList> = emptyList(),
    val error: AppError? = null,
)

/** Todas las listas de la familia. */
@HiltViewModel(assistedFactory = ListsViewModel.Factory::class)
class ListsViewModel @AssistedInject constructor(
    @Assisted("userId") private val userId: String,
    @Assisted("familyId") private val familyId: String,
    private val listRepository: ShoppingListRepository,
    private val snapshotRepository: FamilySnapshotRepository,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<ListsUiState> = combine(
        listRepository.observeLists(familyId)
            .onEach(::markSeen)
            .reportingErrors(errors, fallback = emptyList()),
        errors,
    ) { lists, error ->
        ListsUiState(isLoading = false, lists = lists, error = error)
    }.stateIn(viewModelScope, WhileUiSubscribed, ListsUiState())

    fun createList(name: String) {
        launchReportingErrors(errors) { listRepository.createList(familyId, name.trim(), userId) }
    }

    fun renameList(listId: String, name: String) {
        launchReportingErrors(errors) { listRepository.renameList(familyId, listId, name.trim()) }
    }

    fun deleteList(listId: String) {
        launchReportingErrors(errors) { listRepository.deleteList(familyId, listId) }
    }

    fun onErrorShown() {
        errors.value = null
    }

    /** Si el usuario ya ve la lista aquí, no hace falta avisarle después. */
    private fun markSeen(lists: List<ShoppingList>) {
        viewModelScope.launch {
            snapshotRepository.markSeen(familyId, listIds = lists.map { it.id }.toSet())
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("userId") userId: String,
            @Assisted("familyId") familyId: String,
        ): ListsViewModel
    }
}
