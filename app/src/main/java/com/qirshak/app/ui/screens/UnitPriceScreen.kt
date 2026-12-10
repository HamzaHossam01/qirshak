package com.qirshak.app.ui.screens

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.ItemPriceEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.unitprice.ItemUnit
import com.qirshak.app.domain.unitprice.PriceComparison
import com.qirshak.app.domain.unitprice.PriceDirection
import com.qirshak.app.domain.unitprice.PricePoint
import com.qirshak.app.domain.unitprice.UnitPriceCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitPriceScreen(
    itemPrices: List<ItemPriceEntity>,
    prefs: UserPreferences,
    onAdd: (String, String, Double, Long, Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(ItemUnit.KG) }

    val quantity = quantityText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val totalMinor = NumberFormatter.parseAmountToMinor(totalText, "EGP") ?: 0L
    val unitPriceMinor = UnitPriceCalculator.unitPriceMinor(totalMinor, quantity, unit)

    val grouped = remember(itemPrices) {
        itemPrices
            .groupBy { it.itemKey }
            .mapValues { (_, entries) -> entries.sortedByDescending { it.recordedAt } }
            .toList()
            .sortedByDescending { (_, entries) -> entries.first().recordedAt }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.unit_price_title)) },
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.unit_price_add),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.unit_price_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { quantityText = it },
                            label = { Text(stringResource(R.string.unit_price_qty)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = totalText,
                            onValueChange = { totalText = it },
                            label = { Text(stringResource(R.string.unit_price_total)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ItemUnit.entries.forEach { candidate ->
                            AssistChip(
                                onClick = { unit = candidate },
                                label = { Text(unitLabel(candidate)) },
                                enabled = true,
                            )
                        }
                    }
                    Text(
                        text = unitPriceLabel(unit.name) + ": " + money(unitPriceMinor, prefs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Button(
                        onClick = {
                            if (name.isNotBlank() && unitPriceMinor > 0L) {
                                onAdd(name.trim(), unit.name, quantity, totalMinor, unitPriceMinor)
                                name = ""
                                quantityText = ""
                                totalText = ""
                            }
                        },
                        enabled = name.isNotBlank() && unitPriceMinor > 0L,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.unit_price_save_action))
                    }
                }
            }

            HorizontalDivider()

            if (grouped.isEmpty()) {
                Text(
                    text = stringResource(R.string.unit_price_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                )
            } else {
                grouped.forEach { (_, entries) ->
                    val newest = entries.first()
                    val comparison = remember(entries) {
                        UnitPriceCalculator.compare(
                            entries.map { PricePoint(it.unitPriceMinor, it.recordedAt) },
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = newest.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = money(newest.unitPriceMinor, prefs) + " " + unitPriceLabel(newest.unit),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            comparison?.let { cmp ->
                                Text(
                                    text = changeLabel(cmp, prefs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when (cmp.direction) {
                                        PriceDirection.UP -> MaterialTheme.colorScheme.error
                                        PriceDirection.DOWN -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.unit_price_last,
                                    formatDate(newest.recordedAt),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                entries.take(3).forEach { entry ->
                                    Text(
                                        text = money(entry.unitPriceMinor, prefs),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDelete(newest.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun unitLabel(unit: ItemUnit): String = when (unit) {
    ItemUnit.KG -> stringResource(R.string.unit_kg)
    ItemUnit.GRAM -> stringResource(R.string.unit_gram)
    ItemUnit.LITRE -> stringResource(R.string.unit_litre)
    ItemUnit.ML -> stringResource(R.string.unit_ml)
    ItemUnit.PIECE -> stringResource(R.string.unit_piece)
}

@Composable
private fun unitPriceLabel(unitName: String): String = when (unitName) {
    ItemUnit.KG.name, ItemUnit.GRAM.name -> stringResource(R.string.unit_price_per_kg)
    ItemUnit.LITRE.name, ItemUnit.ML.name -> stringResource(R.string.unit_price_per_litre)
    else -> stringResource(R.string.unit_price_per_piece)
}

@Composable
private fun changeLabel(comparison: PriceComparison, prefs: UserPreferences): String = when (comparison.direction) {
    PriceDirection.FIRST_TIME -> stringResource(R.string.unit_price_first)
    PriceDirection.SAME -> stringResource(R.string.unit_price_same)
    PriceDirection.UP -> stringResource(
        R.string.unit_price_up,
        NumberFormatter.formatDouble(comparison.changePercent, decimals = 0, useArabicDigits = prefs.useArabicDigits),
    )
    PriceDirection.DOWN -> stringResource(
        R.string.unit_price_down,
        NumberFormatter.formatDouble(comparison.changePercent, decimals = 0, useArabicDigits = prefs.useArabicDigits),
    )
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestamp))

@Composable
private fun money(amountMinor: Long, prefs: UserPreferences): String =
    NumberFormatter.formatMinorAmount(amountMinor, "EGP", prefs.useArabicDigits)
