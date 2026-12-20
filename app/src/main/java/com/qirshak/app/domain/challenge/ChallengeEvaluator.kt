package com.qirshak.app.domain.challenge

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ChallengeType {
    DAY,
    WEEK,
}

enum class ChallengeMode {
    BLOCK_ALL,
    BLOCK_CATEGORIES,
}

enum class ChallengeStatus {
    ACTIVE,
    DONE,
    FAILED,
}

enum class ChallengeDayStatus {
    CLEAN,
    SPENT,
    PENDING,
}

enum class AchievementKey(val key: String) {
    FIRST_CHALLENGE("FIRST_CHALLENGE"),
    STREAK_3("STREAK_3"),
    STREAK_7("STREAK_7"),
    STREAK_14("STREAK_14"),
    STREAK_30("STREAK_30"),
    CLEAN_DAYS_10("CLEAN_DAYS_10"),
    CLEAN_DAYS_50("CLEAN_DAYS_50"),
    ;

    companion object {
        fun fromKey(key: String): AchievementKey? = entries.firstOrNull { it.key == key }
    }
}

data class ChallengeSpec(
    val id: Long,
    val type: ChallengeType,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val mode: ChallengeMode,
    val blockedCategoryIds: Set<Long>,
    val currentStatus: ChallengeStatus,
)

data class ChallengeDayEvaluation(
    val challengeId: Long,
    val dateEpochDay: Long,
    val status: ChallengeDayStatus,
    val spentAmountMinor: Long,
)

data class ChallengeEvaluationResult(
    val challengeId: Long,
    val days: List<ChallengeDayEvaluation>,
    val nextStatus: ChallengeStatus,
    val currentStreak: Int,
    val bestStreak: Int,
    val cleanDaysCount: Int,
    val spentDaysCount: Int,
)

data class PortfolioEvaluationResult(
    val challengeResults: Map<Long, ChallengeEvaluationResult>,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCleanDays: Int,
    val newlyUnlockedAchievements: List<AchievementKey>,
)

object ChallengeEvaluator {

    fun parseType(raw: String): ChallengeType =
        ChallengeType.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ChallengeType.WEEK

    fun parseMode(raw: String): ChallengeMode =
        ChallengeMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ChallengeMode.BLOCK_ALL

    fun parseStatus(raw: String): ChallengeStatus =
        ChallengeStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ChallengeStatus.ACTIVE

    fun parseDayStatus(raw: String): ChallengeDayStatus =
        ChallengeDayStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ChallengeDayStatus.PENDING

    fun parseCategoryFilter(csv: String): Set<Long> =
        csv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L }
            .toSet()

    fun encodeCategoryFilter(ids: Set<Long>): String =
        ids.filter { it > 0L }.sorted().joinToString(",")

    fun endDateForType(startDateEpochDay: Long, type: ChallengeType): Long = when (type) {
        ChallengeType.DAY -> startDateEpochDay
        ChallengeType.WEEK -> startDateEpochDay + 6L
    }

    fun evaluateChallenge(
        spec: ChallengeSpec,
        transactions: List<TransactionEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        rates: Map<String, Double> = emptyMap(),
    ): ChallengeEvaluationResult {
        val safeEnd = spec.endDateEpochDay.coerceAtLeast(spec.startDateEpochDay)
        val expenseByDay = HashMap<Long, MutableList<TransactionEntity>>()

        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            val txDay = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate().toEpochDay()
            if (txDay !in spec.startDateEpochDay..safeEnd) continue
            val matchesMode = when (spec.mode) {
                ChallengeMode.BLOCK_ALL -> true
                ChallengeMode.BLOCK_CATEGORIES -> tx.categoryId in spec.blockedCategoryIds
            }
            if (matchesMode) {
                expenseByDay.getOrPut(txDay) { mutableListOf() }.add(tx)
            }
        }

        val dayEvaluations = ArrayList<ChallengeDayEvaluation>((safeEnd - spec.startDateEpochDay + 1L).toInt())
        var cleanCount = 0
        var spentCount = 0
        var hasSpent = false

        for (day in spec.startDateEpochDay..safeEnd) {
            val matching = expenseByDay[day].orEmpty()
            val spentMinor = if (day > todayEpochDay) {
                0L
            } else {
                matching.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
            }

            val dayStatus = when {
                day > todayEpochDay -> ChallengeDayStatus.PENDING
                spentMinor > 0L -> ChallengeDayStatus.SPENT
                day == todayEpochDay -> ChallengeDayStatus.PENDING
                else -> ChallengeDayStatus.CLEAN
            }

            when (dayStatus) {
                ChallengeDayStatus.CLEAN -> cleanCount++
                ChallengeDayStatus.SPENT -> {
                    spentCount++
                    hasSpent = true
                }
                ChallengeDayStatus.PENDING -> Unit
            }

            dayEvaluations.add(
                ChallengeDayEvaluation(
                    challengeId = spec.id,
                    dateEpochDay = day,
                    status = dayStatus,
                    spentAmountMinor = spentMinor,
                ),
            )
        }

        val bestStreak = computeBestStreak(dayEvaluations)
        val currentStreak = computeCurrentStreakForChallenge(dayEvaluations, todayEpochDay)

        val nextStatus = when {
            hasSpent -> ChallengeStatus.FAILED
            todayEpochDay > safeEnd -> ChallengeStatus.DONE
            else -> ChallengeStatus.ACTIVE
        }

        return ChallengeEvaluationResult(
            challengeId = spec.id,
            days = dayEvaluations,
            nextStatus = nextStatus,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            cleanDaysCount = cleanCount,
            spentDaysCount = spentCount,
        )
    }

    fun evaluatePortfolio(
        specs: List<ChallengeSpec>,
        transactions: List<TransactionEntity>,
        alreadyUnlockedKeys: Set<String>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        rates: Map<String, Double> = emptyMap(),
    ): PortfolioEvaluationResult {
        if (specs.isEmpty()) {
            return PortfolioEvaluationResult(
                challengeResults = emptyMap(),
                currentStreak = 0,
                bestStreak = 0,
                totalCleanDays = 0,
                newlyUnlockedAchievements = emptyList(),
            )
        }

        val resultsById = LinkedHashMap<Long, ChallengeEvaluationResult>(specs.size)
        val dayAggregatedStatus = HashMap<Long, ChallengeDayStatus>()

        for (spec in specs) {
            val res = evaluateChallenge(spec, transactions, todayEpochDay, zoneId, rates)
            resultsById[spec.id] = res
            for (dayEval in res.days) {
                val existing = dayAggregatedStatus[dayEval.dateEpochDay]
                val merged = mergeDayStatus(existing, dayEval.status)
                dayAggregatedStatus[dayEval.dateEpochDay] = merged
            }
        }

        val cleanDaysSorted = dayAggregatedStatus
            .filterValues { it == ChallengeDayStatus.CLEAN }
            .keys
            .sorted()

        val totalCleanDays = cleanDaysSorted.size
        val portfolioBestStreak = longestConsecutiveEpochDays(cleanDaysSorted)
        val bestChallengeStreak = resultsById.values.maxOfOrNull { it.bestStreak } ?: 0
        val overallBestStreak = maxOf(portfolioBestStreak, bestChallengeStreak)

        val portfolioCurrentStreak = computePortfolioCurrentStreak(
            cleanDays = cleanDaysSorted.toSet(),
            spentDays = dayAggregatedStatus.filterValues { it == ChallengeDayStatus.SPENT }.keys,
            todayEpochDay = todayEpochDay,
        )

        val eligibleKeys = buildList {
            add(AchievementKey.FIRST_CHALLENGE)
            if (overallBestStreak >= 3) add(AchievementKey.STREAK_3)
            if (overallBestStreak >= 7) add(AchievementKey.STREAK_7)
            if (overallBestStreak >= 14) add(AchievementKey.STREAK_14)
            if (overallBestStreak >= 30) add(AchievementKey.STREAK_30)
            if (totalCleanDays >= 10) add(AchievementKey.CLEAN_DAYS_10)
            if (totalCleanDays >= 50) add(AchievementKey.CLEAN_DAYS_50)
        }

        val newlyUnlocked = eligibleKeys.filter { it.key !in alreadyUnlockedKeys }

        return PortfolioEvaluationResult(
            challengeResults = resultsById,
            currentStreak = portfolioCurrentStreak,
            bestStreak = overallBestStreak,
            totalCleanDays = totalCleanDays,
            newlyUnlockedAchievements = newlyUnlocked,
        )
    }

    private fun mergeDayStatus(existing: ChallengeDayStatus?, incoming: ChallengeDayStatus): ChallengeDayStatus {
        return when {
            existing == ChallengeDayStatus.SPENT || incoming == ChallengeDayStatus.SPENT -> ChallengeDayStatus.SPENT
            existing == ChallengeDayStatus.CLEAN || incoming == ChallengeDayStatus.CLEAN -> ChallengeDayStatus.CLEAN
            else -> ChallengeDayStatus.PENDING
        }
    }

    internal fun computeBestStreak(days: List<ChallengeDayEvaluation>): Int {
        var best = 0
        var run = 0
        for (d in days.sortedBy { it.dateEpochDay }) {
            if (d.status == ChallengeDayStatus.CLEAN) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        return best
    }

    internal fun computeCurrentStreakForChallenge(
        days: List<ChallengeDayEvaluation>,
        todayEpochDay: Long,
    ): Int {
        val sorted = days.sortedBy { it.dateEpochDay }
        val todayEval = sorted.firstOrNull { it.dateEpochDay == todayEpochDay }
        if (todayEval?.status == ChallengeDayStatus.SPENT) return 0

        val latestEvaluated = sorted.filter { it.dateEpochDay <= todayEpochDay }
        if (latestEvaluated.isEmpty()) return 0

        val tailAnchorDay = when {
            todayEval?.status == ChallengeDayStatus.PENDING -> todayEpochDay - 1L
            todayEval?.status == ChallengeDayStatus.CLEAN -> todayEpochDay
            else -> latestEvaluated.last().dateEpochDay
        }

        // If challenge already ended well before yesterday and wasn't active today/yesterday,
        // only preserve active trailing streak if it finished yesterday or earlier when DONE; wait:
        // for a single challenge detail card, trailing CLEAN streak up to endDate (when DONE) or yesterday (when PENDING) is informative,
        // while any SPENT day breaks currentStreak back to 0.
        if (sorted.any { it.dateEpochDay <= todayEpochDay && it.status == ChallengeDayStatus.SPENT }) {
            var count = 0
            for (d in latestEvaluated.asReversed()) {
                if (d.dateEpochDay > tailAnchorDay && d.status == ChallengeDayStatus.PENDING) continue
                if (d.status == ChallengeDayStatus.CLEAN) count++ else break
            }
            return count
        }

        val byDay = sorted.associateBy { it.dateEpochDay }
        var count = 0
        var cursor = tailAnchorDay
        while (true) {
            val d = byDay[cursor] ?: break
            if (d.status == ChallengeDayStatus.CLEAN) {
                count++
                cursor--
            } else {
                break
            }
        }
        return count
    }

    private fun computePortfolioCurrentStreak(
        cleanDays: Set<Long>,
        spentDays: Set<Long>,
        todayEpochDay: Long,
    ): Int {
        if (todayEpochDay in spentDays) return 0
        var cursor = if (todayEpochDay in cleanDays) todayEpochDay else todayEpochDay - 1L
        var count = 0
        while (cursor in cleanDays && cursor !in spentDays) {
            count++
            cursor--
        }
        return count
    }

    private fun longestConsecutiveEpochDays(sortedDays: List<Long>): Int {
        if (sortedDays.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until sortedDays.size) {
            if (sortedDays[i] == sortedDays[i - 1] + 1L) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }
}
