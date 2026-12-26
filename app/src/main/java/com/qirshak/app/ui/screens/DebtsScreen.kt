package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.dialogTestTags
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.style.TextOverflow
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.DashChip
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.qirshak.app.ui.components.ConfirmDeleteDialog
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
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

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
                title = { Text(stringResource(R.string.title_debts_friends)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("debts_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("debts_add_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.debts_add_cd))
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
                            Text(stringResource(R.string.debts_loading))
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
                                Text(stringResource(R.string.action_retry))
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
                            title = stringResource(R.string.debts_empty_title),
                            subtitle = stringResource(R.string.debts_empty_subtitle),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("debts_empty_add_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_debt))
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        ReadoutGrid(
                            modifier = Modifier.padding(bottom = 2.dp),
                            cells = listOf(
                                DashCell(
                                    label = stringResource(R.string.debts_they_owe_label),
                                    value = maskOrAmount(ledgerTotals.theyOweMeOpenEgpMinor),
                                ),
                                DashCell(
                                    label = stringResource(R.string.debts_i_owe_label),
                                    value = maskOrAmount(ledgerTotals.iOweThemOpenEgpMinor),
                                ),
                            ),
                        )
                        val net = ledgerTotals.netBalanceEgpMinor
                        DashNote(
                            text = when {
                                prefs.isPrivacyMaskEnabled -> stringResource(R.string.debts_net_private)
                                net > 0L -> stringResource(
                                    R.string.debts_net_positive,
                                    NumberFormatter.formatMinorAmount(net, "EGP", prefs.useArabicDigits),
                                )
                                net < 0L -> stringResource(
                                    R.string.debts_net_negative,
                                    NumberFormatter.formatMinorAmount(abs(net), "EGP", prefs.useArabicDigits),
                                )
                                else -> stringResource(R.string.debts_net_zero)
                            },
                        )

                        // Direction Tabs (dash chips + hairline)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DashChip(
                                    text = stringResource(
                                        R.string.debts_tab_they,
                                        NumberFormatter.formatInt(ledgerTotals.theyOweMeOpenCount, prefs.useArabicDigits),
                                    ),
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    modifier = Modifier.testTag("debts_tab_they_owe"),
                                )
                                DashChip(
                                    text = stringResource(
                                        R.string.debts_tab_i,
                                        NumberFormatter.formatInt(ledgerTotals.iOweThemOpenCount, prefs.useArabicDigits),
                                    ),
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    modifier = Modifier.testTag("debts_tab_i_owe"),
                                )
                            }
                            DashRule()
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
                                    stringResource(R.string.debts_none_they)
                                } else {
                                    stringResource(R.string.debts_none_i)
                                }
                                EmptyStateCard(
                                    title = title,
                                    subtitle = stringResource(R.string.debts_empty_hint),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showAddDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.debts_add_new))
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
                    context.startActivity(Intent.createChooser(share, context.getString(R.string.debts_chooser_send)))
                }
                reminderTarget = null
            },
            onShareText = { message ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(share, context.getString(R.string.debts_chooser_share)))
                reminderTarget = null
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.debts_delete_title)) },
            text = { Text(stringResource(R.string.debts_delete_body, target.personName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDebt(target)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_debt_btn"),
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.action_cancel)) }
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
    val dash = LocalDashColors.current
    val qirshakColors = LocalQirshakColors.current
    val isSettled = summary.status == DebtStatus.SETTLED
    var showPayments by remember { mutableStateOf(false) }
    var paymentDeleteTarget by remember { mutableStateOf<DebtPaymentEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debt_card_${debt.id}"),
    ) {
        DashRule()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 4.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = debt.personName,
                    style = DashType.rowTitle,
                    color = dash.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(
                    debt.phone?.takeIf { it.isNotBlank() }
                        ?.let { NumberFormatter.toDisplayDigits(it, prefs.useArabicDigits) },
                    debt.note.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        style = DashType.rowSubtitle,
                        color = dash.ink3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = stringResource(when (summary.status) { DebtStatus.OPEN -> R.string.debt_pill_open; DebtStatus.SETTLED -> R.string.debt_pill_settled; }),
                style = DashType.rowSubtitle,
                color = if (isSettled) qirshakColors.income else dash.accent,
                maxLines = 1,
            )
            IconButton(
                onClick = onDeleteDebt,
                modifier = Modifier.testTag("debt_delete_btn_${debt.id}"),
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.debts_delete_cd),
                    tint = dash.ink3,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.debts_remaining, maskOrAmount(summary.remainingMinor)),
                    style = DashType.upcomingAmount,
                    color = dash.ink,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.debts_paid_of, maskOrAmount(summary.paidMinor), maskOrAmount(debt.amount)),
                    style = DashType.rowSubtitle,
                    color = dash.ink3,
                    maxLines = 1,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(dash.hair)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(summary.progressRatio.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isSettled) qirshakColors.income else dash.accent)
            )
        }

        if (summary.isOverpaid) {
            Text(
                text = stringResource(R.string.debts_overpaid, maskOrAmount(summary.overpaidMinor)),
                style = DashType.rowSubtitle,
                color = qirshakColors.warning,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }

        debt.dueDate?.let { dueEpochDay ->
            val dueMillis = LocalDate.ofEpochDay(dueEpochDay)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            val overdue = !isSettled && LocalDate.now().toEpochDay() > dueEpochDay
            Text(
                text = stringResource(
                    if (overdue) R.string.debts_due_overdue else R.string.debts_due_on,
                    FiscalDateUtils.formatFullArabicDate(dueMillis, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()),
                ),
                style = DashType.rowSubtitle,
                color = if (overdue) qirshakColors.expense else dash.ink3,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }

        FlowRow(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DashChip(
                text = stringResource(R.string.debts_record_payment),
                selected = false,
                onClick = onPayClick,
                modifier = Modifier.testTag("debt_pay_btn_${debt.id}"),
            )
            if (summary.direction == DebtDirection.THEY_OWE_ME && !isSettled) {
                DashChip(
                    text = stringResource(R.string.debts_remind),
                    selected = false,
                    onClick = onRemindClick,
                    modifier = Modifier.testTag("debt_remind_btn_${debt.id}"),
                )
            }
            DashChip(
                text = if (isSettled) stringResource(R.string.debts_reopen) else stringResource(R.string.debts_close_settled),
                selected = isSettled,
                onClick = { onToggleSettled(!isSettled) },
                modifier = Modifier.testTag("debt_toggle_btn_${debt.id}"),
            )
            if (payments.isNotEmpty()) {
                DashChip(
                    text = if (showPayments) {
                        stringResource(R.string.debts_hide_payments)
                    } else {
                        stringResource(
                            R.string.debts_payments_count,
                            NumberFormatter.formatInt(payments.size, prefs.useArabicDigits),
                        )
                    },
                    selected = showPayments,
                    onClick = { showPayments = !showPayments },
                )
            }
        }

        if (showPayments && payments.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                payments.forEach { p ->
                    DashRule()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = maskOrAmount(p.amount),
                                style = DashType.rowTitle,
                                color = dash.ink,
                                maxLines = 1,
                            )
                            val dateStr = FiscalDateUtils.formatArabicDate(p.date, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())
                            Text(
                                text = if (p.note.isNotBlank()) "$dateStr · ${p.note}" else dateStr,
                                style = DashType.rowSubtitle,
                                color = dash.ink3,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = { paymentDeleteTarget = p },
                            modifier = Modifier.testTag("debt_payment_delete_btn"),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.debts_delete_payment_cd),
                                tint = dash.ink3,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }

    paymentDeleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_named_title, debt.personName),
            message = stringResource(R.string.confirm_delete_message),
            confirmTag = "debt_payment_delete_confirm_btn",
            onConfirm = {
                onDeletePayment(target)
                paymentDeleteTarget = null
            },
            onDismiss = { paymentDeleteTarget = null },
        )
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        properties = inputSafeDialogProperties(name.isNotBlank() || amountText.isNotBlank() || phone.isNotBlank() || dueDaysText.isNotBlank() || note.isNotBlank()),

        modifier = Modifier.dialogTestTags(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_debt)) },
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
                                Text(
                                    if (dir == DebtDirection.THEY_OWE_ME) {
                                        stringResource(R.string.debts_dir_they_owe)
                                    } else {
                                        stringResource(R.string.debts_dir_i_owe)
                                    },
                                )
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
                    label = { Text(stringResource(R.string.debts_person_name)) },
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
                    label = { Text(stringResource(R.string.debts_amount)) },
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
                    label = { Text(stringResource(R.string.debts_phone_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_debt_phone_input"),
                )

                OutlinedTextField(
                    value = dueDaysText,
                    onValueChange = { dueDaysText = it },
                    label = { Text(stringResource(R.string.debts_due_days_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.debts_note_label)) },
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
                        cleanName.isEmpty() -> errorMsg = context.getString(R.string.debts_error_name)
                        minor == null || minor <= 0L -> errorMsg = context.getString(R.string.debts_error_amount)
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
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val txHint = if (summary.direction == DebtDirection.THEY_OWE_ME) {
        stringResource(R.string.debts_log_as_income)
    } else {
        stringResource(R.string.debts_log_as_expense)
    }

    AlertDialog(
        properties = inputSafeDialogProperties(amountText.isNotBlank() || note.isNotBlank()),

        modifier = Modifier.dialogTestTags(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debts_payment_title, summary.debt.personName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        R.string.debts_current_remaining,
                        NumberFormatter.formatMinorAmount(summary.remainingMinor, summary.debt.currency, useArabicDigits),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.debts_payment_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_payment_amount_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.label_note_optional)) },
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
                        errorMsg = context.getString(R.string.debts_payment_error)
                    } else {
                        onSave(minor, note.trim(), alsoLogTx)
                    }
                },
                modifier = Modifier.testTag("save_debt_payment_btn"),
            ) {
                Text(stringResource(R.string.debts_payment_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
        properties = inputSafeDialogProperties(messageText.isNotBlank()),

        modifier = Modifier.dialogTestTags(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debts_reminder_title, summary.debt.personName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.debts_reminder_edit_hint),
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
                        text = stringResource(R.string.debts_reminder_no_phone),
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
                    Text(stringResource(R.string.debts_send_whatsapp))
                }
            } else {
                Button(
                    onClick = { onShareText(messageText) },
                    modifier = Modifier.testTag("debt_reminder_share_btn"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share))
                }
            }
        },
        dismissButton = {
            Row {
                if (waUrl != null) {
                    TextButton(onClick = { onShareText(messageText) }) { Text(stringResource(R.string.action_share)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}
