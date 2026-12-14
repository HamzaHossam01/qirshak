package com.qirshak.app

import com.qirshak.app.ui.components.amountUnitPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The home hero draws the big number and its unit. The number has to sit on the screen's centre
 * and the unit has to sit beside it, not drag the number off centre, and the pair has to survive a
 * long number without the unit being cut.
 */
class HeroAmountPlacementTest {

    private val gap = 6

    @Test
    fun `the number is centred on the screen and the unit hangs off its right`() {
        val screen = 390
        val placement = amountUnitPlacement(width = screen, amountWidth = 120, unitWidth = 30, gap = gap)
        assertEquals("the number's left edge", (screen - 120) / 2, placement.amountX)
        assertEquals(placement.amountX + 120 + gap, placement.unitX)
        val numberCentre = placement.amountX + 120 / 2
        assertEquals("the number's centre is the screen's centre", screen / 2, numberCentre)
    }

    @Test
    fun `the gap is the gap and does not depend on the unit's width`() {
        val narrow = amountUnitPlacement(width = 390, amountWidth = 120, unitWidth = 20, gap = gap)
        val wide = amountUnitPlacement(width = 390, amountWidth = 120, unitWidth = 90, gap = gap)
        assertEquals(gap, narrow.unitX - (narrow.amountX + 120))
        assertEquals(gap, wide.unitX - (wide.amountX + 120))
        // The number does not move when the unit gets wider.
        assertEquals(narrow.amountX, wide.amountX)
    }

    @Test
    fun `a long number keeps the number centred and still shows the unit`() {
        val screen = 390
        val placement = amountUnitPlacement(width = screen, amountWidth = 300, unitWidth = 40, gap = gap)
        assertEquals((screen - 300) / 2, placement.amountX)
        assertTrue("the unit is inside the screen", placement.unitX + 40 <= screen)
    }

    @Test
    fun `when the number is too wide the number stays centred and the unit stays on screen`() {
        val screen = 390
        val placement = amountUnitPlacement(width = screen, amountWidth = 360, unitWidth = 60, gap = gap)
        assertEquals("the number is still centred", (screen - 360) / 2, placement.amountX)
        assertTrue("nothing is placed left of the screen", placement.amountX >= 0)
        assertTrue("the unit is inside the screen", placement.unitX + 60 <= screen)
    }
}
