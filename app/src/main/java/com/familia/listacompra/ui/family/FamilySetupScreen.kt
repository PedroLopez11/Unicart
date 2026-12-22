package com.familia.listacompra.ui.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.data.model.MAX_NAME_LENGTH
import com.familia.listacompra.ui.components.messageRes
import com.familia.listacompra.ui.components.readableWidth

@Composable
fun FamilySetupScreen(viewModel: FamilySetupViewModel, onSignOut: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isJoining by rememberSaveable { mutableStateOf(false) }
    var userName by rememberSaveable { mutableStateOf("") }
    var familyName by rememberSaveable { mutableStateOf("") }
    var inviteCode by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(R.string.setup_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(false to R.string.create_family, true to R.string.join_family)
                .forEachIndexed { index, (joining, label) ->
                    SegmentedButton(
                        selected = isJoining == joining,
                        onClick = {
                            isJoining = joining
                            viewModel.clearError()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                        enabled = !uiState.isLoading,
                    ) { Text(stringResource(label)) }
                }
        }
        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it.take(MAX_NAME_LENGTH) },
            label = { Text(stringResource(R.string.your_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
        if (isJoining) {
            OutlinedTextField(
                value = inviteCode,
                onValueChange = {
                    inviteCode = it
                    viewModel.clearError()
                },
                label = { Text(stringResource(R.string.invite_code)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            OutlinedTextField(
                value = familyName,
                onValueChange = { familyName = it.take(MAX_NAME_LENGTH) },
                label = { Text(stringResource(R.string.family_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        uiState.error?.let {
            Text(stringResource(it.messageRes()), color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                if (isJoining) {
                    viewModel.joinFamily(userName, inviteCode)
                } else {
                    viewModel.createFamily(userName, familyName)
                }
            },
            enabled = !uiState.isLoading && userName.isNotBlank() &&
                (if (isJoining) inviteCode else familyName).isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (isJoining) R.string.join_family else R.string.create_family))
        }
        TextButton(onClick = onSignOut, enabled = !uiState.isLoading) {
            Text(stringResource(R.string.sign_out))
        }
    }
}
