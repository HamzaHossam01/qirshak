package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.summary.SummaryDeltaDirection
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.DayOfWeek
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklySummaryScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onAddExpense: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val qirshakColors = LocalQirshakColors.current
    var weekOffset by remember { mutableIntStateOf(0) }

    val weekStartDay = DayOfWeek.of(prefs.weekStartDay.coerceIn(1, 7))
    val refDate = remember(weekOffset) {
        LocalDate.now().plusWeeks(weekOffset.toLong())
    }
    val summary = remember(transactions, categories, weekStartDay, refDate, prefs.useArabicDigits, prefs.ratesMap()) {
        WeeklySummaryGenerator.generate(
            transactions = transactions,
            categories = categories,
            weekStartDay = weekStartDay,
            referenceDate = refDate,
            rates = prefs.ratesMap(),
            useArabicDigits = prefs.useArabicDigits,
        )
    }

    val rangeLabel = remember(summary.weekStartDate, summary.weekEndDate, prefs.useArabicDigits) {
        WeeklySummaryGenerator.formatDateRangeAr(
            summary.weekStartDate,
            summary.weekEndDate,
            prefs.useArabicDigits,
        )
    }

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits)

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.title_where_money_goes)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("weekly_summary_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    if (!isLoading && errorMessage == null && !summary.isEmptyWeek) {
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary.shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.ws_share_chooser)))
                            },
                            modifier = Modifier.testTag("weekly_summary_share_btn"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.ws_share_cd))
                        }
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
                            CircularProgressIndicator(modifier = Modifier.testTag("weekly_summary_loading"))
                            Text(stringResource(R.string.ws_preparing), style = MaterialTheme.typography.bodyMedium)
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
                                imageVector = Icons.Filled.ErrorOutline,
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
                                modifier = Modifier.testTag("weekly_summary_retry_btn"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Week selector bar
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { weekOffset -= 1 },
                                        modifier = Modifier.testTag("weekly_prev_btn"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.ws_prev_week))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (weekOffset == 0) stringResource(R.string.ws_current_week) else rangeLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = rangeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { if (weekOffset < 0) weekOffset += 1 },
                                        enabled = weekOffset < 0,
                                        modifier = Modifier.testTag("weekly_next_btn"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.ws_next_week))
                                    }
                                }
                            }
                        }

                        if (summary.isEmptyWeek) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Insights,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Text(
                                            text = summary.narrative,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = summary.comparisonText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Button(
                                            onClick = onAddExpense,
                                            modifier = Modifier.testTag("weekly_summary_empty_add_btn"),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.ws_log_expense))
                                        }
                                    }
                                }
                            }
                        } else {
                            // Hero narrative card
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(qirshakColors.heroStart, qirshakColors.heroEnd),
                                            ),
                                        )
                                        .padding(20.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = summary.headline,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = qirshakColors.onHero,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = qirshakColors.heroPillContainer,
                                            ) {
                                                val deltaBadge = when (summary.deltaDirection) {
                                                    SummaryDeltaDirection.HIGHER -> stringResource(
                                                        R.string.ws_higher,
                                                        NumberFormatter.formatPercent((summary.deltaPercent ?: 0).toDouble(), prefs.useArabicDigits),
                                                    )
                                                    SummaryDeltaDirection.LOWER -> stringResource(
                                                        R.string.ws_lower,
                                                        NumberFormatter.formatPercent((summary.deltaPercent ?: 0).toDouble(), prefs.useArabicDigits),
                                                    )
                                                    SummaryDeltaDirection.EQUAL -> stringResource(R.string.ws_equal)
                                                    SummaryDeltaDirection.NO_PREVIOUS_DATA -> stringResource(R.string.ws_first_week)
                                                }
                                                Text(
                                                    text = deltaBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = qirshakColors.onHero,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        Text(
                                            text = if (summary.isIncomeOnly) maskOrAmount(summary.totalIncomeMinor) else maskOrAmount(summary.totalExpenseMinor),
                                            style = MaterialTheme.typography.displayMedium,
                                            fontWeight = FontWeight.Black,
                                            color = qirshakColors.onHero,
                                        )

                                        Text(
                                            text = if (prefs.isPrivacyMaskEnabled) stringResource(R.string.ws_privacy_hidden) else summary.narrative,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = qirshakColors.onHeroSecondary,
                                        )

                                        Text(
                                            text = summary.comparisonText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = qirshakColors.onHero,
                                        )

                                        summary.biggestIncreaseText?.let { riser ->
                                            Text(
                                                text = if (prefs.isPrivacyMaskEnabled) {
                                                    stringResource(R.string.ws_biggest_riser_hidden)
                                                } else {
                                                    riser
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = qirshakColors.onHeroSecondary,
                                                modifier = Modifier.testTag("weekly_biggest_riser"),
                                            )
                                        }
                                    }
                                }
                            }

                            // Highlights row: avg daily, peak day, top merchant
                            if (!summary.isIncomeOnly) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.ws_avg_day),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = maskOrAmount(summary.averageDailyExpenseMinor),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                        Card(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Filled.CalendarToday,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.ws_peak_day),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Text(
                                                    text = summary.peakDayName ?: "—",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = maskOrAmount(summary.peakDayAmountMinor),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (summary.topMerchantName != null) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Storefront,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Column {
                                                        Text(
                                                            text = stringResource(R.string.ws_top_place),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Text(
                                                            text = summary.topMerchantName,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = maskOrAmount(summary.topMerchantAmountMinor),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.ws_times, NumberFormatter.formatInt(summary.topMerchantCount, prefs.useArabicDigits)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = stringResource(R.string.ws_category_split),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                items(summary.categoryBreakdown, key = { it.categoryId }) { item ->
                                    val barColor = runCatching {
                                        Color(item.colorHex.toColorInt())
                                    }.getOrDefault(MaterialTheme.colorScheme.primary)
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(barColor),
                                                    )
                                                    Text(
                                                        text = item.categoryName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                                Text(
                                                    text = "${maskOrAmount(item.amountMinor)} (${NumberFormatter.formatPercent(item.percent.toDouble(), prefs.useArabicDigits)})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (item.percent / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = barColor,
                                                trackColor = qirshakColors.progressTrack,
                                            )
                                        }
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, summary.shareText)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.ws_share_chooser)))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("weekly_summary_share_footer_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.ws_share_week))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
