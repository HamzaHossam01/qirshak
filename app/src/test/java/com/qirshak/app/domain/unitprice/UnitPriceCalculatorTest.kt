package com.qirshak.app.domain.unitprice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitPriceCalculatorTest {

    @Test
    fun `price per kilo from grams`() {
        // 750 g for 45 EGP -> 60 EGP per kilo
        val unit = UnitPriceCalculator.unitPriceMinor(4500L, 750.0, ItemUnit.GRAM)
        assertEquals(6000L, unit)
    }

    @Test
    fun `price per litre from millilitres`() {
        val unit = UnitPriceCalculator.unitPriceMinor(1800L, 900.0, ItemUnit.ML)
        assertEquals(2000L, unit)
    }

    @Test
    fun `piece price stays per piece`() {
        val unit = UnitPriceCalculator.unitPriceMinor(2500L, 5.0, ItemUnit.PIECE)
        assertEquals(500L, unit)
    }

    @Test
    fun `zero quantity never divides`() {
        assertEquals(0L, UnitPriceCalculator.unitPriceMinor(1000L, 0.0, ItemUnit.KG))
        assertEquals(0L, UnitPriceCalculator.unitPriceMinor(0L, 2.0, ItemUnit.KG))
    }

    @Test
    fun `compares against the previous purchase`() {
        val comparison = UnitPriceCalculator.compare(
            listOf(
                PricePoint(unitPriceMinor = 7000L, recordedAt = 200L),
                PricePoint(unitPriceMinor = 6000L, recordedAt = 100L),
            ),
        )
        assertEquals(PriceDirection.UP, comparison?.direction)
        assertEquals(6000L, comparison?.previousUnitPriceMinor)
        assertEquals(7000L, comparison?.currentUnitPriceMinor)
        assertEquals(16.666, comparison?.changePercent ?: 0.0, 0.01)
    }

    @Test
    fun `price drop is reported as down`() {
        val comparison = UnitPriceCalculator.compare(
            listOf(
                PricePoint(5000L, 200L),
                PricePoint(6000L, 100L),
            ),
        )
        assertEquals(PriceDirection.DOWN, comparison?.direction)
    }

    @Test
    fun `first purchase has nothing to compare with`() {
        val comparison = UnitPriceCalculator.compare(listOf(PricePoint(5000L, 100L)))
        assertEquals(PriceDirection.FIRST_TIME, comparison?.direction)
        assertTrue(comparison?.previousUnitPriceMinor == null)
    }

    @Test
    fun `item keys ignore spacing and case`() {
        assertEquals(
            UnitPriceCalculator.itemKey("  لبن  جهينة "),
            UnitPriceCalculator.itemKey("لبن جهينة"),
        )
    }
}
