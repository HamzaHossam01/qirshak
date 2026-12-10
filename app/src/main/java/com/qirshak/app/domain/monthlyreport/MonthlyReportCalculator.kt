package com.qirshak.app.domain.monthlyreport

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CategorySpend(
    val categoryId: Long,
    val name: String,
    val amountMinor: Long,
)

data class DatedSpend(
    val dayOfMonth: Int,
    val amountMinor: Long,
)

data class MonthlyReportData(
    val monthLabel: String,
    val monthLabelEn: String,
    val year: Int,
    val month: Int,
    val totalSpentMinor: Long,
    val totalIncomeMinor: Long,
    val budgetLimitMinor: Long?,
    val savedVsBudgetMinor: Long,
    val biggestCategory: CategorySpend?,
    val noSpendDays: Int,
    val elapsedDays: Int,
    val previousMonthSpentMinor: Long,
    val changePercentVsPrevious: Double,
)

/**
 * Numbers behind the monthly card. Pure Kotlin so the same figures can be unit-tested
 * and drawn onto a bitmap without any Android dependency here.
 */
object MonthlyReportCalculator {

    fun calculate(
        year: Int,
        month: Int,
        spends: List<DatedSpend>,
        categorySpends: List<CategorySpend>,
        incomeMinor: Long,
        budgetLimitMinor: Long?,
        previousMonthSpentMinor: Long,
        today: LocalDate = LocalDate.now(),
        monthLabel: String,
        monthLabelEn: String,
    ): MonthlyReportData {
        val yearMonth = YearMonth.of(year, month)
        val total = spends.sumOf { it.amountMinor }
        val elapsed = if (YearMonth.from(today) == yearMonth) {
            today.dayOfMonth.coerceAtMost(yearMonth.lengthOfMonth())
        } else {
            yearMonth.lengthOfMonth()
        }
        val spentDays = spends.filter { it.amountMinor > 0L }.map { it.dayOfMonth }.toSet()
        val noSpendDays = (1..elapsed).count { it !in spentDays }
        val biggest = categorySpends.filter { it.amountMinor > 0L }.maxByOrNull { it.amountMinor }
        val change = if (previousMonthSpentMinor > 0L) {
            (total - previousMonthSpentMinor).toDouble() / previousMonthSpentMinor.toDouble() * 100.0
        } else {
            0.0
        }
        return MonthlyReportData(
            monthLabel = monthLabel,
            monthLabelEn = monthLabelEn,
            year = year,
            month = month,
            totalSpentMinor = total,
            totalIncomeMinor = incomeMinor,
            budgetLimitMinor = budgetLimitMinor,
            savedVsBudgetMinor = (budgetLimitMinor ?: 0L) - total,
            biggestCategory = biggest,
            noSpendDays = noSpendDays,
            elapsedDays = elapsed,
            previousMonthSpentMinor = previousMonthSpentMinor,
            changePercentVsPrevious = change,
        )
    }

    fun monthStartMillis(year: Int, month: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
        YearMonth.of(year, month).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun monthEndMillis(year: Int, month: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
        YearMonth.of(year, month).atEndOfMonth().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
}
