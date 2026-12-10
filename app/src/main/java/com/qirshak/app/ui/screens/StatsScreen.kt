package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.components.CategoryIconMapper
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.Instant
import java.time.ZoneId

enum class StatsPeriodFilter(val label: String) {
    THIS_FISCAL("الشهر الحالي"),
    PREV_FISCAL("الشهر السابق"),
    LAST_7_DAYS("آخر ٧ أيام"),
    ALL_TIME("الكل"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onBack: () -> Unit,
) {
    var periodFilter by remember { mutableStateOf(StatsPeriodFilter.THIS_FISCAL) }
    var accountFilter by remember { mutableStateOf<Long?>(null) }
    var categoryFilter by remember { mutableStateOf<Long?>(null) }
    var sourceFilter by remember { mutableStateOf<TransactionSource?>(null) }

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val rates = remember(prefs) { prefs.ratesMap() }
    val currPeriod = remember(prefs.fiscalMonthStartDay) {
        FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
    }
    val prevPeriod = remember(prefs.fiscalMonthStartDay) {
        FiscalDateUtils.previousFiscalPeriod(prefs.fiscalMonthStartDay)
    }

    val filteredExpenses = remember(
        transactions, periodFilter, accountFilter, categoryFilter, sourceFilter, currPeriod, prevPeriod
    ) {
        val now = System.currentTimeMillis()
        val sevenDaysAgo = now - 7L * 24 * 60 * 60 * 1000L
        transactions.filter { tx ->
            if (tx.type != TransactionType.EXPENSE) return@filter false
            if (accountFilter != null && tx.accountId != accountFilter) return@filter false
            if (categoryFilter != null && tx.categoryId != categoryFilter) return@filter false
            if (sourceFilter != null && tx.source != sourceFilter) return@filter false
            when (periodFilter) {
                StatsPeriodFilter.THIS_FISCAL -> tx.timestamp in currPeriod.startMillis..currPeriod.endMillis
                StatsPeriodFilter.PREV_FISCAL -> tx.timestamp in prevPeriod.startMillis..prevPeriod.endMillis
                StatsPeriodFilter.LAST_7_DAYS -> tx.timestamp >= sevenDaysAgo
                StatsPeriodFilter.ALL_TIME -> true
            }
        }
    }

    val totalEgp = remember(filteredExpenses, rates) {
        filteredExpenses.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
    }

    val currMonthTotal = remember(transactions, currPeriod, rates) {
        transactions
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in currPeriod.startMillis..currPeriod.endMillis }
            .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
    }
    val prevMonthTotal = remember(transactions, prevPeriod, rates) {
        transactions
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in prevPeriod.startMillis..prevPeriod.endMillis }
            .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
    }

    val categorySlices = remember(filteredExpenses, catMap, rates) {
        filteredExpenses
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val sum = txs.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
                val cat = catMap[catId]
                Triple(
                    cat?.name ?: "أخرى",
                    CategoryIconMapper.colorFor(cat?.colorHex.orEmpty()),
                    sum,
                )
            }
            .sortedByDescending { it.third }
    }

    val dailyTotals = remember(filteredExpenses, rates) {
        filteredExpenses
            .groupBy {
                Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            }
            .entries
            .sortedBy { it.key }
            .takeLast(14)
            .map { (date, list) ->
                val sum = list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
                date.dayOfMonth to sum
            }
    }

    val topMerchants = remember(filteredExpenses, rates) {
        filteredExpenses
            .groupBy { it.merchant.ifBlank { "غير محدد" } }
            .mapValues { (_, list) ->
                list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
            }
            .entries
            .sortedByDescending { it.value }
            .take(10)
    }

    val daysCount = when (periodFilter) {
        StatsPeriodFilter.THIS_FISCAL -> currPeriod.daysElapsed
        StatsPeriodFilter.PREV_FISCAL -> prevPeriod.totalDays
        StatsPeriodFilter.LAST_7_DAYS -> 7
        StatsPeriodFilter.ALL_TIME -> dailyTotals.size.coerceAtLeast(1)
    }.coerceAtLeast(1)
    val dailyAverage = totalEgp / daysCount
    val qirshakColors = LocalQirshakColors.current

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_stats)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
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
                // Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StatsPeriodFilter.entries) { pf ->
                                FilterChip(
                                    selected = periodFilter == pf,
                                    onClick = { periodFilter = pf },
                                    label = { Text(pf.label) },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = accountFilter == null,
                                    onClick = { accountFilter = null },
                                    label = { Text("كل الحسابات") },
                                )
                            }
                            items(accounts, key = { it.id }) { acc ->
                                FilterChip(
                                    selected = accountFilter == acc.id,
                                    onClick = { accountFilter = if (accountFilter == acc.id) null else acc.id },
                                    label = { Text(acc.name) },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = sourceFilter == null,
                                    onClick = { sourceFilter = null },
                                    label = { Text("كل المصادر") },
                                )
                            }
                            items(TransactionSource.entries) { src ->
                                FilterChip(
                                    selected = sourceFilter == src,
                                    onClick = { sourceFilter = if (sourceFilter == src) null else src },
                                    label = { Text(CategoryIconMapper.sourceLabel(src)) },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = categoryFilter == null,
                                    onClick = { categoryFilter = null },
                                    label = { Text("كل التصنيفات") },
                                )
                            }
                            items(categories.filter { it.type == TransactionType.EXPENSE }, key = { it.id }) { cat ->
                                FilterChip(
                                    selected = categoryFilter == cat.id,
                                    onClick = { categoryFilter = if (categoryFilter == cat.id) null else cat.id },
                                    label = { Text(cat.name) },
                                )
                            }
                        }
                    }
                }

                // Summary & Month-over-Month Comparison
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("متوسط الصرف اليومي", style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = NumberFormatter.formatMinorAmount(dailyAverage, "EGP", prefs.useArabicDigits),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("مقارنة بالشهر السابق", style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                val diffPct = if (prevMonthTotal > 0L) {
                                    ((currMonthTotal - prevMonthTotal) * 100.0) / prevMonthTotal
                                } else 0.0
                                val label = if (prevMonthTotal == 0L) "—"
                                else "${if (diffPct >= 0) "+" else ""}${NumberFormatter.formatPercent(diffPct, prefs.useArabicDigits)}"
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diffPct > 0) qirshakColors.expense else qirshakColors.income,
                                )
                            }
                        }
                    }
                }

                if (filteredExpenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "مفيش بيانات للفترة دي",
                            subtitle = "سجّل مصاريف أو غيّر الفلتر لعرض الرسومات البيانية.",
                        )
                    }
                } else {
                    // Pie Chart by Category
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "توزيع التصنيفات",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    CategoryDonutChart(
                                        slices = categorySlices,
                                        total = totalEgp.coerceAtLeast(1L),
                                        modifier = Modifier.size(140.dp),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        categorySlices.take(6).forEach { (name, color, amount) ->
                                            val pct = (amount * 100.0) / totalEgp.coerceAtLeast(1L)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(color),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "$name (${NumberFormatter.formatPercent(pct, prefs.useArabicDigits)})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Daily Bar Chart
                    if (dailyTotals.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "الصرف اليومي (آخر ${NumberFormatter.formatInt(dailyTotals.size, prefs.useArabicDigits)} أيام نشطة)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    DailyBarChart(
                                        bars = dailyTotals,
                                        barColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Top 10 Merchants
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "أعلى ١٠ تجار",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                topMerchants.forEachIndexed { idx, entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${NumberFormatter.formatInt(idx + 1, prefs.useArabicDigits)}. ${entry.key}",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Text(
                                            text = NumberFormatter.formatMinorAmount(entry.value, "EGP", prefs.useArabicDigits),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    slices: List<Triple<String, Color, Long>>,
    total: Long,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        var startAngle = -90f
        val strokeWidth = size.minDimension * 0.24f
        slices.forEach { (_, color, amount) ->
            val sweep = (amount.toFloat() / total.toFloat()) * 360f
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                useCenter = false,
                style = Stroke(width = strokeWidth),
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun DailyBarChart(
    bars: List<Pair<Int, Long>>,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val maxVal = bars.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
        val slotWidth = size.width / bars.size.coerceAtLeast(1)
        val barWidth = (slotWidth * 0.6f).coerceAtMost(32f)
        bars.forEachIndexed { idx, (_, amount) ->
            val h = (amount.toFloat() / maxVal.toFloat()) * (size.height - 12f)
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, size.height - h),
                size = Size(barWidth, h.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}
