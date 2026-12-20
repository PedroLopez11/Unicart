package com.familia.listacompra.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.Family
import com.familia.listacompra.data.repository.FamilyRepository
import com.familia.listacompra.data.repository.FamilySnapshotRepository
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

data class FamilyUiState(
    val isLoading: Boolean = true,
    val family: Family? = null,
    val error: AppError? = null,
)

/** Miembros y código de invitación de la familia. */
@HiltViewModel(assistedFactory = FamilyViewModel.Factory::class)
class FamilyViewModel @AssistedInject constructor(
    @Assisted("familyId") private val familyId: String,
    @Assisted("userId") private val userId: String,
    private val familyRepository: FamilyRepository,
    private val snapshotRepository: FamilySnapshotRepository,
) : ViewModel() {

    private val errors = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<FamilyUiState> = combine(
        familyRepository.observeFamily(familyId)
            .onEach(::markSeen)
            .reportingErrors(errors, fallback = null),
        errors,
    ) { family, error ->
        FamilyUiState(isLoading = false, family = family, error = error)
    }.stateIn(viewModelScope, WhileUiSubscribed, FamilyUiState())

    fun leaveFamily() {
        launchReportingErrors(errors) { familyRepository.leaveFamily(familyId, userId) }
    }

    fun onErrorShown() {
        errors.value = null
    }

    /** Si el usuario ya ve al nuevo miembro aquí, no hace falta avisarle después. */
    private fun markSeen(family: Family?) {
        val memberIds = family?.members.orEmpty().map { it.id }.toSet()
        viewModelScope.launch { snapshotRepository.markSeen(familyId, memberIds = memberIds) }
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("familyId") familyId: String,
            @Assisted("userId") userId: String,
        ): FamilyViewModel
    }
}
