package com.qirshak.app.domain.ledger

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class LedgerTotalsCalculatorTest {

    private fun tx(
        amount: Long,
        type: TransactionType,
        currency: String = "EGP",
        id: Long = 0L,
    ) = TransactionEntity(
        id = id,
        amount = amount,
        currency = currency,
        type = type,
        categoryId = 1L,
    )

    @Test
    fun emptyListHasZeroTotals() {
        val totals = LedgerTotalsCalculator.totals(emptyList())
        assertEquals(0, totals.count)
        assertEquals(0L, totals.expenseMinor)
        assertEquals(0L, totals.incomeMinor)
        assertEquals(0L, totals.netMinor)
        assertTrue(totals.isEmpty)
        assertFalse(totals.convertedFromOtherCurrencies)
    }

    @Test
    fun expensesAndIncomeAreSummedApart() {
        val totals = LedgerTotalsCalculator.totals(
            listOf(
                tx(25_000L, TransactionType.EXPENSE, id = 1),
                tx(10_050L, TransactionType.EXPENSE, id = 2),
                tx(300_000L, TransactionType.INCOME, id = 3),
            ),
        )
        assertEquals(3, totals.count)
        assertEquals(35_050L, totals.expenseMinor)
        assertEquals(300_000L, totals.incomeMinor)
        assertEquals(264_950L, totals.netMinor)
        assertFalse(totals.convertedFromOtherCurrencies)
    }

    @Test
    fun anotherCurrencyIsConvertedToEgp() {
        // 10 USD at the built-in 50 EGP/USD rate = 500 EGP = 50,000 piasters.
        val totals = LedgerTotalsCalculator.totals(
            listOf(
                tx(25_000L, TransactionType.EXPENSE),
                tx(1_000L, TransactionType.EXPENSE, currency = "usd"),
            ),
        )
        assertEquals(75_000L, totals.expenseMinor)
        assertTrue(totals.convertedFromOtherCurrencies)
    }

    @Test
    fun aLiveRateWinsOverTheBuiltInOne() {
        val totals = LedgerTotalsCalculator.totals(
            listOf(tx(1_000L, TransactionType.EXPENSE, currency = "USD")),
            ratesToEgp = mapOf("EGP" to BigDecimal.ONE, "USD" to BigDecimal("60")),
        )
        // 10 USD at 60 = 600 EGP = 60,000 piasters.
        assertEquals(60_000L, totals.expenseMinor)
    }

    @Test
    fun netPerAccountAddsIncomeAndSubtractsExpenses() {
        val rows = listOf(
            tx(25_000L, TransactionType.EXPENSE, id = 1).copy(accountId = 1L),
            tx(10_000L, TransactionType.EXPENSE, id = 2).copy(accountId = 1L),
            tx(100_000L, TransactionType.INCOME, id = 3).copy(accountId = 1L),
            tx(7_500L, TransactionType.EXPENSE, id = 4).copy(accountId = 2L),
        )
        val net = LedgerTotalsCalculator.netByAccount(rows)
        assertEquals(65_000L, net[1L])
        assertEquals(-7_500L, net[2L])
    }

    @Test
    fun netPerAccountConvertsAnotherCurrency() {
        val rows = listOf(
            tx(1_000L, TransactionType.EXPENSE, currency = "USD", id = 1).copy(accountId = 5L),
        )
        val net = LedgerTotalsCalculator.netByAccount(rows)
        assertEquals(-50_000L, net[5L])
    }

    @Test
    fun netGoesNegativeWhenSpendingExceedsIncome() {
        val totals = LedgerTotalsCalculator.totals(
            listOf(
                tx(50_000L, TransactionType.EXPENSE),
                tx(20_000L, TransactionType.INCOME),
            ),
        )
        assertEquals(-30_000L, totals.netMinor)
    }
}
