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
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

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
    var showCreateDialog by remember { mutableStateOf(false) }
    val qirshakColors = LocalQirshakColors.current

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits)

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text("عدّاد غلاء الأسعار") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("price_watch_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("price_watch_add_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "إضافة سلعة")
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
                            Text("جاري تحميل الأسعار…")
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
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(errorMessage, textAlign = TextAlign.Center)
                            Button(onClick = onRetry, modifier = Modifier.testTag("price_watch_retry_btn")) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة")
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
                                title = "لسه مفيش سلع متراقبة",
                                subtitle = "ضيف سلعة زي اللبن أو البنزين أو القهوة، وقرشك هيلتقط أسعارها تلقائيًا من مصاريفك.",
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier.testTag("price_watch_empty_add_btn"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة سلعة للمراقبة")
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
                            )
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("price_watch_card_${watch.id}")
                                    .clickable { onOpenDetail(watch.id) },
                            ) {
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
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "الوحدة: ${watch.unitLabel} • كلمات: ${watch.keywords}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        val pct = summary.overallChangePercent
                                        if (summary.hasEnoughData && pct != null) {
                                            val isUp = pct > 0.0
                                            val badgeColor = if (isUp) qirshakColors.expense else qirshakColors.income
                                            val sign = if (isUp) "+" else "-"
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = badgeColor.copy(alpha = 0.15f),
                                            ) {
                                                Text(
                                                    text = "$sign${NumberFormatter.formatPercent(abs(pct), prefs.useArabicDigits)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            ) {
                                                Text(
                                                    text = summary.insufficientMessage ?: "محتاج شهرين على الأقل",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        } ?: "مفيش أسعار مسجلة"
                                        Text(
                                            text = "آخر سعر: $latestText",
                                            style = MaterialTheme.typography.bodyMedium,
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
    var name by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("وحدة") }
    var selectedCatId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مراقبة سعر سلعة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم السلعة (مثلاً: كيلو لبن)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_name_input"),
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("كلمات مطابقة مفصولة بفاصلة (لبن، حليب)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_keywords_input"),
                )
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("الوحدة (لتر / كيلو / كوب / وحدة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pw_unit_input"),
                )
                Text("تصنيف اختياري لتضييق المطابقة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedCatId == null,
                        onClick = { selectedCatId = null },
                        label = { Text("كل التصنيفات") },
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
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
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
    val points by pointsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val qirshakColors = LocalQirshakColors.current

    var showAddPointDialog by remember { mutableStateOf(false) }
    var showBackfillDialog by remember { mutableStateOf(false) }
    var backfillCandidates by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(showBackfillDialog, watch) {
        if (showBackfillDialog && watch != null) {
            backfillCandidates = onPreviewBackfill(watch)
        }
    }

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits)

    val summary = remember(watchId, points, prefs.useArabicDigits) {
        PriceInflationCalculator.summarize(watchId, points, prefs.useArabicDigits)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(watch?.name ?: "تفاصيل السلعة") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pw_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (watch != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("pw_delete_watch_btn"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف السلعة")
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
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                            Text(errorMessage, textAlign = TextAlign.Center)
                            Button(onClick = onClearError) { Text("حسناً") }
                        }
                    }
                }

                watch == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateCard(title = "السلعة غير موجودة", subtitle = "ربما تم حذفها.")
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
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ضيف سعر")
                                }
                                OutlinedButton(
                                    onClick = { showBackfillDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pw_backfill_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("اربط حركات قديمة")
                                }
                            }
                        }

                        if (points.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "مفيش نقاط أسعار مسجلة",
                                    subtitle = "سجّل سعر يدوي أو اضغط «اربط حركات قديمة» لاستخراج أسعار سابقة من مصاريفك.",
                                )
                            }
                        } else {
                            // Summary card
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("ملخص التغير السعري", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        if (!summary.hasEnoughData) {
                                            Text(
                                                text = summary.insufficientMessage ?: "محتاج شهرين على الأقل",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        } else {
                                            val overall = summary.overallChangePercent ?: 0.0
                                            val mom = summary.lastMonthMoMPercent ?: 0.0
                                            val overallSign = if (overall >= 0) "+" else "-"
                                            val momSign = if (mom >= 0) "+" else "-"
                                            Text(
                                                text = "التغير الإجمالي من أول شهر: $overallSign${NumberFormatter.formatPercent(abs(overall), prefs.useArabicDigits)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (overall > 0) qirshakColors.expense else qirshakColors.income,
                                            )
                                            Text(
                                                text = "تغير آخر شهر عن اللي قبله: $momSign${NumberFormatter.formatPercent(abs(mom), prefs.useArabicDigits)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            Text(
                                                text = "متوسط أول شهر: ${maskOrAmount(summary.firstMonthMedianMinor ?: 0L)} • آخر شهر: ${maskOrAmount(summary.lastMonthMedianMinor ?: 0L)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            // Line chart across months
                            if (summary.monthlySeries.size >= 2) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text("منحنى متوسط السعر الشهري (الوسيط)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            PriceSparkline(
                                                series = summary.monthlySeries,
                                                lineColor = MaterialTheme.colorScheme.primary,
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
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = summary.monthlySeries.last().labelAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Monthly table
                            item {
                                Text("الوسيط الشهري لكل ${watch.unitLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(summary.monthlySeries, key = { it.yearMonth }) { row ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                                                text = "${NumberFormatter.formatInt(row.sampleCount, prefs.useArabicDigits)} قراءات",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = maskOrAmount(row.medianPricePerUnitMinor),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            // Individual points
                            item {
                                Text("سجل الأسعار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(points.sortedByDescending { it.date }, key = { it.id }) { pt ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                                            val dateLabel = FiscalDateUtils.formatArabicDate(pt.date, prefs.useArabicDigits)
                                            val sourceLabel = if (pt.transactionId != null) "مربوط بعملية" else "إدخال يدوي"
                                            Text(
                                                text = "$dateLabel • $sourceLabel${if (pt.note.isNotBlank()) " • ${pt.note}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { onDeletePoint(pt) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف القراءة", tint = MaterialTheme.colorScheme.error)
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
            onDismissRequest = { showAddPointDialog = false },
            title = { Text("إضافة سعر لـ ${watch.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("المبلغ الإجمالي (ج.م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pw_point_amount_input"),
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("الكمية (${watch.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pw_point_qty_input"),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("ملاحظة أو مكان الشراء (اختياري)") },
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
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPointDialog = false }) { Text("إلغاء") }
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
            title = { Text("ربط حركات قديمة") },
            text = {
                if (backfillCandidates.isEmpty()) {
                    Text("مفيش حركات قديمة مطابقة لـ «${watch.name}» غير مربوطة بالفعل.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("اتلقى ${NumberFormatter.formatInt(backfillCandidates.size, prefs.useArabicDigits)} حركة مطابقة:")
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
                                        text = "${maskOrAmount(tx.amount)} • ${FiscalDateUtils.formatArabicDate(tx.timestamp, prefs.useArabicDigits)}",
                                        style = MaterialTheme.typography.bodySmall,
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
                ) { Text("ربط المحدد") }
            },
            dismissButton = {
                TextButton(onClick = { showBackfillDialog = false }) { Text("إغاء") }
            },
        )
    }

    if (showDeleteConfirm && watch != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف السلعة؟") },
            text = { Text("سيتم حذف «${watch.name}» وكل سجل أسعارها.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteWatch(watch)
                    onBack()
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            },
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
            style = Stroke(width = if (showDots) 5f else 4f, cap = StrokeCap.Round),
        )
        if (showDots) {
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 7f, center = pt)
            }
        }
    }
}
