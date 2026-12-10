package com.qirshak.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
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

/** 1) Monthly Spend & Budget Progress widget */
class MonthSpendWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "budgets")) { bucket ->
                    val spent = if (snap.isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(
                            snap.monthSpentEgpMinor,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    }
                    val pctStr = if (snap.isPrivacyMaskEnabled) {
                        "••%"
                    } else {
                        NumberFormatter.formatPercent(snap.monthBudgetPercent.toDouble(), snap.useArabicDigits, isAr)
                    }
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_month_title, snap.fiscalMonthName),
                        trailing = if (snap.hasMonthlyBudget) pctStr else null,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = spent,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    if (snap.hasMonthlyBudget && bucket != WidgetSizeBucket.COMPACT_2X1) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        WidgetProgressBar(if (snap.isPrivacyMaskEnabled) 0 else snap.monthBudgetPercent)
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        val limit = if (snap.isPrivacyMaskEnabled) {
                            "••••"
                        } else {
                            NumberFormatter.formatMinorAmount(
                                snap.monthBudgetLimitEgpMinor,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                        }
                        Text(
                            text = locCtx.getString(R.string.widget_month_limit, limit),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    } else if (!snap.hasMonthlyBudget && bucket != WidgetSizeBucket.COMPACT_2X1) {
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = locCtx.getString(R.string.widget_month_set_budget),
                            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }
                    if (bucket == WidgetSizeBucket.LARGE_4X4) {
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        val todayStr = if (snap.isPrivacyMaskEnabled) {
                            "••••"
                        } else {
                            NumberFormatter.formatMinorAmount(
                                snap.todaySpentEgpMinor,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                        }
                        Text(
                            text = locCtx.getString(R.string.widget_month_today_spend, todayStr),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        )
                    }
                }
            }
        }
    }
}

class MonthSpendWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthSpendWidget()
}

/** 2) Today's Budget widget */
class TodayBudgetWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "budgets")) { bucket ->
                    val remainingStr = if (snap.isPrivacyMaskEnabled) {
                        "••••"
                    } else if (snap.hasMonthlyBudget) {
                        NumberFormatter.formatMinorAmount(
                            snap.todayBudgetRemainingEgpMinor,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    } else {
                        NumberFormatter.formatMinorAmount(
                            snap.todaySpentEgpMinor,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    }
                    WidgetHeaderLine(
                        title = if (snap.hasMonthlyBudget) {
                            locCtx.getString(R.string.widget_today_remaining_title)
                        } else {
                            locCtx.getString(R.string.widget_today_spend_title)
                        },
                        trailing = if (snap.hasMonthlyBudget) locCtx.getString(R.string.widget_today_daily_badge) else null,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = remainingStr,
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        if (snap.hasMonthlyBudget) {
                            val pctUsedToday = if (snap.todayBudgetAllowanceEgpMinor > 0L) {
                                ((snap.todaySpentEgpMinor * 100.0) / snap.todayBudgetAllowanceEgpMinor).toInt()
                            } else 100
                            WidgetProgressBar(if (snap.isPrivacyMaskEnabled) 0 else pctUsedToday)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            val spentStr = if (snap.isPrivacyMaskEnabled) {
                                "••••"
                            } else {
                                NumberFormatter.formatMinorAmount(
                                    snap.todaySpentEgpMinor,
                                    "EGP",
                                    snap.useArabicDigits,
                                    isArabicLocale = isAr,
                                )
                            }
                            val allowStr = if (snap.isPrivacyMaskEnabled) {
                                "••••"
                            } else {
                                NumberFormatter.formatMinorAmount(
                                    snap.todayBudgetAllowanceEgpMinor,
                                    "EGP",
                                    snap.useArabicDigits,
                                    isArabicLocale = isAr,
                                )
                            }
                            Text(
                                text = locCtx.getString(R.string.widget_today_spent_of_limit, spentStr, allowStr),
                                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        } else {
                            Text(
                                text = locCtx.getString(R.string.widget_today_add_budget_hint),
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

class TodayBudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayBudgetWidget()
}

/** 3) Recent 3 Transactions widget */
class RecentTransactionsWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "expenses")) { bucket ->
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_recent_title),
                        trailing = if (snap.recentTransactions.isNotEmpty()) {
                            NumberFormatter.formatInt(snap.recentTransactions.size, snap.useArabicDigits, isAr)
                        } else null,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    if (snap.recentTransactions.isEmpty()) {
                        Text(
                            text = locCtx.getString(R.string.widget_recent_empty),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        )
                    } else {
                        val limit = when (bucket) {
                            WidgetSizeBucket.COMPACT_2X1 -> 1
                            WidgetSizeBucket.MEDIUM_4X2 -> 2
                            WidgetSizeBucket.LARGE_4X4 -> 3
                        }
                        snap.recentTransactions.take(limit).forEach { tx ->
                            val sign = if (tx.isExpense) "-" else "+"
                            val amtStr = if (snap.isPrivacyMaskEnabled) {
                                "••••"
                            } else {
                                sign + NumberFormatter.formatMinorAmount(
                                    tx.amountMinor,
                                    tx.currency,
                                    snap.useArabicDigits,
                                    isArabicLocale = isAr,
                                )
                            }
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable(widgetRouteAction(context, "expenses", editTxId = tx.id)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = tx.merchant,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                    )
                                    if (bucket == WidgetSizeBucket.LARGE_4X4) {
                                        Text(
                                            text = "${tx.categoryName} • ${FiscalDateUtils.formatArabicDate(tx.timestamp, snap.useArabicDigits, isArabic = isAr)}",
                                            style = TextStyle(
                                                color = GlanceTheme.colors.onSurfaceVariant,
                                                fontSize = 10.sp,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Spacer(modifier = GlanceModifier.width(6.dp))
                                Text(
                                    text = amtStr,
                                    style = TextStyle(
                                        color = if (tx.isExpense) GlanceTheme.colors.error else GlanceTheme.colors.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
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

class RecentTransactionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecentTransactionsWidget()
}

/** 4) Next Installment widget */
class NextInstallmentWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "installments")) { bucket ->
                    val inst = snap.nextInstallment
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_inst_title),
                        trailing = inst?.let {
                            when {
                                it.daysUntil <= 0 -> locCtx.getString(R.string.widget_inst_today)
                                it.daysUntil == 1 -> locCtx.getString(R.string.widget_inst_tomorrow)
                                else -> locCtx.getString(
                                    R.string.widget_inst_in_days,
                                    NumberFormatter.formatInt(it.daysUntil, snap.useArabicDigits, isAr),
                                )
                            }
                        },
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    if (inst == null) {
                        Text(
                            text = locCtx.getString(R.string.widget_inst_empty),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                        )
                    } else {
                        val amt = if (snap.isPrivacyMaskEnabled) {
                            "••••"
                        } else {
                            NumberFormatter.formatMinorAmount(
                                inst.monthlyAmountMinor,
                                "EGP",
                                snap.useArabicDigits,
                                isArabicLocale = isAr,
                            )
                        }
                        Text(
                            text = "${inst.title} • $amt",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 13.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                            Spacer(modifier = GlanceModifier.height(6.dp))
                            val pct = ((inst.paidCount * 100.0) / inst.monthsCount.coerceAtLeast(1)).toInt()
                            WidgetProgressBar(pct)
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            val paid = NumberFormatter.formatInt(inst.paidCount, snap.useArabicDigits, isAr)
                            val total = NumberFormatter.formatInt(inst.monthsCount, snap.useArabicDigits, isAr)
                            val dueStr = FiscalDateUtils.formatArabicDate(
                                inst.dueDateMillis,
                                snap.useArabicDigits,
                                isArabic = isAr,
                            )
                            Text(
                                text = locCtx.getString(R.string.widget_inst_progress, paid, total, dueStr),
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

class NextInstallmentWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextInstallmentWidget()
}
