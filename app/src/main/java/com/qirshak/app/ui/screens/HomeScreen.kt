package com.qirshak.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.burnrate.BurnRateResult
import com.qirshak.app.domain.dailyrule.DailyRuleCalculator
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.duplicate.DuplicatePair
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.domain.summary.WeeklySummaryResult
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashGap
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashListRow
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSectionHeader
import com.qirshak.app.ui.components.HeroSlab
import com.qirshak.app.ui.components.dashMoney
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.UpcomingBlock
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.ui.viewmodel.DashboardSummaryUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    summary: DashboardSummaryUi,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    needsReviewCount: Int,
    forecast: ForecastResult = ForecastResult.InsufficientData(0),
    weeklySummary: WeeklySummaryResult = WeeklySummaryGenerator.generate(emptyList(), emptyList()),
    dailyRule: DailyRuleResult = DailyRuleCalculator.calculate(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), 1),
    onOpenTransaction: (Long) -> Unit,
    onOpenAllExpenses: () -> Unit,
    onOpenReviewInbox: () -> Unit,
    onOpenGold: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeeklySummary: () -> Unit = {},
    onOpenDailyRule: () -> Unit = {},
    burnRate: BurnRateResult? = null,
    onOpenBurnRate: () -> Unit = {},
    onTogglePrivacyMask: (Boolean) -> Unit = {},
    duplicateSuspects: List<DuplicatePair> = emptyList(),
    onKeepBothDuplicates: (DuplicatePair) -> Unit = {},
    onDeleteDuplicateCharge: (DuplicatePair) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val dash = LocalDashColors.current
    val catMap = remember(categories) { categories.associateBy { it.id } }
    val timeFormat = remember { SimpleDateFormat("h:mm", Locale.US) }
    val amSuffix = stringResource(R.string.dash_am)
    val pmSuffix = stringResource(R.string.dash_pm)
    fun clock(timestamp: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val suffix = if (cal.get(java.util.Calendar.HOUR_OF_DAY) < 12) amSuffix else pmSuffix
        return timeFormat.format(Date(timestamp)) + " " + suffix
    }

    fun money(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••" else dashMoney(minor)

    val hasBudget = dailyRule.dailyAllowanceMinor > 0L
    val heroAmount = money(if (hasBudget) dailyRule.todayRemainingMinor else dailyRule.todaySpentMinor)
    val heroRatio = if (hasBudget) {
        dailyRule.todaySpentMinor.toFloat() / dailyRule.dailyAllowanceMinor.toFloat()
    } else {
        0f
    }
    val budgetLimit = dailyRule.fiscalBudgetLimitMinor

    val gridCells = listOf(
        DashCell(
            label = stringResource(R.string.dash_month_spent),
            value = money(dailyRule.monthSpentMinor),
        ),
        DashCell(
            label = stringResource(R.string.dash_month_left),
            value = money(dailyRule.remainingBudgetMinor),
            meta = budgetLimit?.let { stringResource(R.string.dash_budget_of, money(it)) },
        ),
        DashCell(
            label = stringResource(R.string.dash_due_soon),
            value = money(dailyRule.upcomingCommitmentsMinor),
            accent = dailyRule.upcomingCommitmentsMinor > 0L,
        ),
        DashCell(
            label = stringResource(R.string.dash_month_income),
            value = money(summary.monthIncomeEgpMinor),
        ),
    )

    val forecastText = when (forecast) {
        is ForecastResult.Available -> stringResource(
            R.string.dash_forecast_value,
            money(forecast.projectedEndOfMonthMinor),
        )
        is ForecastResult.InsufficientData -> stringResource(
            R.string.dash_forecast_wait,
            forecast.requiredDays,
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(dash.bg),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        item {
            DashHeader(
                wordmark = stringResource(R.string.app_name),
                date = summary.fiscalHeader,
            ) {
                IconButton(
                    onClick = { onTogglePrivacyMask(!prefs.isPrivacyMaskEnabled) },
                    modifier = Modifier.testTag("privacy_mask_toggle_btn"),
                ) {
                    Icon(
                        imageVector = if (prefs.isPrivacyMaskEnabled) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(
                            if (prefs.isPrivacyMaskEnabled) R.string.dash_show_numbers else R.string.dash_hide_numbers
                        ),
                        tint = dash.ink3,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.dash_settings),
                        tint = dash.ink3,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }

        item {
            HeroSlab(
                label = if (hasBudget) stringResource(R.string.dash_home_hero) else stringResource(R.string.today_spend),
                amount = heroAmount,
                ratio = heroRatio,
                metaStartLabel = stringResource(R.string.dash_spent),
                metaStartValue = money(dailyRule.todaySpentMinor),
                metaEndLabel = stringResource(R.string.dash_limit),
                metaEndValue = money(dailyRule.dailyAllowanceMinor),
            )
        }

        item { ReadoutGrid(cells = gridCells) }

        if (needsReviewCount > 0) {
            item {
                DashListRow(
                    title = stringResource(R.string.dash_review),
                    amount = NumberFormatter.formatInt(needsReviewCount, prefs.useArabicDigits),
                    accentAmount = true,
                    showTopRule = false,
                    onClick = onOpenReviewInbox,
                    modifier = Modifier.testTag("review_banner_btn"),
                )
            }
        }

        if (duplicateSuspects.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
                    DuplicateChargeCard(
                        pair = duplicateSuspects.first(),
                        prefs = prefs,
                        onKeepBoth = { onKeepBothDuplicates(duplicateSuspects.first()) },
                        onDeleteSecond = { onDeleteDuplicateCharge(duplicateSuspects.first()) },
                    )
                }
            }
        }

        item {
            DashSectionHeader(
                title = stringResource(R.string.dash_last_moves),
                action = stringResource(R.string.dash_all),
                onAction = onOpenAllExpenses,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (summary.recentTransactions.isEmpty()) {
            item {
                DashListRow(
                    title = stringResource(R.string.dash_no_moves),
                    muted = true,
                    showTopRule = true,
                )
            }
            item { DashRule() }
        } else {
            val recent = summary.recentTransactions.take(4)
            items(recent) { tx ->
                DashListRow(
                    title = tx.merchant.ifBlank { tx.note.ifBlank { "—" } },
                    subtitle = listOfNotNull(
                        catMap[tx.categoryId]?.name,
                        clock(tx.timestamp),
                    ).joinToString(" · "),
                    amount = money(tx.amount),
                    onClick = { onOpenTransaction(tx.id) },
                )
            }
            item { DashRule() }
        }

        val hasUpcoming = dailyRule.upcomingInstallmentsMinor > 0L || dailyRule.upcomingJameyasMinor > 0L
        if (hasUpcoming) {
            item {
                DashSectionHeader(
                    title = stringResource(R.string.dash_coming),
                    action = stringResource(R.string.dash_next_days),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (dailyRule.upcomingInstallmentsMinor > 0L) {
                item {
                    UpcomingBlock(
                        title = stringResource(R.string.dash_due_installments),
                        sub = stringResource(R.string.dash_next_days),
                        amount = money(dailyRule.upcomingInstallmentsMinor),
                    )
                }
            }
            if (dailyRule.upcomingJameyasMinor > 0L) {
                item {
                    UpcomingBlock(
                        title = stringResource(R.string.dash_due_jameya),
                        sub = stringResource(R.string.dash_next_days),
                        amount = money(dailyRule.upcomingJameyasMinor),
                    )
                }
            }
        }

        item { DashGap(8) }

        item {
            DashSectionHeader(title = stringResource(R.string.dash_tools))
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_daily_rule),
                subtitle = dailyRule.messageAr,
                muted = true,
                onClick = onOpenDailyRule,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_forecast),
                subtitle = forecastText,
                muted = true,
                onClick = onOpenBurnRate,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_weekly),
                subtitle = stringResource(
                    R.string.dash_weekly_value,
                    money(weeklySummary.totalExpenseMinor),
                ),
                muted = true,
                onClick = onOpenWeeklySummary,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_gold),
                muted = true,
                onClick = onOpenGold,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_goals),
                muted = true,
                onClick = onOpenSavingsGoals,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_stats),
                muted = true,
                onClick = onOpenStats,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_rules),
                muted = true,
                onClick = onOpenRules,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_privacy),
                muted = true,
                onClick = onOpenPrivacy,
            )
        }
        item {
            DashListRow(
                title = stringResource(R.string.dash_notif),
                muted = true,
                onClick = onOpenNotificationAccess,
            )
        }
        item { DashRule() }
    }
}

@Composable
private fun DuplicateChargeCard(
    pair: DuplicatePair,
    prefs: UserPreferences,
    onKeepBoth: () -> Unit,
    onDeleteSecond: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dup_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Text(
                text = stringResource(
                    R.string.dup_warning_body,
                    NumberFormatter.formatMinorAmount(pair.amountMinor, "EGP", prefs.useArabicDigits),
                    pair.label.ifBlank { "—" },
                    pair.minutesApart.toInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onKeepBoth) { Text(stringResource(R.string.dup_keep_both)) }
                OutlinedButton(onClick = onDeleteSecond) { Text(stringResource(R.string.dup_delete_second)) }
            }
        }
    }
}
