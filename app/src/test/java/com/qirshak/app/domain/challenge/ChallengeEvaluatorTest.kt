package com.qirshak.app.domain.challenge

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ChallengeEvaluatorTest {

    private val zone = ZoneId.of("Africa/Cairo")

    private fun txAt(
        day: LocalDate,
        amountMinor: Long,
        categoryId: Long = 1L,
        type: TransactionType = TransactionType.EXPENSE,
    ): TransactionEntity {
        val millis = day.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        return TransactionEntity(
            amount = amountMinor,
            currency = "EGP",
            type = type,
            categoryId = categoryId,
            merchant = "تاجر تجريبي",
            timestamp = millis,
            accountId = 1L,
        )
    }

    @Test
    fun `clean day without matching expenses is marked CLEAN and today without spend stays PENDING`() {
        val start = LocalDate.of(2026, 5, 1)
        val today = LocalDate.of(2026, 5, 2)
        val spec = ChallengeSpec(
            id = 1L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )
        // Income on day 1 must not break a no-spend day
        val txs = listOf(txAt(start, 50_000L, categoryId = 12L, type = TransactionType.INCOME))

        val res = ChallengeEvaluator.evaluateChallenge(
            spec = spec,
            transactions = txs,
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )

        assertEquals(ChallengeDayStatus.CLEAN, res.days[0].status)
        assertEquals(0L, res.days[0].spentAmountMinor)
        assertEquals(ChallengeDayStatus.PENDING, res.days[1].status)
        assertEquals(ChallengeStatus.ACTIVE, res.nextStatus)
        assertEquals(1, res.currentStreak)
    }

    @Test
    fun `day with matching expense is marked SPENT and fails the challenge`() {
        val start = LocalDate.of(2026, 5, 10)
        val spec = ChallengeSpec(
            id = 2L,
            type = ChallengeType.DAY,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )
        val txs = listOf(txAt(start, 12_500L, categoryId = 2L))

        val res = ChallengeEvaluator.evaluateChallenge(
            spec = spec,
            transactions = txs,
            todayEpochDay = start.toEpochDay(),
            zoneId = zone,
        )

        assertEquals(ChallengeDayStatus.SPENT, res.days.single().status)
        assertEquals(12_500L, res.days.single().spentAmountMinor)
        assertEquals(ChallengeStatus.FAILED, res.nextStatus)
        assertEquals(0, res.currentStreak)
    }

    @Test
    fun `blocked categories mode excludes other categories and only trips on selected category`() {
        val start = LocalDate.of(2026, 6, 1)
        val today = LocalDate.of(2026, 6, 3)
        // Block only category 5 (dining/cafes)
        val spec = ChallengeSpec(
            id = 3L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_CATEGORIES,
            blockedCategoryIds = setOf(5L),
            currentStatus = ChallengeStatus.ACTIVE,
        )
        val txs = listOf(
            txAt(start, 20_000L, categoryId = 1L), // unrelated category -> ignored
            txAt(start.plusDays(1), 8_000L, categoryId = 5L), // blocked category -> SPENT!
        )

        val res = ChallengeEvaluator.evaluateChallenge(
            spec = spec,
            transactions = txs,
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )

        assertEquals(ChallengeDayStatus.CLEAN, res.days[0].status)
        assertEquals(0L, res.days[0].spentAmountMinor)
        assertEquals(ChallengeDayStatus.SPENT, res.days[1].status)
        assertEquals(8_000L, res.days[1].spentAmountMinor)
        assertEquals(ChallengeStatus.FAILED, res.nextStatus)
    }

    @Test
    fun `three clean days in a row yields streak 3 and unlocks STREAK_3`() {
        val start = LocalDate.of(2026, 7, 1)
        val today = LocalDate.of(2026, 7, 4) // Days 1, 2, 3 finished clean; today pending
        val spec = ChallengeSpec(
            id = 4L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )

        val portfolio = ChallengeEvaluator.evaluatePortfolio(
            specs = listOf(spec),
            transactions = emptyList(),
            alreadyUnlockedKeys = emptySet(),
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )

        assertEquals(3, portfolio.currentStreak)
        assertEquals(3, portfolio.bestStreak)
        assertEquals(3, portfolio.totalCleanDays)
        assertTrue(AchievementKey.FIRST_CHALLENGE in portfolio.newlyUnlockedAchievements)
        assertTrue(AchievementKey.STREAK_3 in portfolio.newlyUnlockedAchievements)
        assertFalse(AchievementKey.STREAK_7 in portfolio.newlyUnlockedAchievements)
    }

    @Test
    fun `broken streak resets current streak while preserving best streak`() {
        val start = LocalDate.of(2026, 8, 1)
        val today = LocalDate.of(2026, 8, 6)
        // Days: 1 CLEAN, 2 CLEAN, 3 CLEAN, 4 SPENT, 5 CLEAN, 6 PENDING
        val spec = ChallengeSpec(
            id = 5L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )
        val txs = listOf(txAt(start.plusDays(3), 5_000L, categoryId = 1L))

        val res = ChallengeEvaluator.evaluateChallenge(
            spec = spec,
            transactions = txs,
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )

        assertEquals(3, res.bestStreak)
        assertEquals(1, res.currentStreak)
        assertEquals(4, res.cleanDaysCount)
        assertEquals(1, res.spentDaysCount)
        assertEquals(ChallengeStatus.FAILED, res.nextStatus)
    }

    @Test
    fun `achievements are returned as newly unlocked only once`() {
        val start = LocalDate.of(2026, 9, 1)
        val today = LocalDate.of(2026, 9, 5)
        val spec = ChallengeSpec(
            id = 6L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )

        val firstRun = ChallengeEvaluator.evaluatePortfolio(
            specs = listOf(spec),
            transactions = emptyList(),
            alreadyUnlockedKeys = emptySet(),
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )
        assertEquals(
            setOf(AchievementKey.FIRST_CHALLENGE, AchievementKey.STREAK_3),
            firstRun.newlyUnlockedAchievements.toSet(),
        )

        val secondRun = ChallengeEvaluator.evaluatePortfolio(
            specs = listOf(spec),
            transactions = emptyList(),
            alreadyUnlockedKeys = firstRun.newlyUnlockedAchievements.map { it.key }.toSet(),
            todayEpochDay = today.plusDays(1).toEpochDay(),
            zoneId = zone,
        )
        assertTrue(secondRun.newlyUnlockedAchievements.isEmpty())
    }

    @Test
    fun `full week challenge with zero matching expenses completes DONE and unlocks STREAK_7`() {
        val start = LocalDate.of(2026, 10, 1)
        val today = LocalDate.of(2026, 10, 8) // 7 full days (Oct 1..7) passed cleanly
        val spec = ChallengeSpec(
            id = 7L,
            type = ChallengeType.WEEK,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = start.plusDays(6).toEpochDay(),
            mode = ChallengeMode.BLOCK_ALL,
            blockedCategoryIds = emptySet(),
            currentStatus = ChallengeStatus.ACTIVE,
        )

        val portfolio = ChallengeEvaluator.evaluatePortfolio(
            specs = listOf(spec),
            transactions = emptyList(),
            alreadyUnlockedKeys = setOf(AchievementKey.FIRST_CHALLENGE.key, AchievementKey.STREAK_3.key),
            todayEpochDay = today.toEpochDay(),
            zoneId = zone,
        )
        val res = portfolio.challengeResults.getValue(7L)

        assertEquals(ChallengeStatus.DONE, res.nextStatus)
        assertEquals(7, res.cleanDaysCount)
        assertEquals(7, portfolio.bestStreak)
        assertEquals(7, portfolio.currentStreak)
        assertEquals(listOf(AchievementKey.STREAK_7), portfolio.newlyUnlockedAchievements)
    }
}
