package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyRuleScreen(
    result: DailyRuleResult,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenBudgets: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val qirshakColors = LocalQirshakColors.current

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits)

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.title_daily_rule)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("daily_rule_back_btn")) {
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
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.testTag("daily_rule_loading"))
                            Text(stringResource(R.string.dr_calculating))
                        }
                    }
                }

                errorMessage != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .widthIn(max = 420.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("daily_rule_retry_btn"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                result.status == DailyRuleStatus.NO_BUDGET -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .widthIn(max = 640.dp)
                            .testTag("daily_rule_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyStateCard(
                            title = stringResource(R.string.dr_set_budget_title),
                            subtitle = stringResource(R.string.dr_set_budget_sub),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenBudgets,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("daily_rule_set_budget_btn"),
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.dr_set_budget_btn))
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Hero Daily Allowance Card
                        item {
                            when (result.status) {
                                DailyRuleStatus.OK -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(qirshakColors.heroStart, qirshakColors.heroEnd),
                                                ),
                                            )
                                            .padding(22.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.dr_remaining_today),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = qirshakColors.onHeroSecondary,
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = qirshakColors.heroPillContainer,
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.dr_days_left, NumberFormatter.formatInt(result.daysRemaining, prefs.useArabicDigits)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = qirshakColors.onHero,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }

                                            Text(
                                                text = maskOrAmount(result.todayRemainingMinor),
                                                style = MaterialTheme.typography.displayLarge,
                                                fontWeight = FontWeight.Black,
                                                color = qirshakColors.onHero,
                                                modifier = Modifier.testTag("daily_rule_hero_amount"),
                                            )

                                            val ratio = if (result.dailyAllowanceMinor > 0L) {
                                                (result.todaySpentMinor.toFloat() / result.dailyAllowanceMinor.toFloat()).coerceIn(0f, 1f)
                                            } else 0f

                                            LinearProgressIndicator(
                                                progress = { if (prefs.isPrivacyMaskEnabled) 0f else ratio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = qirshakColors.onHero,
                                                trackColor = qirshakColors.heroPillContainer,
                                            )

                                            Text(
                                                text = stringResource(
                                                    R.string.dr_today_share,
                                                    maskOrAmount(result.dailyAllowanceMinor),
                                                    maskOrAmount(result.todaySpentMinor),
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = qirshakColors.onHeroSecondary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }

                                DailyRuleStatus.OVERSPENT_TODAY, DailyRuleStatus.DEPLETED -> {
                                    Card(
                                        shape = RoundedCornerShape(24.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = qirshakColors.expense.copy(alpha = 0.14f),
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(22.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    Icons.Filled.WarningAmber,
                                                    contentDescription = null,
                                                    tint = qirshakColors.expense,
                                                )
                                                Text(
                                                    text = if (result.status == DailyRuleStatus.DEPLETED) {
                                                        stringResource(R.string.dr_alert_depleted)
                                                    } else {
                                                        stringResource(R.string.dr_alert_overspent)
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = qirshakColors.expense,
                                                )
                                            }
                                            Text(
                                                text = if (prefs.isPrivacyMaskEnabled) "••••" else result.messageAr,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("daily_rule_warning_text"),
                                            )
                                            if (result.status == DailyRuleStatus.OVERSPENT_TODAY) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.dr_over_line,
                                                        maskOrAmount(result.dailyAllowanceMinor),
                                                        maskOrAmount(result.todaySpentMinor),
                                                    ),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                DailyRuleStatus.NO_BUDGET -> Unit
                            }
                        }

                        // Detailed Breakdown Card
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Calculate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = stringResource(R.string.dr_how_calc),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }

                                    DailyRuleRow(stringResource(R.string.dr_row_budget), maskOrAmount(result.fiscalBudgetLimitMinor ?: 0L))
                                    DailyRuleRow(stringResource(R.string.dr_row_spent), "- ${maskOrAmount(result.monthSpentMinor)}", qirshakColors.expense)
                                    DailyRuleRow(stringResource(R.string.dr_row_remaining), maskOrAmount(result.remainingBudgetMinor))
                                    HorizontalDivider()
                                    DailyRuleRow(stringResource(R.string.dr_row_installments), "- ${maskOrAmount(result.upcomingInstallmentsMinor)}", qirshakColors.warning)
                                    DailyRuleRow(stringResource(R.string.dr_row_jameyas), "- ${maskOrAmount(result.upcomingJameyasMinor)}", qirshakColors.warning)
                                    DailyRuleRow(stringResource(R.string.dr_row_net), maskOrAmount(result.netAvailableMinor), MaterialTheme.colorScheme.primary)
                                    DailyRuleRow("الأيام الباقية (بما فيها النهاردة)", "${NumberFormatter.formatInt(result.daysRemaining, prefs.useArabicDigits)} يوم")
                                    HorizontalDivider()
                                    DailyRuleRow(stringResource(R.string.dr_row_today_share), maskOrAmount(result.dailyAllowanceMinor), qirshakColors.income)
                                    DailyRuleRow(stringResource(R.string.dr_row_spent_today), maskOrAmount(result.todaySpentMinor))
                                    DailyRuleRow(
                                        label = if (result.todayOverspentByMinor > 0L) stringResource(R.string.dr_row_over_today) else stringResource(R.string.dr_row_left_today),
                                        value = maskOrAmount(if (result.todayOverspentByMinor > 0L) result.todayOverspentByMinor else result.todayRemainingMinor),
                                        valueColor = if (result.todayOverspentByMinor > 0L) qirshakColors.expense else qirshakColors.income,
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

@Composable
private fun DailyRuleRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}
