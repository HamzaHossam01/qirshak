package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.preferences.GoldHistoryPoint
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.viewmodel.GoldScreenUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoldScreen(
    state: GoldScreenUiState,
    isSyncing: Boolean,
    syncMessage: String?,
    onRefresh: () -> Unit,
    onUpdatePremium: (Double) -> Unit,
    onSetManual24: (Double?) -> Unit,
    onAddHolding: (karat: Int, grams: Double, buyPricePerGram: Double, note: String) -> Unit,
    onDeleteHolding: (GoldHoldingEntity) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }

    var showAddHolding by remember { mutableStateOf(false) }
    var premiumInput by remember(state.premiumPercent) {
        mutableStateOf(
            if (state.premiumPercent == 0.0) "0" else state.premiumPercent.toString()
        )
    }
    var manualInput by remember(state.isManualOverride, state.basePrice24Egp) {
        mutableStateOf(
            if (state.isManualOverride) state.basePrice24Egp.toInt().toString() else ""
        )
    }
    val qirshakColors = LocalQirshakColors.current

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_gold)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("gold_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("gold_refresh_btn"),
                    ) {
                        if (isSyncing) CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp))
                        else Icon(Icons.Filled.Refresh, contentDescription = "تحديث السعر")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Global Disclaimer
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Row(modifier = Modifier.padding(12.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.gold_global_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (syncMessage != null) {
                    item {
                        Text(
                            text = syncMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Prices Grid
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "أسعار الجرام (بالجنيه)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                val updatedLabel = if (state.lastFetchedAt > 0L) {
                                    "${stringResource(R.string.gold_last_updated)} ${FiscalDateUtils.formatArabicDate(state.lastFetchedAt, state.useArabicDigits)}"
                                } else {
                                    "${stringResource(R.string.gold_last_updated)} غير متاح"
                                }
                                Text(
                                    text = updatedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GoldKaratBox("عيار ٢٤", state.effective24Egp, state.useArabicDigits, Modifier.weight(1f))
                                GoldKaratBox("عيار ٢١", state.effective21Egp, state.useArabicDigits, Modifier.weight(1f))
                                GoldKaratBox("عيار ١٨", state.effective18Egp, state.useArabicDigits, Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.gold_pound),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = NumberFormatter.formatMajorAmount(state.goldPoundEgp, "EGP", state.useArabicDigits),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qirshakColors.gold,
                                )
                            }
                        }
                    }
                }

                // Market Premium & Manual Price Override
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = premiumInput,
                                    onValueChange = { premiumInput = it },
                                    label = { Text(stringResource(R.string.gold_market_premium)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = {
                                    val pct = NumberFormatter.normalizeToLatinDigits(premiumInput).toDoubleOrNull() ?: 0.0
                                    onUpdatePremium(pct)
                                }) {
                                    Text(stringResource(R.string.apply))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = manualInput,
                                    onValueChange = { manualInput = it },
                                    label = { Text(stringResource(R.string.gold_manual_override)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(onClick = {
                                    val v = NumberFormatter.normalizeToLatinDigits(manualInput).toDoubleOrNull()
                                    onSetManual24(v)
                                }) {
                                    Text(if (manualInput.isBlank()) "تلقائي" else "تثبيت")
                                }
                            }
                        }
                    }
                }

                // Gold History Line Chart
                if (state.historyPoints.size >= 2) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "تاريخ سعر عيار ٢٤",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                GoldLineChart(
                                    points = state.historyPoints,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp),
                                )
                            }
                        }
                    }
                }

                // My Gold Holdings Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.gold_holdings_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            val diff = state.totalHoldingsValueEgp - state.totalHoldingsCostEgp
                            if (state.holdings.isNotEmpty()) {
                                Text(
                                    text = "القيمة الحالية: ${NumberFormatter.formatMajorAmount(state.totalHoldingsValueEgp, "EGP", state.useArabicDigits)} " +
                                        "(${if (diff >= 0) "+" else ""}${NumberFormatter.formatMajorAmount(diff, "EGP", state.useArabicDigits)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (diff >= 0) qirshakColors.income else qirshakColors.expense,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Button(
                            onClick = { showAddHolding = true },
                            modifier = Modifier.testTag("add_gold_holding_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة")
                        }
                    }
                }

                items(state.holdings, key = { it.id }) { holding ->
                    val currentGram = when (holding.karat) {
                        24 -> state.effective24Egp
                        21 -> state.effective21Egp
                        else -> state.effective18Egp
                    }
                    val cost = holding.grams * holding.buyPricePerGram
                    val current = holding.grams * currentGram
                    val profit = current - cost
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${NumberFormatter.toDisplayDigits(holding.grams.toString(), state.useArabicDigits)} جم عيار ${NumberFormatter.formatInt(holding.karat, state.useArabicDigits)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "سعر الشراء: ${NumberFormatter.formatMajorAmount(holding.buyPricePerGram, "EGP", state.useArabicDigits)}/جم" +
                                        if (holding.note.isNotBlank()) " • ${holding.note}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (currentGram > 0.0) {
                                    Text(
                                        text = "الربح/الخسارة: ${if (profit >= 0) "+" else ""}${NumberFormatter.formatMajorAmount(profit, "EGP", state.useArabicDigits)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (profit >= 0) qirshakColors.income else qirshakColors.expense,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteHolding(holding) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHolding) {
        var karat by remember { mutableIntStateOf(21) }
        var gramsStr by remember { mutableStateOf("") }
        var buyPriceStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddHolding = false },
            title = { Text(stringResource(R.string.add_gold_holding)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24, 21, 18).forEach { k ->
                            FilterChip(
                                selected = karat == k,
                                onClick = { karat = k },
                                label = { Text("عيار ${NumberFormatter.formatInt(k, state.useArabicDigits)}") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = gramsStr,
                        onValueChange = { gramsStr = it },
                        label = { Text("الوزن بالجرام") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = buyPriceStr,
                        onValueChange = { buyPriceStr = it },
                        label = { Text("سعر الشراء للجرام (ج.م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة (سبيكة، خاتم...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val g = NumberFormatter.normalizeToLatinDigits(gramsStr).toDoubleOrNull() ?: 0.0
                    val p = NumberFormatter.normalizeToLatinDigits(buyPriceStr).toDoubleOrNull() ?: 0.0
                    if (g > 0.0 && p > 0.0) {
                        onAddHolding(karat, g, p, note)
                        showAddHolding = false
                    }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddHolding = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun GoldKaratBox(
    label: String,
    priceEgp: Double,
    useArabicDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val qirshakColors = LocalQirshakColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (priceEgp > 0.0) NumberFormatter.formatMajorAmount(priceEgp, "EGP", useArabicDigits) else "—",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = qirshakColors.gold,
            )
        }
    }
}

@Composable
private fun GoldLineChart(
    points: List<GoldHistoryPoint>,
    modifier: Modifier = Modifier,
) {
    val lineColor = LocalQirshakColors.current.gold
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOf { it.price24Egp }
        val maxVal = points.maxOf { it.price24Egp }
        val range = (maxVal - minVal).coerceAtLeast(1.0)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        points.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = size.height - (((pt.price24Egp - minVal) / range).toFloat() * (size.height - 16f) + 8f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = lineColor, radius = 5f, center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
    }
}
