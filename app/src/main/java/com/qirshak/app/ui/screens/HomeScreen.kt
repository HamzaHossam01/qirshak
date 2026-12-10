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
import androidx.compose.ui.unit.dp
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
    val catMap = categories.associateBy { it.id }
    val accMap = accounts.associateBy { it.id }
    val qirshakColors = LocalQirshakColors.current

    val netMinor = summary.monthIncomeEgpMinor - summary.monthExpensesEgpMinor
    val secondaryExpense = if (prefs.secondaryCurrencyEnabled && !prefs.isPrivacyMaskEnabled) {
        val conv = CurrencyConverter.fromEgpMinor(
            summary.monthExpensesEgpMinor,
            prefs.secondaryCurrency,
            prefs.ratesMap(),
        )
        "≈ ${NumberFormatter.formatMinorAmount(conv, prefs.secondaryCurrency, prefs.useArabicDigits)}"
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (duplicateSuspects.isNotEmpty()) {
                item {
                    DuplicateChargeCard(
                        pair = duplicateSuspects.first(),
                        prefs = prefs,
                        onKeepBoth = { onKeepBothDuplicates(duplicateSuspects.first()) },
                        onDeleteSecond = { onDeleteDuplicateCharge(duplicateSuspects.first()) },
                    )
                }
            }
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QirshakLogoImage(
                            appIcon = prefs.appIcon,
                            size = 42.dp,
                            cornerRadius = 12.dp,
                            contentDescription = stringResource(R.string.app_name),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = summary.fiscalHeader,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (prefs.isPrivacyMaskEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("privacy_mask_toggle_btn")
                                .clickable { onTogglePrivacyMask(!prefs.isPrivacyMaskEnabled) },
                        ) {
                            Icon(
                                imageVector = if (prefs.isPrivacyMaskEnabled) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (prefs.isPrivacyMaskEnabled) "إظهار الأرقام" else "إخفاء الأرقام",
                                tint = if (prefs.isPrivacyMaskEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_settings_btn")
                                .clickable(onClick = onOpenSettings),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "الإعدادات",
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            // Hero Emerald Balance Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(qirshakColors.heroStart, qirshakColors.heroEnd)
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.month_expenses),
                                style = MaterialTheme.typography.labelLarge,
                                color = qirshakColors.onHeroSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = qirshakColors.heroPillContainer,
                            ) {
                                Text(
                                    text = "يوم البداية ${NumberFormatter.formatInt(prefs.fiscalMonthStartDay, prefs.useArabicDigits)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qirshakColors.onHero,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = if (prefs.isPrivacyMaskEnabled) {
                                "••••"
                            } else {
                                NumberFormatter.formatMinorAmount(
                                    summary.monthExpensesEgpMinor,
                                    "EGP",
                                    prefs.useArabicDigits,
                                )
                            },
                            style = MaterialTheme.typography.displayLarge,
                            color = qirshakColors.onHero,
                            fontWeight = FontWeight.Black,
                        )

                        if (secondaryExpense != null) {
                            Text(
                                text = secondaryExpense,
                                style = MaterialTheme.typography.bodyMedium,
                                color = qirshakColors.onHeroSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMetricPill(
                                label = stringResource(R.string.month_income),
                                value = if (prefs.isPrivacyMaskEnabled) {
                                    "••••"
                                } else {
                                    NumberFormatter.formatMinorAmount(
                                        summary.monthIncomeEgpMinor,
                                        "EGP",
                                        prefs.useArabicDigits,
                                    )
                                },
                                containerColor = qirshakColors.heroPillContainer,
                                contentColor = qirshakColors.onHero,
                                secondaryContentColor = qirshakColors.onHeroSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            HeroMetricPill(
                                label = stringResource(R.string.month_balance),
                                value = if (prefs.isPrivacyMaskEnabled) {
                                    "••••"
                                } else {
                                    NumberFormatter.formatMinorAmount(
                                        netMinor,
                                        "EGP",
                                        prefs.useArabicDigits,
                                    )
                                },
                                containerColor = qirshakColors.heroPillContainer,
                                contentColor = qirshakColors.onHero,
                                secondaryContentColor = qirshakColors.onHeroSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Today Spend + Monthly Installments Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.today_spend),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (prefs.isPrivacyMaskEnabled) {
                                    "••••"
                                } else {
                                    NumberFormatter.formatMinorAmount(
                                        summary.todayExpensesEgpMinor,
                                        "EGP",
                                        prefs.useArabicDigits,
                                    )
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = qirshakColors.expense,
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.monthly_installments_total),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (prefs.isPrivacyMaskEnabled) {
                                    "••••"
                                } else {
                                    NumberFormatter.formatMinorAmount(
                                        summary.monthlyInstallmentsEgpMinor,
                                        "EGP",
                                        prefs.useArabicDigits,
                                    )
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // End-of-Month Spend Forecast Card («هيخلص يوم كام؟»)
            item {
                ForecastCard(
                    forecast = forecast,
                    burnRate = burnRate,
                    useArabicDigits = prefs.useArabicDigits,
                    isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                    onOpenBurnRate = onOpenBurnRate,
                )
            }

            // Daily Rule Card («قاعدة اليوم»)
            item {
                HomeDailyRuleCard(
                    result = dailyRule,
                    useArabicDigits = prefs.useArabicDigits,
                    isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                    onClick = onOpenDailyRule,
                )
            }

            // Weekly Summary Card («ملخص الأسبوع»)
            item {
                HomeWeeklySummaryCard(
                    summary = weeklySummary,
                    useArabicDigits = prefs.useArabicDigits,
                    isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                    onClick = onOpenWeeklySummary,
                )
            }

            // Needs Review Banner
            if (needsReviewCount > 0) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_banner_btn")
                            .clickable(onClick = onOpenReviewInbox),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = qirshakColors.warning.copy(alpha = 0.15f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "مراجعة",
                                tint = qirshakColors.warning,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.needs_review_banner),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "عندك ${NumberFormatter.formatInt(needsReviewCount, prefs.useArabicDigits)} عملية بثقة منخفضة محتاجة تأكيدك",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Feature Shortcuts
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        QuickShortcutTile(
                            title = "أهداف التوفير",
                            icon = Icons.Filled.Savings,
                            tint = qirshakColors.income,
                            tag = "shortcut_savings",
                            onClick = onOpenSavingsGoals,
                        )
                    }
                    item {
                        QuickShortcutTile(
                            title = "الذهب",
                            icon = Icons.Filled.Diamond,
                            tint = qirshakColors.gold,
                            tag = "shortcut_gold",
                            onClick = onOpenGold,
                        )
                    }
                    item {
                        QuickShortcutTile(
                            title = "الإحصائيات",
                            icon = Icons.Filled.BarChart,
                            tint = MaterialTheme.colorScheme.primary,
                            tag = "shortcut_stats",
                            onClick = onOpenStats,
                        )
                    }
                    item {
                        QuickShortcutTile(
                            title = "القواعد",
                            icon = Icons.AutoMirrored.Filled.Rule,
                            tint = MaterialTheme.colorScheme.tertiary,
                            tag = "shortcut_rules",
                            onClick = onOpenRules,
                        )
                    }
                    item {
                        QuickShortcutTile(
                            title = "إشعارات البنوك",
                            icon = Icons.Filled.NotificationsActive,
                            tint = qirshakColors.income,
                            tag = "shortcut_notif_access",
                            onClick = onOpenNotificationAccess,
                        )
                    }
                    item {
                        QuickShortcutTile(
                            title = "الخصوصية",
                            icon = Icons.Filled.Security,
                            tint = MaterialTheme.colorScheme.secondary,
                            tag = "shortcut_privacy",
                            onClick = onOpenPrivacy,
                        )
                    }
                }
            }

            // Recent Transactions Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.recent_transactions),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(
                        onClick = onOpenAllExpenses,
                        modifier = Modifier.testTag("see_all_expenses_btn"),
                    ) {
                        Text("عرض الكل")
                    }
                }
            }

            if (summary.recentTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.no_data),
                        subtitle = stringResource(R.string.empty_expenses_tip),
                    )
                }
            } else {
                items(summary.recentTransactions, key = { it.id }) { tx ->
                    TransactionItemCard(
                        tx = tx,
                        category = catMap[tx.categoryId],
                        account = accMap[tx.accountId],
                        prefs = prefs,
                        onClick = { onOpenTransaction(tx.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    secondaryContentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryContentColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun QuickShortcutTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ForecastCard(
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = burnRate.summarySentence,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                        trackColor = qirshakColors.progressTrack,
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
                            else -> qirshakColors.income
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
private fun HomeWeeklySummaryCard(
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
private fun HomeDailyRuleCard(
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
