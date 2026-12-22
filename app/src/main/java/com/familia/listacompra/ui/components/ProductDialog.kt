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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.familia.listacompra.R
import com.familia.listacompra.data.model.MAX_NAME_LENGTH
import com.familia.listacompra.data.model.ProductCategory
import com.familia.listacompra.data.model.normalized
import com.familia.listacompra.data.model.ProductForm

/** Dígitos del código más largo, el GTIN-14; los habituales tienen 8, 12 o 13. */
private const val MAX_BARCODE_LENGTH = 14

/**
 * Formulario para crear o editar un producto.
 *
 * @param message aviso que se muestra encima de los campos.
 * @param isDuplicate si al guardar devuelve true, lo explica y sigue abierto con lo escrito.
 * @param showDetails muestra también la marca, la categoría y el código de barras.
 * @param showSaveForLater muestra la casilla para decidir si se guarda en el catálogo; si está
 * oculta, `saveForLater` llega siempre como true.
 */
@Composable
fun ProductDialog(
    title: String,
    supermarkets: List<String>,
    onConfirm: (form: ProductForm, saveForLater: Boolean) -> Unit,
    onDismiss: () -> Unit,
    initial: ProductForm = ProductForm(name = ""),
    message: String? = null,
    isDuplicate: (ProductForm) -> Boolean = { false },
    showDetails: Boolean = true,
    showSaveForLater: Boolean = false,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var supermarket by rememberSaveable { mutableStateOf(initial.supermarket) }
    var brand by rememberSaveable { mutableStateOf(initial.brand) }
    var category by rememberSaveable { mutableStateOf(initial.category) }
    var barcode by rememberSaveable { mutableStateOf(initial.barcode) }
    var saveForLater by rememberSaveable { mutableStateOf(true) }
    val form = ProductForm(name, supermarket, brand, category, barcode)
    // El aviso desaparece en cuanto se cambia algo.
    var rejected by remember { mutableStateOf<ProductForm?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (message != null) Text(message)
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
                    if (showDetails) {
                        OutlinedTextField(
                            value = brand,
                            onValueChange = { brand = it.take(MAX_NAME_LENGTH) },
                            label = { Text(stringResource(R.string.brand)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CategoryField(value = category, onValueChange = { category = it })
                    }
                    SupermarketField(
                        value = supermarket,
                        onValueChange = { supermarket = it },
                        suggestions = supermarkets,
                    )
                    if (showDetails) {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { text ->
                                barcode = text.filter { it in '0'..'9' }.take(MAX_BARCODE_LENGTH)
                            },
                            label = { Text(stringResource(R.string.barcode)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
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
                // Fuera del desplazamiento, para que se vea siempre junto a los botones.
                if (rejected == form) {
                    Text(
                        text = stringResource(R.string.error_duplicate_product),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isDuplicate(form)) {
                        rejected = form
                    } else {
                        onConfirm(form, saveForLater)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Desplegable para elegir una de las categorías; no admite texto libre. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryField(
    value: ProductCategory,
    onValueChange: (ProductCategory) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(value.labelRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.category)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ProductCategory.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes)) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    },
                )
            }
        }
    }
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
