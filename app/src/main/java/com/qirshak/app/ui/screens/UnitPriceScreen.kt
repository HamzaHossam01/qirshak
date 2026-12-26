package com.qirshak.app.ui.screens

import com.qirshak.app.core.util.DateText
import com.qirshak.app.core.util.egpText
import com.qirshak.app.ui.components.DashTopAppBar
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.qirshak.app.ui.components.ConfirmDeleteDialog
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
import com.qirshak.app.domain.unitprice.ReceiptLineItem
import com.qirshak.app.data.ocr.TesseractArabicReader
import com.qirshak.app.domain.unitprice.ReceiptLineItemParser
import com.qirshak.app.domain.unitprice.UnitPriceCalculator
import java.util.Locale
import kotlinx.coroutines.launch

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

    val context = LocalContext.current
    val tesseractReader = remember { TesseractArabicReader(context) }
    val scope = rememberCoroutineScope()
    var isReadingReceipt by remember { mutableStateOf(false) }
    var receiptItems by remember { mutableStateOf<List<ReceiptLineItem>>(emptyList()) }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var showReceiptDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ItemPriceEntity?>(null) }

    fun prefillFrom(item: ReceiptLineItem) {
        name = item.name.orEmpty()
        quantityText = item.quantity?.let { formatQuantity(it) }.orEmpty()
        totalText = item.lineTotalMinor?.let { formatMinorPlain(it) }.orEmpty()
        unit = unitFromHint(item.unitHint)
        showReceiptDialog = false
    }

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = decodeReceiptBitmap(context, uri)
        if (bitmap == null) {
            receiptError = context.getString(R.string.unit_price_receipt_open_failed)
            receiptItems = emptyList()
            showReceiptDialog = true
            return@rememberLauncherForActivityResult
        }
        isReadingReceipt = true
        receiptError = null
        scope.launch {
            val text = tesseractReader.read(bitmap)
            isReadingReceipt = false
            if (text == null) {
                receiptItems = emptyList()
                receiptError = context.getString(R.string.unit_price_receipt_failed)
            } else {
                val items = ReceiptLineItemParser.parse(text)
                receiptItems = items
                receiptError = if (items.isEmpty()) context.getString(R.string.unit_price_receipt_nothing) else null
            }
            showReceiptDialog = true
        }
    }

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
            DashTopAppBar(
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
                    OutlinedButton(
                        onClick = {
                            receiptPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isReadingReceipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unit_price_receipt_btn"),
                    ) {
                        if (isReadingReceipt) {
                            CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.unit_price_receipt_btn))
                    }
                    Text(
                        text = stringResource(R.string.unit_price_receipt_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                IconButton(
                                    onClick = { deleteTarget = newest },
                                    modifier = Modifier.testTag("unit_price_delete_btn"),
                                ) {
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


    if (showReceiptDialog) {
        AlertDialog(
            onDismissRequest = { showReceiptDialog = false },
            title = { Text(stringResource(R.string.unit_price_receipt_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.unit_price_receipt_explain),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val error = receiptError
                    if (error != null) {
                        Text(text = error, style = MaterialTheme.typography.bodyMedium)
                    }
                    receiptItems.forEach { item ->
                        OutlinedButton(
                            onClick = { prefillFrom(item) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = item.name ?: stringResource(R.string.unit_price_receipt_unreadable),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val qty = item.quantity?.let { formatQuantity(it) }
                                val total = item.lineTotalMinor?.let { money(it, prefs) }
                                Text(
                                    text = listOfNotNull(qty, total).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReceiptDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_named_title, target.displayName),
            message = stringResource(R.string.confirm_delete_message),
            confirmTag = "unit_price_delete_confirm_btn",
            onConfirm = {
                onDelete(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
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

private fun formatDate(timestamp: Long): String = DateText.dayMonthYear(timestamp)

@Composable
private fun money(amountMinor: Long, prefs: UserPreferences): String = egpText(amountMinor, prefs)

private fun formatQuantity(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(Locale.US, "%.2f", value)

private fun formatMinorPlain(minor: Long): String = String.format(Locale.US, "%.2f", minor / 100.0)

private fun unitFromHint(hint: String?): ItemUnit = when (hint?.lowercase()) {
    null -> ItemUnit.KG
    "كجم", "كيلو", "كيلوجرام", "kg", "kgs" -> ItemUnit.KG
    "جم", "جرام", "g", "gr", "gram", "grams" -> ItemUnit.GRAM
    "لتر", "l", "lt", "ltr", "liter", "litre" -> ItemUnit.LITRE
    "مللي", "مل", "ml" -> ItemUnit.ML
    else -> ItemUnit.PIECE
}

private fun decodeReceiptBitmap(context: android.content.Context, uri: Uri): Bitmap? = try {
    val stream = context.contentResolver.openInputStream(uri)
    val original = stream?.let { BitmapFactory.decodeStream(it) }
    stream?.close()
    original?.let {
        val maxSide = 1600
        val scale = maxSide.toFloat() / maxOf(it.width, it.height)
        if (scale < 1f) {
            Bitmap.createScaledBitmap(it, (it.width * scale).toInt(), (it.height * scale).toInt(), true)
        } else {
            it
        }
    }
} catch (e: Exception) {
    // صورة تالفة أو مش مدعومة: الشاشة بتكمل من غير صورة بدل ما تقفل،
    // والمستخدم بيكتب السعر والكمية بإيده.
    null
}
