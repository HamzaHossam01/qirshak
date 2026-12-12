package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.theme.LocalDashColors

import com.qirshak.app.ui.theme.DashType

import com.qirshak.app.ui.components.DashChip
import com.qirshak.app.ui.components.DashRule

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
import com.qirshak.app.ui.viewmodel.ImportSummaryUi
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
    FeatureIntroDialog(FeatureIntros.IMPORT)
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
                title = { Text(stringResource(R.string.title_statement_import)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("statement_import_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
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
                    // Input tabs: File vs Paste Text (dash chips + hairline)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DashChip(
                                text = "ملف (Excel / CSV / TXT / PDF)",
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.testTag("tab_import_file"),
                            )
                            DashChip(
                                text = "لصق نص الحركات",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.testTag("tab_import_paste"),
                            )
                        }
                        DashRule()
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
                                    Column(
                                    ) {
                                        DashRule()
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = LocalQirshakColors.current.expense,
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = state.errorMessage,
                                                style = DashType.rowTitle,
                                                color = LocalDashColors.current.ink,
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedTab == 0) {
                                item {
                                    Column(
                                    ) {
                                        DashRule()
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
                                                tint = LocalDashColors.current.accent,
                                                modifier = Modifier.size(48.dp),
                                            )
                                            Text(
                                                text = "اختار ملف كشف حساب أو تصدير من تطبيق تاني",
                                                style = DashType.rowTitle,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "يدعم ملفات Excel (xlsx) و CSV من أي تطبيق مصاريف تاني، وجداول النصوص، وملفات PDF. التطبيق بيتعرّف على الأعمدة لوحده ويعرضلك معاينة قبل الحفظ.",
                                                style = DashType.rowSubtitle,
                                                color = LocalDashColors.current.ink3,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Button(
                                                onClick = { filePicker.launch("*/*") },
                                                shape = RoundedCornerShape(3.dp),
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
                                        Column(
                                        ) {
                                            DashRule()
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Icon(
                                                    Icons.Filled.Info,
                                                    contentDescription = null,
                                                    tint = LocalDashColors.current.accent,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = "ملاحظة حول ملفات الـ PDF",
                                                        style = DashType.catLabel,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = "إذا كان كشف حسابك بتنسيق PDF، يمكنك نسخ النص ولصقه مباشرة في تبويب «لصق نص الحركات» أو استخدام صيغة CSV للحصول على أعلى دقة.",
                                                        style = DashType.rowSubtitle,
                                                        color = LocalDashColors.current.ink3,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Column(
                                    ) {
                                        DashRule()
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
                                                    style = DashType.catLabel,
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
                                                    shape = RoundedCornerShape(3.dp),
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
                                                shape = RoundedCornerShape(3.dp),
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
                        importSummary = state.importSummary,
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
    importSummary: ImportSummaryUi?,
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
        if (importSummary != null) {
            ImportFileSummaryCard(importSummary = importSummary, useArabicDigits = prefs.useArabicDigits)
        }
        // Summary Card
        Column(
            modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            DashRule()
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
                            style = DashType.rowTitle,
                            fontWeight = FontWeight.Bold,
                        )
                        val totalStr = NumberFormatter.formatInt(totalCount, prefs.useArabicDigits)
                        val newStr = NumberFormatter.formatInt(newCount, prefs.useArabicDigits)
                        val dupStr = NumberFormatter.formatInt(duplicateCount, prefs.useArabicDigits)
                        Text(
                            text = "إجمالي: $totalStr حركة • جديدة: $newStr • مكررة: $dupStr",
                            style = DashType.rowSubtitle,
                            color = LocalDashColors.current.ink3,
                        )
                    }

                    Text(
                        text = "محدد: ${NumberFormatter.formatInt(selectedCount, prefs.useArabicDigits)}",
                        style = DashType.catLabel,
                        fontWeight = FontWeight.Bold,
                        color = LocalDashColors.current.accent,
                    )
                }

                // Selection shortcuts
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        shape = RoundedCornerShape(3.dp),
                        onClick = { onSelectAll(true) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("تحديد الكل", style = DashType.cellLabel)
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(3.dp),
                        onClick = onSelectNewOnly,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("الجديدة فقط", style = DashType.cellLabel)
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(3.dp),
                        onClick = { onSelectAll(false) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("إلغاء التحديد", style = DashType.cellLabel)
                    }
                }

                // Account target selector
                Text(
                    text = "الحساب المستهدف:",
                    style = DashType.cellLabel,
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
                    shape = RoundedCornerShape(3.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = onSaveSelected,
                    enabled = selectedCount > 0 && !isSaving,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_imported_btn"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = LocalDashColors.current.heroInk)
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
                        style = DashType.rowTitle,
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
    val catColor = category?.let { CategoryIconMapper.colorFor(it.colorHex, LocalDashColors.current.accent) }
        ?: LocalDashColors.current.accent

    Column(
        modifier = Modifier
        .fillMaxWidth()
        .testTag("import_row_${row.rawIndex}")
        .clickable(onClick = onToggle)
    ) {
        DashRule()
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
                        style = DashType.rowTitle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedAmount,
                        style = DashType.rowTitle,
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
                        style = DashType.rowSubtitle,
                        color = LocalDashColors.current.ink3,
                    )

                    // Clickable Category Chip
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = catColor.copy(alpha = 0.16f),
                        modifier = Modifier.clickable(onClick = onChangeCategory),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            com.qirshak.app.ui.components.QirshakGlyphIcon(
                                glyph = com.qirshak.app.ui.components.categoryGlyph(category?.icon ?: "category"),
                                tint = catColor,
                                size = 12.dp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = category?.name ?: stringResource(R.string.label_other),
                                style = DashType.cellLabel,
                                color = catColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (row.isDuplicate) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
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
                                    style = DashType.cellLabel,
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


/** What the imported file contained: columns recognised, counts, and the balance check. */
@Composable
private fun ImportFileSummaryCard(importSummary: ImportSummaryUi, useArabicDigits: Boolean) {
    fun count(value: Int): String = NumberFormatter.formatInt(value, useArabicDigits)
    fun money(value: Long): String = NumberFormatter.formatMinorAmount(value, importSummary.currency, useArabicDigits)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("import_summary_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DashRule()
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "الملف اللي اتقري",
                style = DashType.rowTitle,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "الورقة: ${importSummary.sheetName} • صف العناوين: ${count(importSummary.headerRow)} • العملة: ${importSummary.currency} • صيغة التاريخ: ${importSummary.dateOrder}",
                style = DashType.rowSubtitle,
                color = LocalDashColors.current.ink3,
            )
            if (importSummary.mappedColumns.isNotEmpty()) {
                Text(
                    text = "الأعمدة اللي اتعرّفت: " + importSummary.mappedColumns.joinToString(" • ") { (role, header) ->
                        "$role ← $header"
                    },
                    style = DashType.rowSubtitle,
                    color = LocalDashColors.current.ink3,
                )
            }
            Text(
                text = "في الملف: ${count(importSummary.totalRows)} حركة • هتتدخل: ${count(importSummary.newCount)} • مكررة عندك: ${count(importSummary.duplicateCount)} • اتخطت: ${count(importSummary.skippedCount)}",
                style = DashType.catLabel,
                fontWeight = FontWeight.SemiBold,
            )
            if (importSummary.skippedGroups.isNotEmpty()) {
                Text(
                    text = "سبب التخطي: " + importSummary.skippedGroups.joinToString(" • ") { (reason, n) ->
                        "$reason (${count(n)})"
                    },
                    style = DashType.rowSubtitle,
                    color = LocalDashColors.current.ink3,
                )
            }
            importSummary.openingBalanceMinor?.let { opening ->
                Text(
                    text = "الرصيد الافتتاحي في الملف: ${money(opening)} — اتضاف كأول حركة (رصيد افتتاحي) عشان الرصيد يطابق.",
                    style = DashType.rowSubtitle,
                    color = LocalDashColors.current.ink3,
                )
            }
            val fileClosing = importSummary.fileClosingBalanceMinor
            val computed = importSummary.computedClosingMinor
            if (fileClosing != null && computed != null) {
                val ok = importSummary.balanceMatches == true
                Text(
                    text = if (ok) {
                        "مراجعة الرصيد: الختامي في الملف ${money(fileClosing)} = المحسوب ${money(computed)} ✓"
                    } else {
                        "مراجعة الرصيد: الختامي في الملف ${money(fileClosing)} والمحسوب ${money(computed)} — فيه فرق، راجع الصفوف اللي اتخطت أو حركات ناقصة."
                    },
                    style = DashType.catLabel,
                    color = if (ok) LocalDashColors.current.accent else LocalQirshakColors.current.expense,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
