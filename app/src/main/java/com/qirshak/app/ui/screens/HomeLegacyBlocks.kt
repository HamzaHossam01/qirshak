package com.qirshak.app.ui.screens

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
    icon: ImageVector,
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
                Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(17.dp))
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_forecast_card")
            .clickable(onClick = onOpenBurnRate),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)),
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
                        contentDescription = "توقع آخر الشهر",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "هيخلص يوم كام؟",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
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
                    val reqStr = NumberFormatter.formatInt(forecast.requiredDays, useArabicDigits)
                    Text(
                        text = "محتاج $reqStr أيام بيانات على الأقل",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val progress = (forecast.daysWithData.toFloat() / forecast.requiredDays.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    )
                    Text(
                        text = "${NumberFormatter.formatInt(forecast.daysWithData, useArabicDigits)} من ${NumberFormatter.formatInt(forecast.requiredDays, useArabicDigits)} أيام مسجلة في الشهر الحالي",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        text = "لو كملت بالسرعة دي هتصرف $projectedText بنهاية الشهر",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "المتوسط اليومي: $dailyText",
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
                                "الميزانية قد تنتهي يوم ${FiscalDateUtils.formatFullArabicDate(runOutMillis, useArabicDigits)}"
                            }
                            forecast.isOverBudget -> "متوقع تجاوز الميزانية بنهاية الشهر"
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
                                "ضمن الميزانية • المتبقي $remText"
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
                        contentDescription = "ملخص الأسبوع",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "ملخص الأسبوع",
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
                    "الأرقام مخفية بوضع الخصوصية — اضغط لفتح ملخص الأسبوع"
                } else {
                    summary.narrative
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "اضغط لعرض التفاصيل والمشاركة",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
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
    val qirshakColors = LocalQirshakColors.current
    val headlineAmount = when {
        isPrivacyMaskEnabled -> "••••"
        result.status == DailyRuleStatus.NO_BUDGET -> "حدد الميزانية"
        result.status == DailyRuleStatus.DEPLETED -> "0 ج.م"
        result.status == DailyRuleStatus.OVERSPENT_TODAY ->
            "-${NumberFormatter.formatMinorAmount(result.todayOverspentByMinor, "EGP", useArabicDigits)}"
        else -> NumberFormatter.formatMinorAmount(result.todayRemainingMinor, "EGP", useArabicDigits)
    }
    val headlineColor = when (result.status) {
        DailyRuleStatus.DEPLETED, DailyRuleStatus.OVERSPENT_TODAY -> qirshakColors.expense
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_rule_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.daily_allowance_label),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = if (isPrivacyMaskEnabled) "••••" else NumberFormatter.formatMinorAmount(
                        result.dailyAllowanceMinor,
                        "EGP",
                        useArabicDigits,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = headlineColor,
                )
            }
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
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = "قاعدة اليوم",
                        tint = headlineColor,
                    )
                    Text(
                        text = "قاعدة اليوم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = headlineAmount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = headlineColor,
                )
            }
            Text(
                text = if (isPrivacyMaskEnabled) {
                    "الأرقام مخفية بوضع الخصوصية — اضغط للتفاصيل"
                } else {
                    result.messageAr
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.status != DailyRuleStatus.NO_BUDGET && !isPrivacyMaskEnabled) {
                Text(
                    text = "باقي ${NumberFormatter.formatInt(result.daysRemaining, useArabicDigits)} يوم • بعد خصم الالتزامات الجاية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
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
                title = "أهداف التوفير",
                icon = Icons.Filled.Savings,
                tint = accent,
                tag = "shortcut_savings",
                onClick = onOpenSavingsGoals,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = "الذهب",
                icon = Icons.Filled.Diamond,
                tint = accent,
                tag = "shortcut_gold",
                onClick = onOpenGold,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = "الإحصائيات",
                icon = Icons.Filled.BarChart,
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
                title = "القواعد",
                icon = Icons.AutoMirrored.Filled.Rule,
                tint = accent,
                tag = "shortcut_rules",
                onClick = onOpenRules,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = "إشعارات البنوك",
                icon = Icons.Filled.NotificationsActive,
                tint = accent,
                tag = "shortcut_notif_access",
                onClick = onOpenNotificationAccess,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            QuickShortcutTile(
                title = "الخصوصية",
                icon = Icons.Filled.Security,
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
