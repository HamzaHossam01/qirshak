package com.qirshak.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.repository.WidgetDataRepository
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** 5) Gold Price widget */
class GoldPriceWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "gold")) { bucket ->
                    val updatedLabel = if (snap.goldLastUpdated > 0L) {
                        FiscalDateUtils.formatArabicDate(snap.goldLastUpdated, snap.useArabicDigits, isArabic = isAr)
                    } else null
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_gold_title),
                        trailing = updatedLabel,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    if (snap.gold21Egp <= 0.0) {
                        Text(
                            text = locCtx.getString(R.string.widget_gold_tap_refresh),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        )
                    } else {
                        val g21 = NumberFormatter.formatMajorAmount(
                            snap.gold21Egp,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                        Text(
                            text = g21,
                            style = TextStyle(
                                color = GlanceTheme.colors.tertiary,
                                fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 16.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            val g24 = NumberFormatter.formatMajorAmount(
                                snap.gold24Egp,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                            val pound = NumberFormatter.formatMajorAmount(
                                snap.goldPoundEgp,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                            Text(
                                text = locCtx.getString(R.string.widget_gold_24_and_pound, g24, pound),
                                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                        if (bucket == WidgetSizeBucket.LARGE_4X4) {
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            val g18 = NumberFormatter.formatMajorAmount(
                                snap.gold18Egp,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                            Text(
                                text = locCtx.getString(R.string.widget_gold_18, g18),
                                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

class GoldPriceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoldPriceWidget()
}

/** 6) Quick Add Expense widget (refactored to single WidgetDataRepository & Responsive sizing) */
class QirshakQuickAddWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                val todayFormatted = if (snap.isPrivacyMaskEnabled) {
                    "••••"
                } else {
                    NumberFormatter.formatMinorAmount(
                        snap.todaySpentEgpMinor,
                        "EGP",
                        snap.useArabicDigits,
                        isArabicLocale = isAr,
                    )
                }
                WidgetContainer(onClickAction = widgetRouteAction(context, "add_manual")) { bucket ->
                    if (bucket == WidgetSizeBucket.COMPACT_2X1) {
                        WidgetHeaderLine(title = locCtx.getString(R.string.widget_quick_title), trailing = todayFormatted)
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_add_expense),
                                action = widgetRouteAction(context, "add_manual"),
                                modifier = GlanceModifier.defaultWeight(),
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_voice),
                                action = widgetRouteAction(context, "voice"),
                                modifier = GlanceModifier.defaultWeight(),
                            )
                        }
                    } else {
                        WidgetHeaderLine(title = locCtx.getString(R.string.widget_quick_today_title))
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = todayFormatted,
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_manual),
                                action = widgetRouteAction(context, "add_manual"),
                                modifier = GlanceModifier.defaultWeight(),
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_voice),
                                action = widgetRouteAction(context, "voice"),
                                modifier = GlanceModifier.defaultWeight(),
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_receipt),
                                action = widgetRouteAction(context, "receipt"),
                                modifier = GlanceModifier.defaultWeight(),
                            )
                        }
                        if (bucket == WidgetSizeBucket.LARGE_4X4) {
                            Spacer(modifier = GlanceModifier.height(8.dp))
                            WidgetActionPill(
                                label = locCtx.getString(R.string.widget_quick_paste_sms),
                                action = widgetRouteAction(context, "paste_sms"),
                                modifier = GlanceModifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

class QirshakQuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QirshakQuickAddWidget()
}

/** 7) Weekly Summary widget */
class WeeklySummaryWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "stats")) { bucket ->
                    val weekStr = if (snap.isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            snap.weeklyTotalEgpMinor,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    }
                    val avgDay = snap.weeklyTotalEgpMinor / 7L
                    val avgStr = if (snap.isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            avgDay,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    }
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_weekly_title),
                        trailing = if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                            locCtx.getString(R.string.widget_weekly_daily_avg, avgStr)
                        } else null,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = weekStr,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        val maxSpent = snap.weeklyDays.maxOfOrNull { it.spentEgpMinor }?.coerceAtLeast(1L) ?: 1L
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            snap.weeklyDays.forEach { day ->
                                val ratioPct = ((day.spentEgpMinor * 100.0) / maxSpent).toInt().coerceIn(0, 100)
                                Column(
                                    modifier = GlanceModifier.defaultWeight().padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = NumberFormatter.formatPercent(ratioPct.toDouble(), snap.useArabicDigits, isAr),
                                        style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 9.sp),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = day.dayLabel,
                                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                                        maxLines = 1,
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

class WeeklySummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeeklySummaryWidget()
}

/** 8) Savings Goals widget */
class SavingsGoalsWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "savings_goals")) { bucket ->
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_goals_title),
                        trailing = if (snap.savingsGoals.isNotEmpty()) {
                            NumberFormatter.formatInt(snap.savingsGoals.size, snap.useArabicDigits, isAr)
                        } else null,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    if (snap.savingsGoals.isEmpty()) {
                        Text(
                            text = locCtx.getString(R.string.widget_goals_empty),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 12.sp),
                        )
                    } else {
                        val limit = when (bucket) {
                            WidgetSizeBucket.COMPACT_2X1 -> 1
                            WidgetSizeBucket.MEDIUM_4X2 -> 2
                            WidgetSizeBucket.LARGE_4X4 -> 3
                        }
                        snap.savingsGoals.take(limit).forEach { goal ->
                            Column(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Row(modifier = GlanceModifier.fillMaxWidth()) {
                                    Text(
                                        text = goal.title,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        modifier = GlanceModifier.defaultWeight(),
                                    )
                                    Text(
                                        text = NumberFormatter.formatPercent(goal.percent.toDouble(), snap.useArabicDigits, isAr),
                                        style = TextStyle(
                                            color = GlanceTheme.colors.primary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                                if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                                    Spacer(modifier = GlanceModifier.height(2.dp))
                                    WidgetProgressBar(goal.percent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class SavingsGoalsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavingsGoalsWidget()
}
