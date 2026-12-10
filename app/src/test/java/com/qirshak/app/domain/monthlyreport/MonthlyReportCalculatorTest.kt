package com.qirshak.app.domain.monthlyreport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MonthlyReportCalculatorTest {

    private fun spend(day: Int, amount: Long) = DatedSpend(day, amount)

    @Test
    fun `totals, biggest category and no-spend days`() {
        val data = MonthlyReportCalculator.calculate(
            year = 2026,
            month = 12,
            spends = listOf(spend(1, 10_000L), spend(1, 5_000L), spend(3, 2_000L)),
            categorySpends = listOf(
                CategorySpend(1, "أكل", 12_000L),
                CategorySpend(2, "مواصلات", 5_000L),
            ),
            incomeMinor = 0L,
            budgetLimitMinor = 20_000L,
            previousMonthSpentMinor = 15_000L,
            today = LocalDate.of(2026, 12, 5),
            monthLabel = "ديسمبر ٢٠٢٦",
            monthLabelEn = "December 2026",
        )
        assertEquals(17_000L, data.totalSpentMinor)
        assertEquals("أكل", data.biggestCategory?.name)
        assertEquals(3, data.noSpendDays)
        assertEquals(5, data.elapsedDays)
        assertEquals(3_000L, data.savedVsBudgetMinor)
    }

    @Test
    fun `comparison with last month is a percentage`() {
        val data = MonthlyReportCalculator.calculate(
            year = 2026,
            month = 12,
            spends = listOf(spend(1, 12_000L)),
            categorySpends = emptyList(),
            incomeMinor = 0L,
            budgetLimitMinor = null,
            previousMonthSpentMinor = 10_000L,
            today = LocalDate.of(2026, 12, 2),
            monthLabel = "",
            monthLabelEn = "",
        )
        assertEquals(20.0, data.changePercentVsPrevious, 0.01)
        assertNull(data.budgetLimitMinor)
        assertNull(data.biggestCategory)
    }

    @Test
    fun `past months count the whole month`() {
        val data = MonthlyReportCalculator.calculate(
            year = 2026,
            month = 10,
            spends = listOf(spend(1, 1_000L)),
            categorySpends = emptyList(),
            incomeMinor = 0L,
            budgetLimitMinor = null,
            previousMonthSpentMinor = 0L,
            today = LocalDate.of(2026, 12, 2),
            monthLabel = "",
            monthLabelEn = "",
        )
        assertEquals(31, data.elapsedDays)
        assertEquals(30, data.noSpendDays)
    }
}
