package com.qirshak.app.domain.burnrate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BurnRateCalculatorTest {

    private val startDate = LocalDate.of(2026, 6, 1)
    private val endDate = LocalDate.of(2026, 6, 30)

    @Test
    fun insufficientDays_returnsInsufficientDaysStatus() {
        val today = LocalDate.of(2026, 6, 4) // day 4 (< 7 days)
        val result = BurnRateCalculator.calculate(
            budgetMinor = 500000L,
            spendMinor = 100000L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.INSUFFICIENT_DAYS, result.status)
        assertTrue(result.summarySentence.contains("٧ أيام"))
    }

    @Test
    fun zeroBudget_returnsNoBudgetStatus() {
        val today = LocalDate.of(2026, 6, 10)
        val result = BurnRateCalculator.calculate(
            budgetMinor = 0L,
            spendMinor = 100000L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.NO_BUDGET, result.status)
        assertTrue(result.summarySentence.contains("ميزانية"))
    }

    @Test
    fun zeroSpend_returnsZeroSpendStatus() {
        val today = LocalDate.of(2026, 6, 10)
        val result = BurnRateCalculator.calculate(
            budgetMinor = 300000L,
            spendMinor = 0L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.ZERO_SPEND, result.status)
    }

    @Test
    fun alreadyExceeded_returnsAlreadyExceededStatus() {
        val today = LocalDate.of(2026, 6, 10)
        val result = BurnRateCalculator.calculate(
            budgetMinor = 200000L,
            spendMinor = 250000L, // spent more than budget
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.ALREADY_EXCEEDED, result.status)
        assertTrue(result.summarySentence.contains("خلصت بالفعل"))
    }

    @Test
    fun runoutBeforeEnd_calculatesExpectedDateAndDaysBeforeEnd() {
        val today = LocalDate.of(2026, 6, 10) // elapsed 10 days
        // Budget 300,000 minor, spent 200,000 minor -> daily rate = 20,000 minor
        // Remaining budget = 100,000 minor -> 5 days until runout -> runoutDate = June 15
        // Days before June 30 = 15 days
        val result = BurnRateCalculator.calculate(
            budgetMinor = 300000L,
            spendMinor = 200000L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.RUNOUT_BEFORE_END, result.status)
        assertEquals(BurnRateVerdict.DEFICIT, result.verdict)
        assertEquals(20000L, result.dailyRateMinor)
        assertEquals(5000L, result.targetDailyRateMinor)
        assertEquals(15000L, result.dailyRateDiffMinor)
        assertEquals(20, result.remainingDays)
        assertEquals(LocalDate.of(2026, 6, 15), result.runoutDate)
        assertEquals(5, result.daysUntilRunout)
        assertEquals(15, result.daysBeforeMonthEnd)
        assertTrue(result.summarySentence.contains("١٥") || result.summarySentence.contains("15"))
    }

    @Test
    fun surplusAfterEnd_calculatesSurplusAmount() {
        val today = LocalDate.of(2026, 6, 10) // elapsed 10 days
        // Budget 300,000 minor, spent 50,000 minor -> daily rate = 5,000 minor
        // Remaining budget = 250,000 minor -> runs out in 50 days (beyond June 30)
        // Remaining days in June = 20 days -> projected remaining spend = 100,000 minor
        // Surplus = 250,000 - 100,000 = 150,000 minor
        val result = BurnRateCalculator.calculate(
            budgetMinor = 300000L,
            spendMinor = 50000L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
        )

        assertEquals(BurnRateStatus.SURPLUS_AT_END, result.status)
        assertEquals(BurnRateVerdict.SAFE, result.verdict)
        assertEquals(5000L, result.dailyRateMinor)
        assertEquals(12500L, result.targetDailyRateMinor)
        assertEquals(-7500L, result.dailyRateDiffMinor)
        assertEquals(150000L, result.surplusMinor)
        assertTrue(result.summarySentence.contains("فائض"))
    }

    @Test
    fun pacePoints_generatesThirtyPointsForThirtyDayMonth() {
        val today = LocalDate.of(2026, 6, 10)
        val dailyExpenses = mapOf(
            LocalDate.of(2026, 6, 1) to 10000L,
            LocalDate.of(2026, 6, 2) to 15000L,
        )

        val result = BurnRateCalculator.calculate(
            budgetMinor = 300000L,
            spendMinor = 25000L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            dailyExpenses = dailyExpenses,
        )

        assertEquals(30, result.pacePoints.size)
        // Point 1
        val pt1 = result.pacePoints.first()
        assertEquals(1, pt1.dayIndex)
        assertEquals(10000L, pt1.budgetPaceMinor)
        assertEquals(10000L, pt1.cumulativeSpendMinor)
        assertTrue(pt1.isActual)

        // Point 2
        val pt2 = result.pacePoints[1]
        assertEquals(2, pt2.dayIndex)
        assertEquals(20000L, pt2.budgetPaceMinor)
        assertEquals(25000L, pt2.cumulativeSpendMinor)
        assertTrue(pt2.isActual)

        // Point 30 (after today)
        val pt30 = result.pacePoints.last()
        assertEquals(30, pt30.dayIndex)
        assertEquals(300000L, pt30.budgetPaceMinor)
        org.junit.Assert.assertFalse(pt30.isActual)
    }
}
