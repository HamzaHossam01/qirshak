package com.qirshak.app.ui.screens

import com.qirshak.app.ui.theme.LocalDashColors

import com.qirshak.app.ui.theme.DashType

import com.qirshak.app.ui.components.DashRule

import com.qirshak.app.ui.components.DashTopAppBar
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.service.NotificationAccessHelper
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.TransactionItemCard
import com.qirshak.app.ui.theme.LocalQirshakColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmsPasteScreen(
    initialSmsText: String = "",
    prefs: UserPreferences,
    onOpenNotificationAccess: () -> Unit,
    onParseAndSave: (rawText: String, sender: String, onDone: (SmsSaveResult) -> Unit) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val qirshakColors = LocalQirshakColors.current

    var isListenerEnabled by remember {
        mutableStateOf(NotificationAccessHelper.isNotificationAccessEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isListenerEnabled = NotificationAccessHelper.isNotificationAccessEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var smsText by remember(initialSmsText) { mutableStateOf(initialSmsText) }
    var sender by remember { mutableStateOf("") }
    var lastResultText by remember { mutableStateOf<String?>(null) }
    var lastSavedTxId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.sms_paste_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sms_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Primary Auto Route: Whitelisted Notification Access (no SMS permission)
                Column(
                ) {
                    DashRule()
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isListenerEnabled) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (isListenerEnabled) qirshakColors.income else LocalDashColors.current.ink2,
                            )
                            Text(
                                text = if (isListenerEnabled) {
                                    "القراءة التلقائية من إشعارات البنوك مفعّلة (${NumberFormatter.formatInt(prefs.whitelistedNotificationPackages.size, prefs.useArabicDigits)} تطبيق)"
                                } else {
                                    "القراءة التلقائية لإشعارات البنوك غير مفعّلة"
                                },
                                style = DashType.catLabel,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.sms_privacy_notice),
                            style = DashType.rowSubtitle,
                            color = LocalDashColors.current.ink2,
                        )
                        Button(
                            onClick = onOpenNotificationAccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_notif_access_from_paste_btn"),
                            shape = RoundedCornerShape(3.dp),
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("إدارة الوصول لإشعارات البنوك والقائمة البيضاء")
                        }
                    }
                }

                HorizontalDivider()

                // Secondary / Fallback Option: Paste or Share bank text (uses same unified parser)
                Text(
                    text = "بديل يدوي: لصق نص رسالة أو إشعار (أو مشاركته للتطبيق)",
                    style = DashType.rowTitle,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text(stringResource(R.string.sms_sender_optional)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sms_sender_input"),
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    prefs.smsSenders.take(8).forEach { bank ->
                        FilterChip(
                            selected = sender.equals(bank, ignoreCase = true),
                            onClick = { sender = bank },
                            label = { Text(bank) },
                        )
                    }
                }

                OutlinedTextField(
                    value = smsText,
                    onValueChange = { smsText = it },
                    label = { Text("نص الإشعار أو الرسالة البنكية") },
                    placeholder = { Text(stringResource(R.string.sms_paste_hint)) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sms_body_input"),
                )

                OutlinedButton(
                    onClick = {
                        onParseAndSave(smsText, sender) { res ->
                            when (res) {
                                is SmsSaveResult.Saved -> {
                                    lastSavedTxId = res.txId
                                    val amt = NumberFormatter.formatMinorAmount(
                                        res.tx.amount,
                                        res.tx.currency,
                                        prefs.useArabicDigits,
                                    )
                                    lastResultText = "اتسجل $amt (${res.tx.merchant}) في تصنيف ${res.categoryName}" +
                                        if (res.tx.needsReview) " — محتاج مراجعة." else "."
                                }
                                SmsSaveResult.Duplicate -> {
                                    lastSavedTxId = null
                                    lastResultText = "العملية دي متسجلة قبل كده وتم تخطي التكرار."
                                }
                                is SmsSaveResult.Ignored -> {
                                    lastSavedTxId = null
                                    lastResultText = when (res.reason) {
                                        IgnoreReason.OTP -> "تم تجاهل النص لأنه رمز تحقق (OTP)."
                                        IgnoreReason.PROMO_OR_NO_TRANSACTION -> "النص يبدو عرضًا دعائيًا بدون عملية مالية."
                                        IgnoreReason.NO_AMOUNT -> "مقدرناش نلاقي مبلغ في النص ده."
                                        IgnoreReason.BILL_DETECTED -> "دي فاتورة بطاقة ائتمان، اتحفظت في الالتزامات مش كمصروف."
                                    }
                                }
                            }
                        }
                    },
                    enabled = smsText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sms_parse_save_btn"),
                    shape = RoundedCornerShape(3.dp),
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.sms_parse_btn))
                }

                if (lastResultText != null) {
                    Column(
                    ) {
                        DashRule()
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = lastResultText.orEmpty(),
                                style = DashType.rowTitle,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val savedId = lastSavedTxId
                            if (savedId != null) {
                                OutlinedButton(
                                    shape = RoundedCornerShape(3.dp),
                                    onClick = { onOpenTransaction(savedId) },
                                    modifier = Modifier.testTag("sms_edit_saved_btn"),
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تعديل العملية")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewInboxScreen(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    prefs: UserPreferences,
    onApprove: (TransactionEntity) -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val catMap = remember(categories) { categories.associateBy { it.id } }
    val accMap = remember(accounts) { accounts.associateBy { it.id } }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_review)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("review_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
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
            if (transactions.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "صندوق المراجعة فاضي",
                        subtitle = "كل العمليات المتسجلة واخدة ثقة عالية ومفيش حاجة محتاجة مراجعة.",
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TransactionItemCard(
                                tx = tx,
                                category = catMap[tx.categoryId],
                                account = accMap[tx.accountId],
                                prefs = prefs,
                                onClick = { onEdit(tx.id) },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    shape = RoundedCornerShape(3.dp),
                                    onClick = { onEdit(tx.id) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تعديل")
                                }
                                Button(
                                    shape = RoundedCornerShape(3.dp),
                                    onClick = { onApprove(tx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_review_${tx.id}"),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اعتماد")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
