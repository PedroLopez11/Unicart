package com.familia.listacompra.ui.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.data.model.ShoppingList
import com.familia.listacompra.ui.components.CenteredMessage
import com.familia.listacompra.ui.components.ConfirmDialog
import com.familia.listacompra.ui.components.ErrorSnackbarEffect
import com.familia.listacompra.ui.components.LoadingBox
import com.familia.listacompra.ui.components.NameDialog
import java.text.DateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(viewModel: ListsViewModel, onOpenList: (String) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isCreating by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ShoppingList?>(null) }
    var deleting by remember { mutableStateOf<ShoppingList?>(null) }

    ErrorSnackbarEffect(uiState.error, snackbarHostState, viewModel::onErrorShown)

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { isCreating = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_list))
            }
        },
    ) { padding ->
        when {
            uiState.isLoading -> LoadingBox(Modifier.padding(padding))
            uiState.lists.isEmpty() -> CenteredMessage(
                text = stringResource(R.string.lists_empty),
                modifier = Modifier.padding(padding),
            )
            // Una columna en un móvil en vertical y las que quepan en pantallas más anchas.
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                // Hueco inferior para que el botón flotante no tape la última lista.
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.lists, key = { it.id }) { list ->
                    ListCard(
                        list = list,
                        onOpen = { onOpenList(list.id) },
                        onRename = { renaming = list },
                        onDelete = { deleting = list },
                    )
                }
            }
        }
    }

    if (isCreating) {
        NameDialog(
            title = stringResource(R.string.new_list),
            onConfirm = viewModel::createList,
            onDismiss = { isCreating = false },
        )
    }
    renaming?.let { list ->
        NameDialog(
            title = stringResource(R.string.rename),
            initialName = list.name,
            onConfirm = { viewModel.renameList(list.id, it) },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { list ->
        ConfirmDialog(
            title = stringResource(R.string.delete),
            text = stringResource(R.string.delete_list_confirm, list.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { viewModel.deleteList(list.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun ListCard(
    list: ShoppingList,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(list.name, style = MaterialTheme.typography.titleMedium)
                list.createdAt?.let { date ->
                    val formatted = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)
                    Text(
                        text = stringResource(R.string.list_created_at, formatted),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Box {
                IconButton(onClick = { isMenuOpen = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rename)) },
                        onClick = {
                            isMenuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete)) },
                        onClick = {
                            isMenuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
