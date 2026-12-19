package com.familia.listacompra.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.familia.listacompra.R
import com.familia.listacompra.data.model.Product
import com.familia.listacompra.data.model.ShoppingItem
import com.familia.listacompra.ui.components.ProductDialog
import com.familia.listacompra.ui.components.ProductSearchField
import com.familia.listacompra.ui.components.matching
import com.familia.listacompra.ui.products.ProductForm

/**
 * Panel para añadir productos a la lista: se elige entre los guardados o se crea uno nuevo. Queda
 * abierto tras cada producto para poder añadir varios seguidos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductsSheet(
    products: List<Product>,
    items: List<ShoppingItem>,
    supermarkets: List<String>,
    onAddProduct: (Product) -> Unit,
    onAddNewProduct: (name: String, supermarket: String, saveForLater: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var isCreating by rememberSaveable { mutableStateOf(false) }
    val pendingById = items.filterNot { it.isChecked }.associateBy { it.id }
    val rowColors = ListItemDefaults.colors(containerColor = Color.Transparent)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxHeight(0.9f)) {
            Text(
                text = stringResource(R.string.add_products),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ProductSearchField(query, { query = it }, Modifier.padding(16.dp))
            LazyColumn {
                item(key = "new") {
                    ListItem(
                        headlineContent = {
                            Text(
                                if (query.isBlank()) {
                                    stringResource(R.string.new_product)
                                } else {
                                    stringResource(R.string.create_product_named, query.trim())
                                },
                            )
                        },
                        leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                        colors = rowColors,
                        modifier = Modifier.clickable { isCreating = true },
                    )
                }
                items(products.matching(query), key = { it.id }) { product ->
                    ListItem(
                        headlineContent = { Text(product.name) },
                        supportingContent = {
                            // La marca distingue dos productos guardados con el mismo nombre.
                            val details = listOfNotNull(
                                product.brand,
                                product.supermarket?.let {
                                    stringResource(R.string.exclusive_of, it)
                                },
                            )
                            if (details.isNotEmpty()) Text(details.joinToString(" · "))
                        },
                        trailingContent = pendingById[product.id]?.let {
                            {
                                Text(
                                    text = stringResource(R.string.in_list, it.quantity),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        colors = rowColors,
                        modifier = Modifier.clickable { onAddProduct(product) },
                    )
                }
            }
        }
    }

    if (isCreating) {
        ProductDialog(
            title = stringResource(R.string.new_product),
            supermarkets = supermarkets,
            initial = ProductForm(name = query.trim()),
            showDetails = false,
            showSaveForLater = true,
            onConfirm = { form, saveForLater ->
                onAddNewProduct(form.name, form.supermarket, saveForLater)
                query = ""
            },
            onDismiss = { isCreating = false },
        )
    }
}
