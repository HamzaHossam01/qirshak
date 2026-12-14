package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.burnrate.BurnRateResult
import com.qirshak.app.domain.burnrate.BurnRateStatus
import com.qirshak.app.domain.burnrate.BurnRateVerdict
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurnRateDetailScreen(
    burnRate: BurnRateResult,
    prefs: UserPreferences,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val qirshakColors = LocalQirshakColors.current

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)

    fun formatDate(date: LocalDate?): String {
        if (date == null) return "—"
        val dayStr = NumberFormatter.formatInt(date.dayOfMonth, prefs.useArabicDigits)
        val monthStr = FiscalDateUtils.arabicMonthName(date.monthValue, isArabicUi)
        val yearStr = NumberFormatter.formatInt(date.year, prefs.useArabicDigits)
        return "$dayStr $monthStr $yearStr"
    }

    Scaffold(
        modifier = modifier.testTag("burn_rate_screen"),
        topBar = {
            DashTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_burn_rate),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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

                burnRate.status == BurnRateStatus.INSUFFICIENT_DAYS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.burn_data_missing),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = burnRate.summarySentence,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                val progress = (burnRate.elapsedDays.toFloat() / 7f).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    trackColor = qirshakColors.progressTrack,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.burn_days_logged, NumberFormatter.formatInt(burnRate.elapsedDays, prefs.useArabicDigits), NumberFormatter.formatInt(7, prefs.useArabicDigits)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                burnRate.status == BurnRateStatus.NO_BUDGET || burnRate.status == BurnRateStatus.ZERO_SPEND -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyStateCard(
                            title = stringResource(R.string.burn_rate_card_title),
                            subtitle = burnRate.summarySentence,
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
                        // Summary Hero Card with Verdict Badge
                        item {
                            val containerColor = when (burnRate.verdict) {
                                BurnRateVerdict.DEFICIT -> MaterialTheme.colorScheme.errorContainer
                                BurnRateVerdict.TIGHT -> qirshakColors.warning.copy(alpha = 0.18f)
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                            val contentColor = when (burnRate.verdict) {
                                BurnRateVerdict.DEFICIT -> MaterialTheme.colorScheme.onErrorContainer
                                BurnRateVerdict.TIGHT -> qirshakColors.warning
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            }
                            val statusIcon = when (burnRate.verdict) {
                                BurnRateVerdict.DEFICIT -> Icons.AutoMirrored.Filled.TrendingDown
                                BurnRateVerdict.TIGHT -> Icons.Default.WarningAmber
                                else -> Icons.Default.CheckCircle
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("burn_rate_hero_card"),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = containerColor,
                                    contentColor = contentColor,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = statusIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.burn_rate_card_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }

                                        // Verdict badge
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = when (burnRate.verdict) {
                                                BurnRateVerdict.SAFE -> qirshakColors.income.copy(alpha = 0.2f)
                                                BurnRateVerdict.TIGHT -> qirshakColors.warning.copy(alpha = 0.25f)
                                                BurnRateVerdict.DEFICIT -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                        ) {
                                            Text(
                                                text = stringResource(when (burnRate.verdict) { BurnRateVerdict.SAFE -> R.string.burn_verdict_safe; BurnRateVerdict.TIGHT -> R.string.burn_verdict_tight; BurnRateVerdict.DEFICIT -> R.string.burn_verdict_deficit; BurnRateVerdict.INSUFFICIENT -> R.string.burn_verdict_insufficient; }),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = when (burnRate.verdict) {
                                                    BurnRateVerdict.SAFE -> qirshakColors.income
                                                    BurnRateVerdict.TIGHT -> qirshakColors.warning
                                                    BurnRateVerdict.DEFICIT -> MaterialTheme.colorScheme.error
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = burnRate.summarySentence,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        // Stats Grid Row 1: متبقي لآخر الشهر + المتبقي من الميزانية
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.burn_until_month_end),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.burn_remaining_days, NumberFormatter.formatInt(burnRate.remainingDays, prefs.useArabicDigits)),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.burn_rate_remaining_budget),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = maskOrAmount(burnRate.remainingBudgetMinor),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Stats Grid Row 2: معدل الصرف الحالي + المعدل اليومي المسموح والفرق
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.burn_rate_daily_rate),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = maskOrAmount(burnRate.dailyRateMinor),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.burn_allowed_remaining),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = maskOrAmount(burnRate.targetDailyRateMinor),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (burnRate.dailyRateDiffMinor != 0L) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            val diffLabel = if (burnRate.dailyRateDiffMinor > 0) {
                                                stringResource(R.string.burn_above_rate, maskOrAmount(burnRate.dailyRateDiffMinor))
                                            } else {
                                                stringResource(R.string.burn_below_rate, maskOrAmount(-burnRate.dailyRateDiffMinor))
                                            }
                                            val diffColor = if (burnRate.dailyRateDiffMinor > 0) MaterialTheme.colorScheme.error else qirshakColors.income
                                            Text(
                                                text = diffLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = diffColor,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Stats Grid Row 3: تاريخ النفاد المتوقع أو الفائض
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = stringResource(R.string.burn_rate_expected_date),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatDate(burnRate.runoutDate),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        val label = if (burnRate.surplusMinor != null && burnRate.surplusMinor > 0L) {
                                            stringResource(R.string.burn_rate_surplus)
                                        } else {
                                            stringResource(R.string.burn_rate_diff_days)
                                        }
                                        val value = if (burnRate.surplusMinor != null && burnRate.surplusMinor > 0L) {
                                            maskOrAmount(burnRate.surplusMinor)
                                        } else {
                                            val diff = burnRate.daysBeforeMonthEnd ?: 0
                                            stringResource(R.string.burn_days_early, NumberFormatter.formatInt(diff, prefs.useArabicDigits))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Canvas Cumulative Spend vs Budget Pace Line
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("burn_rate_canvas_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.burn_rate_pace_chart),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Legend
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.burn_actual_spend),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.outline),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.burn_budget_pace),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    val primaryColor = MaterialTheme.colorScheme.primary
                                    val paceColor = MaterialTheme.colorScheme.outline
                                    val points = burnRate.pacePoints
                                    val totalPoints = points.size.coerceAtLeast(1)
                                    val maxVal = maxOf(
                                        burnRate.budgetMinor,
                                        burnRate.spentSoFarMinor,
                                        1L,
                                    ).toFloat()

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .testTag("burn_rate_canvas"),
                                    ) {
                                        val canvasWidth = size.width
                                        val canvasHeight = size.height
                                        val bottomPad = 24f
                                        val topPad = 16f
                                        val plotHeight = canvasHeight - bottomPad - topPad

                                        // Draw budget pace dashed line
                                        val pacePath = Path()
                                        points.forEachIndexed { idx, pt ->
                                            val x = (idx.toFloat() / (totalPoints - 1).coerceAtLeast(1).toFloat()) * canvasWidth
                                            val y = topPad + plotHeight * (1f - (pt.budgetPaceMinor.toFloat() / maxVal).coerceIn(0f, 1f))
                                            if (idx == 0) pacePath.moveTo(x, y) else pacePath.lineTo(x, y)
                                        }
                                        drawPath(
                                            path = pacePath,
                                            color = paceColor,
                                            style = Stroke(
                                                width = 3.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                                            ),
                                        )

                                        // Draw actual spend solid line
                                        val actualPoints = points.filter { it.isActual && it.cumulativeSpendMinor >= 0L }
                                        if (actualPoints.isNotEmpty()) {
                                            val actualPath = Path()
                                            actualPoints.forEachIndexed { idx, pt ->
                                                val pointIndex = pt.dayIndex - 1
                                                val x = (pointIndex.toFloat() / (totalPoints - 1).coerceAtLeast(1).toFloat()) * canvasWidth
                                                val y = topPad + plotHeight * (1f - (pt.cumulativeSpendMinor.toFloat() / maxVal).coerceIn(0f, 1f))
                                                if (idx == 0) actualPath.moveTo(x, y) else actualPath.lineTo(x, y)
                                            }
                                            drawPath(
                                                path = actualPath,
                                                color = primaryColor,
                                                style = Stroke(width = 4.dp.toPx()),
                                            )

                                            // Draw dots on actual points
                                            actualPoints.forEach { pt ->
                                                val pointIndex = pt.dayIndex - 1
                                                val x = (pointIndex.toFloat() / (totalPoints - 1).coerceAtLeast(1).toFloat()) * canvasWidth
                                                val y = topPad + plotHeight * (1f - (pt.cumulativeSpendMinor.toFloat() / maxVal).coerceIn(0f, 1f))
                                                drawCircle(
                                                    color = primaryColor,
                                                    radius = 4.dp.toPx(),
                                                    center = Offset(x, y),
                                                )
                                            }
                                        }
                                    }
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
