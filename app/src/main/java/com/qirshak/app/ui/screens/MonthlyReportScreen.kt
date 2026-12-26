package com.qirshak.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.qirshak.app.R
import com.qirshak.app.core.util.MonthlyReportRenderer
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.monthlyreport.CategorySpend
import com.qirshak.app.domain.monthlyreport.DatedSpend
import com.qirshak.app.domain.monthlyreport.MonthlyReportCalculator
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.background
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.DashPrimaryButton
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSectionHeader
import com.qirshak.app.ui.components.DashCategoryRow
import com.qirshak.app.ui.components.HeroSlab
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.dashMoney
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.core.util.NumberFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    prefs: UserPreferences,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var monthOffset by remember { mutableStateOf(0) }
    val isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()

    val target = remember(monthOffset) { YearMonth.now().plusMonths(monthOffset.toLong()) }
    val zone = remember { ZoneId.systemDefault() }
    val startMillis = remember(target) { MonthlyReportCalculator.monthStartMillis(target.year, target.monthValue, zone) }
    val endMillis = remember(target) { MonthlyReportCalculator.monthEndMillis(target.year, target.monthValue, zone) }
    val previousStart = remember(target) {
        MonthlyReportCalculator.monthStartMillis(target.minusMonths(1).year, target.minusMonths(1).monthValue, zone)
    }

    val monthTx = remember(transactions, startMillis, endMillis) {
        transactions.filter { it.timestamp in startMillis until endMillis }
    }
    val catNames = remember(categories) { categories.associate { it.id to it.name } }

    val categorySpends = remember(monthTx, catNames) {
        monthTx.filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (categoryId, txs) ->
                CategorySpend(
                    categoryId = categoryId,
                    name = catNames[categoryId] ?: "",
                    amountMinor = txs.sumOf { it.amount },
                )
            }
    }

    val data = remember(monthTx, catNames, budgets, target) {
        val spends = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .map {
                DatedSpend(
                    dayOfMonth = Instant.ofEpochMilli(it.timestamp).atZone(zone).dayOfMonth,
                    amountMinor = it.amount,
                )
            }
        val income = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val limit = budgets.filter { it.categoryId == null }.sumOf { it.monthlyLimit }
            .takeIf { it > 0L }
        val previousTotal = transactions
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.timestamp in previousStart until startMillis
            }
            .sumOf { it.amount }
        MonthlyReportCalculator.calculate(
            year = target.year,
            month = target.monthValue,
            spends = spends,
            categorySpends = categorySpends,
            incomeMinor = income,
            budgetLimitMinor = limit,
            previousMonthSpentMinor = previousTotal,
            today = LocalDate.now(),
            monthLabel = target.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("ar"))),
            monthLabelEn = target.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
        )
    }

    val bitmap = remember(data, prefs.useArabicDigits, categorySpends, isArabic) {
        MonthlyReportRenderer.render(
            data = data,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isArabic,
            categorySpends = categorySpends,
        )
    }

    val dash = LocalDashColors.current
    val monthLength = target.lengthOfMonth()
    val daysLeft = (monthLength - data.elapsedDays).coerceAtLeast(0)
    val ratio = data.budgetLimitMinor?.takeIf { it > 0L }?.let {
        data.totalSpentMinor.toFloat() / it.toFloat()
    } ?: 0f
    val sortedCats = remember(categorySpends) { categorySpends.sortedByDescending { it.amountMinor } }
    val maxCat = sortedCats.firstOrNull()?.amountMinor ?: 0L
    val avgPerDay = if (data.elapsedDays > 0) data.totalSpentMinor / data.elapsedDays else 0L
    val change = data.changePercentVsPrevious
    val changeText = "\u2066" + (if (change >= 0) "+" else "") +
        String.format(Locale.US, "%.1f", change) + "%\u2069"
    val monthTitle = if (isArabic) data.monthLabel else data.monthLabelEn

    fun shareReport() {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "qirshak-report-${data.year}-${data.month}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.month_report_share_chooser)),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(dash.bg)
            .verticalScroll(rememberScrollState())
            .testTag("month_report_screen"),
    ) {
        DashHeader(
            wordmark = stringResource(R.string.month_report_title),
            date = monthTitle,
        ) {
            IconButton(
                onClick = { monthOffset -= 1 },
                modifier = Modifier.testTag("month_report_prev_btn"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.month_report_prev),
                    tint = dash.ink3,
                )
            }
            IconButton(
                onClick = { if (monthOffset < 0) monthOffset += 1 },
                enabled = monthOffset < 0,
                modifier = Modifier.testTag("month_report_next_btn"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.month_report_next),
                    tint = dash.ink3,
                )
            }
        }

        HeroSlab(
            label = stringResource(R.string.dash_report_hero, monthTitle),
            amount = dashMoney(data.totalSpentMinor),
            ratio = ratio,
            metaStartLabel = stringResource(R.string.dash_from),
            metaStartValue = data.budgetLimitMinor?.let { dashMoney(it) } ?: "—",
            metaEndLabel = stringResource(R.string.dash_days_left),
            metaEndValue = NumberFormatter.formatInt(daysLeft, prefs.useArabicDigits),
            compact = true,
        )

        ReadoutGrid(
            cells = listOf(
                DashCell(
                    label = stringResource(R.string.dash_avg_day),
                    value = dashMoney(avgPerDay),
                ),
                DashCell(
                    label = stringResource(R.string.dash_biggest_cat),
                    value = data.biggestCategory?.let { dashMoney(it.amountMinor) } ?: "—",
                    meta = data.biggestCategory?.name,
                ),
                DashCell(
                    label = stringResource(R.string.dash_vs_prev),
                    value = changeText,
                ),
                DashCell(
                    label = stringResource(R.string.dash_no_spend_days),
                    value = NumberFormatter.formatInt(data.noSpendDays, prefs.useArabicDigits),
                ),
            )
        )

        if (data.totalSpentMinor <= 0L) {
            DashNote(text = stringResource(R.string.month_report_empty))
        } else {
            DashSectionHeader(
                title = stringResource(R.string.dash_categories),
                action = stringResource(R.string.dash_categories_count, sortedCats.size),
            )
            sortedCats.forEach { cat ->
                DashCategoryRow(
                    label = cat.name,
                    amount = dashMoney(cat.amountMinor),
                    pct = String.format(
                        Locale.US,
                        "%d%%",
                        if (data.totalSpentMinor > 0L) (cat.amountMinor * 100 / data.totalSpentMinor).toInt() else 0,
                    ),
                    ratio = if (maxCat > 0L) cat.amountMinor.toFloat() / maxCat.toFloat() else 0f,
                )
            }
            DashRule()
        }

        DashNote(text = stringResource(R.string.dash_report_note))

        DashPrimaryButton(
            text = stringResource(R.string.dash_share_report),
            onClick = { shareReport() },
            modifier = Modifier.testTag("month_report_share_btn"),
        )
        Spacer(Modifier.height(24.dp))
    }
}
