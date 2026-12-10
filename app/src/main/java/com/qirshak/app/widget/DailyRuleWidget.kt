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
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.repository.WidgetDataRepository
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** 9) Daily Rule widget (net remaining allowance for today) */
class DailyRuleWidget : GlanceAppWidget(), KoinComponent {
    private val widgetRepo: WidgetDataRepository by inject()
    override val sizeMode: SizeMode = WidgetSizing.responsiveMode

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val snap = widgetRepo.loadSnapshot()
        val rule = snap.dailyRule
        provideContent {
            QirshakWidgetTheme(snap.themeMode) {
                WidgetContainer(onClickAction = widgetRouteAction(context, "daily_rule")) { bucket ->
                    val trailing = when {
                        snap.isPrivacyMaskEnabled -> null
                        rule.status == DailyRuleStatus.NO_BUDGET -> null
                        else -> locCtx.getString(
                            R.string.widget_daily_rule_days_left,
                            NumberFormatter.formatInt(rule.daysRemaining, snap.useArabicDigits, isAr),
                        )
                    }
                    WidgetHeaderLine(
                        title = locCtx.getString(R.string.widget_daily_rule_title),
                        trailing = trailing,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))

                    val mainText = when {
                        snap.isPrivacyMaskEnabled -> "••••"
                        rule.status == DailyRuleStatus.NO_BUDGET -> locCtx.getString(R.string.widget_daily_rule_set_budget)
                        rule.status == DailyRuleStatus.DEPLETED -> NumberFormatter.formatMinorAmount(
                            0L,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                        rule.status == DailyRuleStatus.OVERSPENT_TODAY -> locCtx.getString(R.string.widget_daily_rule_overspent)
                        else -> NumberFormatter.formatMinorAmount(
                            rule.todayRemainingMinor,
                            "EGP",
                            snap.useArabicDigits,
                            isArabicLocale = isAr,
                        )
                    }
                    val mainColor = when (rule.status) {
                        DailyRuleStatus.DEPLETED, DailyRuleStatus.OVERSPENT_TODAY -> GlanceTheme.colors.error
                        else -> GlanceTheme.colors.primary
                    }
                    Text(
                        text = mainText,
                        style = TextStyle(
                            color = mainColor,
                            fontSize = if (bucket == WidgetSizeBucket.COMPACT_2X1) 15.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )

                    if (bucket != WidgetSizeBucket.COMPACT_2X1) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        when (rule.status) {
                            DailyRuleStatus.NO_BUDGET -> {
                                Text(
                                    text = locCtx.getString(R.string.widget_daily_rule_set_budget_hint),
                                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                                    maxLines = 2,
                                )
                            }
                            DailyRuleStatus.DEPLETED -> {
                                Text(
                                    text = rule.messageAr,
                                    style = TextStyle(color = GlanceTheme.colors.error, fontSize = 11.sp),
                                    maxLines = 2,
                                )
                            }
                            DailyRuleStatus.OK, DailyRuleStatus.OVERSPENT_TODAY -> {
                                val pct = if (rule.dailyAllowanceMinor > 0L) {
                                    ((rule.todaySpentMinor * 100.0) / rule.dailyAllowanceMinor).toInt()
                                } else {
                                    100
                                }
                                WidgetProgressBar(if (snap.isPrivacyMaskEnabled) 0 else pct)
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                val subText = if (snap.isPrivacyMaskEnabled) {
                                    locCtx.getString(R.string.widget_daily_rule_privacy_active)
                                } else {
                                    val allowStr = NumberFormatter.formatMinorAmount(
                                        rule.dailyAllowanceMinor,
                                        "EGP",
                                        snap.useArabicDigits,
                                        isArabicLocale = isAr,
                                    )
                                    val spentStr = NumberFormatter.formatMinorAmount(
                                        rule.todaySpentMinor,
                                        "EGP",
                                        snap.useArabicDigits,
                                        isArabicLocale = isAr,
                                    )
                                    locCtx.getString(R.string.widget_daily_rule_allowed_spent, allowStr, spentStr)
                                }
                                Text(
                                    text = subText,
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
}

class DailyRuleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyRuleWidget()
}
