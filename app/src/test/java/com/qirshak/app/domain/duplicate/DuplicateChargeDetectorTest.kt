package com.qirshak.app.domain.duplicate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateChargeDetectorTest {

    private fun charge(id: Long, amount: Long, label: String, minutes: Long, expense: Boolean = true) =
        ChargeRecord(
            id = id,
            amountMinor = amount,
            label = label,
            timestamp = minutes * 60_000L,
            isExpense = expense,
        )

    @Test
    fun `flags the same amount from the same merchant inside the window`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 2500, "كافيه", 0),
                charge(2, 2500, "كافيه", 4),
            ),
        )
        assertEquals(1, pairs.size)
        assertEquals(1L, pairs.first().firstId)
        assertEquals(2L, pairs.first().secondId)
        assertEquals(4L, pairs.first().minutesApart)
    }

    @Test
    fun `ignores the same merchant outside the window`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 2500, "كافيه", 0),
                charge(2, 2500, "كافيه", 45),
            ),
        )
        assertTrue(pairs.isEmpty())
    }

    @Test
    fun `ignores different amounts at the same merchant`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 2500, "كافيه", 0),
                charge(2, 2600, "كافيه", 2),
            ),
        )
        assertTrue(pairs.isEmpty())
    }

    @Test
    fun `ignores income entries`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 2500, "مرتب", 0, expense = false),
                charge(2, 2500, "مرتب", 1, expense = false),
            ),
        )
        assertTrue(pairs.isEmpty())
    }

    @Test
    fun `matches merchant names regardless of spacing and case`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 1200, "  Star  Coffee ", 0),
                charge(2, 1200, "star coffee", 1),
            ),
        )
        assertEquals(1, pairs.size)
    }

    @Test
    fun `uses a custom window when asked`() {
        val records = listOf(
            charge(1, 900, "سوبر ماركت", 0),
            charge(2, 900, "سوبر ماركت", 25),
        )
        assertTrue(DuplicateChargeDetector.findDuplicates(records).isEmpty())
        assertEquals(1, DuplicateChargeDetector.findDuplicates(records, windowMinutes = 30).size)
    }

    @Test
    fun `never pairs the same entry twice`() {
        val pairs = DuplicateChargeDetector.findDuplicates(
            listOf(
                charge(1, 500, "مخبز", 0),
                charge(2, 500, "مخبز", 2),
                charge(3, 500, "مخبز", 4),
            ),
        )
        assertEquals(1, pairs.size)
    }
}
