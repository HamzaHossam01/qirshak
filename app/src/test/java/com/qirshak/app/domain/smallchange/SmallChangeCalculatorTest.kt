package com.qirshak.app.domain.smallchange

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SmallChangeCalculatorTest {

    private val zoneId = ZoneId.of("UTC")
    private val startDate = LocalDate.of(2026, 6, 1)
    private val endDate = LocalDate.of(2026, 6, 30)
    private val today = LocalDate.of(2026, 6, 15)

    private fun createTx(
        id: Long,
        merchant: String,
        amountMinor: Long,
        date: LocalDate,
        type: TransactionType = TransactionType.EXPENSE,
    ): TransactionEntity {
        val millis = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return TransactionEntity(
            id = id,
            amount = amountMinor,
            currency = "EGP",
            type = type,
            categoryId = 1L,
            accountId = 1L,
            merchant = merchant,
            timestamp = millis,
            source = TransactionSource.MANUAL,
        )
    }

    @Test
    fun noSmallExpenses_returnsZeroCountAndSummary() {
        val txs = listOf(
            createTx(1, "Supermarket", 50000L, LocalDate.of(2026, 6, 5)), // 500 EGP
            createTx(2, "Electronics", 150000L, LocalDate.of(2026, 6, 8)), // 1500 EGP
        )

        val result = SmallChangeCalculator.calculate(
            transactions = txs,
            thresholdMinor = 2500L, // 25 EGP
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
        )

        assertEquals(0, result.smallExpensesCount)
        assertEquals(0L, result.totalSmallExpensesMinor)
        assertEquals(0.0, result.percentageOfTotalSpend, 0.001)
        assertTrue(result.topMerchants.isEmpty())
        assertTrue(result.summarySentence.contains("مفيش أي تسريب فكة"))
    }

    @Test
    fun allSmallExpenses_returnsHundredPercent() {
        val txs = listOf(
            createTx(1, "Kiosk", 1500L, LocalDate.of(2026, 6, 5)), // 15 EGP
            createTx(2, "Bakery", 2000L, LocalDate.of(2026, 6, 6)), // 20 EGP
        )

        val result = SmallChangeCalculator.calculate(
            transactions = txs,
            thresholdMinor = 2500L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
        )

        assertEquals(2, result.smallExpensesCount)
        assertEquals(3500L, result.totalSmallExpensesMinor)
        assertEquals(100.0, result.percentageOfTotalSpend, 0.001)
        assertEquals(1750L, result.averageSmallExpenseMinor)
    }

    @Test
    fun mixedExpenses_calculatesCorrectTotalAndPercentage() {
        val txs = listOf(
            createTx(1, "Coffee", 2000L, LocalDate.of(2026, 6, 2)), // 20 EGP (small)
            createTx(2, "Kiosk", 1000L, LocalDate.of(2026, 6, 3)), // 10 EGP (small)
            createTx(3, "Dinner", 27000L, LocalDate.of(2026, 6, 4)), // 270 EGP (large)
        )
        // Total spend = 30,000 minor. Small spend = 3,000 minor. Percentage = 10.0%.

        val result = SmallChangeCalculator.calculate(
            transactions = txs,
            thresholdMinor = 2500L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
        )

        assertEquals(2, result.smallExpensesCount)
        assertEquals(3000L, result.totalSmallExpensesMinor)
        assertEquals(30000L, result.totalExpensesMinor)
        assertEquals(10.0, result.percentageOfTotalSpend, 0.001)
        assertEquals(1500L, result.averageSmallExpenseMinor)
        assertTrue(result.summarySentence.contains("١٠") || result.summarySentence.contains("10"))
    }

    @Test
    fun divisionByZeroProtection_withEmptyTransactions() {
        val result = SmallChangeCalculator.calculate(
            transactions = emptyList(),
            thresholdMinor = 2500L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
        )

        assertEquals(0, result.smallExpensesCount)
        assertEquals(0L, result.totalSmallExpensesMinor)
        assertEquals(0.0, result.percentageOfTotalSpend, 0.001)
        assertEquals(0L, result.averageSmallExpenseMinor)
        assertEquals(0.0, result.dailyFrequency, 0.001)
        assertNull(result.peakDayOfWeek)
    }

    @Test
    fun topMerchants_groupedAndLimitedToFive() {
        val txs = listOf(
            createTx(1, "Kiosk A", 1000L, LocalDate.of(2026, 6, 1)),
            createTx(2, "Kiosk A", 1000L, LocalDate.of(2026, 6, 2)),
            createTx(3, "Coffee B", 2500L, LocalDate.of(2026, 6, 3)),
            createTx(4, "Bakery C", 500L, LocalDate.of(2026, 6, 4)),
            createTx(5, "Metro D", 800L, LocalDate.of(2026, 6, 5)),
            createTx(6, "Snack E", 600L, LocalDate.of(2026, 6, 6)),
            createTx(7, "Juice F", 400L, LocalDate.of(2026, 6, 7)),
        )

        val result = SmallChangeCalculator.calculate(
            transactions = txs,
            thresholdMinor = 2500L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
        )

        assertEquals(5, result.topMerchants.size)
        // Coffee B = 2500, Kiosk A = 2000, Metro D = 800, Snack E = 600, Bakery C = 500
        assertEquals("Coffee B", result.topMerchants[0].first)
        assertEquals(2500L, result.topMerchants[0].second)
        assertEquals("Kiosk A", result.topMerchants[1].first)
        assertEquals(2000L, result.topMerchants[1].second)
    }

    @Test
    fun comparisonWithPreviousMonth_computesPercentageChange() {
        val currentTxs = listOf(
            createTx(1, "Kiosk", 2000L, LocalDate.of(2026, 6, 5)), // 20 EGP
        )
        val prevTxs = listOf(
            createTx(2, "Kiosk", 1000L, LocalDate.of(2026, 5, 5)), // 10 EGP
        )
        // Change = (2000 - 1000) / 1000 = +100.0%

        val result = SmallChangeCalculator.calculate(
            transactions = currentTxs,
            thresholdMinor = 2500L,
            periodStartDate = startDate,
            periodEndDate = endDate,
            today = today,
            zoneId = zoneId,
            previousPeriodTransactions = prevTxs,
        )

        assertNotNull(result.comparisonPercentageFromLastMonth)
        assertEquals(100.0, result.comparisonPercentageFromLastMonth!!, 0.001)
    }
}
