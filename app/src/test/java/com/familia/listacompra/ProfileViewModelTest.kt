package com.familia.listacompra

import com.familia.listacompra.data.model.ThemeMode
import com.familia.listacompra.data.model.User
import com.familia.listacompra.ui.profile.ProfileViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun `muestra los datos del usuario y guarda el tema elegido`() =
        runTest(mainDispatcher.dispatcher) {
            val auth = FakeAuthRepository()
            auth.currentUser.value = User("ana", "ana@example.com")
            val families = FakeFamilyRepository()
            families.createFamily("García", "ana", "Ana")
            val settings = FakeSettingsRepository()
            val viewModel = ProfileViewModel("ana", "family", auth, families, settings)
            backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.uiState.collect {} }

            val initial = viewModel.uiState.value
            assertEquals("Ana", initial.userName)
            assertEquals("ana@example.com", initial.email)
            assertEquals("García", initial.familyName)
            assertEquals(ThemeMode.SYSTEM, initial.themeMode)

            viewModel.setThemeMode(ThemeMode.DARK)
            assertEquals(ThemeMode.DARK, settings.themeMode.value)
            assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        }
}
