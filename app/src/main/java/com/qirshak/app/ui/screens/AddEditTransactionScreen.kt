package com.qirshak.app.ui.screens

import com.qirshak.app.ui.theme.LocalQirshakColors

import com.qirshak.app.ui.theme.LocalDashColors

import com.qirshak.app.ui.theme.DashType

import com.qirshak.app.ui.components.DashRule

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.qirshak.app.R
import com.qirshak.app.ui.components.dialogTestTags
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.ui.components.CategoryIconMapper
import com.qirshak.app.domain.receipt.ReceiptItemsCalculator
import com.qirshak.app.domain.receipt.TransactionItemInput
import com.qirshak.app.ui.components.CurrencyPickerBottomSheet
import com.qirshak.app.ui.components.CurrencySelectorRow
import com.qirshak.app.ui.components.ReceiptItemsEditor
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTx: TransactionEntity?,
    initialAmountMajor: String = "",
    initialMerchant: String = "",
    initialType: TransactionType = TransactionType.EXPENSE,
    initialCategoryId: Long = 1L,
    initialTimestamp: Long = System.currentTimeMillis(),
    initialSource: TransactionSource = TransactionSource.MANUAL,
    initialRawText: String? = null,
    initialReceiptPath: String? = null,
    initialAccountId: Long? = null,
    initialNote: String = "",
    initialCurrency: String? = null,
    existingItems: List<TransactionItemInput> = emptyList(),
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onSuggestCategory: suspend (String, TransactionType) -> Long,
    onTeachRule: ((merchant: String, categoryId: Long) -> Unit)? = null,
    onSave: (
        existingId: Long?,
        amountMinor: Long,
        currency: String,
        type: TransactionType,
        categoryId: Long,
        merchant: String,
        note: String,
        timestamp: Long,
        accountId: Long,
        source: TransactionSource,
        rawText: String?,
        receiptImagePath: String?,
        items: List<TransactionItemInput>,
        previousCategoryId: Long?,
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)?,
    onDuplicate: ((TransactionEntity) -> Unit)? = null,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var type by remember(existingTx) { mutableStateOf(existingTx?.type ?: initialType) }
    var amountText by remember(existingTx) {
        mutableStateOf(
            existingTx?.let { String.format(java.util.Locale.US, "%.2f", it.amount / 100.0).removeSuffix(".00") }
                ?: initialAmountMajor
        )
    }
    var currency by remember(existingTx) {
        mutableStateOf(existingTx?.currency ?: initialCurrency ?: "EGP")
    }
    var categoryId by remember(existingTx) {
        mutableLongStateOf(existingTx?.categoryId ?: initialCategoryId)
    }
    var categoryManuallyPicked by remember(existingTx) { mutableStateOf(existingTx != null) }
    var merchant by remember(existingTx) { mutableStateOf(existingTx?.merchant ?: initialMerchant) }
    var note by remember(existingTx) { mutableStateOf(existingTx?.note ?: initialNote) }
    var timestamp by remember(existingTx) { mutableLongStateOf(existingTx?.timestamp ?: initialTimestamp) }
    var accountId by remember(existingTx) {
        mutableLongStateOf(
            existingTx?.accountId
                ?: initialAccountId
                ?: accounts.firstOrNull()?.id
                ?: 1L,
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // الحركة الجديدة اللي فيها كلام مكتوب ما تتقفلش بالرجوع من غير سؤال: رقم اتكتب
    // بالغلط وضاع كان أسوأ من سؤال واحد زايد.
    var savedOrLeft by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    val hasTypedInput = !savedOrLeft && existingTx == null &&
        (amountText.isNotBlank() || merchant.isNotBlank() || note.isNotBlank())
    var itemDrafts by remember(existingTx) {
        mutableStateOf(ReceiptItemsCalculator.toDrafts(existingItems))
    }
    var amountError by remember { mutableStateOf<String?>(null) }
    val amountErrorMessage = stringResource(R.string.add_edit_amount_error)
    var ruleTaught by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }

    LaunchedEffect(type) {
        if (filteredCategories.none { it.id == categoryId }) {
            categoryId = filteredCategories.firstOrNull()?.id ?: if (type == TransactionType.INCOME) 17L else 16L
        }
    }

    // الهاندلر شغال دايمًا والباب بيتقفل من جوه: لو الحالة اتأخرت لحظة عن التركيب، الرجوع مايفلتش من غير سؤال.
    BackHandler { if (hasTypedInput) showDiscardConfirm = true else onBack() }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = {
                    Text(
                        if (existingTx == null) stringResource(R.string.screen_add_edit)
                        else stringResource(R.string.add_edit_title_edit)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (hasTypedInput) showDiscardConfirm = true else onBack() },
                        modifier = Modifier.testTag("add_edit_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    // «كرّر»: نفس الحركة بتتفتح كحركة جديدة بتاريخ النهارده، بدل ما تعيد كتابتها.
                    if (existingTx != null && onDuplicate != null) {
                        IconButton(
                            onClick = { onDuplicate(existingTx) },
                            modifier = Modifier.testTag("duplicate_tx_btn"),
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.add_edit_duplicate),
                                tint = LocalQirshakColors.current.income,
                            )
                        }
                    }
                    if (existingTx != null && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_tx_btn"),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = LocalQirshakColors.current.expense,
                            )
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
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    // مساحة زيادة تحت: زرار الحفظ آخر حاجة في الشاشة، وكان بيلزق في
                    // حرف الشاشة التحتاني فالضغطة عليه بتبقى صعبة.
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("type_expense_btn"),
                    ) {
                        Text(stringResource(R.string.expense))
                    }
                    SegmentedButton(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("type_income_btn"),
                    ) {
                        Text(stringResource(R.string.income))
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = { Text(stringResource(R.string.amount)) },
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input"),
                )

                // Currency selector (All ISO 4217 currencies supported)
                var showCurrencyPicker by remember { mutableStateOf(false) }
                val isAr = LocaleController.isArabicUi()

                CurrencySelectorRow(
                    selectedCode = currency,
                    isArabic = isAr,
                    onClick = { showCurrencyPicker = true },
                )

                if (showCurrencyPicker) {
                    CurrencyPickerBottomSheet(
                        selectedCode = currency,
                        isArabic = isAr,
                        onSelect = { info ->
                            currency = info.code
                            showCurrencyPicker = false
                        },
                        onDismiss = { showCurrencyPicker = false },
                    )
                }
                if (type == TransactionType.EXPENSE) {
                    ReceiptItemsEditor(
                        items = itemDrafts,
                        totalMinor = NumberFormatter.parseAmountToMinor(amountText) ?: 0L,
                        currencyLabel = currency,
                        onChange = { itemDrafts = it },
                        onUseSum = { sum ->
                            amountText = ReceiptItemsCalculator.formatMinor(sum)
                            amountError = null
                        },
                    )
                }


                OutlinedTextField(
                    value = merchant,
                    onValueChange = { newVal ->
                        merchant = newVal
                        if (!categoryManuallyPicked && newVal.trim().length >= 2) {
                            scope.launch {
                                categoryId = onSuggestCategory(newVal, type)
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.merchant)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_merchant_input"),
                )

                // Category Selector Grid
                Text(
                    text = stringResource(R.string.category),
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filteredCategories.forEach { cat ->
                        val selected = cat.id == categoryId
                        val color = CategoryIconMapper.colorFor(cat.colorHex)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (selected) color.copy(alpha = 0.22f)
                                    else LocalDashColors.current.bg
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) color else LocalDashColors.current.hair2.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(3.dp),
                                )
                                .clickable {
                                    categoryManuallyPicked = true
                                    categoryId = cat.id
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                com.qirshak.app.ui.components.QirshakGlyphIcon(
                                    glyph = com.qirshak.app.ui.components.categoryGlyph(cat.icon),
                                    tint = color,
                                    size = 14.dp,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cat.name,
                                style = DashType.cellLabel,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }

                if (merchant.trim().length >= 2 && onTeachRule != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashRule()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ruleTaught) {
                                        stringResource(R.string.add_edit_rule_taught)
                                    } else {
                                        stringResource(R.string.add_edit_rule_teach_prompt, merchant.trim())
                                    },
                                    style = DashType.rowSubtitle,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.add_edit_rule_teach_hint),
                                    style = DashType.cellLabel,
                                    color = LocalDashColors.current.ink3,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (!ruleTaught) {
                                Button(
                                    shape = RoundedCornerShape(3.dp),
                                    onClick = {
                                        onTeachRule(merchant.trim(), categoryId)
                                        ruleTaught = true
                                    },
                                    modifier = Modifier.testTag("teach_rule_btn"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text(stringResource(R.string.add_edit_teach_me), style = DashType.cellLabel)
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = LocalDashColors.current.accent,
                                )
                            }
                        }
                    }
                }

                // Account Selector
                Text(
                    text = stringResource(R.string.account),
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = { accountId = acc.id },
                            label = {
                                Text(
                                    if (acc.last4 != null) "${acc.name} (${acc.last4})" else acc.name
                                )
                            },
                        )
                    }
                }

                // Date Row
                OutlinedButton(
                    shape = RoundedCornerShape(3.dp),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(FiscalDateUtils.formatFullArabicDate(timestamp, prefs.useArabicDigits, isArabic = LocaleController.isArabicUi()))
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.note)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input"),
                )

                val receiptPath = existingTx?.receiptImagePath ?: initialReceiptPath
                if (!receiptPath.isNullOrBlank() && File(receiptPath).exists()) {
                    AsyncImage(
                        model = File(receiptPath),
                        contentDescription = stringResource(R.string.add_edit_receipt_image),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }

                Button(
                    onClick = {
                        val minor = NumberFormatter.parseAmountToMinor(amountText)
                        if (minor == null || minor <= 0L) {
                            amountError = amountErrorMessage
                            return@Button
                        }
                        onSave(
                            existingTx?.id,
                            minor,
                            currency,
                            type,
                            categoryId,
                            merchant,
                            note,
                            timestamp,
                            accountId,
                            existingTx?.source ?: initialSource,
                            existingTx?.rawText ?: initialRawText,
                            receiptPath,
                            ReceiptItemsCalculator.toInputs(itemDrafts),
                            existingTx?.categoryId,
                        )
                        savedOrLeft = true
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_tx_btn"),
                    shape = RoundedCornerShape(3.dp),
                ) {
                    Text(stringResource(R.string.save), style = DashType.rowTitle)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { timestamp = it }
                    showDatePicker = false
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(stringResource(R.string.add_edit_discard_title)) },
            text = { Text(stringResource(R.string.add_edit_discard_body)) },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag("confirm_discard_tx_btn"),
                    onClick = {
                        showDiscardConfirm = false
                        savedOrLeft = true
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.add_edit_discard_leave), color = LocalQirshakColors.current.expense)
                }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.testTag("keep_editing_tx_btn"),
                    onClick = { showDiscardConfirm = false },
                ) { Text(stringResource(R.string.add_edit_discard_stay)) }
            },
        )
    }

    if (showDeleteConfirm && existingTx != null && onDelete != null) {
        AlertDialog(
            // النافذة نافذة لوحدها: من غير السطر ده الـtestTag جوّاها مش بيوصل لشجرة
            // إمكانية الوصول، والاختبار ما بيشوفش زرار التأكيد.
            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.add_edit_delete_title)) },
            text = { Text(stringResource(R.string.add_edit_delete_confirm)) },
            confirmButton = {
                TextButton(modifier = Modifier.testTag("confirm_delete_tx_btn"), onClick = {
                    showDeleteConfirm = false
                    onDelete(existingTx)
                    onBack()
                }) {
                    Text(stringResource(R.string.delete), color = LocalQirshakColors.current.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
