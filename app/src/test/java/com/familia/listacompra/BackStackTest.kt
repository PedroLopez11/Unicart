package com.familia.listacompra

import androidx.navigation3.runtime.NavKey
import com.familia.listacompra.data.AppError
import com.familia.listacompra.data.model.User
import com.familia.listacompra.notifications.NewsTarget
import com.familia.listacompra.ui.navigation.FamilyMembers
import com.familia.listacompra.ui.navigation.FamilySetup
import com.familia.listacompra.ui.navigation.ListDetail
import com.familia.listacompra.ui.navigation.Lists
import com.familia.listacompra.ui.navigation.Login
import com.familia.listacompra.ui.navigation.Products
import com.familia.listacompra.ui.navigation.Profile
import com.familia.listacompra.ui.navigation.Register
import com.familia.listacompra.ui.navigation.Start
import com.familia.listacompra.ui.navigation.followSession
import com.familia.listacompra.ui.navigation.open
import com.familia.listacompra.ui.navigation.openNews
import com.familia.listacompra.ui.navigation.openTab
import com.familia.listacompra.ui.session.SessionState
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackTest {

    private val user = User("ana", "ana@example.com")
    private val home = Lists("ana", "family")
    private val detail = ListDetail("family", "list")

    private fun stackOf(vararg screens: NavKey) = mutableListOf(*screens)

    @Test
    fun `cada estado de la sesión abre su pantalla`() {
        val stack = stackOf(Start)

        stack.followSession(SessionState.SignedOut)
        assertEquals(listOf(Login), stack)
        stack.followSession(SessionState.Loading)
        assertEquals(listOf(Start), stack)
        stack.followSession(SessionState.NoFamily(user))
        assertEquals(listOf(FamilySetup("ana")), stack)
        stack.followSession(SessionState.Ready(user, "family"))
        assertEquals(listOf(home), stack)
        stack.followSession(SessionState.Failed(AppError.NETWORK))
        assertEquals(listOf(Start), stack)
    }

    @Test
    fun `volver a comprobar la misma sesión no cierra la lista abierta`() {
        val stack = stackOf(home, detail)
        stack.followSession(SessionState.Loading)
        stack.followSession(SessionState.Ready(user, "family"))

        assertEquals(listOf(home, detail), stack)
    }

    @Test
    fun `cerrar sesión o cambiar de usuario quita todas las pantallas anteriores`() {
        val stack = stackOf(home, Profile("ana", "family"))
        stack.followSession(SessionState.SignedOut)
        assertEquals(listOf(Login), stack)

        val other = stackOf(home, detail)
        other.followSession(SessionState.Ready(User("luis", "luis@example.com"), "other"))
        assertEquals(listOf(Lists("luis", "other")), other)
    }

    @Test
    fun `registrarse se abre encima del acceso`() {
        val stack = stackOf(Login)
        stack.open(Register("ana@example.com"))
        stack.followSession(SessionState.SignedOut)

        assertEquals(listOf(Login, Register("ana@example.com")), stack)
    }

    @Test
    fun `una pulsación doble no abre la misma pantalla dos veces`() {
        val stack = stackOf(home)
        stack.open(detail)
        stack.open(detail)

        assertEquals(listOf(home, detail), stack)
    }

    @Test
    fun `una notificación abre su lista o los miembros sobre el inicio`() {
        val session = SessionState.Ready(user, "family")
        val stack = stackOf(home, Products("family"))

        stack.openNews(NewsTarget("family", "list"), session)
        assertEquals(listOf(home, detail), stack)
        stack.openNews(NewsTarget("family", null), session)
        assertEquals(listOf(home, FamilyMembers("ana", "family")), stack)
    }

    @Test
    fun `una notificación de otra familia no abre nada`() {
        val stack = stackOf(home)
        stack.openNews(NewsTarget("other", "list"), SessionState.Ready(user, "family"))

        assertEquals(listOf(home), stack)
    }

    @Test
    fun `desde cualquier pestaña, Atrás vuelve al inicio`() {
        val stack = stackOf(home)
        stack.openTab(Products("family"))
        stack.openTab(Profile("ana", "family"))
        assertEquals(listOf(home, Profile("ana", "family")), stack)

        stack.openTab(home)
        assertEquals(listOf(home), stack)
    }
}
