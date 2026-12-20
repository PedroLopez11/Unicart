package com.familia.listacompra.ui.navigation

import androidx.navigation3.runtime.NavKey
import com.familia.listacompra.notifications.NewsTarget
import com.familia.listacompra.ui.session.SessionState

// Operaciones sobre la pila de pantallas. La última es la que se ve.

/**
 * Ajusta la pila a la sesión: al entrar, salir o cambiar de familia se empieza de nuevo desde la
 * pantalla que corresponda. Si esa ya es la primera de la pila, no se toca lo que haya encima.
 */
internal fun MutableList<NavKey>.followSession(session: SessionState) {
    val root = when (session) {
        // Al volver de segundo plano se comprueba otra vez la sesión: mientras tanto se mantiene
        // la pantalla en la que estaba el usuario.
        SessionState.Loading -> if (first() is Lists) return else Start
        is SessionState.Failed -> Start
        SessionState.SignedOut -> Login
        is SessionState.NoFamily -> FamilySetup(session.user.id)
        is SessionState.Ready -> Lists(session.user.id, session.familyId)
    }
    if (first() != root) {
        this[0] = root
        popToRoot()
    }
}

/** Abre [screen], salvo que ya se esté viendo (por ejemplo, por una pulsación doble). */
internal fun MutableList<NavKey>.open(screen: NavKey) {
    if (last() != screen) add(screen)
}

/** Cambia de pestaña: por debajo queda solo el inicio, así que Atrás vuelve siempre a él. */
internal fun MutableList<NavKey>.openTab(screen: NavKey) {
    if (last() == screen) return
    popToRoot()
    open(screen)
}

/** Abre lo que anuncia una notificación, salvo que sea de una familia que ya no es la actual. */
internal fun MutableList<NavKey>.openNews(target: NewsTarget, session: SessionState.Ready) {
    if (target.familyId != session.familyId) return
    openTab(
        if (target.listId != null) ListDetail(target.familyId, target.listId)
        else FamilyMembers(session.user.id, target.familyId),
    )
}

/** Vuelve a la primera pantalla. La pila nunca queda vacía. */
internal fun MutableList<NavKey>.popToRoot() {
    while (size > 1) removeAt(lastIndex)
}
