package com.qirshak.app.domain.goal

import com.qirshak.app.data.local.entity.SavingsGoalEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GoalDelayCalculatorTest {

    private val zoneId = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 6, 1)

    private fun goal(
        id: Long = 1L,
        title: String = "صندوق الطوارئ",
        targetMinor: Long = 1000000L, // 10,000 EGP
        savedMinor: Long = 400000L, // 4,000 EGP (remaining 6,000 EGP)
        monthlyMinor: Long = 300000L, // 3,000 EGP/month -> 100 EGP/day (10,000 minor/day)
        deadlineMillis: Long? = null,
        isPrimary: Boolean = true,
    ): SavingsGoalEntity = SavingsGoalEntity(
        id = id,
        title = title,
        targetAmountMinor = targetMinor,
        savedAmountMinor = savedMinor,
        deadlineMillis = deadlineMillis,
        monthlyContributionMinor = monthlyMinor,
        isPrimary = isPrimary,
    )

    @Test
    fun pickTrackedGoal_prefersPrimaryUnreachedGoalAndSkipsReached() {
        val g1Reached = goal(id = 1L, title = "مكتمل", targetMinor = 100000L, savedMinor = 100000L, isPrimary = true)
        val g2Secondary = goal(id = 2L, title = "عادي", targetMinor = 500000L, savedMinor = 100000L, isPrimary = false)
        val g3Primary = goal(id = 3L, title = "أساسي", targetMinor = 800000L, savedMinor = 200000L, isPrimary = true)

        val picked = GoalDelayCalculator.pickTrackedGoal(listOf(g1Reached, g2Secondary, g3Primary))
        assertNotNull(picked)
        assertEquals(3L, picked!!.id)

        val fallbackPicked = GoalDelayCalculator.pickTrackedGoal(listOf(g1Reached, g2Secondary))
        assertEquals(2L, fallbackPicked!!.id)

        assertNull(GoalDelayCalculator.pickTrackedGoal(listOf(g1Reached)))
        assertNull(GoalDelayCalculator.pickTrackedGoal(emptyList()))
    }

    @Test
    fun evaluateGoalPace_explicitMonthlyRate_calculatesEstimatedDaysAndPersistentLine() {
        val g = goal(
            targetMinor = 900000L,
            savedMinor = 300000L, // 600,000 remaining
            monthlyMinor = 300000L, // 10,000/day -> 60 days
        )

        val info = GoalDelayCalculator.evaluateGoalPace(g, today = today, zoneId = zoneId)

        assertEquals(GoalPaceStatus.ON_PACE, info.paceStatus)
        assertEquals(600000L, info.remainingMinor)
        assertEquals(300000L, info.effectiveMonthlySavingMinor)
        assertEquals(60, info.estimatedDaysToGoal)
        assertEquals(33.33, info.progressPercent, 0.2)
        assertTrue(info.persistentStatusLineAr.contains("٦٠") || info.persistentStatusLineAr.contains("60"))
    }

    @Test
    fun evaluateGoalPace_derivesRateFromFutureDeadlineWhenMonthlyRateIsZero() {
        val deadline = today.plusDays(60).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val g = goal(
            targetMinor = 600000L,
            savedMinor = 0L,
            monthlyMinor = 0L,
            deadlineMillis = deadline,
        )

        val info = GoalDelayCalculator.evaluateGoalPace(g, today = today, zoneId = zoneId)

        assertEquals(GoalPaceStatus.ON_PACE, info.paceStatus)
        assertEquals(300000L, info.effectiveMonthlySavingMinor)
        assertNotNull(info.estimatedDaysToGoal)
    }

    @Test
    fun evaluateGoalPace_noMonthlyRateAndNoDeadline_returnsNoPaceSafely() {
        val g = goal(monthlyMinor = 0L, deadlineMillis = null)

        val info = GoalDelayCalculator.evaluateGoalPace(g, today = today, zoneId = zoneId)

        assertEquals(GoalPaceStatus.NO_PACE, info.paceStatus)
        assertEquals(0L, info.effectiveMonthlySavingMinor)
        assertNull(info.estimatedDaysToGoal)
        assertTrue(info.persistentStatusLineAr.contains("حدد ادخار شهري"))
    }

    @Test
    fun calculateExpenseDelay_multiDayExpense_calculatesAccurateDelayDays() {
        // Monthly saving = 300,000 -> daily = 10,000 minor. Expense = 45,000 minor -> 4.5 days -> ceil = 5 days
        val g = goal(monthlyMinor = 300000L)

        val res = GoalDelayCalculator.calculateExpenseDelay(g, expenseMinor = 45000L, today = today, zoneId = zoneId)

        assertTrue(res.hasSavingPace)
        assertEquals(5, res.delayDays)
        assertFalse(res.exceedsRemaining)
        assertTrue(res.headlineAr.contains("٥") || res.headlineAr.contains("5"))
    }

    @Test
    fun calculateExpenseDelay_tinyExpenseUnderOneDay_reportsHoursInsteadOfZeroCrash() {
        // Monthly saving = 300,000 -> daily = 10,000 minor. Expense = 2,500 minor -> 0.25 day -> 6 hours
        val g = goal(monthlyMinor = 300000L)

        val res = GoalDelayCalculator.calculateExpenseDelay(g, expenseMinor = 2500L, today = today, zoneId = zoneId)

        assertTrue(res.hasSavingPace)
        assertEquals(0, res.delayDays)
        assertEquals(6, res.delayHours)
        assertTrue(res.headlineAr.contains("أقل من يوم"))
    }

    @Test
    fun calculateExpenseDelay_expenseZeroOrGoalAlreadyReached_handlesGracefully() {
        val active = goal()
        val zeroRes = GoalDelayCalculator.calculateExpenseDelay(active, expenseMinor = 0L, today = today, zoneId = zoneId)
        assertEquals(0, zeroRes.delayDays)
        assertEquals(0L, zeroRes.expenseMinor)

        val reached = goal(targetMinor = 500000L, savedMinor = 500000L)
        val reachedRes = GoalDelayCalculator.calculateExpenseDelay(reached, expenseMinor = 25000L, today = today, zoneId = zoneId)
        assertEquals(0, reachedRes.delayDays)
        assertTrue(reachedRes.headlineAr.contains("مكتمل بالفعل"))
    }

    @Test
    fun calculateExpenseDelay_expenseExceedsRemainingAndPrivacyMask() {
        val g = goal(targetMinor = 500000L, savedMinor = 400000L, monthlyMinor = 0L)
        val res = GoalDelayCalculator.calculateExpenseDelay(
            goal = g,
            expenseMinor = 150000L,
            today = today,
            zoneId = zoneId,
            isPrivacyMasked = true,
        )

        assertTrue(res.exceedsRemaining)
        assertFalse(res.hasSavingPace)
        assertTrue(res.headlineAr.contains("••••"))
        assertFalse(res.headlineAr.contains("1,500"))
    }
}
