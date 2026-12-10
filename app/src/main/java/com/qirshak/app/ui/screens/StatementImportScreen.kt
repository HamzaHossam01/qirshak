package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.core.util.PdfExtractor
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.parser.ParsedStatementRow
import com.qirshak.app.ui.components.CategoryIconMapper
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.viewmodel.StatementImportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementImportScreen(
    state: StatementImportUiState,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onParseText: (text: String, sourceName: String) -> Unit,
    onParseFile: (uri: Uri, fileName: String) -> Unit,
    onToggleRow: (rawIndex: Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onSelectNewOnly: () -> Unit,
    onUpdateCategory: (rawIndex: Int, newCategoryId: Long) -> Unit,
    onSaveSelected: (accountId: Long, onDone: (Int) -> Unit) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pastedText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableLongStateOf(accounts.firstOrNull()?.id ?: 1L) }
    val context = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileName(context, uri) ?: "statement_file"
            onParseFile(uri, fileName)
        }
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text("استيراد كشف الحساب") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("statement_import_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (state.currentRows.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح الحركات والبدء من جديد")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                if (state.currentRows.isEmpty()) {
                    // Input tabs: File vs Paste Text
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("ملف (CSV / TXT / PDF)") },
                            modifier = Modifier.testTag("tab_import_file"),
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("لصق نص الحركات") },
                            modifier = Modifier.testTag("tab_import_paste"),
                        )
                    }

                    if (state.isParsing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                CircularProgressIndicator()
                                Text("جاري فحص وتحليل كشف الحساب وتصنيف الحركات محليًا...")
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (state.errorMessage != null) {
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = state.errorMessage,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedTab == 0) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FileUpload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(48.dp),
                                            )
                                            Text(
                                                text = "اختر ملف كشف الحساب",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "يدعم ملفات CSV وجداول النصوص المنفصلة بفاصلة أو Tab، وملفات PDF.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Button(
                                                onClick = { filePicker.launch("*/*") },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.testTag("pick_statement_file_btn"),
                                            ) {
                                                Icon(Icons.Filled.FileUpload, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("اختيار ملف من الجهاز")
                                            }
                                        }
                                    }
                                }

                                if (!PdfExtractor.isPdfBoxAvailable()) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Icon(
                                                    Icons.Filled.Info,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = "ملاحظة حول ملفات الـ PDF",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = "إذا كان كشف حسابك بتنسيق PDF، يمكنك نسخ النص ولصقه مباشرة في تبويب «لصق نص الحركات» أو استخدام صيغة CSV للحصول على أعلى دقة.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "الصق نص الكشف أو عدة رسائل بنكية",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                OutlinedButton(
                                                    onClick = {
                                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()
                                                        if (!clip.isNullOrBlank()) {
                                                            pastedText = clip
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.testTag("paste_clipboard_btn"),
                                                ) {
                                                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("لصق من الحافظة")
                                                }
                                            }

                                            OutlinedTextField(
                                                value = pastedText,
                                                onValueChange = { pastedText = it },
                                                placeholder = {
                                                    Text(
                                                        "الصق هنا نص كشف الحساب من موقع البنك، أو جدول الحركات، أو عدة رسائل بنكية وراء بعض...\nمثال:\n2025-05-10 كارفور -350.00 EGP\n2025-05-11 إيداع راتب +12000.00 EGP"
                                                    )
                                                },
                                                minLines = 8,
                                                maxLines = 14,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("statement_paste_input"),
                                            )

                                            Button(
                                                onClick = {
                                                    if (pastedText.isNotBlank()) {
                                                        onParseText(pastedText, "نص ملصوق")
                                                    }
                                                },
                                                enabled = pastedText.isNotBlank(),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("parse_statement_btn"),
                                            ) {
                                                Icon(Icons.Filled.CloudDownload, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("تحليل الحركات وتجهيز المعاينة")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Preview screen with rows
                    StatementImportPreviewContent(
                        rows = state.currentRows,
                        totalCount = state.parseResult?.totalCount ?: state.currentRows.size,
                        duplicateCount = state.parseResult?.duplicateCount ?: state.currentRows.count { it.isDuplicate },
                        categories = categories,
                        accounts = accounts,
                        prefs = prefs,
                        selectedAccountId = selectedAccountId,
                        isSaving = state.isSaving,
                        onAccountSelected = { selectedAccountId = it },
                        onToggleRow = onToggleRow,
                        onSelectAll = onSelectAll,
                        onSelectNewOnly = onSelectNewOnly,
                        onUpdateCategory = onUpdateCategory,
                        onSaveSelected = {
                            onSaveSelected(selectedAccountId) {
                                onBack()
                            }
                        },
                        onClear = onClear,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatementImportPreviewContent(
    rows: List<ParsedStatementRow>,
    totalCount: Int,
    duplicateCount: Int,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    selectedAccountId: Long,
    isSaving: Boolean,
    onAccountSelected: (Long) -> Unit,
    onToggleRow: (Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onSelectNewOnly: () -> Unit,
    onUpdateCategory: (rawIndex: Int, newCategoryId: Long) -> Unit,
    onSaveSelected: () -> Unit,
    onClear: () -> Unit,
) {
    val selectedCount = rows.count { it.isSelected }
    val newCount = (totalCount - duplicateCount).coerceAtLeast(0)
    var categoryDialogRow by remember { mutableStateOf<ParsedStatementRow?>(null) }
    val catMap = remember(categories) { categories.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Summary Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "معاينة كشف الحساب",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val totalStr = NumberFormatter.formatInt(totalCount, prefs.useArabicDigits)
                        val newStr = NumberFormatter.formatInt(newCount, prefs.useArabicDigits)
                        val dupStr = NumberFormatter.formatInt(duplicateCount, prefs.useArabicDigits)
                        Text(
                            text = "إجمالي: $totalStr حركة • جديدة: $newStr • مكررة: $dupStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = "محدد: ${NumberFormatter.formatInt(selectedCount, prefs.useArabicDigits)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                // Selection shortcuts
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { onSelectAll(true) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("تحديد الكل", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSelectNewOnly,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("الجديدة فقط", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onSelectAll(false) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("إلغاء التحديد", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Account target selector
                Text(
                    text = "الحساب المستهدف:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = { onAccountSelected(acc.id) },
                            label = { Text(acc.name) },
                        )
                    }
                }
            }
        }

        // List of parsed rows
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(rows, key = { it.rawIndex }) { row ->
                StatementRowCard(
                    row = row,
                    category = catMap[row.suggestedCategoryId],
                    prefs = prefs,
                    onToggle = { onToggleRow(row.rawIndex) },
                    onChangeCategory = { categoryDialogRow = row },
                )
            }
        }

        // Bottom Save Bar
        Surface(
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = onSaveSelected,
                    enabled = selectedCount > 0 && !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_imported_btn"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري الحفظ...")
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ العمليات المحددة (${NumberFormatter.formatInt(selectedCount, prefs.useArabicDigits)})")
                    }
                }
            }
        }
    }

    if (categoryDialogRow != null) {
        val targetRow = categoryDialogRow!!
        AlertDialog(
            onDismissRequest = { categoryDialogRow = null },
            title = { Text("تغيير تصنيف الحركة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "التاجر: ${targetRow.merchant}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = targetRow.suggestedCategoryId == cat.id,
                                onClick = {
                                    onUpdateCategory(targetRow.rawIndex, cat.id)
                                    categoryDialogRow = null
                                },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { categoryDialogRow = null }) {
                    Text("إغلاق")
                }
            },
        )
    }
}

@Composable
private fun StatementRowCard(
    row: ParsedStatementRow,
    category: CategoryEntity?,
    prefs: UserPreferences,
    onToggle: () -> Unit,
    onChangeCategory: () -> Unit,
) {
    val qirshakColors = LocalQirshakColors.current
    val isIncome = row.type == TransactionType.INCOME
    val amountColor = if (isIncome) qirshakColors.income else qirshakColors.expense
    val sign = if (isIncome) "+" else "-"
    val formattedAmount = "$sign${NumberFormatter.formatMinorAmount(row.amountMinor, row.currency, prefs.useArabicDigits)}"
    val catColor = category?.let { CategoryIconMapper.colorFor(it.colorHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("import_row_${row.rawIndex}")
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (row.isDuplicate) {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = row.isSelected,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("import_row_check_${row.rawIndex}"),
            )

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.merchant,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = amountColor,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = FiscalDateUtils.formatArabicDate(row.timestamp, prefs.useArabicDigits),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Clickable Category Chip
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = catColor.copy(alpha = 0.16f),
                        modifier = Modifier.clickable(onClick = onChangeCategory),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = CategoryIconMapper.iconFor(category?.icon ?: "category"),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = category?.name ?: "أخرى",
                                style = MaterialTheme.typography.labelSmall,
                                color = catColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (row.isDuplicate) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = qirshakColors.warning.copy(alpha = 0.2f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = qirshakColors.warning,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "مكررة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = qirshakColors.warning,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getFileName(context: Context, uri: Uri): String? {
    var name: String? = null
    if (uri.scheme == "content") {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    name = it.getString(index)
                }
            }
        }
    }
    return name ?: uri.path?.substringAfterLast('/')
}
