package com.qirshak.app.core.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FiscalDateUtilsTest {

    @Test
    fun anEighteenthStartPutsTheMonthOnTheEighteenth() {
        val before = FiscalDateUtils.currentFiscalPeriod(18, LocalDate.of(2026, 12, 17))
        assertEquals(LocalDate.of(2026, 11, 18), before.startDate)
        assertEquals(LocalDate.of(2026, 12, 17), before.endDate)

        val onTheDay = FiscalDateUtils.currentFiscalPeriod(18, LocalDate.of(2026, 12, 18))
        assertEquals(LocalDate.of(2026, 12, 18), onTheDay.startDate)
        assertEquals(LocalDate.of(2027, 1, 17), onTheDay.endDate)
    }

    @Test
    fun aThirtyFirstStartUsesTheLastDayOfAShortMonth() {
        val inFebruary = FiscalDateUtils.currentFiscalPeriod(31, LocalDate.of(2026, 2, 15))
        assertEquals(LocalDate.of(2026, 1, 31), inFebruary.startDate)
        assertEquals(LocalDate.of(2026, 2, 27), inFebruary.endDate)

        val onFebruaryLastDay = FiscalDateUtils.currentFiscalPeriod(31, LocalDate.of(2026, 2, 28))
        assertEquals(LocalDate.of(2026, 2, 28), onFebruaryLastDay.startDate)
        assertEquals(LocalDate.of(2026, 3, 30), onFebruaryLastDay.endDate)

        val march = FiscalDateUtils.currentFiscalPeriod(31, LocalDate.of(2026, 3, 31))
        assertEquals(LocalDate.of(2026, 3, 31), march.startDate)
        assertEquals(LocalDate.of(2026, 4, 29), march.endDate)
    }

    @Test
    fun periodsMeetExactlyWithNoGapAndNoOverlap() {
        val zone = java.time.ZoneId.of("Africa/Cairo")
        var reference = LocalDate.of(2026, 1, 1)
        repeat(24) {
            val current = FiscalDateUtils.currentFiscalPeriod(31, reference, zone)
            val next = FiscalDateUtils.currentFiscalPeriod(31, current.endDate.plusDays(1), zone)
            assertEquals("gap between ${current.startDate} and ${next.startDate}", current.endMillis + 1, next.startMillis)
            reference = reference.plusDays(17)
        }
    }

    @Test
    fun aThirtyDayStartSkipsTheThirtyFirstOfMarch() {
        val period = FiscalDateUtils.currentFiscalPeriod(30, LocalDate.of(2026, 3, 31))
        assertEquals(LocalDate.of(2026, 3, 30), period.startDate)
        assertEquals(LocalDate.of(2026, 4, 29), period.endDate)
    }

    @Test
    fun outOfRangeStartDaysAreClamped() {
        assertEquals(LocalDate.of(2026, 12, 1), FiscalDateUtils.currentFiscalPeriod(0, LocalDate.of(2026, 12, 5)).startDate)
        assertEquals(LocalDate.of(2026, 12, 31), FiscalDateUtils.currentFiscalPeriod(99, LocalDate.of(2026, 12, 31)).startDate)
    }
}
