package com.qirshak.app.domain.forecast

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ForecastCalculatorTest {

    private val zone = ZoneId.of("Africa/Cairo")

    private fun expenseOn(date: LocalDate, amountMinor: Long, currency: String = "EGP"): TransactionEntity =
        TransactionEntity(
            amount = amountMinor,
            currency = currency,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            merchant = "متجر تجريبي",
            timestamp = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
            source = TransactionSource.MANUAL,
        )

    @Test
    fun `returns InsufficientData when fewer than 7 distinct days exist`() {
        val today = LocalDate.of(2026, 5, 15)
        val txs = (0L until 6L).map { offset ->
            expenseOn(today.minusDays(offset), 10_000L)
        } + expenseOn(today, 5_000L) // Same day doesn't add a 7th distinct day

        val result = ForecastCalculator.calculate(
            transactions = txs,
            fiscalStartDay = 1,
            budgetLimitMinor = 500_000L,
            today = today,
            zoneId = zone,
        )

        assertTrue(result is ForecastResult.InsufficientData)
        val ins = result as ForecastResult.InsufficientData
        assertEquals(6, ins.daysWithData)
        assertEquals(7, ins.requiredDays)
    }

    @Test
    fun `calculates projection, daily average, and over-budget run-out date correctly`() {
        val today = LocalDate.of(2026, 5, 10)
        // Fiscal start day = 1 -> daysElapsed = 10, totalDays = 31 (May)
        val txs = (0L until 10L).map { offset ->
            expenseOn(today.minusDays(offset), 20_000L) // 200 EGP/day -> 2000 EGP spent
        }
        // Income should be ignored in spend forecast
        val income = TransactionEntity(
            amount = 1_000_000L,
            currency = "EGP",
            type = TransactionType.INCOME,
            categoryId = 17L,
            merchant = "مرتب",
            timestamp = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
            source = TransactionSource.MANUAL,
        )

        val result = ForecastCalculator.calculate(
            transactions = txs + income,
            fiscalStartDay = 1,
            budgetLimitMinor = 400_000L, // 4000 EGP budget -> remaining 2000 EGP -> 10 days left at 200/day
            today = today,
            zoneId = zone,
        )

        assertTrue(result is ForecastResult.Available)
        val avail = result as ForecastResult.Available
        assertEquals(200_000L, avail.spentSoFarMinor)
        assertEquals(20_000L, avail.dailyAverageMinor)
        assertEquals(620_000L, avail.projectedEndOfMonthMinor)
        assertEquals(200_000L, avail.remainingBudgetMinor)
        assertTrue(avail.isOverBudget)
        assertNotNull(avail.runOutDate)
        assertEquals(today.plusDays(10), avail.runOutDate)
    }

    @Test
    fun `respects fiscal start day other than 1st and excludes previous period transactions`() {
        // Today is June 5, fiscal start day = 25 -> current period started May 25, ends June 24 (31 days, 12 elapsed)
        val today = LocalDate.of(2026, 6, 5)
        val insidePeriod = (0L until 7L).map { offset ->
            expenseOn(today.minusDays(offset), 12_000L) // 7 * 120 = 840 EGP
        }
        val outsidePrevPeriod = expenseOn(LocalDate.of(2026, 5, 24), 500_000L)

        val result = ForecastCalculator.calculate(
            transactions = insidePeriod + outsidePrevPeriod,
            fiscalStartDay = 25,
            budgetLimitMinor = 500_000L, // 5000 EGP -> well within budget
            today = today,
            zoneId = zone,
        )

        assertTrue(result is ForecastResult.Available)
        val avail = result as ForecastResult.Available
        assertEquals(84_000L, avail.spentSoFarMinor)
        assertEquals(12, avail.daysElapsed)
        assertEquals(31, avail.totalDaysInPeriod)
        assertEquals(7_000L, avail.dailyAverageMinor) // 84000 / 12
        assertEquals(217_000L, avail.projectedEndOfMonthMinor) // 7000 * 31
        assertFalse(avail.isOverBudget)
        assertNull(avail.runOutDate)
    }

    @Test
    fun `handles null budget gracefully without error`() {
        val today = LocalDate.of(2026, 5, 10)
        val txs = (0L until 8L).map { offset ->
            expenseOn(today.minusDays(offset), 10_000L)
        }

        val result = ForecastCalculator.calculate(
            transactions = txs,
            fiscalStartDay = 1,
            budgetLimitMinor = null,
            today = today,
            zoneId = zone,
        )

        assertTrue(result is ForecastResult.Available)
        val avail = result as ForecastResult.Available
        assertNull(avail.budgetLimitMinor)
        assertNull(avail.remainingBudgetMinor)
        assertNull(avail.runOutDate)
        assertFalse(avail.isOverBudget)
    }
}
