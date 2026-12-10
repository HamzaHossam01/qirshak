package com.qirshak.app.domain.goal

import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class GoalPaceStatus {
    REACHED,
    ON_PACE,
    NO_PACE,
}

data class GoalPaceInfo(
    val goal: SavingsGoalEntity,
    val progressRatio: Float,
    val progressPercent: Double,
    val remainingMinor: Long,
    val effectiveMonthlySavingMinor: Long,
    val estimatedDaysToGoal: Int?,
    val paceStatus: GoalPaceStatus,
    val persistentStatusLineAr: String,
)

data class GoalExpenseDelayResult(
    val goal: SavingsGoalEntity,
    val expenseMinor: Long,
    val remainingBeforeMinor: Long,
    val progressRatio: Float,
    val progressPercent: Double,
    val delayDays: Int,
    val delayHours: Int,
    val delayMonths: Double,
    val percentOfRemaining: Double,
    val exceedsRemaining: Boolean,
    val hasSavingPace: Boolean,
    val headlineAr: String,
    val persistentLineAr: String,
)

object GoalDelayCalculator {

    fun pickTrackedGoal(goals: List<SavingsGoalEntity>): SavingsGoalEntity? {
        val unreached = goals.filter { it.targetAmountMinor > 0L && it.savedAmountMinor < it.targetAmountMinor }
        if (unreached.isEmpty()) return null
        return unreached.firstOrNull { it.isPrimary } ?: unreached.first()
    }

    fun evaluateGoalPace(
        goal: SavingsGoalEntity,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        useArabicDigits: Boolean = true,
        isPrivacyMasked: Boolean = false,
        isArabic: Boolean = true,
    ): GoalPaceInfo {
        val target = goal.targetAmountMinor.coerceAtLeast(1L)
        val saved = goal.savedAmountMinor.coerceAtLeast(0L)
        val ratio = (saved.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        val pct = (ratio * 100f).toDouble()
        val remaining = (goal.targetAmountMinor - saved).coerceAtLeast(0L)
        val digitsAr = useArabicDigits && isArabic

        if (saved >= goal.targetAmountMinor && goal.targetAmountMinor > 0L) {
            return GoalPaceInfo(
                goal = goal,
                progressRatio = 1f,
                progressPercent = 100.0,
                remainingMinor = 0L,
                effectiveMonthlySavingMinor = goal.monthlyContributionMinor.coerceAtLeast(0L),
                estimatedDaysToGoal = 0,
                paceStatus = GoalPaceStatus.REACHED,
                persistentStatusLineAr = if (isArabic) {
                    "مبروك! هدف «${goal.title}» اتحقق بالكامل."
                } else {
                    "Congrats! Goal “${goal.title}” is fully reached."
                },
            )
        }

        val effectiveMonthly = resolveMonthlyPaceMinor(goal, remaining, today, zoneId)
        if (effectiveMonthly <= 0L) {
            val remText = if (isPrivacyMasked) {
                "••••"
            } else {
                NumberFormatter.formatMinorAmount(remaining, "EGP", digitsAr, isArabicLocale = isArabic)
            }
            return GoalPaceInfo(
                goal = goal,
                progressRatio = ratio,
                progressPercent = pct,
                remainingMinor = remaining,
                effectiveMonthlySavingMinor = 0L,
                estimatedDaysToGoal = null,
                paceStatus = GoalPaceStatus.NO_PACE,
                persistentStatusLineAr = if (isArabic) {
                    "متبقي $remText — حدد ادخار شهري عشان نحسب موعد الوصول."
                } else {
                    "$remText left -- set a monthly saving pace to estimate target date."
                },
            )
        }

        val dailyPace = effectiveMonthly.toDouble() / 30.0
        val estimatedDays = if (dailyPace > 0.0) ceil(remaining.toDouble() / dailyPace).toInt().coerceAtLeast(1) else null

        val line = if (isPrivacyMasked) {
            val daysStr = estimatedDays?.let { NumberFormatter.formatInt(it, digitsAr, isArabic) } ?: "—"
            if (isArabic) {
                "الهدف الأساسي: متبقي ~$daysStr يوم على تحقيق «${goal.title}»."
            } else {
                "Primary goal: ~$daysStr days left to reach “${goal.title}”."
            }
        } else {
            val monthlyStr = NumberFormatter.formatMinorAmount(effectiveMonthly, "EGP", digitsAr, isArabicLocale = isArabic)
            val daysStr = estimatedDays?.let { NumberFormatter.formatInt(it, digitsAr, isArabic) } ?: "—"
            if (isArabic) {
                "بمعدل $monthlyStr/شهر، فاضل حوالي $daysStr يوم للوصول لـ«${goal.title}»."
            } else {
                "At $monthlyStr/mo, about $daysStr days left to reach “${goal.title}”."
            }
        }

        return GoalPaceInfo(
            goal = goal,
            progressRatio = ratio,
            progressPercent = pct,
            remainingMinor = remaining,
            effectiveMonthlySavingMinor = effectiveMonthly,
            estimatedDaysToGoal = estimatedDays,
            paceStatus = GoalPaceStatus.ON_PACE,
            persistentStatusLineAr = line,
        )
    }

    fun calculateExpenseDelay(
        goal: SavingsGoalEntity,
        expenseMinor: Long,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        useArabicDigits: Boolean = true,
        isPrivacyMasked: Boolean = false,
        isArabic: Boolean = true,
    ): GoalExpenseDelayResult {
        val paceInfo = evaluateGoalPace(goal, today, zoneId, useArabicDigits, isPrivacyMasked, isArabic)
        val remaining = paceInfo.remainingMinor
        val digitsAr = useArabicDigits && isArabic

        if (expenseMinor <= 0L || paceInfo.paceStatus == GoalPaceStatus.REACHED) {
            val headline = if (paceInfo.paceStatus == GoalPaceStatus.REACHED) {
                if (isArabic) "هدف «${goal.title}» مكتمل بالفعل." else "Goal “${goal.title}” is already completed."
            } else {
                if (isArabic) "مفيش تأثير مسجل على هدف «${goal.title}»." else "No impact recorded on goal “${goal.title}”."
            }
            return GoalExpenseDelayResult(
                goal = goal,
                expenseMinor = expenseMinor.coerceAtLeast(0L),
                remainingBeforeMinor = remaining,
                progressRatio = paceInfo.progressRatio,
                progressPercent = paceInfo.progressPercent,
                delayDays = 0,
                delayHours = 0,
                delayMonths = 0.0,
                percentOfRemaining = 0.0,
                exceedsRemaining = false,
                hasSavingPace = paceInfo.effectiveMonthlySavingMinor > 0L,
                headlineAr = headline,
                persistentLineAr = paceInfo.persistentStatusLineAr,
            )
        }

        val percentOfRemaining = if (remaining > 0L) {
            (expenseMinor.toDouble() / remaining.toDouble()) * 100.0
        } else {
            0.0
        }
        val exceedsRemaining = remaining > 0L && expenseMinor >= remaining
        val expStr = if (isPrivacyMasked) {
            "••••"
        } else {
            NumberFormatter.formatMinorAmount(expenseMinor, "EGP", digitsAr, isArabicLocale = isArabic)
        }

        if (paceInfo.effectiveMonthlySavingMinor <= 0L) {
            val pctStr = NumberFormatter.formatPercent(percentOfRemaining.coerceAtMost(999.0), digitsAr, isArabic)
            val headline = if (exceedsRemaining) {
                if (isArabic) {
                    "مبلغ $expStr كان يكمل المتبقي من هدف «${goal.title}» بالكامل!"
                } else {
                    "$expStr would have completed the rest of goal “${goal.title}”!"
                }
            } else {
                if (isArabic) {
                    "مبلغ $expStr يمثل $pctStr من المتبقي لتحقيق هدف «${goal.title}»."
                } else {
                    "$expStr represents $pctStr of the remaining amount for goal “${goal.title}”."
                }
            }
            return GoalExpenseDelayResult(
                goal = goal,
                expenseMinor = expenseMinor,
                remainingBeforeMinor = remaining,
                progressRatio = paceInfo.progressRatio,
                progressPercent = paceInfo.progressPercent,
                delayDays = 0,
                delayHours = 0,
                delayMonths = 0.0,
                percentOfRemaining = percentOfRemaining,
                exceedsRemaining = exceedsRemaining,
                hasSavingPace = false,
                headlineAr = headline,
                persistentLineAr = paceInfo.persistentStatusLineAr,
            )
        }

        val dailyPace = paceInfo.effectiveMonthlySavingMinor.toDouble() / 30.0
        val rawDays = expenseMinor.toDouble() / dailyPace
        val delayMonths = expenseMinor.toDouble() / paceInfo.effectiveMonthlySavingMinor.toDouble()
        val delayDays: Int
        val delayHours: Int
        if (rawDays >= 1.0) {
            delayDays = ceil(rawDays).toInt()
            delayHours = delayDays * 24
        } else {
            delayDays = 0
            delayHours = ceil(rawDays * 24.0).toInt().coerceAtLeast(1)
        }

        val headline = if (delayDays >= 1) {
            val daysStr = NumberFormatter.formatInt(delayDays, digitsAr, isArabic)
            if (isArabic) {
                val unit = if (delayDays in 3..10) "أيام" else "يوم"
                "المصروف ده ($expStr) يساوي تأخير $daysStr $unit في الوصول لهدف «${goal.title}»."
            } else {
                val unit = if (delayDays == 1) "day" else "days"
                "This expense ($expStr) delays reaching “${goal.title}” by $daysStr $unit."
            }
        } else {
            val hrsStr = NumberFormatter.formatInt(delayHours, digitsAr, isArabic)
            if (isArabic) {
                "المصروف ده ($expStr) تأثيره بسيط — أقل من يوم (حوالي $hrsStr ساعة) على هدف «${goal.title}»."
            } else {
                val unit = if (delayHours == 1) "hour" else "hours"
                "This expense ($expStr) has a minor impact -- less than a day (~$hrsStr $unit) on “${goal.title}”."
            }
        }

        return GoalExpenseDelayResult(
            goal = goal,
            expenseMinor = expenseMinor,
            remainingBeforeMinor = remaining,
            progressRatio = paceInfo.progressRatio,
            progressPercent = paceInfo.progressPercent,
            delayDays = delayDays,
            delayHours = delayHours,
            delayMonths = (delayMonths * 100.0).roundToInt() / 100.0,
            percentOfRemaining = percentOfRemaining,
            exceedsRemaining = exceedsRemaining,
            hasSavingPace = true,
            headlineAr = headline,
            persistentLineAr = paceInfo.persistentStatusLineAr,
        )
    }

    private fun resolveMonthlyPaceMinor(
        goal: SavingsGoalEntity,
        remainingMinor: Long,
        today: LocalDate,
        zoneId: ZoneId,
    ): Long {
        if (goal.monthlyContributionMinor > 0L) {
            return goal.monthlyContributionMinor
        }
        val deadline = goal.deadlineMillis ?: return 0L
        val deadlineDate = Instant.ofEpochMilli(deadline).atZone(zoneId).toLocalDate()
        val daysLeft = ChronoUnit.DAYS.between(today, deadlineDate)
        if (daysLeft <= 0L || remainingMinor <= 0L) return 0L
        val monthsLeft = (daysLeft.toDouble() / 30.0).coerceAtLeast(1.0 / 30.0)
        return ceil(remainingMinor.toDouble() / monthsLeft).toLong().coerceAtLeast(1L)
    }
}
