package com.qirshak.app.domain.jameya

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JameyaCalculatorTest {

    @Test
    fun `generateRounds creates 12 rounds and clamps day 31 to month length`() {
        val start = LocalDate.of(2026, 1, 31).toEpochDay()
        val memberIds = (1L..12L).toList()

        val rounds = JameyaCalculator.generateRounds(
            membersCount = 12,
            startDateEpochDay = start,
            payoutDayOfMonth = 31,
            memberIdsOrderedByTurn = memberIds,
        )

        assertEquals(12, rounds.size)
        assertEquals(LocalDate.of(2026, 1, 31).toEpochDay(), rounds[0].dueDateEpochDay)
        // February 2026 has 28 days
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), rounds[1].dueDateEpochDay)
        // March has 31 days
        assertEquals(LocalDate.of(2026, 3, 31).toEpochDay(), rounds[2].dueDateEpochDay)
        // April has 30 days
        assertEquals(LocalDate.of(2026, 4, 30).toEpochDay(), rounds[3].dueDateEpochDay)
        // December has 31 days
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(), rounds[11].dueDateEpochDay)
        assertEquals(5L, rounds[4].recipientMemberId)
    }

    @Test
    fun `calculatePayoutAmount and summarize compute payout, paid, remaining, and myTurn date`() {
        val start = LocalDate.of(2026, 3, 15).toEpochDay()
        val roundsPlan = JameyaCalculator.generateRounds(
            membersCount = 6,
            startDateEpochDay = start,
            payoutDayOfMonth = 15,
        )
        val roundInputs = roundsPlan.map {
            JameyaRoundInput(
                roundNumber = it.roundNumber,
                dueDateEpochDay = it.dueDateEpochDay,
                paidByMe = it.roundNumber <= 2,
                payoutReceived = false,
            )
        }

        val summary = JameyaCalculator.summarize(
            monthlyAmountMinor = 100_000L, // 1000 EGP
            membersCount = 6,
            myTurnIndex = 4,
            rounds = roundInputs,
        )

        assertEquals(600_000L, summary.payoutAmountMinor)
        assertEquals(2, summary.paidCount)
        assertEquals(4, summary.remainingRoundsCount)
        assertEquals(200_000L, summary.paidTotalMinor)
        assertEquals(400_000L, summary.remainingTotalMinor)
        assertEquals(LocalDate.of(2026, 6, 15).toEpochDay(), summary.myTurnDueDateEpochDay)
        assertEquals(600_000L, summary.myTurnPayoutAmountMinor)
    }

    @Test
    fun `calculateReminderDateEpochDay subtracts reminder days cleanly`() {
        val due = LocalDate.of(2026, 5, 10).toEpochDay()
        assertEquals(LocalDate.of(2026, 5, 8).toEpochDay(), JameyaCalculator.calculateReminderDateEpochDay(due, 2))
        assertEquals(due, JameyaCalculator.calculateReminderDateEpochDay(due, 0))
    }

    @Test
    fun `canEditMembers returns true only before first payment or payout`() {
        val unpaid = listOf(
            JameyaRoundInput(1, 100L, paidByMe = false, payoutReceived = false),
            JameyaRoundInput(2, 130L, paidByMe = false, payoutReceived = false),
        )
        assertTrue(JameyaCalculator.canEditMembers(unpaid))

        val onePaid = listOf(
            JameyaRoundInput(1, 100L, paidByMe = true, payoutReceived = false),
            JameyaRoundInput(2, 130L, paidByMe = false, payoutReceived = false),
        )
        assertFalse(JameyaCalculator.canEditMembers(onePaid))
    }
}
