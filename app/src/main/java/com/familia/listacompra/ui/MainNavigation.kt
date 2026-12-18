package com.familia.listacompra.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.familia.listacompra.R
import com.familia.listacompra.data.AppContainer
import com.familia.listacompra.ui.family.FamilyScreen
import com.familia.listacompra.ui.family.FamilyViewModel
import com.familia.listacompra.ui.lists.ListsScreen
import com.familia.listacompra.ui.lists.ListsViewModel
import com.familia.listacompra.ui.lists.ShoppingListScreen
import com.familia.listacompra.ui.lists.ShoppingListViewModel
import com.familia.listacompra.ui.products.ProductsScreen
import com.familia.listacompra.ui.products.ProductsViewModel

private const val LIST_ID = "listId"
private const val LIST_ROUTE = "list/{$LIST_ID}"

private enum class Tab(
    val route: String,
    @param:StringRes val label: Int,
    val icon: ImageVector,
) {
    LISTS("lists", R.string.tab_lists, Icons.AutoMirrored.Filled.List),
    PRODUCTS("products", R.string.tab_products, Icons.Default.ShoppingCart),
    FAMILY("family", R.string.tab_family, Icons.Default.Person),
}

/** Pantallas disponibles para quien ya tiene familia, con la barra inferior de pestañas. */
@Composable
fun MainNavigation(
    container: AppContainer,
    userId: String,
    familyId: String,
    onSignOut: () -> Unit,
) {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { BottomBar(navController) },
        // Cada pantalla tiene su propio Scaffold, que ya respeta las barras del sistema.
        contentWindowInsets = WindowInsets(),
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.LISTS.route,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable(Tab.LISTS.route) {
                ListsScreen(
                    viewModel = viewModel {
                        ListsViewModel(familyId, container.shoppingListRepository)
                    },
                    onOpenList = { navController.navigate("list/$it") },
                )
            }
            composable(LIST_ROUTE) { entry ->
                val listId = requireNotNull(entry.arguments?.getString(LIST_ID))
                ShoppingListScreen(
                    viewModel = viewModel {
                        ShoppingListViewModel(
                            familyId = familyId,
                            listId = listId,
                            listRepository = container.shoppingListRepository,
                            productRepository = container.productRepository,
                        )
                    },
                    onBack = { navController.popBackStack(Tab.LISTS.route, inclusive = false) },
                )
            }
            composable(Tab.PRODUCTS.route) {
                ProductsScreen(
                    viewModel { ProductsViewModel(familyId, container.productRepository) },
                )
            }
            composable(Tab.FAMILY.route) {
                FamilyScreen(
                    viewModel = viewModel {
                        FamilyViewModel(familyId, userId, container.familyRepository)
                    },
                    userId = userId,
                    onSignOut = onSignOut,
                )
            }
        }
    }
}

@Composable
private fun BottomBar(navController: NavHostController) {
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    // Dentro de una lista se oculta para dejar más espacio.
    if (currentRoute == LIST_ROUTE) return
    NavigationBar {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}
