package com.qirshak.app.domain.jameya

import java.time.LocalDate

enum class JameyaStatus {
    ACTIVE,
    CLOSED,
}

data class JameyaRoundPlan(
    val roundNumber: Int,
    val dueDateEpochDay: Long,
    val recipientMemberId: Long?,
)

data class JameyaRoundInput(
    val roundNumber: Int,
    val dueDateEpochDay: Long,
    val paidByMe: Boolean,
    val payoutReceived: Boolean,
)

data class JameyaSummary(
    val roundsCount: Int,
    val payoutAmountMinor: Long,
    val paidCount: Int,
    val remainingRoundsCount: Int,
    val paidTotalMinor: Long,
    val remainingTotalMinor: Long,
    val myTurnDueDateEpochDay: Long?,
    val myTurnPayoutAmountMinor: Long,
)

/**
 * Pure Kotlin calculator for Egyptian Jameya (ROSCA) circles.
 * No Android framework imports allowed.
 */
object JameyaCalculator {

    fun calculatePayoutAmount(monthlyAmountMinor: Long, membersCount: Int): Long {
        if (monthlyAmountMinor <= 0L || membersCount <= 0) return 0L
        return monthlyAmountMinor * membersCount.toLong()
    }

    /**
     * Due date for round [roundNumber] (1-based) = startDate + (roundNumber - 1) months,
     * clamped to the target month's length when [payoutDayOfMonth] exceeds that month's days.
     */
    fun calculateRoundDueDate(
        startDateEpochDay: Long,
        roundNumber: Int,
        payoutDayOfMonth: Int,
    ): Long {
        val safeRound = roundNumber.coerceAtLeast(1)
        val safeDay = payoutDayOfMonth.coerceIn(1, 31)
        val base = LocalDate.ofEpochDay(startDateEpochDay)
        val targetMonth = base.plusMonths((safeRound - 1).toLong())
        val clampedDay = safeDay.coerceAtMost(targetMonth.lengthOfMonth())
        return targetMonth.withDayOfMonth(clampedDay).toEpochDay()
    }

    /**
     * Generates all rounds for a Jameya circle once upon creation or member re-ordering
     * (before any payment has been recorded).
     */
    fun generateRounds(
        membersCount: Int,
        startDateEpochDay: Long,
        payoutDayOfMonth: Int,
        memberIdsOrderedByTurn: List<Long?> = emptyList(),
    ): List<JameyaRoundPlan> {
        if (membersCount <= 0) return emptyList()
        return (1..membersCount).map { roundNum ->
            val due = calculateRoundDueDate(startDateEpochDay, roundNum, payoutDayOfMonth)
            val recipientId = memberIdsOrderedByTurn.getOrNull(roundNum - 1)
            JameyaRoundPlan(
                roundNumber = roundNum,
                dueDateEpochDay = due,
                recipientMemberId = recipientId,
            )
        }
    }

    /**
     * Computes reminder date (epochDay) = dueDateEpochDay - reminderDaysBefore.
     */
    fun calculateReminderDateEpochDay(
        dueDateEpochDay: Long,
        reminderDaysBefore: Int,
    ): Long {
        val safeDays = reminderDaysBefore.coerceAtLeast(0).toLong()
        return dueDateEpochDay - safeDays
    }

    /**
     * Editing members or turns is forbidden once at least one round has been paid.
     */
    fun canEditMembers(rounds: List<JameyaRoundInput>): Boolean =
        rounds.none { it.paidByMe || it.payoutReceived }

    fun summarize(
        monthlyAmountMinor: Long,
        membersCount: Int,
        myTurnIndex: Int,
        rounds: List<JameyaRoundInput>,
    ): JameyaSummary {
        val safeMembers = membersCount.coerceAtLeast(0)
        val payoutAmount = calculatePayoutAmount(monthlyAmountMinor, safeMembers)
        val paidCount = rounds.count { it.paidByMe }.coerceIn(0, safeMembers)
        val remainingRounds = (safeMembers - paidCount).coerceAtLeast(0)
        val paidTotal = monthlyAmountMinor.coerceAtLeast(0L) * paidCount.toLong()
        val remainingTotal = monthlyAmountMinor.coerceAtLeast(0L) * remainingRounds.toLong()
        val myTurnRound = rounds.firstOrNull { it.roundNumber == myTurnIndex }
        return JameyaSummary(
            roundsCount = safeMembers,
            payoutAmountMinor = payoutAmount,
            paidCount = paidCount,
            remainingRoundsCount = remainingRounds,
            paidTotalMinor = paidTotal,
            remainingTotalMinor = remainingTotal,
            myTurnDueDateEpochDay = myTurnRound?.dueDateEpochDay,
            myTurnPayoutAmountMinor = payoutAmount,
        )
    }
}
