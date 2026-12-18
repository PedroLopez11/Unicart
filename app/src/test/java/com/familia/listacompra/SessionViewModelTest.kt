package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.ui.auth.AuthViewModel
import com.familia.listacompra.ui.family.FamilySetupViewModel
import com.familia.listacompra.ui.session.SessionState
import com.familia.listacompra.ui.session.SessionViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val families = FakeFamilyRepository()

    private fun TestScope.createViewModel(): SessionViewModel {
        val viewModel = SessionViewModel(auth, families)
        backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.state.collect {} }
        return viewModel
    }

    private fun test(block: TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) { block() }

    @Test
    fun `recorre registro, creación de familia y cierre de sesión`() = test {
        val session = createViewModel()
        assertEquals(SessionState.SignedOut, session.state.value)

        AuthViewModel(auth).register(" ana@example.com ", "secreta")
        assertTrue(session.state.value is SessionState.NoFamily)

        FamilySetupViewModel("ana@example.com", families).createFamily("Ana", "Casa")
        assertEquals("family", (session.state.value as SessionState.Ready).familyId)

        session.signOut()
        assertEquals(SessionState.SignedOut, session.state.value)
    }

    @Test
    fun `un código incorrecto muestra el error y deja volver a intentarlo`() = test {
        val setup = FamilySetupViewModel("luis", families)
        setup.joinFamily("Luis", "MAL")

        assertEquals(AppError.INVITE_NOT_FOUND, setup.uiState.value.error)
        assertFalse(setup.uiState.value.isLoading)
    }

    @Test
    fun `si no se puede leer la familia se puede reintentar`() = test {
        families.observeFailure = AppError.PERMISSION_DENIED
        val session = createViewModel()
        AuthViewModel(auth).signIn("ana@example.com", "secreta")
        assertEquals(SessionState.Failed(AppError.PERMISSION_DENIED), session.state.value)

        families.observeFailure = null
        session.retry()
        assertTrue(session.state.value is SessionState.NoFamily)
    }
}
