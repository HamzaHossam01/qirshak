package com.qirshak.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.data.local.entity.CreditCardBillEntity
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import com.qirshak.app.core.util.NumberFormatter
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import androidx.compose.ui.res.stringResource
import com.qirshak.app.R

/**
 * «الالتزامات» — credit-card statements detected from bank SMS.
 *
 * Deliberately its own section with its own badge and colour: a statement is a commitment to pay,
 * not a transaction, and it must never be buried inside the transactions list.
 */
@Composable
fun CreditCardBillsSection(
    bills: List<CreditCardBillEntity>,
    useArabicDigits: Boolean,
    today: LocalDate,
    onConfirm: (CreditCardBillEntity) -> Unit,
    onReject: (CreditCardBillEntity) -> Unit,
    onMarkPaid: (CreditCardBillEntity) -> Unit,
    onChangeReminder: (CreditCardBillEntity, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (bills.isEmpty()) return
    val c = LocalDashColors.current
    val editingReminder = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<CreditCardBillEntity?>(null)
    }
    editingReminder.value?.let { bill ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingReminder.value = null },
            title = { Text(stringResource(R.string.cc_reminder_dialog_title), style = DashType.rowTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.cc_reminder_hint, bill.bankName),
                        style = DashType.rowSubtitle,
                        color = c.ink3,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 1, 3, 5, 7).forEach { days ->
                            DashChip(
                                text = if (days == 0) stringResource(R.string.cc_due_today) else stringResource(R.string.cc_days_before, days),
                                selected = bill.reminderDaysBefore == days,
                                onClick = {
                                    onChangeReminder(bill, days)
                                    editingReminder.value = null
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { editingReminder.value = null }) {
                    Text(stringResource(R.string.action_cancel), color = c.accent)
                }
            },
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        DashSectionHeader(title = stringResource(R.string.cc_section_title), action = stringResource(R.string.cc_section_action))
        bills.forEach { bill ->
            CreditCardBillBlock(
                bill = bill,
                useArabicDigits = useArabicDigits,
                today = today,
                onConfirm = onConfirm,
                onReject = onReject,
                onMarkPaid = onMarkPaid,
                onChangeReminder = { bill, _ -> editingReminder.value = bill },
            )
        }
        DashRule()
    }
}

@Composable
private fun CreditCardBillBlock(
    bill: CreditCardBillEntity,
    useArabicDigits: Boolean,
    today: LocalDate,
    onConfirm: (CreditCardBillEntity) -> Unit,
    onReject: (CreditCardBillEntity) -> Unit,
    onMarkPaid: (CreditCardBillEntity) -> Unit,
    onChangeReminder: (CreditCardBillEntity, Int) -> Unit,
) {
    val c = LocalDashColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val needsConfirmation = bill.status == CreditCardBillEntity.STATUS_NEEDS_CONFIRMATION
    val primaryMinor = bill.totalDueMinor ?: bill.minimumDueMinor
    val primaryLabel = if (bill.totalDueMinor == null) stringResource(R.string.cc_minimum) else stringResource(R.string.cc_due)

    Column(modifier = Modifier.fillMaxWidth()) {
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(top = 12.dp),
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(if (needsConfirmation) c.ink3 else c.accent),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BillBadge(
                        text = when {
                            needsConfirmation -> stringResource(R.string.cc_needs_confirm)
                            bill.confidence == "LIKELY" -> stringResource(R.string.cc_likely)
                            else -> stringResource(R.string.cc_bill)
                        },
                        muted = needsConfirmation,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bill.bankName + (bill.cardLast4?.let { " • $it" } ?: ""),
                        style = DashType.rowTitle,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = primaryLabel,
                    style = DashType.cellLabel,
                    color = c.ink3,
                    maxLines = 1,
                )
                Text(
                    text = NumberFormatter.formatMinorAmount(primaryMinor ?: 0L, bill.currency, useArabicDigits, isArabicLocale = isArabic),
                    style = DashType.cellValue,
                    color = c.ink,
                    maxLines = 1,
                )
                if (bill.totalDueMinor != null && bill.minimumDueMinor != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.cc_minimum_amount,
                            NumberFormatter.formatMinorAmount(bill.minimumDueMinor, bill.currency, useArabicDigits, isArabicLocale = isArabic),
                        ),
                        style = DashType.rowSubtitle,
                        color = c.ink3,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dueText(bill, today, useArabicDigits, context),
                    style = DashType.rowSubtitle,
                    color = if (isOverdue(bill, today)) c.accent else c.ink2,
                    maxLines = 1,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 12.dp, start = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (needsConfirmation) {
                DashChip(text = stringResource(R.string.cc_yes_bill), selected = true, onClick = { onConfirm(bill) })
                DashChip(text = stringResource(R.string.cc_not_bill), selected = false, onClick = { onReject(bill) })
            } else {
                DashChip(text = stringResource(R.string.cc_paid), selected = false, onClick = { onMarkPaid(bill) })
            }
            DashChip(
                text = stringResource(
                    R.string.cc_remind_days,
                    NumberFormatter.formatInt(bill.reminderDaysBefore, useArabicDigits),
                ),
                selected = false,
                onClick = { onChangeReminder(bill, bill.reminderDaysBefore) },
            )
        }
    }
}

@Composable
private fun BillBadge(text: String, muted: Boolean) {
    val c = LocalDashColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (muted) c.hair else c.accent)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = DashType.cellLabel,
            fontWeight = FontWeight.SemiBold,
            color = if (muted) c.ink2 else c.heroInk,
        )
    }
}

private fun dueEpochDay(bill: CreditCardBillEntity): LocalDate? =
    bill.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }

private fun isOverdue(bill: CreditCardBillEntity, today: LocalDate): Boolean =
    dueEpochDay(bill)?.isBefore(today) == true

private fun formatDueDate(due: LocalDate, useArabicDigits: Boolean, locale: java.util.Locale): String {
    val formatter = java.text.SimpleDateFormat("d MMMM", locale)
    val raw = formatter.format(java.util.Date(due.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()))
    return NumberFormatter.toDisplayDigits(raw, useArabicDigits)
}

private fun dueText(
    bill: CreditCardBillEntity,
    today: LocalDate,
    useArabicDigits: Boolean,
    context: android.content.Context,
): String {
    val due = dueEpochDay(bill) ?: return context.getString(R.string.cc_no_due_date)
    val dateText = formatDueDate(due, useArabicDigits, context.resources.configuration.locales[0])
    val days = ChronoUnit.DAYS.between(today, due).toInt()
    val relative = when {
        days < 0 -> context.getString(R.string.cc_overdue)
        days == 0 -> context.getString(R.string.cc_due_today_rel)
        days == 1 -> context.getString(R.string.cc_due_tomorrow)
        else -> context.getString(R.string.cc_days_left, NumberFormatter.formatInt(days, useArabicDigits))
    }
    return context.getString(R.string.cc_due_line, dateText, relative)
}
