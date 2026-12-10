package com.qirshak.app.domain.pricewatch

import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PriceInflationCalculatorTest {

    private val zone = ZoneId.of("Africa/Cairo")

    private fun millisAt(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `two months rising prices computes monthly median and positive inflation percent`() {
        val points = listOf(
            // Month 1 (Jan): 3000, 3200, 3400 -> median = 3200 (32 EGP)
            PricePointEntity(id = 1, watchId = 1L, pricePerUnit = 3000L, totalAmount = 3000L, date = millisAt(2026, 1, 5)),
            PricePointEntity(id = 2, watchId = 1L, pricePerUnit = 3400L, totalAmount = 3400L, date = millisAt(2026, 1, 12)),
            PricePointEntity(id = 3, watchId = 1L, pricePerUnit = 3200L, totalAmount = 3200L, date = millisAt(2026, 1, 20)),
            // Month 2 (Feb): 3800, 4200 -> even median = 4000 (40 EGP) -> +25%
            PricePointEntity(id = 4, watchId = 1L, pricePerUnit = 3800L, totalAmount = 3800L, date = millisAt(2026, 2, 3)),
            PricePointEntity(id = 5, watchId = 1L, pricePerUnit = 4200L, totalAmount = 4200L, date = millisAt(2026, 2, 18)),
        )

        val summary = PriceInflationCalculator.summarize(1L, points, useArabicDigits = false, zoneId = zone)

        assertTrue(summary.hasEnoughData)
        assertNull(summary.insufficientMessage)
        assertEquals(3200L, summary.firstMonthMedianMinor)
        assertEquals(4000L, summary.lastMonthMedianMinor)
        assertEquals(25.0, summary.overallChangePercent!!, 0.01)
        assertEquals(25.0, summary.lastMonthMoMPercent!!, 0.01)
        assertEquals(2, summary.monthlySeries.size)
    }

    @Test
    fun `two months falling prices computes negative inflation percent`() {
        val points = listOf(
            PricePointEntity(id = 1, watchId = 2L, pricePerUnit = 5000L, totalAmount = 5000L, date = millisAt(2026, 3, 5)),
            PricePointEntity(id = 2, watchId = 2L, pricePerUnit = 4000L, totalAmount = 4000L, date = millisAt(2026, 4, 5)),
        )

        val summary = PriceInflationCalculator.summarize(2L, points, useArabicDigits = false, zoneId = zone)

        assertTrue(summary.hasEnoughData)
        assertEquals(-20.0, summary.overallChangePercent!!, 0.01)
    }

    @Test
    fun `less than two months returns insufficient data message`() {
        val points = listOf(
            PricePointEntity(id = 1, watchId = 3L, pricePerUnit = 2500L, totalAmount = 2500L, date = millisAt(2026, 3, 5)),
            PricePointEntity(id = 2, watchId = 3L, pricePerUnit = 2700L, totalAmount = 2700L, date = millisAt(2026, 3, 18)),
        )

        val summary = PriceInflationCalculator.summarize(3L, points, useArabicDigits = true, zoneId = zone)

        assertFalse(summary.hasEnoughData)
        assertEquals("محتاج شهرين على الأقل", summary.insufficientMessage)
        assertNull(summary.overallChangePercent)
    }

    @Test
    fun `calculateUnitPrice divides total by varying quantities`() {
        assertEquals(3500L, PriceInflationCalculator.calculateUnitPrice(7000L, 2.0))
        assertEquals(4000L, PriceInflationCalculator.calculateUnitPrice(6000L, 1.5))
    }

    @Test
    fun `matcher handles Arabic normalization and prevents duplicate links per transaction`() {
        val watch = PriceWatchEntity(
            id = 10L,
            name = "قهوة تركي",
            keywords = "قهوة، بن",
            unitLabel = "كوب",
            categoryId = null,
        )
        // Includes tashkeel + alif variant + taa marbuta difference
        val tx = TransactionEntity(
            id = 99L,
            amount = 4500L,
            currency = "EGP",
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            merchant = "كافيه قَهْوه السعادة",
            timestamp = millisAt(2026, 5, 1),
            source = TransactionSource.MANUAL,
        )

        assertTrue(PriceWatchMatcher.matchesTransaction(watch, tx))
        assertEquals(1, PriceWatchMatcher.findMatchingWatches(listOf(watch), tx, emptyList()).size)

        val existingPoint = PricePointEntity(
            id = 1L,
            watchId = 10L,
            pricePerUnit = 4500L,
            totalAmount = 4500L,
            date = tx.timestamp,
            transactionId = 99L,
        )
        assertTrue(PriceWatchMatcher.findMatchingWatches(listOf(watch), tx, listOf(existingPoint)).isEmpty())
    }
}
