package com.qirshak.app.ui.screens

import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.QirshakGlyph
import com.qirshak.app.ui.components.QirshakGlyphIcon
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qirshak.app.R
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.duplicate.DuplicatePair
import com.qirshak.app.domain.burnrate.BurnRateResult
import com.qirshak.app.domain.dailyrule.DailyRuleCalculator
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.domain.summary.WeeklySummaryResult
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.QirshakLogoImage
import com.qirshak.app.ui.components.TransactionItemCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.viewmodel.DashboardSummaryUi
import java.time.ZoneId

@Composable
internal fun QuickShortcutTile(
    title: String,
    glyph: QirshakGlyph,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                QirshakGlyphIcon(glyph = glyph, tint = tint, size = 17.dp)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Clip,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 10.5.sp,
            )
        }
    }
}

@Composable
internal fun ForecastCard(
    forecast: ForecastResult,
    burnRate: BurnRateResult? = null,
    useArabicDigits: Boolean,
    isPrivacyMaskEnabled: Boolean,
    onOpenBurnRate: () -> Unit = {},
) {
    val qirshakColors = LocalQirshakColors.current
    val dash = LocalDashColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_forecast_card")
            .clickable(onClick = onOpenBurnRate),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, dash.hair),
        colors = CardDefaults.cardColors(containerColor = dash.heroBg),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = stringResource(R.string.home_forecast_cd),
                        tint = dash.accent,
                    )
                    Text(
                        text = stringResource(R.string.home_forecast_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dash.ink,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (burnRate != null && burnRate.summarySentence.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f).copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = burnRate.summarySentence,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            when (forecast) {
                is ForecastResult.InsufficientData -> {
                    Text(
                        text = stringResource(R.string.home_forecast_set_budget),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dash.ink2,
                    )
                    // سطر صغير: كام يوم بيانات اتسجلوا من كام محتاجين
                    val reqStr = NumberFormatter.formatInt(forecast.requiredDays, useArabicDigits)
                    val haveStr = NumberFormatter.formatInt(forecast.daysWithData, useArabicDigits)
                    val progress = (forecast.daysWithData.toFloat() / forecast.requiredDays.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = dash.gold,
                        trackColor = dash.hair,
                    )
                    Text(
                        text = stringResource(R.string.home_forecast_days_of_data, haveStr, reqStr),
                        style = MaterialTheme.typography.labelSmall,
                        color = dash.ink3,
                    )
                }

                is ForecastResult.Available -> {
                    val projectedText = if (isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            forecast.projectedEndOfMonthMinor,
                            "EGP",
                            useArabicDigits,
                        )
                    }
                    val dailyText = if (isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            forecast.dailyAverageMinor,
                            "EGP",
                            useArabicDigits,
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_forecast_projection, projectedText),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.home_forecast_daily_avg, dailyText),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (forecast.budgetLimitMinor != null && forecast.budgetLimitMinor > 0L) {
                        val statusColor = when {
                            forecast.runOutDate != null -> qirshakColors.expense
                            forecast.isOverBudget -> qirshakColors.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val statusText = when {
                            forecast.runOutDate != null -> {
                                val runOutMillis = forecast.runOutDate.atTime(12, 0)
                                    .atZone(ZoneId.systemDefault())
                                    .toInstant()
                                    .toEpochMilli()
                                stringResource(
                                    R.string.home_forecast_runs_out,
                                    java.time.Instant.ofEpochMilli(runOutMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                                        .format(
                                            java.time.format.DateTimeFormatter.ofPattern(
                                                "d MMMM yyyy",
                                                Locale.getDefault(),
                                            )
                                        ),
                                )
                            }
                            forecast.isOverBudget -> stringResource(R.string.home_forecast_over_budget)
                            else -> {
                                val remText = if (isPrivacyMaskEnabled) {
                                    "••••"
                                } else {
                                    NumberFormatter.formatMinorAmount(
                                        (forecast.remainingBudgetMinor ?: 0L).coerceAtLeast(0L),
                                        "EGP",
                                        useArabicDigits,
                                    )
                                }
                                stringResource(R.string.home_forecast_within, remText)
                            }
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeWeeklySummaryCard(
    summary: WeeklySummaryResult,
    useArabicDigits: Boolean,
    isPrivacyMaskEnabled: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_weekly_summary_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Insights,
                        contentDescription = stringResource(R.string.title_weekly_summary),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.title_weekly_summary),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            summary.totalExpenseMinor,
                            "EGP",
                            useArabicDigits,
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = if (isPrivacyMaskEnabled) {
                    stringResource(R.string.home_week_privacy_hidden)
                } else {
                    summary.narrative
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.home_week_tap_details),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * بطاقة واحدة في آخر الملخص: ملخص الأسبوع + حالة حد النهاردة.
 * (حمزة: «قاعدة اليوم وملخص الأسبوع يتدمجوا في بطاقة واحدة بعنوان ملخص الأسبوع».)
 */
@Composable
internal fun HomeWeekCard(
    summary: WeeklySummaryResult,
    result: DailyRuleResult,
    useArabicDigits: Boolean,
    isPrivacyMaskEnabled: Boolean,
    onOpenWeekly: () -> Unit,
    onOpenDailyRule: () -> Unit,
) {
    val dash = LocalDashColors.current
    val qirshak = LocalQirshakColors.current
    val stateLine = when {
        isPrivacyMaskEnabled -> stringResource(R.string.home_daily_privacy_hidden)
        result.status == DailyRuleStatus.NO_BUDGET -> stringResource(R.string.home_daily_no_budget)
        result.status == DailyRuleStatus.DEPLETED -> stringResource(R.string.home_daily_depleted)
        result.status == DailyRuleStatus.OVERSPENT_TODAY -> stringResource(R.string.home_daily_overspent)
        else -> stringResource(R.string.home_daily_within)
    }
    val stateColor = if (
        result.status == DailyRuleStatus.DEPLETED || result.status == DailyRuleStatus.OVERSPENT_TODAY
    ) {
        qirshak.expense
    } else {
        dash.ink2
    }

    Surface(
        color = dash.heroBg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_week_card")
            .clickable(onClick = onOpenWeekly),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Insights,
                    contentDescription = stringResource(R.string.title_weekly_summary),
                    tint = dash.gold,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.title_weekly_summary),
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.SemiBold,
                    color = dash.ink,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(summary.totalExpenseMinor, "EGP", useArabicDigits)
                    },
                    style = DashType.rowAmount,
                    fontWeight = FontWeight.Bold,
                    color = dash.gold,
                )
            }
            Text(
                text = if (isPrivacyMaskEnabled) {
                    stringResource(R.string.home_week_privacy_hidden)
                } else {
                    summary.narrative
                },
                style = DashType.rowSubtitle,
                color = dash.ink2,
                modifier = Modifier.padding(top = 6.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(1.dp)
                    .background(dash.hair)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDailyRule),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.title_daily_rule),
                    style = DashType.rowSubtitle,
                    color = dash.ink3,
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stateLine,
                    style = DashType.rowSubtitle,
                    color = stateColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (result.status != DailyRuleStatus.NO_BUDGET && !isPrivacyMaskEnabled) {
                    Text(
                        text = stringResource(
                            R.string.home_days_left,
                            NumberFormatter.formatInt(result.daysRemaining, useArabicDigits),
                        ),
                        style = DashType.rowSubtitle,
                        color = dash.ink3,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeDailyRuleCard(
    result: DailyRuleResult,
    useArabicDigits: Boolean,
    isPrivacyMaskEnabled: Boolean,
    onClick: () -> Unit,
) {
    // The hero above already carries today's allowance, what was spent and what is left.
    // This row adds only what the hero does not say: the state of the day rule and the days left.
    val dash = LocalDashColors.current
    val stateLine = when {
        isPrivacyMaskEnabled -> stringResource(R.string.home_daily_privacy_hidden)
        result.status == DailyRuleStatus.NO_BUDGET -> stringResource(R.string.home_daily_no_budget)
        result.status == DailyRuleStatus.DEPLETED -> stringResource(R.string.home_daily_depleted)
        result.status == DailyRuleStatus.OVERSPENT_TODAY -> stringResource(R.string.home_daily_overspent)
        else -> stringResource(R.string.home_daily_within)
    }
    val stateColor = if (
        result.status == DailyRuleStatus.DEPLETED || result.status == DailyRuleStatus.OVERSPENT_TODAY
    ) {
        LocalQirshakColors.current.expense
    } else {
        dash.ink3
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_rule_card")
            .clickable(onClick = onClick),
    ) {
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(start = 20.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.title_daily_rule),
                style = DashType.rowTitle,
                color = dash.ink,
                maxLines = 1,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stateLine,
                style = DashType.rowSubtitle,
                color = stateColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (result.status != DailyRuleStatus.NO_BUDGET && !isPrivacyMaskEnabled) {
                Text(
                    text = stringResource(
                            R.string.home_days_left,
                            NumberFormatter.formatInt(result.daysRemaining, useArabicDigits),
                        ),
                    style = DashType.rowSubtitle,
                    color = dash.ink3,
                    maxLines = 1,
                )
            }
        }
        DashRule()
    }
}

@Composable
internal fun QuickShortcutRow(
    onOpenGold: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickShortcutTile(
                title = stringResource(R.string.title_savings_goals),
                glyph = QirshakGlyph.Savings,
                tint = accent,
                tag = "shortcut_savings",
                onClick = onOpenSavingsGoals,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = stringResource(R.string.shortcut_gold),
                glyph = QirshakGlyph.Gold,
                tint = accent,
                tag = "shortcut_gold",
                onClick = onOpenGold,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = stringResource(R.string.shortcut_stats),
                glyph = QirshakGlyph.Stats,
                tint = accent,
                tag = "shortcut_stats",
                onClick = onOpenStats,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickShortcutTile(
                title = stringResource(R.string.shortcut_rules),
                glyph = QirshakGlyph.Rules,
                tint = accent,
                tag = "shortcut_rules",
                onClick = onOpenRules,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = stringResource(R.string.shortcut_bank_notifications),
                glyph = QirshakGlyph.Bank,
                tint = accent,
                tag = "shortcut_notif_access",
                onClick = onOpenNotificationAccess,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = stringResource(R.string.shortcut_privacy),
                glyph = QirshakGlyph.Shield,
                tint = accent,
                tag = "shortcut_privacy",
                onClick = onOpenPrivacy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}
