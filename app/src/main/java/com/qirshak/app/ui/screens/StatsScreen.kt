package com.qirshak.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import androidx.compose.ui.platform.LocalConfiguration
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
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashCategoryRow
import com.qirshak.app.ui.components.DashChip
import com.qirshak.app.ui.components.DashListRow
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSectionHeader
import com.qirshak.app.ui.components.DashTopAppBar
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.dashMoney
import com.qirshak.app.ui.theme.LocalDashColors
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

enum class StatsPeriodFilter(@StringRes val labelRes: Int) {
    THIS_FISCAL(R.string.stats_period_this_month),
    PREV_FISCAL(R.string.stats_period_prev_month),
    LAST_7_DAYS(R.string.stats_period_last_7_days),
    ALL_TIME(R.string.stats_period_all),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onBack: () -> Unit,
    forecast: com.qirshak.app.domain.forecast.ForecastResult =
        com.qirshak.app.domain.forecast.ForecastResult.InsufficientData(0),
    weeklySummary: com.qirshak.app.domain.summary.WeeklySummaryResult =
        com.qirshak.app.domain.summary.WeeklySummaryGenerator.generate(emptyList(), emptyList()),
    dailyRule: com.qirshak.app.domain.dailyrule.DailyRuleResult? = null,
    burnRate: com.qirshak.app.domain.burnrate.BurnRateResult? = null,
    onOpenBurnRate: () -> Unit = {},
    onOpenWeekly: () -> Unit = {},
    onOpenDailyRule: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var periodFilter by remember { mutableStateOf(StatsPeriodFilter.THIS_FISCAL) }
    var accountFilter by remember { mutableStateOf<Long?>(null) }
    var categoryFilter by remember { mutableStateOf<Long?>(null) }
    var sourceFilter by remember { mutableStateOf<TransactionSource?>(null) }

    val configuration = LocalConfiguration.current
    val categoryLabels = remember(categories, configuration, context) {
        categories.associate { it.id to LocaleController.localizedCategoryName(it, context) }
    }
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

    val statsOtherLabel = stringResource(R.string.stats_other)
    val statsUnspecifiedLabel = stringResource(R.string.stats_unspecified)
    // name + amount per category, biggest first; the bar length is the share of the biggest category
    val categorySlices = remember(filteredExpenses, categoryLabels, rates, statsOtherLabel) {
        filteredExpenses
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val sum = txs.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
                (categoryLabels[catId] ?: statsOtherLabel) to sum
            }
            .sortedByDescending { it.second }
    }
    val biggestCategory = categorySlices.firstOrNull()?.second ?: 0L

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
            .groupBy { it.merchant.ifBlank { statsUnspecifiedLabel } }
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
    val change = if (prevMonthTotal > 0L) {
        ((currMonthTotal - prevMonthTotal) * 100.0) / prevMonthTotal
    } else {
        0.0
    }
    val changeText = if (prevMonthTotal <= 0L) {
        "—"
    } else {
        "\u2066" + (if (change >= 0) "+" else "") + String.format(Locale.US, "%.1f", change) + "%\u2069"
    }
    val dash = LocalDashColors.current

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_stats)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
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
                contentPadding = PaddingValues(bottom = 104.dp),
            ) {
                // انتقلت هنا من الرئيسية: «مرتبك هيخلص يوم كام؟» و«ملخص الأسبوع».
                item {
                    Column(Modifier.padding(top = 8.dp)) {
                        ForecastCard(
                            forecast = forecast,
                            burnRate = burnRate,
                            useArabicDigits = prefs.useArabicDigits,
                            isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                            onOpenBurnRate = onOpenBurnRate,
                        )
                        if (dailyRule != null) {
                            Spacer(Modifier.height(12.dp))
                            HomeWeekCard(
                                summary = weeklySummary,
                                result = dailyRule,
                                useArabicDigits = prefs.useArabicDigits,
                                isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                                onOpenWeekly = onOpenWeekly,
                                onOpenDailyRule = onOpenDailyRule,
                            )
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StatsPeriodFilter.entries) { pf ->
                                DashChip(
                                    text = stringResource(pf.labelRes),
                                    selected = periodFilter == pf,
                                    onClick = { periodFilter = pf },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                DashChip(
                                    text = stringResource(R.string.stats_all_accounts),
                                    selected = accountFilter == null,
                                    onClick = { accountFilter = null },
                                )
                            }
                            items(accounts, key = { it.id }) { acc ->
                                DashChip(
                                    text = acc.name,
                                    selected = accountFilter == acc.id,
                                    onClick = { accountFilter = if (accountFilter == acc.id) null else acc.id },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                DashChip(
                                    text = stringResource(R.string.stats_all_sources),
                                    selected = sourceFilter == null,
                                    onClick = { sourceFilter = null },
                                )
                            }
                            items(TransactionSource.entries) { src ->
                                DashChip(
                                    text = CategoryIconMapper.sourceLabel(src, context),
                                    selected = sourceFilter == src,
                                    onClick = { sourceFilter = if (sourceFilter == src) null else src },
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                DashChip(
                                    text = stringResource(R.string.label_all_categories),
                                    selected = categoryFilter == null,
                                    onClick = { categoryFilter = null },
                                )
                            }
                            items(categories.filter { it.type == TransactionType.EXPENSE }, key = { it.id }) { cat ->
                                DashChip(
                                    text = categoryLabels[cat.id] ?: statsOtherLabel,
                                    selected = categoryFilter == cat.id,
                                    onClick = { categoryFilter = if (categoryFilter == cat.id) null else cat.id },
                                )
                            }
                        }
                    }
                }

                item {
                    ReadoutGrid(
                        cells = listOf(
                            DashCell(
                                label = stringResource(R.string.dash_avg_day),
                                value = dashMoney(dailyAverage),
                            ),
                            DashCell(
                                label = stringResource(R.string.dash_vs_prev),
                                value = changeText,
                            ),
                        )
                    )
                }

                if (filteredExpenses.isEmpty()) {
                    item {
                        DashNote(text = stringResource(R.string.stats_empty))
                    }
                } else {
                    item {
                        DashSectionHeader(
                            title = stringResource(R.string.dash_categories),
                            action = stringResource(R.string.dash_categories_count, categorySlices.size),
                        )
                    }
                    item {
                        Column {
                            DashRule()
                            categorySlices.take(8).forEach { (name, amount) ->
                                DashCategoryRow(
                                    label = name,
                                    amount = dashMoney(amount),
                                    pct = String.format(
                                        Locale.US,
                                        "%d%%",
                                        if (totalEgp > 0L) (amount * 100 / totalEgp).toInt() else 0,
                                    ),
                                    ratio = if (biggestCategory > 0L) amount.toFloat() / biggestCategory.toFloat() else 0f,
                                )
                            }
                            DashRule()
                        }
                    }

                    if (dailyTotals.isNotEmpty()) {
                        item {
                            DashSectionHeader(
                                title = stringResource(R.string.stats_daily_spend),
                                action = stringResource(R.string.stats_days_count, NumberFormatter.formatInt(dailyTotals.size, prefs.useArabicDigits)),
                            )
                        }
                        item {
                            Column {
                                DashRule()
                                DailyBarChart(
                                    bars = dailyTotals,
                                    barColor = dash.accent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .height(120.dp),
                                )
                                DashRule()
                            }
                        }
                    }

                    item {
                        DashSectionHeader(title = stringResource(R.string.stats_top_merchants))
                    }
                    items(topMerchants, key = { it.key }) { entry ->
                        DashListRow(
                            title = entry.key,
                            amount = dashMoney(entry.value),
                        )
                    }
                    item {
                        if (topMerchants.isNotEmpty()) DashRule()
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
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
            val h = (amount.toFloat() / maxVal.toFloat()) * (size.height - 2f)
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, size.height - h),
                size = Size(barWidth, h.coerceAtLeast(3f)),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    }
}
