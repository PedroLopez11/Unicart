package com.familia.listacompra.ui.products

import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.toForm
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.ConfirmDialog
import com.familia.listacompra.ui.components.ErrorSnackbarEffect
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.ProductDialog
import com.familia.listacompra.ui.components.ProductSearchField
import com.familia.listacompra.ui.components.labelRes
import com.familia.listacompra.ui.components.matching
import com.familia.listacompra.ui.components.readableWidth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(viewModel: ProductsViewModel, onOpenScanner: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)
    }
    var query by rememberSaveable { mutableStateOf("") }
    var isCreating by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var deleting by remember { mutableStateOf<Product?>(null) }

    ErrorSnackbarEffect(uiState.error, snackbarHostState, viewModel::onErrorShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_products)) },
                actions = {
                    if (hasCamera) {
                        IconButton(onClick = onOpenScanner) {
                            Icon(
                                painterResource(R.drawable.ic_barcode_scanner),
                                contentDescription = stringResource(R.string.scan_barcode),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { isCreating = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_product))
            }
        },
    ) { padding ->
        when {
            uiState.isLoading -> LoadingBox(Modifier.padding(padding))
            uiState.products.isEmpty() -> CenteredMessage(
                text = stringResource(R.string.products_empty),
                modifier = Modifier.padding(padding),
            )
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .readableWidth(),
            ) {
                ProductSearchField(query, { query = it }, Modifier.padding(16.dp, 8.dp))
                val visible = uiState.products.matching(query)
                if (visible.isEmpty()) {
                    CenteredMessage(stringResource(R.string.no_results))
                } else {
                    ProductList(
                        products = visible,
                        onEdit = { editing = it },
                        onDelete = { deleting = it },
                    )
                }
            }
        }
    }

    if (isCreating) {
        ProductDialog(
            title = stringResource(R.string.new_product),
            supermarkets = uiState.supermarkets,
            isDuplicate = { viewModel.isDuplicate(null, it) },
            onConfirm = { form, _ -> viewModel.saveProduct(null, form) },
            onDismiss = { isCreating = false },
        )
    }
    editing?.let { product ->
        ProductDialog(
            title = stringResource(R.string.edit_product),
            supermarkets = uiState.supermarkets,
            initial = product.toForm(),
            isDuplicate = { viewModel.isDuplicate(product, it) },
            onConfirm = { form, _ -> viewModel.saveProduct(product, form) },
            onDismiss = { editing = null },
        )
    }
    deleting?.let { product ->
        ConfirmDialog(
            title = stringResource(R.string.delete),
            text = stringResource(R.string.delete_product_confirm, product.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { viewModel.deleteProduct(product) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun ProductList(
    products: List<Product>,
    onEdit: (Product) -> Unit,
    onDelete: (Product) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Hueco inferior para que el botón flotante no tape el último producto.
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        items(products, key = { it.id }) { product ->
            ListItem(
                headlineContent = { Text(product.name) },
                supportingContent = {
                    Column {
                        Text(
                            listOfNotNull(
                                product.brand,
                                stringResource(product.category.labelRes),
                            ).joinToString(" · "),
                        )
                        Text(
                            product.supermarket?.let { stringResource(R.string.exclusive_of, it) }
                                ?: stringResource(R.string.any_supermarket),
                        )
                    }
                },
                trailingContent = {
                    IconButton(onClick = { onDelete(product) }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                        )
                    }
                },
                modifier = Modifier.clickable(
                    onClickLabel = stringResource(R.string.edit),
                ) { onEdit(product) },
            )
        }
    }
}
