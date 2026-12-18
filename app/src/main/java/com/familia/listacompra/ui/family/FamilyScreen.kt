package com.familia.listacompra.ui.family

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familia.listacompra.R
import com.familia.listacompra.data.model.Family
import com.familia.listacompra.ui.components.ConfirmDialog
import com.familia.listacompra.ui.components.ErrorSnackbarEffect
import com.familia.listacompra.ui.components.LoadingBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(viewModel: FamilyViewModel, userId: String, onSignOut: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val family = uiState.family

    ErrorSnackbarEffect(uiState.error, snackbarHostState, viewModel::onErrorShown)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(family?.name ?: stringResource(R.string.tab_family)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (uiState.isLoading) {
            LoadingBox(Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (family != null) {
                    InviteCard(family.inviteCode)
                    MembersSection(family, userId)
                    OutlinedButton(
                        onClick = { isLeaving = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.leave_family)) }
                }
                TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.sign_out))
                }
            }
        }
    }

    if (isLeaving) {
        ConfirmDialog(
            title = stringResource(R.string.leave_family),
            text = stringResource(R.string.leave_family_confirm),
            confirmLabel = stringResource(R.string.leave),
            onConfirm = viewModel::leaveFamily,
            onDismiss = { isLeaving = false },
        )
    }
}

@Composable
private fun InviteCard(inviteCode: String) {
    val context = LocalContext.current
    val message = stringResource(R.string.share_code_message, inviteCode)
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.invite_code),
                style = MaterialTheme.typography.titleMedium,
            )
            SelectionContainer {
                Text(
                    text = inviteCode,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Text(
                text = stringResource(R.string.invite_code_text),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, message)
                    context.startActivity(Intent.createChooser(send, null))
                },
            ) { Text(stringResource(R.string.share_code)) }
        }
    }
}

@Composable
private fun MembersSection(family: Family, userId: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.members), style = MaterialTheme.typography.titleMedium)
        family.members.forEach { member ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Person, contentDescription = null)
                Text(
                    if (member.id == userId) {
                        stringResource(R.string.member_you, member.name)
                    } else {
                        member.name
                    },
                )
            }
        }
    }
}
