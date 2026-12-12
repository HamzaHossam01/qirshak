package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.beforebuy.BeforeBuyCalculator
import com.qirshak.app.domain.beforebuy.BeforeBuyVerdict
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeforeBuyScreen(
    monthlyBudgetLimitMinor: Long,
    spentThisMonthMinor: Long,
    monthlyIncomeMinor: Long,
    dailyAllowanceMinor: Long,
    remainingDaysInMonth: Int,
    trackedGoal: SavingsGoalEntity?,
    prefs: UserPreferences,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onLogAsExpense: (amountMajor: String, merchantName: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val qirshakColors = LocalQirshakColors.current
    var priceText by remember { mutableStateOf("") }
    var itemNameText by remember { mutableStateOf("") }
    var customMonthlyIncomeText by remember { mutableStateOf("") }

    val parsedPriceMinor = remember(priceText) {
        NumberFormatter.parseAmountToMinor(priceText) ?: 0L
    }
    val effectiveIncomeMinor = remember(monthlyIncomeMinor, customMonthlyIncomeText) {
        val custom = NumberFormatter.parseAmountToMinor(customMonthlyIncomeText)
        if (monthlyIncomeMinor > 0L) monthlyIncomeMinor else (custom ?: 0L)
    }

    val result = remember(
        parsedPriceMinor,
        monthlyBudgetLimitMinor,
        spentThisMonthMinor,
        effectiveIncomeMinor,
        dailyAllowanceMinor,
        remainingDaysInMonth,
        trackedGoal,
        prefs.useArabicDigits,
        isArabicUi,
    ) {
        BeforeBuyCalculator.evaluate(
            priceMinor = parsedPriceMinor,
            monthlyBudgetLimitMinor = monthlyBudgetLimitMinor,
            spentThisMonthMinor = spentThisMonthMinor,
            monthlyIncomeMinor = effectiveIncomeMinor,
            dailyAllowanceMinor = dailyAllowanceMinor,
            remainingDaysInMonth = remainingDaysInMonth,
            trackedGoalTitle = trackedGoal?.title,
            trackedGoalMonthlySavingMinor = trackedGoal?.monthlyContributionMinor ?: 0L,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isArabicUi,
        )
    }

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)

    Scaffold(
        modifier = modifier.testTag("before_buy_screen"),
        topBar = {
            DashTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_before_buy),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("before_buy_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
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
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Input Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.before_buy_input_header),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }

                                    OutlinedTextField(
                                        value = priceText,
                                        onValueChange = { priceText = it },
                                        label = { Text(stringResource(R.string.before_buy_price_label)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("before_buy_price_input"),
                                    )

                                    val quickPrices = listOf(100, 250, 500, 1000, 2500)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        quickPrices.forEach { amt ->
                                            AssistChip(
                                                onClick = { priceText = amt.toString() },
                                                label = {
                                                    Text(
                                                        stringResource(R.string.before_quick_amount, NumberFormatter.formatInt(amt, prefs.useArabicDigits)),
                                                    )
                                                },
                                                modifier = Modifier.testTag("before_buy_quick_$amt"),
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = itemNameText,
                                        onValueChange = { itemNameText = it },
                                        label = { Text(stringResource(R.string.before_buy_item_label)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("before_buy_item_input"),
                                    )

                                    if (monthlyIncomeMinor <= 0L) {
                                        OutlinedTextField(
                                            value = customMonthlyIncomeText,
                                            onValueChange = { customMonthlyIncomeText = it },
                                            label = { Text(stringResource(R.string.before_buy_income_optional_label)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("before_buy_income_input"),
                                        )
                                    }
                                }
                            }
                        }

                        if (result.verdict == BeforeBuyVerdict.EMPTY) {
                            item {
                                EmptyStateCard(
                                    title = stringResource(R.string.before_buy_empty_title),
                                    subtitle = stringResource(R.string.before_buy_empty_desc),
                                )
                            }
                        } else {
                            // Verdict Hero Card
                            item {
                                val (verdictBg, verdictFg, verdictIcon) = when (result.verdict) {
                                    BeforeBuyVerdict.SAFE -> Triple(
                                        qirshakColors.income.copy(alpha = 0.14f),
                                        qirshakColors.income,
                                        Icons.Default.CheckCircle,
                                    )
                                    BeforeBuyVerdict.THINK_TWICE -> Triple(
                                        qirshakColors.warning.copy(alpha = 0.16f),
                                        qirshakColors.warning,
                                        Icons.Default.HourglassBottom,
                                    )
                                    BeforeBuyVerdict.DANGEROUS -> Triple(
                                        MaterialTheme.colorScheme.errorContainer,
                                        MaterialTheme.colorScheme.error,
                                        Icons.Default.WarningAmber,
                                    )
                                    BeforeBuyVerdict.NO_FINANCIAL_DATA, BeforeBuyVerdict.EMPTY -> Triple(
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.onSecondaryContainer,
                                        Icons.Default.Balance,
                                    )
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("before_buy_verdict_card"),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = verdictBg),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = verdictFg.copy(alpha = 0.18f),
                                            ) {
                                                Icon(
                                                    imageVector = verdictIcon,
                                                    contentDescription = stringResource(when (result.verdict) { BeforeBuyVerdict.EMPTY -> R.string.before_verdict_empty; BeforeBuyVerdict.SAFE -> R.string.before_verdict_safe; BeforeBuyVerdict.THINK_TWICE -> R.string.before_verdict_think_twice; BeforeBuyVerdict.DANGEROUS -> R.string.before_verdict_dangerous; BeforeBuyVerdict.NO_FINANCIAL_DATA -> R.string.before_verdict_no_financial_data; }),
                                                    tint = verdictFg,
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(24.dp),
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = stringResource(when (result.verdict) { BeforeBuyVerdict.EMPTY -> R.string.before_verdict_empty; BeforeBuyVerdict.SAFE -> R.string.before_verdict_safe; BeforeBuyVerdict.THINK_TWICE -> R.string.before_verdict_think_twice; BeforeBuyVerdict.DANGEROUS -> R.string.before_verdict_dangerous; BeforeBuyVerdict.NO_FINANCIAL_DATA -> R.string.before_verdict_no_financial_data; }),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = verdictFg,
                                                )
                                                Text(
                                                    text = NumberFormatter.formatMinorAmount(
                                                        result.priceMinor,
                                                        "EGP",
                                                        prefs.useArabicDigits,
                                                    ),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }

                                        Text(
                                            text = result.summarySentence,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }

                            // Impact Breakdown Card
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.before_buy_breakdown_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )

                                        if (result.hasBudget) {
                                            ImpactMetricRow(
                                                icon = Icons.Default.Balance,
                                                label = stringResource(R.string.before_buy_budget_impact),
                                                value = "${maskOrAmount(result.remainingBudgetBeforeMinor)} ← ${maskOrAmount(result.remainingBudgetAfterMinor)}",
                                                valueColor = if (result.remainingBudgetAfterMinor < 0L) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            result.percentOfRemainingBudget?.let { pct ->
                                                ImpactMetricRow(
                                                    icon = Icons.Default.ShoppingBag,
                                                    label = stringResource(R.string.before_buy_percent_remaining),
                                                    value = NumberFormatter.formatPercent(pct, prefs.useArabicDigits),
                                                    valueColor = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            )
                                        }

                                        result.daysOfDailyAllowance?.let { daysEq ->
                                            ImpactMetricRow(
                                                icon = Icons.Default.HourglassBottom,
                                                label = stringResource(R.string.before_buy_daily_eq),
                                                value = stringResource(R.string.before_daily_allowance_impact, NumberFormatter.formatDouble(daysEq, 1, prefs.useArabicDigits), maskOrAmount(result.dailyAllowanceAfterMinor)),
                                                valueColor = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }

                                        result.workHoursEquivalent?.let { hours ->
                                            val days = result.workDaysEquivalent ?: 0.0
                                            val workStr = if (days >= 1.0) {
                                                stringResource(R.string.before_work_hours_days, NumberFormatter.formatDouble(hours, 1, prefs.useArabicDigits), NumberFormatter.formatDouble(days, 1, prefs.useArabicDigits))
                                            } else {
                                                stringResource(R.string.before_work_hours, NumberFormatter.formatDouble(hours, 1, prefs.useArabicDigits))
                                            }
                                            ImpactMetricRow(
                                                icon = Icons.Default.Schedule,
                                                label = stringResource(R.string.before_buy_work_time),
                                                value = workStr,
                                                valueColor = MaterialTheme.colorScheme.primary,
                                            )
                                        }

                                        result.goalDelayDays?.let { gDays ->
                                            ImpactMetricRow(
                                                icon = Icons.Default.Flag,
                                                label = stringResource(R.string.before_goal_delay, result.goalTitle.orEmpty()),
                                                value = stringResource(R.string.before_goal_delay_days, NumberFormatter.formatInt(gDays, prefs.useArabicDigits)),
                                                valueColor = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Action Button: Log as Expense
                            item {
                                Button(
                                    onClick = {
                                        val majorStr = String.format(
                                            Locale.US,
                                            "%.2f",
                                            result.priceMinor / 100.0,
                                        ).removeSuffix(".00")
                                        onLogAsExpense(majorStr, itemNameText.trim())
                                    },
                                    enabled = result.priceMinor > 0L,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("before_buy_log_expense_btn"),
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddShoppingCart,
                                        contentDescription = null,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.before_buy_log_expense_btn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImpactMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.End,
        )
    }
}
