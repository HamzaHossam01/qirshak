package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import android.content.Intent
import androidx.core.net.toUri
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.debt.DebtCalculator
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.domain.debt.DebtStatus
import com.qirshak.app.domain.debt.DebtSummary
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtsScreen(
    debts: List<DebtEntity>,
    allPayments: List<DebtPaymentEntity>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onCreateDebt: (
        personName: String,
        phone: String?,
        direction: DebtDirection,
        amountMinor: Long,
        currency: String,
        dueDateEpochDay: Long?,
        note: String,
    ) -> Unit,
    onRecordPayment: (
        debt: DebtEntity,
        amountMinor: Long,
        dateMillis: Long,
        note: String,
        alsoLogTransaction: Boolean,
    ) -> Unit,
    onDeletePayment: (DebtPaymentEntity) -> Unit,
    onToggleSettled: (DebtEntity, Boolean) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val qirshakColors = LocalQirshakColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = THEY_OWE_ME, 1 = I_OWE_THEM
    var showAddDialog by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<DebtSummary?>(null) }
    var reminderTarget by remember { mutableStateOf<DebtSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<DebtEntity?>(null) }

    val rates = remember(prefs) { prefs.ratesMap() }
    val paymentsByDebt = remember(allPayments) { allPayments.groupBy { it.debtId } }
    val ledgerTotals = remember(debts, allPayments, rates) {
        DebtCalculator.summarizeLedger(debts, allPayments, rates)
    }

    val activeDirection = if (selectedTab == 0) DebtDirection.THEY_OWE_ME else DebtDirection.I_OWE_THEM
    val summaries = remember(debts, paymentsByDebt, activeDirection) {
        debts
            .filter { DebtCalculator.parseDirection(it.direction) == activeDirection }
            .map { DebtCalculator.summarizeDebt(it, paymentsByDebt[it.id].orEmpty()) }
    }

    fun maskOrAmount(minor: Long, currency: String = "EGP"): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, currency, prefs.useArabicDigits)

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text("سلف وديون الأصحاب") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("debts_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("debts_add_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "إضافة سلفة أو دين")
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
                            CircularProgressIndicator(modifier = Modifier.testTag("debts_loading"))
                            Text("جاري تحميل دفتر السلف والديون…")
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
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("debts_retry_btn"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }

                debts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .widthIn(max = 640.dp)
                            .testTag("debts_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyStateCard(
                            title = "دفتر السلف والديون فاضي",
                            subtitle = "سجّل الفلوس اللي ليك عند أصحابك أو اللي عليك، وتابع السداد جزء بجزء مع تذكير جاهز على واتساب.",
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("debts_empty_add_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة سلفة / دين")
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        // Top Ledger Summary
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = qirshakColors.income.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "ليّا عند الناس",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = maskOrAmount(ledgerTotals.theyOweMeOpenEgpMinor),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = qirshakColors.income,
                                                modifier = Modifier.testTag("debts_total_they_owe"),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = qirshakColors.expense.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "علَيّ للناس",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = maskOrAmount(ledgerTotals.iOweThemOpenEgpMinor),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = qirshakColors.expense,
                                                modifier = Modifier.testTag("debts_total_i_owe"),
                                            )
                                        }
                                    }
                                }

                                val net = ledgerTotals.netBalanceEgpMinor
                                val netLabel = when {
                                    prefs.isPrivacyMaskEnabled -> "الصافي: ••••"
                                    net > 0L -> "الصافي ليك: ${NumberFormatter.formatMinorAmount(net, "EGP", prefs.useArabicDigits)}"
                                    net < 0L -> "الصافي عليك: ${NumberFormatter.formatMinorAmount(abs(net), "EGP", prefs.useArabicDigits)}"
                                    else -> "الحسابات متوازنة (صفر)"
                                }
                                Text(
                                    text = netLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Direction Tabs
                        SecondaryTabRow(selectedTabIndex = selectedTab) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = {
                                    Text(
                                        "ليّا (${NumberFormatter.formatInt(ledgerTotals.theyOweMeOpenCount, prefs.useArabicDigits)})",
                                    )
                                },
                                modifier = Modifier.testTag("debts_tab_they_owe"),
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = {
                                    Text(
                                        "علَيّ (${NumberFormatter.formatInt(ledgerTotals.iOweThemOpenCount, prefs.useArabicDigits)})",
                                    )
                                },
                                modifier = Modifier.testTag("debts_tab_i_owe"),
                            )
                        }

                        if (summaries.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                val title = if (activeDirection == DebtDirection.THEY_OWE_ME) {
                                    "مفيش سلف ليك عند حد"
                                } else {
                                    "مفيش ديون عليك"
                                }
                                EmptyStateCard(
                                    title = title,
                                    subtitle = "اضغط على زر الإضافة لتسجيل مبلغ جديد في القسم ده.",
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showAddDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إضافة جديدة")
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(summaries, key = { it.debt.id }) { summary ->
                                    DebtItemCard(
                                        summary = summary,
                                        payments = paymentsByDebt[summary.debt.id].orEmpty(),
                                        prefs = prefs,
                                        maskOrAmount = { minor -> maskOrAmount(minor, summary.debt.currency) },
                                        onPayClick = { paymentTarget = summary },
                                        onRemindClick = { reminderTarget = summary },
                                        onToggleSettled = { settle -> onToggleSettled(summary.debt, settle) },
                                        onDeletePayment = onDeletePayment,
                                        onDeleteDebt = { deleteTarget = summary.debt },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddDebtDialog(
            initialDirection = activeDirection,
            useArabicDigits = prefs.useArabicDigits,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, direction, amountMinor, currency, dueDay, note ->
                onCreateDebt(name, phone, direction, amountMinor, currency, dueDay, note)
                selectedTab = if (direction == DebtDirection.THEY_OWE_ME) 0 else 1
                showAddDialog = false
            },
        )
    }

    paymentTarget?.let { target ->
        RecordDebtPaymentDialog(
            summary = target,
            useArabicDigits = prefs.useArabicDigits,
            onDismiss = { paymentTarget = null },
            onSave = { amountMinor, note, logTx ->
                onRecordPayment(
                    target.debt,
                    amountMinor,
                    System.currentTimeMillis(),
                    note,
                    logTx,
                )
                paymentTarget = null
            },
        )
    }

    reminderTarget?.let { target ->
        DebtReminderDialog(
            summary = target,
            useArabicDigits = prefs.useArabicDigits,
            onDismiss = { reminderTarget = null },
            onSendWhatsApp = { url, message ->
                val viewIntent = Intent(Intent.ACTION_VIEW, url.toUri())
                val opened = runCatching {
                    context.startActivity(viewIntent)
                }.isSuccess
                if (!opened) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                    context.startActivity(Intent.createChooser(share, "إرسال تذكير"))
                }
                reminderTarget = null
            },
            onShareText = { message ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(share, "مشاركة التذكير"))
                reminderTarget = null
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف السلفة / الدين؟") },
            text = { Text("هيتمسح سجل «${target.personName}» بكل دفعاته. العمليات اللي اتسجلت في المصاريف أو الدخل هتفضل موجودة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDebt(target)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_debt_btn"),
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebtItemCard(
    summary: DebtSummary,
    payments: List<DebtPaymentEntity>,
    prefs: UserPreferences,
    maskOrAmount: (Long) -> String,
    onPayClick: () -> Unit,
    onRemindClick: () -> Unit,
    onToggleSettled: (Boolean) -> Unit,
    onDeletePayment: (DebtPaymentEntity) -> Unit,
    onDeleteDebt: () -> Unit,
) {
    val debt = summary.debt
    val qirshakColors = LocalQirshakColors.current
    val isSettled = summary.status == DebtStatus.SETTLED
    var showPayments by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debt_card_${debt.id}"),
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
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!debt.phone.isNullOrBlank()) {
                        Text(
                            text = NumberFormatter.toDisplayDigits(debt.phone, prefs.useArabicDigits),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (debt.note.isNotBlank()) {
                        Text(
                            text = debt.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSettled) {
                            qirshakColors.income.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    ) {
                        Text(
                            text = summary.status.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSettled) qirshakColors.income else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onDeleteDebt,
                        modifier = Modifier.testTag("debt_delete_btn_${debt.id}"),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف")
                    }
                }
            }

            if (summary.isOverpaid) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = qirshakColors.warning.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = qirshakColors.warning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "تم سداد زيادة قدرها ${maskOrAmount(summary.overpaidMinor)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = qirshakColors.warning,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "المبلغ الأصلي",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = maskOrAmount(debt.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "المدفوع",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = maskOrAmount(summary.paidMinor),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = qirshakColors.income,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "الباقي",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = maskOrAmount(summary.remainingMinor),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.remainingMinor > 0L) qirshakColors.expense else qirshakColors.income,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { summary.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (isSettled) qirshakColors.income else MaterialTheme.colorScheme.primary,
                trackColor = qirshakColors.progressTrack,
            )

            debt.dueDate?.let { dueEpochDay ->
                val dueMillis = LocalDate.ofEpochDay(dueEpochDay)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                val overdue = !isSettled && LocalDate.now().toEpochDay() > dueEpochDay
                Text(
                    text = if (overdue) {
                        "تاريخ السداد فات: ${FiscalDateUtils.formatFullArabicDate(dueMillis, prefs.useArabicDigits)}"
                    } else {
                        "ميعاد السداد: ${FiscalDateUtils.formatFullArabicDate(dueMillis, prefs.useArabicDigits)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) qirshakColors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPayClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("debt_pay_btn_${debt.id}"),
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("سجّل دفعة")
                }

                if (summary.direction == DebtDirection.THEY_OWE_ME && !isSettled) {
                    OutlinedButton(
                        onClick = onRemindClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("debt_remind_btn_${debt.id}"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فكّره")
                    }
                }

                OutlinedButton(
                    onClick = { onToggleSettled(!isSettled) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("debt_toggle_btn_${debt.id}"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSettled) "إعادة فتح" else "قفل كخالص")
                }

                if (payments.isNotEmpty()) {
                    TextButton(onClick = { showPayments = !showPayments }) {
                        Text(
                            if (showPayments) {
                                "إخفاء الدفعات"
                            } else {
                                "الدفعات (${NumberFormatter.formatInt(payments.size, prefs.useArabicDigits)})"
                            },
                        )
                    }
                }
            }

            if (showPayments && payments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    payments.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = maskOrAmount(p.amount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val dateStr = FiscalDateUtils.formatArabicDate(p.date, prefs.useArabicDigits)
                                    val sub = if (p.note.isNotBlank()) "$dateStr • ${p.note}" else dateStr
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeletePayment(p) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف الدفعة",
                                        modifier = Modifier.size(18.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddDebtDialog(
    initialDirection: DebtDirection,
    useArabicDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        personName: String,
        phone: String?,
        direction: DebtDirection,
        amountMinor: Long,
        currency: String,
        dueDateEpochDay: Long?,
        note: String,
    ) -> Unit,
) {
    var direction by remember { mutableStateOf(initialDirection) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("EGP") }
    var dueDaysText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة سلفة / دين") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DebtDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = direction == dir,
                            onClick = { direction = dir },
                            label = {
                                Text(if (dir == DebtDirection.THEY_OWE_ME) "ليّا عنده" else "علَيّ ليه")
                            },
                            modifier = Modifier.testTag("add_debt_dir_${dir.name.lowercase()}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("اسم الشخص") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_name_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_amount_input"),
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("EGP") + CurrencyConverter.supportedSecondaryCurrencies).forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(NumberFormatter.currencySymbol(code)) },
                        )
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الموبايل لواتساب (اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_phone_input"),
                )

                OutlinedTextField(
                    value = dueDaysText,
                    onValueChange = { dueDaysText = it },
                    label = { Text("ميعاد السداد بعد كام يوم؟ (اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("السبب أو الملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_note_input"),
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val minor = NumberFormatter.parseAmountToMinor(amountText)
                    when {
                        cleanName.isEmpty() -> errorMsg = "اكتب اسم الشخص الأول."
                        minor == null || minor <= 0L -> errorMsg = "اكتب مبلغ صحيح أكبر من صفر."
                        else -> {
                            val days = NumberFormatter.normalizeToLatinDigits(dueDaysText).toLongOrNull()
                            val dueEpochDay = days?.takeIf { it > 0L }?.let {
                                LocalDate.now().plusDays(it).toEpochDay()
                            }
                            onSave(cleanName, phone.trim().ifBlank { null }, direction, minor, currency, dueEpochDay, note.trim())
                        }
                    }
                },
                modifier = Modifier.testTag("save_debt_confirm_btn"),
            ) {
                Text(if (useArabicDigits) "حفظ" else "حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
private fun RecordDebtPaymentDialog(
    summary: DebtSummary,
    useArabicDigits: Boolean,
    onDismiss: () -> Unit,
    onSave: (amountMinor: Long, note: String, alsoLogTx: Boolean) -> Unit,
) {
    val defaultAmount = if (summary.remainingMinor > 0L) {
        NumberFormatter.formatMinorAmount(summary.remainingMinor, summary.debt.currency, useArabicDigits = false, includeSymbol = false)
    } else {
        ""
    }
    var amountText by remember { mutableStateOf(defaultAmount) }
    var note by remember { mutableStateOf("") }
    var alsoLogTx by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val txHint = if (summary.direction == DebtDirection.THEY_OWE_ME) {
        "سجّلها في العمليات كمان (دخل)"
    } else {
        "سجّلها في العمليات كمان (مصروف)"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة — ${summary.debt.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "المتبقي الحالي: ${NumberFormatter.formatMinorAmount(summary.remainingMinor, summary.debt.currency, useArabicDigits)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("مبلغ الدفعة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_payment_amount_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = alsoLogTx,
                        onCheckedChange = { alsoLogTx = it },
                        modifier = Modifier.testTag("debt_payment_log_tx_checkbox"),
                    )
                    Text(
                        text = txHint,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = NumberFormatter.parseAmountToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorMsg = "اكتب مبلغ دفعة صحيح أكبر من صفر."
                    } else {
                        onSave(minor, note.trim(), alsoLogTx)
                    }
                },
                modifier = Modifier.testTag("save_debt_payment_btn"),
            ) {
                Text("تسجيل الدفعة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
private fun DebtReminderDialog(
    summary: DebtSummary,
    useArabicDigits: Boolean,
    onDismiss: () -> Unit,
    onSendWhatsApp: (url: String, message: String) -> Unit,
    onShareText: (message: String) -> Unit,
) {
    var messageText by remember(summary) {
        mutableStateOf(DebtCalculator.buildReminderMessage(summary, useArabicDigits))
    }
    val waUrl = remember(summary.debt.phone, messageText) {
        DebtCalculator.buildWhatsAppUrl(summary.debt.phone, messageText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تذكير ودّي لـ ${summary.debt.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "تقدر تعدّل الرسالة قبل الإرسال:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_reminder_message_input"),
                )
                if (waUrl == null) {
                    Text(
                        text = "مفيش رقم موبايل متسجل — تقدر تشارك الرسالة لأي تطبيق أو واتساب مباشرة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            if (waUrl != null) {
                Button(
                    onClick = { onSendWhatsApp(waUrl, messageText) },
                    modifier = Modifier.testTag("debt_reminder_whatsapp_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إرسال واتساب")
                }
            } else {
                Button(
                    onClick = { onShareText(messageText) },
                    modifier = Modifier.testTag("debt_reminder_share_btn"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة")
                }
            }
        },
        dismissButton = {
            Row {
                if (waUrl != null) {
                    TextButton(onClick = { onShareText(messageText) }) { Text("مشاركة") }
                }
                TextButton(onClick = onDismiss) { Text("إلغاء") }
            }
        },
    )
}
