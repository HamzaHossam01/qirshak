package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.dialogTestTags
import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.installment.InstallmentCalendarPlanner
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.rememberNotificationPermissionRequester
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import androidx.compose.foundation.clickable
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashListRow
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.HeroSlab
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.dashMoney
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors

@Composable
fun InstallmentsScreen(
    installments: List<InstallmentEntity>,
    prefs: UserPreferences,
    observePayments: (Long) -> Flow<List<InstallmentPaymentEntity>>,
    onAddInstallment: (title: String, monthlyMinor: Long, monthsCount: Int, dayOfMonth: Int, remindDays: Int) -> Unit,
    onMarkPaid: (InstallmentEntity) -> Unit,
    onDeleteInstallment: (InstallmentEntity) -> Unit,
    onOpenMonthBreakdown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    FeatureIntroDialog(FeatureIntros.INSTALLMENTS)
    var showAddDialog by remember { mutableStateOf(false) }
    val requestNotificationPermission = rememberNotificationPermissionRequester()
    val totalMonthly = installments.filter { it.paidCount < it.monthsCount }.sumOf { it.monthlyAmount }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DashHeader(
                    wordmark = stringResource(R.string.nav_installments),
                    date = stringResource(R.string.dash_monthly_commitment),
                ) {
                    Text(
                        text = stringResource(R.string.add_installment),
                        style = DashType.sectionAction,
                        color = LocalDashColors.current.accent,
                        modifier = Modifier
                            .testTag("add_installment_btn")
                            .clickable { showAddDialog = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
            }

            item {
                val active = installments.filter { it.paidCount < it.monthsCount }
                val paidMonths = installments.sumOf { it.paidCount.toLong() }
                val totalMonths = installments.sumOf { it.monthsCount.toLong() }.coerceAtLeast(1L)
                HeroSlab(
                    label = stringResource(R.string.dash_monthly_commitment),
                    amount = dashMoney(totalMonthly),
                    ratio = paidMonths.toFloat() / totalMonths.toFloat(),
                    metaStartLabel = stringResource(R.string.dash_paid),
                    metaStartValue = dashMoney(installments.sumOf { it.paidCount.toLong() * it.monthlyAmount }),
                    metaEndLabel = stringResource(R.string.dash_remaining),
                    metaEndValue = dashMoney(active.sumOf { (it.monthsCount - it.paidCount).toLong() * it.monthlyAmount }),
                    compact = true,
                )
            }

            item {
                ReadoutGrid(
                    cells = listOf(
                        DashCell(
                            label = stringResource(R.string.dash_installments_count),
                            value = NumberFormatter.formatInt(installments.size, prefs.useArabicDigits),
                        ),
                        DashCell(
                            label = stringResource(R.string.dash_months_left),
                            value = NumberFormatter.formatInt(
                                installments.sumOf { (it.monthsCount - it.paidCount).coerceAtLeast(0) },
                                prefs.useArabicDigits,
                            ),
                        ),
                    )
                )
            }

            item {
                DashListRow(
                    title = stringResource(R.string.installment_month_open_btn),
                    showTopRule = true,
                    onClick = onOpenMonthBreakdown,
                    modifier = Modifier.testTag("open_installment_month_btn"),
                )
            }

            if (installments.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.inst_empty_title),
                        subtitle = stringResource(R.string.inst_empty_subtitle),
                    )
                }
            } else {
                items(installments, key = { it.id }) { inst ->
                    InstallmentCard(
                        installment = inst,
                        prefs = prefs,
                        observePayments = observePayments,
                        onMarkPaid = { onMarkPaid(inst) },
                        onDelete = { onDeleteInstallment(inst) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var monthlyStr by remember { mutableStateOf("") }
        var monthsStr by remember { mutableStateOf("12") }
        var dayStr by remember { mutableStateOf("1") }
        var remindStr by remember { mutableStateOf("3") }

        AlertDialog(
            properties = inputSafeDialogProperties(title.isNotBlank() || monthlyStr.isNotBlank() || monthsStr.isNotBlank() || dayStr.isNotBlank() || remindStr.isNotBlank()),

            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.add_installment)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.inst_title_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("inst_title_input"),
                    )
                    OutlinedTextField(
                        value = monthlyStr,
                        onValueChange = { monthlyStr = it },
                        label = { Text(stringResource(R.string.inst_monthly_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("inst_amount_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthsStr,
                            onValueChange = { monthsStr = it },
                            label = { Text(stringResource(R.string.inst_months_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = dayStr,
                            onValueChange = { dayStr = it },
                            label = { Text(stringResource(R.string.inst_due_day_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = remindStr,
                        onValueChange = { remindStr = it },
                        label = { Text(stringResource(R.string.inst_reminder_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val monthlyMinor = NumberFormatter.parseAmountToMinor(monthlyStr) ?: 0L
                        val months = NumberFormatter.normalizeToLatinDigits(monthsStr).toIntOrNull() ?: 0
                        val day = NumberFormatter.normalizeToLatinDigits(dayStr).toIntOrNull() ?: 1
                        val remind = NumberFormatter.normalizeToLatinDigits(remindStr).toIntOrNull() ?: 3
                        if (title.isNotBlank() && monthlyMinor > 0L && months > 0) {
                            onAddInstallment(title, monthlyMinor, months, day, remind)
                            showAddDialog = false
                            requestNotificationPermission()
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_inst_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun openCalendarInsert(context: Context, draft: com.qirshak.app.domain.installment.InstallmentCalendarDraft) {
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, draft.title)
        putExtra(CalendarContract.Events.DESCRIPTION, draft.description)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, draft.beginMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, draft.endMillis)
        putExtra(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.installment_calendar_missing), Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun InstallmentCard(
    installment: InstallmentEntity,
    prefs: UserPreferences,
    observePayments: (Long) -> Flow<List<InstallmentPaymentEntity>>,
    onMarkPaid: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val payments by observePayments(installment.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val nextUnpaidIndex = InstallmentCalendarPlanner.firstUnpaidIndex(payments.map { it.paidDate })
    val nextUnpaidPayment = nextUnpaidIndex?.let { payments[it] }
    val amountLabel = NumberFormatter.formatMinorAmount(installment.monthlyAmount, "EGP", prefs.useArabicDigits)
    fun addDueDateToCalendar(index: Int) {
        val payment = payments.getOrNull(index) ?: return
        openCalendarInsert(
            context,
            InstallmentCalendarPlanner.draft(
                title = installment.title,
                amountLabel = amountLabel,
                installmentIndex = index + 1,
                monthsCount = installment.monthsCount,
                dueDateMillis = payment.dueDate,
                isArabic = isArabic,
            ),
        )
    }
    val qirshakColors = LocalQirshakColors.current
    val ratio = (installment.paidCount.toFloat() / installment.monthsCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val remaining = (installment.monthsCount - installment.paidCount).coerceAtLeast(0)

    Column(Modifier.fillMaxWidth()) {
        DashRule()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = installment.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.inst_monthly_summary,
                            NumberFormatter.formatMinorAmount(installment.monthlyAmount, "EGP", prefs.useArabicDigits),
                            NumberFormatter.formatInt(installment.dayOfMonth, prefs.useArabicDigits),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.inst_delete_cd))
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (remaining == 0) qirshakColors.income else MaterialTheme.colorScheme.primary,
                trackColor = qirshakColors.progressTrack,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.inst_paid_of,
                        NumberFormatter.formatInt(installment.paidCount, prefs.useArabicDigits),
                        NumberFormatter.formatInt(installment.monthsCount, prefs.useArabicDigits),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
                if (remaining > 0) {
                    Button(
                        onClick = onMarkPaid,
                        modifier = Modifier.testTag("mark_paid_inst_${installment.id}"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.mark_paid))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.inst_settled),
                        color = qirshakColors.income,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            if (nextUnpaidPayment != null) {
                OutlinedButton(
                    onClick = { nextUnpaidIndex?.let { addDueDateToCalendar(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_inst_calendar_${installment.id}"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.installment_calendar_add))
                }
            }

            OutlinedButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (expanded) stringResource(R.string.inst_hide_schedule) else stringResource(R.string.inst_show_schedule))
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    payments.forEachIndexed { idx, pay ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.inst_schedule_row,
                                    NumberFormatter.formatInt(idx + 1, prefs.useArabicDigits),
                                    FiscalDateUtils.formatFullArabicDate(pay.dueDate, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (pay.paidDate != null) stringResource(R.string.inst_paid) else stringResource(R.string.inst_due),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pay.paidDate != null) qirshakColors.income else qirshakColors.warning,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = { addDueDateToCalendar(idx) },
                                    modifier = Modifier.testTag("inst_cal_row_${pay.id}"),
                                ) {
                                    Icon(
                                        Icons.Filled.CalendarMonth,
                                        contentDescription = stringResource(R.string.installment_calendar_add),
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
