package com.qirshak.app.ui.screens

import com.qirshak.app.core.util.DateText
import com.qirshak.app.core.util.egpText
import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.components.dialogTestTags
import com.qirshak.app.ui.components.inputSafeDialogProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.envelope.EnvelopeCalculator
import com.qirshak.app.domain.envelope.EnvelopeEntryRecord
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvelopeScreen(
    envelopes: List<EnvelopeEntity>,
    entries: List<EnvelopeEntryEntity>,
    prefs: UserPreferences,
    onCreate: (String, String) -> Unit,
    onAddEntry: (Long, Long, Boolean, String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreate by remember { mutableStateOf(false) }
    var entryTarget by remember { mutableStateOf<Pair<EnvelopeEntity, Boolean>?>(null) }
    var deleteTarget by remember { mutableStateOf<EnvelopeEntity?>(null) }

    val byEnvelope = remember(entries) { entries.groupBy { it.envelopeId } }
    val total = remember(envelopes, entries) {
        EnvelopeCalculator.totalBalance(
            envelopes.map { envelope ->
                byEnvelope[envelope.id].orEmpty().map { EnvelopeEntryRecord(it.amountMinor, it.createdAt) }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.envelope_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .testTag("envelope_screen"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.envelope_subtitle),
                style = MaterialTheme.typography.bodySmall,
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.envelope_total),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = money(total, prefs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth().testTag("envelope_new_btn")) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.envelope_new))
            }
            HorizontalDivider()
            if (envelopes.isEmpty()) {
                Text(
                    text = stringResource(R.string.envelope_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                )
            } else {
                envelopes.forEach { envelope ->
                    val ownEntries = byEnvelope[envelope.id].orEmpty()
                    val balance = EnvelopeCalculator.balance(
                        ownEntries.map { EnvelopeEntryRecord(it.amountMinor, it.createdAt) },
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = envelope.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = money(balance.balanceMinor, prefs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = { deleteTarget = envelope },
                                    modifier = Modifier.testTag("envelope_delete_btn"),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                }
                            }
                            Text(
                                text = stringResource(R.string.envelope_deposited) + ": " +
                                    money(balance.depositedMinor, prefs) + "  •  " +
                                    stringResource(R.string.envelope_spent) + ": " +
                                    money(balance.spentMinor, prefs),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (envelope.note.isNotBlank()) {
                                Text(envelope.note, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { entryTarget = envelope to false },
                                    modifier = Modifier.testTag("envelope_add_money_btn"),
                                ) {
                                    Text(stringResource(R.string.envelope_add_money))
                                }
                                OutlinedButton(
                                    onClick = { entryTarget = envelope to true },
                                    modifier = Modifier.testTag("envelope_spend_btn"),
                                ) {
                                    Text(stringResource(R.string.envelope_spend))
                                }
                            }
                            ownEntries.take(3).forEach { entry ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = entry.note.ifBlank { formatDate(entry.createdAt) },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = (if (entry.amountMinor < 0) "-" else "+") +
                                            money(kotlin.math.abs(entry.amountMinor), prefs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry.amountMinor < 0) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            // النافذة نافذة لوحدها، والوسم مش بيوصل لشجرة إمكانية الوصول من غير السطر ده.
            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.envelope_delete_confirm, target.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("envelope_delete_confirm_btn"),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showCreate) {
        AmountDialog(
            title = stringResource(R.string.envelope_new),
            nameField = true,
            onDismiss = { showCreate = false },
            onConfirm = { name, _, note ->
                onCreate(name, note)
                showCreate = false
            },
        )
    }

    entryTarget?.let { (envelope, isSpend) ->
        AmountDialog(
            title = if (isSpend) stringResource(R.string.envelope_spend) else stringResource(R.string.envelope_add_money),
            nameField = false,
            onDismiss = { entryTarget = null },
            onConfirm = { _, amountMinor, note ->
                onAddEntry(envelope.id, amountMinor, isSpend, note)
                entryTarget = null
            },
        )
    }
}

@Composable
private fun AmountDialog(
    title: String,
    nameField: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val amountMinor = NumberFormatter.parseAmountToMinor(amountText, "EGP") ?: 0L

    AlertDialog(
        properties = inputSafeDialogProperties(name.isNotBlank() || amountText.isNotBlank() || note.isNotBlank()),
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogTestTags(),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (nameField) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.envelope_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("envelope_name_input"),
                    )
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(stringResource(R.string.envelope_amount)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("envelope_amount_input"),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.envelope_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("envelope_note_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, amountMinor, note) },
                enabled = if (nameField) name.isNotBlank() else amountMinor > 0L,
                modifier = Modifier.testTag("envelope_save_btn"),
            ) {
                Text(stringResource(R.string.envelope_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.envelope_cancel)) }
        },
    )
}

private fun formatDate(timestamp: Long): String = DateText.dayMonth(timestamp)

@Composable
private fun money(amountMinor: Long, prefs: UserPreferences): String = egpText(amountMinor, prefs)
