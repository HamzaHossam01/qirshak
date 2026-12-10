package com.qirshak.app.domain.beforebuy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeforeBuyCalculatorTest {

    @Test
    fun zeroOrNegativePrice_returnsEmptyVerdict() {
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 0L,
            monthlyBudgetLimitMinor = 500000L,
            spentThisMonthMinor = 100000L,
            monthlyIncomeMinor = 1000000L,
            dailyAllowanceMinor = 20000L,
            remainingDaysInMonth = 20,
        )

        assertEquals(BeforeBuyVerdict.EMPTY, result.verdict)
        assertEquals(0L, result.priceMinor)
        assertNull(result.percentOfRemainingBudget)
        assertNull(result.workHoursEquivalent)
    }

    @Test
    fun noBudgetAndNoIncome_returnsNoFinancialDataVerdictWithoutCrash() {
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 25000L,
            monthlyBudgetLimitMinor = 0L,
            spentThisMonthMinor = 0L,
            monthlyIncomeMinor = 0L,
            dailyAllowanceMinor = 0L,
            remainingDaysInMonth = 15,
        )

        assertEquals(BeforeBuyVerdict.NO_FINANCIAL_DATA, result.verdict)
        assertNull(result.percentOfRemainingBudget)
        assertNull(result.daysOfDailyAllowance)
        assertNull(result.workHoursEquivalent)
    }

    @Test
    fun safePurchase_withinBudgetAndDailyAllowance_returnsSafeVerdict() {
        // Budget 1,000,000 (10k EGP), spent 200,000 -> remaining 800,000
        // Daily allowance = 40,000 (400 EGP/day). Price = 30,000 (300 EGP = 3.75% of remaining, 0.75 days)
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 30000L,
            monthlyBudgetLimitMinor = 1000000L,
            spentThisMonthMinor = 200000L,
            monthlyIncomeMinor = 1760000L, // 17,600 EGP -> 100 EGP/hr (10,000 minor/hr)
            dailyAllowanceMinor = 40000L,
            remainingDaysInMonth = 20,
        )

        assertEquals(BeforeBuyVerdict.SAFE, result.verdict)
        assertEquals(770000L, result.remainingBudgetAfterMinor)
        assertNotNull(result.workHoursEquivalent)
        assertEquals(3.0, result.workHoursEquivalent!!, 0.01)
        assertEquals(0.75, result.daysOfDailyAllowance!!, 0.01)
    }

    @Test
    fun moderatePurchase_consumesOver20Percent_returnsThinkTwiceVerdict() {
        // Remaining budget = 400,000. Price = 120,000 (30% of remaining, 3 days of 40,000 daily)
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 120000L,
            monthlyBudgetLimitMinor = 500000L,
            spentThisMonthMinor = 100000L,
            monthlyIncomeMinor = 800000L,
            dailyAllowanceMinor = 40000L,
            remainingDaysInMonth = 10,
        )

        assertEquals(BeforeBuyVerdict.THINK_TWICE, result.verdict)
        assertEquals(30.0, result.percentOfRemainingBudget!!, 0.01)
        assertEquals(280000L, result.remainingBudgetAfterMinor)
    }

    @Test
    fun purchaseExceedingRemainingBudget_returnsDangerousVerdict() {
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 200000L,
            monthlyBudgetLimitMinor = 500000L,
            spentThisMonthMinor = 350000L, // remaining = 150,000
            monthlyIncomeMinor = 1000000L,
            dailyAllowanceMinor = 15000L,
            remainingDaysInMonth = 10,
        )

        assertEquals(BeforeBuyVerdict.DANGEROUS, result.verdict)
        assertEquals(-50000L, result.remainingBudgetAfterMinor)
        assertEquals(0L, result.dailyAllowanceAfterMinor)
        assertTrue(result.summarySentence.contains("عجز"))
    }

    @Test
    fun alreadyDepletedBudget_returnsDangerousVerdict() {
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 10000L,
            monthlyBudgetLimitMinor = 300000L,
            spentThisMonthMinor = 350000L,
            monthlyIncomeMinor = 500000L,
            dailyAllowanceMinor = 0L,
            remainingDaysInMonth = 5,
        )

        assertEquals(BeforeBuyVerdict.DANGEROUS, result.verdict)
        assertEquals(100.0, result.percentOfRemainingBudget!!, 0.01)
        assertTrue(result.summarySentence.contains("خلصت بالفعل"))
    }

    @Test
    fun incomeOnlyWithoutBudget_evaluatesWorkTimeAndGoalDelay() {
        // Monthly income = 880,000 minor -> 5,000 minor/hour (50 EGP/hr)
        // Price = 300,000 -> 60 hours = 7.5 work days (>25% of income -> DANGEROUS)
        // Goal saving pace = 300,000 minor/month -> 10,000/day -> 30 days delay
        val result = BeforeBuyCalculator.evaluate(
            priceMinor = 300000L,
            monthlyBudgetLimitMinor = 0L,
            spentThisMonthMinor = 0L,
            monthlyIncomeMinor = 880000L,
            dailyAllowanceMinor = 0L,
            remainingDaysInMonth = 15,
            trackedGoalTitle = "لابتوب جديد",
            trackedGoalMonthlySavingMinor = 300000L,
        )

        assertEquals(BeforeBuyVerdict.DANGEROUS, result.verdict)
        assertEquals(60.0, result.workHoursEquivalent!!, 0.01)
        assertEquals(7.5, result.workDaysEquivalent!!, 0.01)
        assertEquals(30, result.goalDelayDays)
        assertEquals("لابتوب جديد", result.goalTitle)
    }
}
