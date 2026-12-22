package com.familia.listacompra.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.familia.listacompra.R
import com.familia.listacompra.notifications.NewsTarget
import com.familia.listacompra.ui.auth.LoginScreen
import com.familia.listacompra.ui.auth.RegisterScreen
import com.familia.listacompra.ui.components.isWideWindow
import com.familia.listacompra.ui.family.FamilyScreen
import com.familia.listacompra.ui.family.FamilySetupScreen
import com.familia.listacompra.ui.family.FamilySetupViewModel
import com.familia.listacompra.ui.family.FamilyViewModel
import com.familia.listacompra.ui.lists.ListsScreen
import com.familia.listacompra.ui.lists.ListsViewModel
import com.familia.listacompra.ui.lists.ShoppingListScreen
import com.familia.listacompra.ui.lists.ShoppingListViewModel
import com.familia.listacompra.ui.products.ProductsScreen
import com.familia.listacompra.ui.products.ProductsViewModel
import com.familia.listacompra.ui.profile.ProfileScreen
import com.familia.listacompra.ui.profile.ProfileViewModel
import com.familia.listacompra.ui.scanner.ScannerScreen
import com.familia.listacompra.ui.scanner.ScannerViewModel
import com.familia.listacompra.ui.session.SessionState
import com.familia.listacompra.ui.session.SessionViewModel
import com.familia.listacompra.ui.session.StartScreen

/** Navegación de toda la app: una única pila de pantallas que sigue el estado de la sesión. */
@Composable
fun NavigationWrapper(
    newsTarget: NewsTarget?,
    onNewsOpened: () -> Unit,
    sessionViewModel: SessionViewModel = hiltViewModel(),
) {
    val session by sessionViewModel.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(Start)

    LaunchedEffect(session, newsTarget) {
        backStack.followSession(session)
        // Si se abre la app desde una notificación, hay que esperar a que se compruebe la sesión.
        val ready = session as? SessionState.Ready
        if (ready != null && newsTarget != null) {
            backStack.openNews(newsTarget, ready)
            onNewsOpened()
        }
    }

    // En pantallas anchas las pestañas van a un lado: abajo quitarían altura, que ahí escasea.
    val isWide = isWideWindow()
    val tabs = backStack.visibleTabs()
    val showsRail = tabs != null && isWide
    val onOpenTab: (NavKey) -> Unit = { backStack.openTab(it) }

    Row {
        if (tabs != null && isWide) SideTabs(tabs, backStack.last(), onOpenTab)
        Scaffold(
            modifier = Modifier
                .weight(1f)
                // La barra lateral ya deja sitio a la cámara o a los botones de ese lado.
                .consumeWindowInsets(
                    if (showsRail) WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                    else WindowInsets(),
                ),
            bottomBar = {
                if (tabs != null && !isWide) BottomTabs(tabs, backStack.last(), onOpenTab)
            },
            // Cada pantalla respeta ya las barras del sistema.
            contentWindowInsets = WindowInsets(),
        ) { padding ->
            NavDisplay(
                backStack = backStack,
                modifier = Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding),
                onBack = { backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    // Cada pantalla tiene su ViewModel, que se destruye al sacarla de la pila.
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<Start> {
                        StartScreen(
                            session = session,
                            onRetry = sessionViewModel::retry,
                            onSignOut = sessionViewModel::signOut,
                        )
                    }
                    entry<Login> {
                        LoginScreen(onGoToRegister = { email -> backStack.open(Register(email)) })
                    }
                    entry<Register> { screen ->
                        RegisterScreen(
                            initialEmail = screen.email,
                            onGoToLogin = { backStack.popToRoot() },
                        )
                    }
                    entry<FamilySetup> { screen ->
                        FamilySetupScreen(
                            viewModel = hiltViewModel<FamilySetupViewModel, FamilySetupViewModel.Factory> {
                                it.create(screen.userId)
                            },
                            onSignOut = sessionViewModel::signOut,
                        )
                    }
                    entry<Lists> { screen ->
                        ListsScreen(
                            viewModel = hiltViewModel<ListsViewModel, ListsViewModel.Factory> {
                                it.create(screen.userId, screen.familyId)
                            },
                            onOpenList = { backStack.open(ListDetail(screen.familyId, it)) },
                        )
                    }
                    entry<ListDetail> { screen ->
                        ShoppingListScreen(
                            viewModel = hiltViewModel<ShoppingListViewModel, ShoppingListViewModel.Factory> {
                                it.create(screen.familyId, screen.listId)
                            },
                            onBack = { backStack.popToRoot() },
                        )
                    }
                    entry<Products> { screen ->
                        ProductsScreen(
                            viewModel = hiltViewModel<ProductsViewModel, ProductsViewModel.Factory> {
                                it.create(screen.familyId)
                            },
                            onOpenScanner = { backStack.open(Scanner(screen.familyId)) },
                        )
                    }
                    entry<Scanner> { screen ->
                        ScannerScreen(
                            viewModel = hiltViewModel<ScannerViewModel, ScannerViewModel.Factory> {
                                it.create(screen.familyId)
                            },
                            onBack = { backStack.remove(screen) },
                        )
                    }
                    entry<FamilyMembers> { screen ->
                        FamilyScreen(
                            viewModel = hiltViewModel<FamilyViewModel, FamilyViewModel.Factory> {
                                it.create(screen.familyId, screen.userId)
                            },
                            userId = screen.userId,
                        )
                    }
                    entry<Profile> { screen ->
                        ProfileScreen(
                            viewModel = hiltViewModel<ProfileViewModel, ProfileViewModel.Factory> {
                                it.create(screen.userId, screen.familyId)
                            },
                            onSignOut = sessionViewModel::signOut,
                        )
                    }
                },
            )
        }
    }
}

private enum class Tab(
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val screen: (home: Lists) -> NavKey,
) {
    LISTS(R.string.tab_lists, Icons.AutoMirrored.Filled.List, { it }),
    PRODUCTS(R.string.tab_products, Icons.Default.ShoppingCart, { Products(it.familyId) }),
    FAMILY(R.string.tab_family, Icons.Default.Home, { FamilyMembers(it.userId, it.familyId) }),
    PROFILE(R.string.tab_profile, Icons.Default.AccountCircle, { Profile(it.userId, it.familyId) }),
}

/**
 * Pantalla que abre cada pestaña, o null si no se muestran: solo las tiene quien ya está en una
 * familia, y dentro de una lista y en el escáner se ocultan para dejar más espacio.
 */
private fun List<NavKey>.visibleTabs(): Map<Tab, NavKey>? {
    val home = first() as? Lists ?: return null
    val current = last()
    if (current is ListDetail || current is Scanner) return null
    return Tab.entries.associateWith { it.screen(home) }
}

@Composable
private fun BottomTabs(tabs: Map<Tab, NavKey>, current: NavKey, onOpenTab: (NavKey) -> Unit) {
    NavigationBar {
        tabs.forEach { (tab, screen) ->
            NavigationBarItem(
                selected = current == screen,
                onClick = { onOpenTab(screen) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

@Composable
private fun SideTabs(tabs: Map<Tab, NavKey>, current: NavKey, onOpenTab: (NavKey) -> Unit) {
    NavigationRail {
        tabs.forEach { (tab, screen) ->
            NavigationRailItem(
                selected = current == screen,
                onClick = { onOpenTab(screen) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}
