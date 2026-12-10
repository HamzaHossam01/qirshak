package com.qirshak.app.domain.smallchange

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

data class SmallExpenseItem(
    val transaction: TransactionEntity,
    val amountEgpMinor: Long,
    val date: LocalDate,
)

data class SmallChangeResult(
    val thresholdMinor: Long,
    val smallExpensesCount: Int,
    val totalSmallExpensesMinor: Long,
    val totalExpensesMinor: Long,
    val percentageOfTotalSpend: Double, // 0.0 to 100.0
    val averageSmallExpenseMinor: Long,
    val dailyFrequency: Double, // times per day
    val topMerchants: List<Pair<String, Long>>, // Merchant to total small spend
    val peakDayOfWeek: DayOfWeek? = null,
    val comparisonPercentageFromLastMonth: Double? = null,
    val summarySentence: String,
    val smallTransactions: List<SmallExpenseItem> = emptyList(),
)

object SmallChangeCalculator {

    private val ARABIC_WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "الإثنين",
        DayOfWeek.TUESDAY to "الثلاثاء",
        DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة",
        DayOfWeek.SATURDAY to "السبت",
        DayOfWeek.SUNDAY to "الأحد",
    )

    private val ENGLISH_WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "Monday",
        DayOfWeek.TUESDAY to "Tuesday",
        DayOfWeek.WEDNESDAY to "Wednesday",
        DayOfWeek.THURSDAY to "Thursday",
        DayOfWeek.FRIDAY to "Friday",
        DayOfWeek.SATURDAY to "Saturday",
        DayOfWeek.SUNDAY to "Sunday",
    )

    fun dayOfWeekArabic(dayOfWeek: DayOfWeek): String =
        ARABIC_WEEKDAYS[dayOfWeek] ?: dayOfWeek.name

    fun dayOfWeekLabel(dayOfWeek: DayOfWeek, isArabic: Boolean = true): String =
        if (isArabic) {
            ARABIC_WEEKDAYS[dayOfWeek] ?: dayOfWeek.name
        } else {
            ENGLISH_WEEKDAYS[dayOfWeek] ?: dayOfWeek.name
        }

    fun calculate(
        transactions: List<TransactionEntity>,
        thresholdMinor: Long = 2500L, // 25 EGP
        periodStartDate: LocalDate,
        periodEndDate: LocalDate,
        today: LocalDate = LocalDate.now(),
        rates: Map<String, Double> = emptyMap(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        previousPeriodTransactions: List<TransactionEntity> = emptyList(),
        isArabic: Boolean = true,
        useArabicDigits: Boolean = true,
    ): SmallChangeResult {
        val startMillis = periodStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = periodEndDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val periodExpenses = transactions.filter { tx ->
            tx.type == TransactionType.EXPENSE && tx.timestamp in startMillis..endMillis
        }

        val totalExpensesMinor = periodExpenses.sumOf { tx ->
            CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
        }

        val smallItems = mutableListOf<SmallExpenseItem>()
        for (tx in periodExpenses) {
            val egpMinor = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
            if (egpMinor in 1..thresholdMinor) {
                val date = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate()
                smallItems.add(SmallExpenseItem(transaction = tx, amountEgpMinor = egpMinor, date = date))
            }
        }

        val smallCount = smallItems.size
        val totalSmallMinor = smallItems.sumOf { it.amountEgpMinor }
        val percentage = if (totalExpensesMinor > 0L) {
            (totalSmallMinor.toDouble() / totalExpensesMinor.toDouble()) * 100.0
        } else 0.0

        val averageMinor = if (smallCount > 0) totalSmallMinor / smallCount.toLong() else 0L

        val elapsedDays = (today.toEpochDay() - periodStartDate.toEpochDay() + 1).toInt().coerceAtLeast(1)
        val dailyFrequency = if (elapsedDays > 0) smallCount.toDouble() / elapsedDays.toDouble() else 0.0

        // Top 5 merchants
        val merchantTotals = HashMap<String, Long>()
        val miscLabel = if (isArabic) "مصروفات متفرقة" else "Misc. Expenses"
        for (item in smallItems) {
            val name = item.transaction.merchant.trim().ifBlank { miscLabel }
            merchantTotals[name] = (merchantTotals[name] ?: 0L) + item.amountEgpMinor
        }
        val topMerchants = merchantTotals.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        // Peak day of week
        val peakDay = if (smallItems.isNotEmpty()) {
            smallItems.groupingBy { it.date.dayOfWeek }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
        } else null

        // Comparison with previous period
        val comparisonPercentage = if (previousPeriodTransactions.isNotEmpty()) {
            val prevSmall = previousPeriodTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { tx ->
                    val amt = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
                    if (amt in 1..thresholdMinor) amt else 0L
                }
            if (prevSmall > 0L) {
                ((totalSmallMinor - prevSmall).toDouble() / prevSmall.toDouble()) * 100.0
            } else null
        } else null

        val summary = if (smallCount == 0) {
            val thresholdFormatted = NumberFormatter.formatMinorAmount(thresholdMinor, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = isArabic)
            if (isArabic) {
                "مفيش أي تسريب فكة مسجل تحت حد $thresholdFormatted للشهر ده."
            } else {
                "No small-change leaks recorded under $thresholdFormatted this month."
            }
        } else {
            val totalFormatted = NumberFormatter.formatMinorAmount(totalSmallMinor, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = isArabic)
            val percentRounded = (percentage * 10.0).roundToLong() / 10.0
            val percentStr = NumberFormatter.formatDouble(percentRounded, 1, useArabicDigits, isArabic) + if (isArabic) "٪" else "%"
            val freqRounded = (dailyFrequency * 10.0).roundToLong() / 10.0
            val freqStr = NumberFormatter.formatDouble(freqRounded, 1, useArabicDigits, isArabic)
            if (isArabic) {
                "الفكة لوحدها خدت $totalFormatted، يعني $percentStr من صرفك، بمعدل $freqStr مرة في اليوم."
            } else {
                "Small change alone took $totalFormatted — $percentStr of your spending, averaging $freqStr times a day."
            }
        }

        return SmallChangeResult(
            thresholdMinor = thresholdMinor,
            smallExpensesCount = smallCount,
            totalSmallExpensesMinor = totalSmallMinor,
            totalExpensesMinor = totalExpensesMinor,
            percentageOfTotalSpend = percentage,
            averageSmallExpenseMinor = averageMinor,
            dailyFrequency = dailyFrequency,
            topMerchants = topMerchants,
            peakDayOfWeek = peakDay,
            comparisonPercentageFromLastMonth = comparisonPercentage,
            summarySentence = summary,
            smallTransactions = smallItems.sortedByDescending { it.transaction.timestamp },
        )
    }
}
