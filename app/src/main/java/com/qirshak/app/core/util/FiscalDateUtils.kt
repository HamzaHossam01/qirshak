package com.qirshak.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class FiscalPeriod(
    val startMillis: Long,
    val endMillis: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val daysElapsed: Int,
    val daysRemaining: Int,
    val totalDays: Int,
)

object FiscalDateUtils {

    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val englishMonths = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val englishShortMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val arabicWeekDays = listOf(
        "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    )

    private val englishWeekDays = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )

    fun currentFiscalPeriod(
        startDay: Int,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FiscalPeriod {
        // 1..31 is allowed. A start day the month does not have (31 in February) uses that
        // month's last day instead, and each month is clamped on its own so periods still meet
        // exactly: 31 Jan, 28 Feb, 31 Mar, with no overlap and no gap.
        val safeDay = startDay.coerceIn(1, 31)
        fun clampedStart(month: java.time.YearMonth): LocalDate =
            month.atDay(safeDay.coerceAtMost(month.lengthOfMonth()))
        val thisMonth = java.time.YearMonth.from(referenceDate)
        val startThisMonth = clampedStart(thisMonth)
        val periodStart = if (!referenceDate.isBefore(startThisMonth)) {
            startThisMonth
        } else {
            clampedStart(thisMonth.minusMonths(1))
        }
        val nextStart = clampedStart(java.time.YearMonth.from(periodStart).plusMonths(1))
        val periodEnd = nextStart.minusDays(1)
        val startMillis = periodStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = nextStart.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val totalDays = ChronoUnit.DAYS.between(periodStart, nextStart).toInt().coerceAtLeast(1)
        val daysElapsed = (ChronoUnit.DAYS.between(periodStart, referenceDate).toInt() + 1).coerceIn(1, totalDays)
        val daysRemaining = (totalDays - daysElapsed + 1).coerceAtLeast(1)

        return FiscalPeriod(
            startMillis = startMillis,
            endMillis = endMillis,
            startDate = periodStart,
            endDate = periodEnd,
            daysElapsed = daysElapsed,
            daysRemaining = daysRemaining,
            totalDays = totalDays,
        )
    }

    fun previousFiscalPeriod(
        startDay: Int,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FiscalPeriod {
        val current = currentFiscalPeriod(startDay, referenceDate, zoneId)
        val prevRef = current.startDate.minusDays(1)
        return currentFiscalPeriod(startDay, prevRef, zoneId)
    }

    fun weekOfMonth(date: LocalDate): Int = ((date.dayOfMonth - 1) / 7) + 1

    fun formatArabicDate(
        epochMillis: Long,
        useArabicDigits: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
        isArabic: Boolean = true,
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        return when (date) {
            today -> if (isArabic) "النهاردة" else "Today"
            today.minusDays(1) -> if (isArabic) "إمبارح" else "Yesterday"
            else -> {
                val monthName = if (isArabic) arabicMonths[date.monthValue - 1] else englishShortMonths[date.monthValue - 1]
                val dayStr = NumberFormatter.formatInt(date.dayOfMonth, useArabicDigits, isArabic)
                "$dayStr $monthName"
            }
        }
    }

    fun formatFullArabicDate(
        epochMillis: Long,
        useArabicDigits: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
        isArabic: Boolean = true,
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val dayName = (if (isArabic) arabicWeekDays else englishWeekDays)[date.dayOfWeek.value - 1]
        val monthName = (if (isArabic) arabicMonths else englishMonths)[date.monthValue - 1]
        val dayStr = NumberFormatter.formatInt(date.dayOfMonth, useArabicDigits, isArabic)
        val yearStr = NumberFormatter.formatInt(date.year, useArabicDigits, isArabic)
        return if (isArabic) {
            "$dayName، $dayStr $monthName $yearStr"
        } else {
            "$dayName, $dayStr $monthName $yearStr"
        }
    }

    fun formatFiscalHeader(
        period: FiscalPeriod,
        useArabicDigits: Boolean,
        isArabic: Boolean = true,
    ): String {
        val today = LocalDate.now()
        val weekNum = weekOfMonth(today)
        val months = if (isArabic) arabicMonths else englishMonths
        val startMonth = months[period.startDate.monthValue - 1]
        val endMonth = months[period.endDate.monthValue - 1]
        val startDay = NumberFormatter.formatInt(period.startDate.dayOfMonth, useArabicDigits, isArabic)
        val endDay = NumberFormatter.formatInt(period.endDate.dayOfMonth, useArabicDigits, isArabic)
        val weekStr = NumberFormatter.formatInt(weekNum, useArabicDigits, isArabic)
        val weekLabel = if (isArabic) "الأسبوع $weekStr" else "Week $weekStr"
        return if (startMonth == endMonth) {
            "$startMonth • $weekLabel"
        } else {
            "$startDay $startMonth - $endDay $endMonth • $weekLabel"
        }
    }

    fun arabicMonthName(monthNumber: Int, isArabic: Boolean = true): String {
        val months = if (isArabic) arabicMonths else englishMonths
        return months[(monthNumber - 1).coerceIn(0, months.lastIndex)]
    }

    fun periodMonthName(period: FiscalPeriod, isArabic: Boolean = true): String =
        arabicMonthName(period.endDate.monthValue, isArabic)

    fun startOfTodayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endOfTodayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.now(zoneId).plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
}
