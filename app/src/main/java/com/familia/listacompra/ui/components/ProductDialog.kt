package com.familia.listacompra.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.familia.listacompra.R
import com.familia.listacompra.data.model.MAX_NAME_LENGTH
import com.familia.listacompra.data.model.normalized

/**
 * Formulario para crear o editar un producto.
 *
 * @param showSaveForLater muestra la casilla para decidir si se guarda en el catálogo; si está
 * oculta, `saveForLater` llega siempre como true.
 */
@Composable
fun ProductDialog(
    title: String,
    supermarkets: List<String>,
    onConfirm: (name: String, supermarket: String, saveForLater: Boolean) -> Unit,
    onDismiss: () -> Unit,
    initialName: String = "",
    initialSupermarket: String = "",
    showSaveForLater: Boolean = false,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var supermarket by rememberSaveable { mutableStateOf(initialSupermarket) }
    var saveForLater by rememberSaveable { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                SupermarketField(
                    value = supermarket,
                    onValueChange = { supermarket = it },
                    suggestions = supermarkets,
                )
                if (showSaveForLater) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = saveForLater,
                                role = Role.Checkbox,
                                onValueChange = { saveForLater = it },
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = saveForLater, onCheckedChange = null)
                        Text(stringResource(R.string.save_for_later))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name, supermarket, saveForLater)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Campo de texto libre con los supermercados conocidos como sugerencias. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupermarketField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    // Con un supermercado ya elegido se ofrecen todos, para poder cambiarlo por otro.
    val isChosen = suggestions.any { it.normalized() == value.normalized() }
    val options = if (isChosen) {
        suggestions
    } else {
        suggestions.filter { value.normalized() in it.normalized() }
    }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                // Al escribir un nombre completo se cierra, para no tapar el botón de guardar.
                expanded = suggestions.none { known -> known.normalized() == it.normalized() }
            },
            label = { Text(stringResource(R.string.supermarket)) },
            supportingText = { Text(stringResource(R.string.supermarket_hint)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && options.isNotEmpty(),
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
