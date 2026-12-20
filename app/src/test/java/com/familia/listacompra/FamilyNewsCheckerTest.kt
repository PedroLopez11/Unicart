package com.familia.listacompra

import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.AppException
import com.familia.listacompra.data.model.FamilyNews
import com.familia.listacompra.data.model.User
import com.familia.listacompra.notifications.FamilyNewsChecker
import com.familia.listacompra.ui.lists.ListsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyNewsCheckerTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply {
        currentUser.value = User("ana", "ana@example.com")
    }
    private val families = FakeFamilyRepository()
    private val lists = FakeShoppingListRepository()
    private val snapshots = FakeFamilySnapshotRepository()
    private val checker = FamilyNewsChecker(auth, families, lists, snapshots)

    private suspend fun createFamily() {
        families.createFamily("García", "ana", "Ana")
        join("luis", "Luis")
    }

    private suspend fun join(id: String, name: String) =
        families.joinFamily(FakeFamilyRepository.INVITE_CODE, id, name)

    @Test
    fun `la primera vez no avisa de lo que ya había`() = runTest {
        createFamily()

        assertTrue(checker.check().isEmpty())
    }

    @Test
    fun `avisa una sola vez de la lista y del miembro nuevos`() = runTest {
        createFamily()
        checker.check()
        lists.createList("family", "Barbacoa", "luis")
        join("eva", "Eva")

        val news = listOf(
            FamilyNews.NewMember("family", "eva", "Eva"),
            FamilyNews.NewList("family", "list-1", "Barbacoa", "Luis"),
        )
        assertEquals(news, checker.check())
        assertTrue(checker.check().isEmpty())
    }

    @Test
    fun `no avisa de las listas propias`() = runTest {
        createFamily()
        checker.check()
        lists.createList("family", "Cena", "ana")

        assertTrue(checker.check().isEmpty())
    }

    @Test
    fun `no avisa de una lista que ya se ha visto en la app`() =
        runTest(mainDispatcher.dispatcher) {
            createFamily()
            checker.check()
            lists.createList("family", "Barbacoa", "luis")
            val viewModel = ListsViewModel("ana", "family", lists, snapshots)
            backgroundScope.launch(mainDispatcher.dispatcher) { viewModel.uiState.collect {} }

            assertTrue(checker.check().isEmpty())
        }

    @Test
    fun `si falla la conexión, avisa en la siguiente comprobación`() = runTest {
        createFamily()
        checker.check()
        lists.createList("family", "Barbacoa", "luis")

        lists.failure = AppError.NETWORK
        val failure = runCatching { checker.check() }.exceptionOrNull()
        assertTrue(failure is AppException)

        lists.failure = null
        assertEquals(1, checker.check().size)
    }

    @Test
    fun `sin sesión no avisa y al volver empieza de cero`() = runTest {
        createFamily()
        checker.check()
        auth.signOut()
        lists.createList("family", "Barbacoa", "luis")
        assertTrue(checker.check().isEmpty())
        assertNull(snapshots.snapshot)

        auth.currentUser.value = User("ana", "ana@example.com")
        assertTrue(checker.check().isEmpty())
    }
}
