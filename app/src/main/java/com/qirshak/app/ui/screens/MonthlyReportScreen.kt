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
    val isArabic = Locale.getDefault().language.startsWith("ar")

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

    val data = remember(monthTx, catNames, budgets, target) {
        val spends = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .map {
                DatedSpend(
                    dayOfMonth = Instant.ofEpochMilli(it.timestamp).atZone(zone).dayOfMonth,
                    amountMinor = it.amount,
                )
            }
        val categorySpends = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (categoryId, txs) ->
                CategorySpend(
                    categoryId = categoryId,
                    name = catNames[categoryId] ?: "",
                    amountMinor = txs.sumOf { it.amount },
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

    val bitmap = remember(data, prefs.useArabicDigits) {
        MonthlyReportRenderer.render(data, prefs.useArabicDigits, isArabic)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.month_report_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { monthOffset -= 1 }) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.month_report_prev),
                    )
                }
                Text(
                    text = if (isArabic) data.monthLabel else data.monthLabelEn,
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(
                    onClick = { if (monthOffset < 0) monthOffset += 1 },
                    enabled = monthOffset < 0,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.month_report_next),
                    )
                }
            }
            if (data.totalSpentMinor <= 0L) {
                Text(stringResource(R.string.month_report_empty), style = MaterialTheme.typography.bodyMedium)
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1080f / 1350f),
            )
            Button(
                onClick = {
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
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.month_report_share))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
