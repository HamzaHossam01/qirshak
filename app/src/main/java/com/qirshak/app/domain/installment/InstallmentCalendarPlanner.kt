package com.qirshak.app.domain.installment

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Builds the calendar event we hand to the phone's calendar app when the user
 * taps "أضف للتقويم" on an installment. Pure JVM so it can be unit tested
 * without a device: the screen only turns a draft into an ACTION_INSERT intent.
 */
data class InstallmentCalendarDraft(
    val title: String,
    val description: String,
    val beginMillis: Long,
    val endMillis: Long,
)

object InstallmentCalendarPlanner {

    /** Reminder sits at 9am local on the due day so it shows up as a morning item. */
    private val EVENT_TIME: LocalTime = LocalTime.of(9, 0)

    const val EVENT_MINUTES: Long = 30L

    fun dueDate(dueDateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(dueDateMillis).atZone(zone).toLocalDate()

    fun beginMillis(dueDateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        dueDate(dueDateMillis, zone)
            .atTime(EVENT_TIME)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    fun endMillis(dueDateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        beginMillis(dueDateMillis, zone) + EVENT_MINUTES * 60_000L

    fun draft(
        title: String,
        amountLabel: String,
        installmentIndex: Int,
        monthsCount: Int,
        dueDateMillis: Long,
        isArabic: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
    ): InstallmentCalendarDraft {
        val safeIndex = installmentIndex.coerceAtLeast(1)
        val safeCount = monthsCount.coerceAtLeast(safeIndex)
        val eventTitle = if (isArabic) {
            "قسط $title - $amountLabel"
        } else {
            "Installment: $title - $amountLabel"
        }
        val description = if (isArabic) {
            "القسط $safeIndex من $safeCount - من تطبيق قرشك"
        } else {
            "Payment $safeIndex of $safeCount - from Qirshak"
        }
        return InstallmentCalendarDraft(
            title = eventTitle,
            description = description,
            beginMillis = beginMillis(dueDateMillis, zone),
            endMillis = endMillis(dueDateMillis, zone),
        )
    }

    /** Index of the first payment still unpaid, or null when everything is paid. */
    fun firstUnpaidIndex(paidDates: List<Long?>): Int? =
        paidDates.indexOfFirst { it == null }.takeIf { it >= 0 }
}
