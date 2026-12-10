package com.qirshak.app.domain.ellemma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EllemmaCalculatorTest {

    private fun people(vararg names: String) =
        names.map { EllemmaPersonInput(it) }

    @Test
    fun `even split adds up to the total including odd piasters`() {
        val plan = EllemmaCalculator.plan(1000L, people("أحمد", "منى", "سيد"))
        assertEquals(1000L, plan.shares.sumOf { it.shareMinor })
        assertEquals(333L, plan.baseShareMinor)
        assertEquals(listOf(334L, 333L, 333L), plan.shares.map { it.shareMinor })
        assertTrue(plan.transfers.isEmpty())
    }

    @Test
    fun `treat shifts money from one person to another`() {
        // 1000 split three ways; one person carries 100 extra, another is excused 100.
        val plan = EllemmaCalculator.plan(
            1000L,
            listOf(
                EllemmaPersonInput("host", adjustmentMinor = 100L),
                EllemmaPersonInput("guest", adjustmentMinor = -100L),
                EllemmaPersonInput("other"),
            ),
        )
        assertEquals(1000L, plan.shares.sumOf { it.shareMinor })
        val byName = plan.shares.associateBy { it.name }
        // 1000 / 3 = 333 with one odd piaster to the first person.
        assertEquals(434L, byName.getValue("host").shareMinor)
        assertEquals(233L, byName.getValue("guest").shareMinor)
        assertEquals(333L, byName.getValue("other").shareMinor)
    }

    @Test
    fun `adjustment larger than a share never goes negative`() {
        val plan = EllemmaCalculator.plan(
            300L,
            listOf(
                EllemmaPersonInput("a", adjustmentMinor = -500L),
                EllemmaPersonInput("b", adjustmentMinor = 200L),
                EllemmaPersonInput("c", adjustmentMinor = 200L),
            ),
        )
        assertEquals(300L, plan.shares.sumOf { it.shareMinor })
        assertTrue(plan.shares.all { it.shareMinor >= 0L })
    }

    @Test
    fun `settlement uses at most people minus one transfers`() {
        val plan = EllemmaCalculator.plan(
            900L,
            listOf(
                EllemmaPersonInput("a", paidMinor = 900L),
                EllemmaPersonInput("b"),
                EllemmaPersonInput("c"),
                EllemmaPersonInput("d"),
            ),
        )
        assertEquals(3, plan.transfers.size)
        assertEquals(675L, plan.transfers.sumOf { it.amountMinor })
    }

    @Test
    fun `settlement balances every person exactly when one person paid the bill`() {
        val plan = EllemmaCalculator.plan(
            1240L,
            listOf(
                EllemmaPersonInput("a", paidMinor = 1240L),
                EllemmaPersonInput("b"),
                EllemmaPersonInput("c"),
                EllemmaPersonInput("d"),
            ),
        )
        val net = plan.shares.associate { it.name to it.balanceMinor }.toMutableMap()
        plan.transfers.forEach { transfer ->
            net[transfer.fromName] = net.getValue(transfer.fromName) + transfer.amountMinor
            net[transfer.toName] = net.getValue(transfer.toName) - transfer.amountMinor
        }
        assertTrue(net.values.all { it == 0L })
    }

    @Test
    fun `unpaid list shows who still owes and how much`() {
        val plan = EllemmaCalculator.plan(
            600L,
            listOf(
                EllemmaPersonInput("a", paidMinor = 200L),
                EllemmaPersonInput("b"),
                EllemmaPersonInput("c", paidMinor = 200L),
            ),
        )
        assertEquals(listOf("b"), plan.unpaid.map { it.name })
        assertEquals(200L, plan.outstandingMinor)
        assertEquals(400L, plan.collectedMinor)
    }

    @Test
    fun `empty group and zero total stay safe`() {
        val empty = EllemmaCalculator.plan(500L, emptyList())
        assertTrue(empty.shares.isEmpty())
        assertTrue(empty.transfers.isEmpty())

        val zero = EllemmaCalculator.plan(0L, people("a", "b"))
        assertEquals(0L, zero.shares.sumOf { it.shareMinor })
        assertTrue(zero.transfers.isEmpty())
    }
}
