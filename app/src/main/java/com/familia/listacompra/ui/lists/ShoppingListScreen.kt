package com.familia.listacompra.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.ErrorSnackbarEffect
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.labelRes
import com.familia.listacompra.ui.components.readableWidth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(viewModel: ShoppingListViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isAdding by rememberSaveable { mutableStateOf(false) }

    ErrorSnackbarEffect(uiState.error, snackbarHostState, viewModel::onErrorShown)
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.listName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { isAdding = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_products))
            }
        },
    ) { padding ->
        when {
            uiState.isLoading -> LoadingBox(Modifier.padding(padding))
            uiState.items.isEmpty() -> CenteredMessage(
                text = stringResource(R.string.items_empty),
                modifier = Modifier.padding(padding),
            )
            else -> ItemList(
                uiState = uiState,
                onCheckedChange = viewModel::setChecked,
                onChangeQuantity = viewModel::changeQuantity,
                onDelete = viewModel::deleteItem,
                onDeleteChecked = viewModel::deleteCheckedItems,
                modifier = Modifier.padding(padding),
            )
        }
    }

    if (isAdding) {
        AddProductsSheet(
            products = uiState.products,
            items = uiState.items,
            supermarkets = uiState.supermarkets,
            onAddProduct = viewModel::addProduct,
            onAddNewProduct = viewModel::addNewProduct,
            onDismiss = { isAdding = false },
        )
    }
}

/** Pendientes agrupados por supermercado y, al final, lo ya comprado. */
@Composable
private fun ItemList(
    uiState: ShoppingListUiState,
    onCheckedChange: (ShoppingItem, Boolean) -> Unit,
    onChangeQuantity: (ShoppingItem, Int) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    onDeleteChecked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .readableWidth(),
        // Hueco inferior para que el botón flotante no tape el último producto.
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        uiState.pendingGroups.forEach { group ->
            item(key = "group-${group.supermarket}") {
                SectionHeader(group.supermarket ?: stringResource(R.string.any_supermarket))
            }
            items(group.items, key = { it.id }) { item ->
                ItemRow(item, onCheckedChange, onDelete) {
                    QuantityStepper(item.quantity) { onChangeQuantity(item, it) }
                }
            }
        }
        if (uiState.checkedItems.isNotEmpty()) {
            item(key = "checked") {
                SectionHeader(stringResource(R.string.checked_items, uiState.checkedItems.size)) {
                    TextButton(onClick = onDeleteChecked) {
                        Text(stringResource(R.string.delete_checked))
                    }
                }
            }
            items(uiState.checkedItems, key = { it.id }) { item ->
                ItemRow(item, onCheckedChange, onDelete) {
                    if (item.quantity > 1) Text("×${item.quantity}")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
private fun ItemRow(
    item: ShoppingItem,
    onCheckedChange: (ShoppingItem, Boolean) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    quantity: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = item.isChecked,
                role = Role.Checkbox,
                onValueChange = { onCheckedChange(item, it) },
            )
            .padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = item.isChecked, onCheckedChange = null)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.isChecked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
            )
            // «Otros» no ayuda a encontrar el producto, así que no se muestra.
            val details = listOfNotNull(
                item.brand,
                item.category.takeIf { it != ProductCategory.OTHER }
                    ?.let { stringResource(it.labelRes) },
            )
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        quantity()
        IconButton(onClick = { onDelete(item) }) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit) {
    val decrease = stringResource(R.string.decrease)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { onChange(-1) },
            enabled = quantity > 1,
            modifier = Modifier.semantics { contentDescription = decrease },
        ) {
            Text(
                text = "−",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Text(quantity.toString(), style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { onChange(1) }) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.increase))
        }
    }
}
