package com.qirshak.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.qirshak.app.MainActivity
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.ui.theme.DarkColorScheme
import com.qirshak.app.ui.theme.LightColorScheme
import com.qirshak.app.ui.theme.PureWhiteColorScheme

enum class WidgetSizeBucket {
    COMPACT_2X1,
    MEDIUM_4X2,
    LARGE_4X4,
}

object WidgetSizing {
    val SIZE_2X1 = DpSize(110.dp, 56.dp)
    val SIZE_4X2 = DpSize(240.dp, 110.dp)
    val SIZE_4X4 = DpSize(240.dp, 220.dp)

    val responsiveMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_2X1, SIZE_4X2, SIZE_4X4),
    )

    @Composable
    fun currentBucket(): WidgetSizeBucket {
        val size = LocalSize.current
        return when {
            size.height >= 200.dp -> WidgetSizeBucket.LARGE_4X4
            size.width >= 200.dp || size.height >= 100.dp -> WidgetSizeBucket.MEDIUM_4X2
            else -> WidgetSizeBucket.COMPACT_2X1
        }
    }
}

@Composable
fun QirshakWidgetTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val colors = when (themeMode) {
        ThemeMode.SYSTEM -> ColorProviders(light = LightColorScheme, dark = DarkColorScheme)
        ThemeMode.LIGHT -> ColorProviders(light = LightColorScheme, dark = LightColorScheme)
        ThemeMode.DARK -> ColorProviders(light = DarkColorScheme, dark = DarkColorScheme)
        ThemeMode.PURE_WHITE -> ColorProviders(light = PureWhiteColorScheme, dark = PureWhiteColorScheme)
    }
    GlanceTheme(colors = colors, content = content)
}

fun widgetRouteAction(
    context: Context,
    route: String,
    editTxId: Long = -1L,
): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (editTxId > 0L) {
            putExtra(NotificationHelper.EXTRA_EDIT_TX_ID, editTxId)
        } else {
            putExtra(NotificationHelper.EXTRA_OPEN_ROUTE, route)
        }
    }
    return actionStartActivity(intent)
}

@Composable
fun WidgetContainer(
    onClickAction: Action,
    content: @Composable (WidgetSizeBucket) -> Unit,
) {
    val bucket = WidgetSizing.currentBucket()
    val pad = if (bucket == WidgetSizeBucket.COMPACT_2X1) 10.dp else 14.dp
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .clickable(onClickAction)
            .padding(pad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(bucket)
    }
}

@Composable
fun WidgetHeaderLine(
    title: String,
    trailing: String? = null,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun WidgetProgressBar(percent: Int) {
    val clamped = (percent.coerceIn(0, 100) / 100f)
    val indicatorColor = if (percent >= 100) {
        GlanceTheme.colors.error
    } else {
        GlanceTheme.colors.primary
    }
    LinearProgressIndicator(
        progress = clamped,
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(6.dp),
        color = indicatorColor,
        backgroundColor = GlanceTheme.colors.surfaceVariant,
    )
}

@Composable
fun WidgetActionPill(
    label: String,
    action: Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(
        modifier = modifier
            .background(GlanceTheme.colors.primaryContainer)
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .clickable(action),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

object QirshakWidgetUpdater {
    suspend fun updateAll(context: Context) {
        val appCtx = context.applicationContext
        runCatching { MonthSpendWidget().updateAll(appCtx) }
        runCatching { TodayBudgetWidget().updateAll(appCtx) }
        runCatching { RecentTransactionsWidget().updateAll(appCtx) }
        runCatching { NextInstallmentWidget().updateAll(appCtx) }
        runCatching { GoldPriceWidget().updateAll(appCtx) }
        runCatching { QirshakQuickAddWidget().updateAll(appCtx) }
        runCatching { WeeklySummaryWidget().updateAll(appCtx) }
        runCatching { SavingsGoalsWidget().updateAll(appCtx) }
        runCatching { DailyRuleWidget().updateAll(appCtx) }
    }
}
