package com.qirshak.app.domain.envelope

import org.junit.Assert.assertEquals
import org.junit.Test

class EnvelopeCalculatorTest {

    private fun entry(amount: Long, at: Long = 0L) = EnvelopeEntryRecord(amount, at)

    @Test
    fun `balance is deposits minus spends`() {
        val balance = EnvelopeCalculator.balance(
            listOf(entry(50_000L), entry(-12_500L), entry(-7_500L)),
        )
        assertEquals(50_000L, balance.depositedMinor)
        assertEquals(20_000L, balance.spentMinor)
        assertEquals(30_000L, balance.balanceMinor)
    }

    @Test
    fun `empty envelope has a zero balance`() {
        val balance = EnvelopeCalculator.balance(emptyList())
        assertEquals(0L, balance.balanceMinor)
    }

    @Test
    fun `total across envelopes adds each balance`() {
        val total = EnvelopeCalculator.totalBalance(
            listOf(
                listOf(entry(10_000L), entry(-2_000L)),
                listOf(entry(5_000L)),
            ),
        )
        assertEquals(13_000L, total)
    }

    @Test
    fun `spending inside a month window is counted, spending outside is not`() {
        val monthStart = 1_000L
        val monthEnd = 2_000L
        val spent = EnvelopeCalculator.spentBetween(
            listOf(
                entry(-3_000L, at = 1_500L),
                entry(-1_000L, at = 900L),
                entry(4_000L, at = 1_600L),
            ),
            monthStart,
            monthEnd,
        )
        assertEquals(3_000L, spent)
    }

    @Test
    fun `signed amount flips for spending`() {
        assertEquals(2_500L, EnvelopeCalculator.signedAmount(2_500L, isSpend = false))
        assertEquals(-2_500L, EnvelopeCalculator.signedAmount(2_500L, isSpend = true))
        assertEquals(-2_500L, EnvelopeCalculator.signedAmount(-2_500L, isSpend = true))
    }
}
