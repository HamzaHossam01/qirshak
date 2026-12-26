package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import com.qirshak.app.ui.components.ConfirmDeleteDialog
import com.qirshak.app.ui.components.dialogTestTags
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.pricewatch.MonthlyMedianPoint
import com.qirshak.app.domain.pricewatch.PriceInflationCalculator
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PriceWatchListScreen(
    watches: List<PriceWatchEntity>,
    allPoints: List<PricePointEntity>,
    categories: List<CategoryEntity>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onCreateWatch: (name: String, keywords: String, unitLabel: String, categoryId: Long?) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    var showCreateDialog by remember { mutableStateOf(false) }
    val qirshakColors = LocalQirshakColors.current

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.title_price_watch)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("price_watch_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("price_watch_add_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.price_add_cd))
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
                            CircularProgressIndicator(modifier = Modifier.testTag("price_watch_loading"))
                            Text(stringResource(R.string.price_loading))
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
                                tint = LocalQirshakColors.current.expense,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(errorMessage, textAlign = TextAlign.Center)
                            Button(onClick = onRetry, modifier = Modifier.testTag("price_watch_retry_btn")) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                watches.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .padding(20.dp)
                                .widthIn(max = 480.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            EmptyStateCard(
                                title = stringResource(R.string.price_empty_title),
                                subtitle = stringResource(R.string.price_empty_subtitle),
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier.testTag("price_watch_empty_add_btn"),
                                shape = RoundedCornerShape(3.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.price_add_item))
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(watches, key = { it.id }) { watch ->
                            val summary = PriceInflationCalculator.summarize(
                                watchId = watch.id,
                                points = allPoints,
                                useArabicDigits = prefs.useArabicDigits,
                                isArabic = isArabicUi,
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("price_watch_card_${watch.id}")
                                    .clickable { onOpenDetail(watch.id) },
                            ) {
                                DashRule()
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = watch.name,
                                                style = DashType.cellValue,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = stringResource(R.string.price_unit, watch.unitLabel),
                                                style = DashType.rowSubtitle,
                                                color = LocalDashColors.current.ink3,
                                            )
                                        }
                                        val pct = summary.overallChangePercent
                                        if (summary.hasEnoughData && pct != null) {
                                            val isUp = pct > 0.0
                                            val badgeColor = if (isUp) qirshakColors.expense else qirshakColors.income
                                            val sign = if (isUp) "+" else "-"
                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = badgeColor.copy(alpha = 0.15f),
                                            ) {
                                                Text(
                                                    text = "\u2066$sign${NumberFormatter.formatPercent(abs(pct), prefs.useArabicDigits)}\u2069",
                                                    style = DashType.cellLabel,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = LocalDashColors.current.hair,
                                            ) {
                                                Text(
                                                    text = summary.insufficientMessage ?: stringResource(R.string.hint_needs_two_months),
                                                    style = DashType.rowSubtitle,
                                                    color = LocalDashColors.current.ink3,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val latestText = summary.latestUnitPriceMinor?.let {
                                            "${maskOrAmount(it)} / ${watch.unitLabel}"
                                        } ?: stringResource(R.string.price_none)
                                        Text(
                                            text = stringResource(R.string.price_latest, latestText),
                                            style = DashType.catLabel,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (summary.monthlySeries.size >= 2) {
                                            PriceSparkline(
                                                series = summary.monthlySeries,
                                                lineColor = if ((summary.overallChangePercent ?: 0.0) > 0.0) qirshakColors.expense else qirshakColors.income,
                                                modifier = Modifier
                                                    .width(96.dp)
                                                    .height(34.dp),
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
    }

    if (showCreateDialog) {
        CreatePriceWatchDialog(
            categories = categories.filter { it.type == TransactionType.EXPENSE },
            onDismiss = { showCreateDialog = false },
            onSave = { name, keywords, unitLabel, catId ->
                onCreateWatch(name, keywords, unitLabel, catId)
                showCreateDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatePriceWatchDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (name: String, keywords: String, unitLabel: String, categoryId: Long?) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf(context.getString(R.string.price_unit_default)) }
    var selectedCatId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        properties = inputSafeDialogProperties(name.isNotBlank() || keywords.isNotBlank() || unitLabel.isNotBlank()),
        onDismissRequest = onDismiss,
        // النافذة نافذة لوحدها: من غير السطر ده الوسوم جوّاها مش بتوصل لشجرة إمكانية الوصول.
        modifier = Modifier.dialogTestTags(),
        title = { Text(stringResource(R.string.price_watch_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.price_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_name_input"),
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text(stringResource(R.string.price_keywords_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_keywords_input"),
                )
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text(stringResource(R.string.price_unit_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_unit_input"),
                )
                Text(stringResource(R.string.price_category_hint), style = DashType.sectionTitle)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedCatId == null,
                        onClick = { selectedCatId = null },
                        label = { Text(stringResource(R.string.label_all_categories)) },
                    )
                    categories.take(8).forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, keywords, unitLabel, selectedCatId) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("pw_save_btn"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceWatchDetailScreen(
    watchId: Long,
    watch: PriceWatchEntity?,
    pointsFlow: Flow<List<PricePointEntity>>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onAddManualPoint: (watchId: Long, totalMinor: Long, qty: Double, dateMillis: Long, note: String) -> Unit,
    onDeletePoint: (PricePointEntity) -> Unit,
    onDeleteWatch: (PriceWatchEntity) -> Unit,
    onPreviewBackfill: suspend (PriceWatchEntity) -> List<TransactionEntity>,
    onApplyBackfill: (PriceWatchEntity, List<TransactionEntity>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val points by pointsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val qirshakColors = LocalQirshakColors.current

    var showAddPointDialog by remember { mutableStateOf(false) }
    var showBackfillDialog by remember { mutableStateOf(false) }
    var backfillCandidates by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pointDeleteTarget by remember { mutableStateOf<PricePointEntity?>(null) }

    LaunchedEffect(showBackfillDialog, watch) {
        if (showBackfillDialog && watch != null) {
            backfillCandidates = onPreviewBackfill(watch)
        }
    }

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)

    val summary = remember(watchId, points, prefs.useArabicDigits, isArabicUi) {
        PriceInflationCalculator.summarize(watchId, points, prefs.useArabicDigits, isArabic = isArabicUi)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(watch?.name ?: stringResource(R.string.price_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pw_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    if (watch != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("pw_delete_watch_btn"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.price_delete_cd))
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
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = LocalQirshakColors.current.expense, modifier = Modifier.size(48.dp))
                            Text(errorMessage, textAlign = TextAlign.Center)
                            Button(onClick = onClearError) { Text(stringResource(R.string.price_ok)) }
                        }
                    }
                }

                watch == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateCard(title = stringResource(R.string.price_missing_title), subtitle = stringResource(R.string.price_missing_subtitle))
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Actions row
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { showAddPointDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pw_add_point_btn"),
                                    shape = RoundedCornerShape(3.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.price_add_price))
                                }
                                OutlinedButton(
                                    onClick = { showBackfillDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pw_backfill_btn"),
                                    shape = RoundedCornerShape(3.dp),
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.price_link_old))
                                }
                            }
                        }

                        if (points.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = stringResource(R.string.price_no_points_title),
                                    subtitle = stringResource(R.string.price_no_points_subtitle),
                                )
                            }
                        } else {
                            // Summary card
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    DashRule()
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = LocalDashColors.current.accent)
                                            Text(stringResource(R.string.price_change_summary), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                                        }
                                        if (!summary.hasEnoughData) {
                                            Text(
                                                text = summary.insufficientMessage ?: stringResource(R.string.hint_needs_two_months),
                                                style = DashType.catLabel,
                                                color = LocalDashColors.current.ink3,
                                            )
                                        } else {
                                            val overall = summary.overallChangePercent ?: 0.0
                                            val mom = summary.lastMonthMoMPercent ?: 0.0
                                            val overallSign = if (overall >= 0) "+" else "-"
                                            val momSign = if (mom >= 0) "+" else "-"
                                            Text(
                                                text = stringResource(
                                    R.string.price_overall_change,
                                    overallSign + NumberFormatter.formatPercent(abs(overall), prefs.useArabicDigits),
                                ),
                                                style = DashType.rowTitle,
                                                fontWeight = FontWeight.Bold,
                                                color = if (overall > 0) qirshakColors.expense else qirshakColors.income,
                                            )
                                            Text(
                                                text = stringResource(
                                    R.string.price_mom_change,
                                    momSign + NumberFormatter.formatPercent(abs(mom), prefs.useArabicDigits),
                                ),
                                                style = DashType.catLabel,
                                            )
                                            Text(
                                                text = stringResource(
                                    R.string.price_first_last_month,
                                    maskOrAmount(summary.firstMonthMedianMinor ?: 0L),
                                    maskOrAmount(summary.lastMonthMedianMinor ?: 0L),
                                ),
                                                style = DashType.rowSubtitle,
                                                color = LocalDashColors.current.ink3,
                                            )
                                        }
                                    }
                                }
                            }

                            // Line chart across months
                            if (summary.monthlySeries.size >= 2) {
                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        DashRule()
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(stringResource(R.string.price_monthly_curve), style = DashType.upcomingAmount, fontWeight = FontWeight.Bold)
                                            PriceSparkline(
                                                series = summary.monthlySeries,
                                                lineColor = LocalDashColors.current.accent,
                                                showDots = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp),
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = summary.monthlySeries.first().labelAr,
                                                    style = DashType.rowSubtitle,
                                                    color = LocalDashColors.current.ink3,
                                                )
                                                Text(
                                                    text = summary.monthlySeries.last().labelAr,
                                                    style = DashType.rowSubtitle,
                                                    color = LocalDashColors.current.ink3,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Monthly table
                            item {
                                Text(stringResource(R.string.price_monthly_median, watch.unitLabel), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                            }
                            items(summary.monthlySeries, key = { it.yearMonth }) { row ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(row.labelAr, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = stringResource(
                                    R.string.price_readings,
                                    NumberFormatter.formatInt(row.sampleCount, prefs.useArabicDigits),
                                ),
                                                style = DashType.rowSubtitle,
                                                color = LocalDashColors.current.ink3,
                                            )
                                        }
                                        Text(
                                            text = maskOrAmount(row.medianPricePerUnitMinor),
                                            style = DashType.rowTitle,
                                            fontWeight = FontWeight.Bold,
                                            color = LocalDashColors.current.accent,
                                        )
                                    }
                                }
                            }

                            // Individual points
                            item {
                                Text(stringResource(R.string.price_log), style = DashType.rowTitle, fontWeight = FontWeight.Bold)
                            }
                            items(points.sortedByDescending { it.date }, key = { it.id }) { pt ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${maskOrAmount(pt.pricePerUnit)} / ${watch.unitLabel}",
                                                fontWeight = FontWeight.Bold,
                                            )
                                            val dateLabel = FiscalDateUtils.formatArabicDate(pt.date, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())
                                            val sourceLabel = if (pt.transactionId != null) {
                                stringResource(R.string.price_linked_to_tx)
                            } else {
                                stringResource(R.string.price_manual_entry)
                            }
                                            Text(
                                                text = "$dateLabel • $sourceLabel${if (pt.note.isNotBlank()) " • ${pt.note}" else ""}",
                                                style = DashType.rowSubtitle,
                                                color = LocalDashColors.current.ink3,
                                            )
                                        }
                                        IconButton(
                                            onClick = { pointDeleteTarget = pt },
                                            modifier = Modifier.testTag("pw_point_delete_btn"),
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.price_delete_reading), tint = LocalQirshakColors.current.expense)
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

    if (showAddPointDialog && watch != null) {
        var amountText by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var noteText by remember { mutableStateOf("") }

        AlertDialog(
            properties = inputSafeDialogProperties(amountText.isNotBlank() || qtyText.isNotBlank() || noteText.isNotBlank()),
            onDismissRequest = { showAddPointDialog = false },
            modifier = Modifier.dialogTestTags(),
            title = { Text(stringResource(R.string.price_add_price_title, watch.name)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(stringResource(R.string.price_total_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pw_point_amount_input"),
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text(stringResource(R.string.price_quantity, watch.unitLabel)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pw_point_qty_input"),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.price_note_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                val parsedMinor = NumberFormatter.parseAmountToMinor(amountText)
                val parsedQty = NumberFormatter.normalizeToLatinDigits(qtyText).toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                Button(
                    onClick = {
                        if (parsedMinor != null && parsedMinor > 0L) {
                            onAddManualPoint(watch.id, parsedMinor, parsedQty, System.currentTimeMillis(), noteText)
                            showAddPointDialog = false
                        }
                    },
                    enabled = parsedMinor != null && parsedMinor > 0L,
                    modifier = Modifier.testTag("pw_point_save_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddPointDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showBackfillDialog && watch != null) {
        val checkedMap = remember(backfillCandidates) {
            mutableStateMapOf<Long, Boolean>().apply {
                backfillCandidates.forEach { put(it.id, true) }
            }
        }
        AlertDialog(
            onDismissRequest = { showBackfillDialog = false },
            title = { Text(stringResource(R.string.price_link_title)) },
            text = {
                if (backfillCandidates.isEmpty()) {
                    Text(stringResource(R.string.price_link_none, watch.name))
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                        stringResource(
                            R.string.price_matches_found,
                            NumberFormatter.formatInt(backfillCandidates.size, prefs.useArabicDigits),
                        )
                    )
                        backfillCandidates.forEach { tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { checkedMap[tx.id] = !(checkedMap[tx.id] ?: false) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checkedMap[tx.id] ?: false,
                                    onCheckedChange = { checkedMap[tx.id] = it },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.merchant, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${maskOrAmount(tx.amount)} • ${FiscalDateUtils.formatArabicDate(tx.timestamp, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())}",
                                        style = DashType.rowSubtitle,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val chosen = backfillCandidates.filter { checkedMap[it.id] == true }
                Button(
                    onClick = {
                        onApplyBackfill(watch, chosen)
                        showBackfillDialog = false
                    },
                    enabled = chosen.isNotEmpty(),
                    modifier = Modifier.testTag("pw_backfill_confirm_btn"),
                ) { Text(stringResource(R.string.price_link_selected)) }
            },
            dismissButton = {
                TextButton(onClick = { showBackfillDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showDeleteConfirm && watch != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.price_delete_title)) },
            text = { Text(stringResource(R.string.price_delete_body, watch.name)) },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteWatch(watch)
                    onBack()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    pointDeleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = watch?.name?.let { stringResource(R.string.confirm_delete_named_title, it) }
                ?: stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_message),
            confirmTag = "pw_point_delete_confirm_btn",
            onConfirm = {
                onDeletePoint(target)
                pointDeleteTarget = null
            },
            onDismiss = { pointDeleteTarget = null },
        )
    }
}

@Composable
private fun PriceSparkline(
    series: List<MonthlyMedianPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    showDots: Boolean = false,
) {
    Canvas(modifier = modifier) {
        if (series.size < 2) return@Canvas
        val values = series.map { it.medianPricePerUnitMinor.toFloat() }
        val minVal = values.minOrNull() ?: 0f
        val maxVal = values.maxOrNull() ?: 1f
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f
        val pad = if (showDots) 10f else 4f
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)
        val stepX = w / (values.size - 1).coerceAtLeast(1)

        val path = Path()
        val points = values.mapIndexed { idx, v ->
            val x = pad + idx * stepX
            val normY = (v - minVal) / range
            val y = pad + h - (normY * h)
            Offset(x, y)
        }
        points.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = if (showDots) 4f else 2.5f, cap = StrokeCap.Round),
        )
        if (showDots) {
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 7f, center = pt)
            }
        }
    }
}
