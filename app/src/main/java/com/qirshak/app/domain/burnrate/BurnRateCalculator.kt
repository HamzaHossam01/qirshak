package com.qirshak.app.domain.burnrate

import com.qirshak.app.core.util.NumberFormatter
import java.time.LocalDate

enum class BurnRateStatus {
    INSUFFICIENT_DAYS,
    NO_BUDGET,
    ZERO_SPEND,
    ALREADY_EXCEEDED,
    RUNOUT_BEFORE_END,
    SURPLUS_AT_END,
}

enum class BurnRateVerdict(val labelAr: String) {
    SAFE("آمن"),
    TIGHT("حرج"),
    DEFICIT("عجز"),
    INSUFFICIENT("بيانات غير كافية"),
}

data class DailyPacePoint(
    val dayIndex: Int,
    val date: LocalDate,
    val cumulativeSpendMinor: Long,
    val budgetPaceMinor: Long,
    val isActual: Boolean,
)

data class BurnRateResult(
    val status: BurnRateStatus,
    val summarySentence: String,
    val verdict: BurnRateVerdict = BurnRateVerdict.INSUFFICIENT,
    val dailyRateMinor: Long = 0L,
    val targetDailyRateMinor: Long = 0L,
    val dailyRateDiffMinor: Long = 0L,
    val spentSoFarMinor: Long = 0L,
    val budgetMinor: Long = 0L,
    val remainingBudgetMinor: Long = 0L,
    val runoutDate: LocalDate? = null,
    val daysUntilRunout: Int? = null,
    val daysBeforeMonthEnd: Int? = null,
    val remainingDays: Int = 0,
    val surplusMinor: Long? = null,
    val elapsedDays: Int = 0,
    val totalDays: Int = 0,
    val pacePoints: List<DailyPacePoint> = emptyList(),
)

object BurnRateCalculator {

    const val MIN_REQUIRED_DAYS = 7

    private val ARABIC_MONTHS = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )

    private val ENGLISH_MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun calculate(
        budgetMinor: Long,
        spendMinor: Long,
        periodStartDate: LocalDate,
        periodEndDate: LocalDate,
        today: LocalDate = LocalDate.now(),
        dailyExpenses: Map<LocalDate, Long> = emptyMap(),
        isArabic: Boolean = true,
        useArabicDigits: Boolean = true,
    ): BurnRateResult {
        val totalDays = (periodEndDate.toEpochDay() - periodStartDate.toEpochDay() + 1).toInt().coerceAtLeast(1)
        val elapsedDays = (today.toEpochDay() - periodStartDate.toEpochDay() + 1).toInt().coerceIn(1, totalDays)
        val remainingDays = (periodEndDate.toEpochDay() - today.toEpochDay()).toInt().coerceAtLeast(0)

        val pacePoints = mutableListOf<DailyPacePoint>()
        var runningSpend = 0L
        for (i in 1..totalDays) {
            val d = periodStartDate.plusDays((i - 1).toLong())
            val pace = if (budgetMinor > 0L) (budgetMinor * i.toLong()) / totalDays.toLong() else 0L
            val isActual = !d.isAfter(today)
            if (isActual) {
                runningSpend += dailyExpenses[d] ?: 0L
            }
            pacePoints.add(
                DailyPacePoint(
                    dayIndex = i,
                    date = d,
                    cumulativeSpendMinor = if (isActual) runningSpend else -1L,
                    budgetPaceMinor = pace,
                    isActual = isActual,
                ),
            )
        }

        if (elapsedDays < MIN_REQUIRED_DAYS) {
            return BurnRateResult(
                status = BurnRateStatus.INSUFFICIENT_DAYS,
                summarySentence = if (isArabic) {
                    "محتاج ٧ أيام بيانات على الأقل لحساب معدل الاستهلاك بدقة."
                } else {
                    "At least 7 days of data are needed to calculate your burn rate accurately."
                },
                verdict = BurnRateVerdict.INSUFFICIENT,
                spentSoFarMinor = spendMinor,
                budgetMinor = budgetMinor,
                remainingBudgetMinor = (budgetMinor - spendMinor).coerceAtLeast(0L),
                remainingDays = remainingDays,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        }

        if (budgetMinor <= 0L) {
            return BurnRateResult(
                status = BurnRateStatus.NO_BUDGET,
                summarySentence = if (isArabic) {
                    "حدد ميزانية شهرية عشان تحسب تاريخ نفاد الفلوس."
                } else {
                    "Set a monthly budget to estimate when your funds will run out."
                },
                verdict = BurnRateVerdict.INSUFFICIENT,
                spentSoFarMinor = spendMinor,
                budgetMinor = 0L,
                remainingBudgetMinor = 0L,
                remainingDays = remainingDays,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        }

        if (spendMinor <= 0L) {
            val targetRate = if (remainingDays > 0) budgetMinor / remainingDays.toLong() else budgetMinor
            return BurnRateResult(
                status = BurnRateStatus.ZERO_SPEND,
                summarySentence = if (isArabic) {
                    "لسه مفيش صرف مسجل في الشهر الحالي."
                } else {
                    "No spending has been logged for this month yet."
                },
                verdict = BurnRateVerdict.SAFE,
                dailyRateMinor = 0L,
                targetDailyRateMinor = targetRate,
                dailyRateDiffMinor = -targetRate,
                spentSoFarMinor = 0L,
                budgetMinor = budgetMinor,
                remainingBudgetMinor = budgetMinor,
                remainingDays = remainingDays,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        }

        val remainingBudgetMinor = budgetMinor - spendMinor
        if (remainingBudgetMinor <= 0L) {
            val dailyRate = spendMinor / elapsedDays.toLong()
            return BurnRateResult(
                status = BurnRateStatus.ALREADY_EXCEEDED,
                summarySentence = if (isArabic) {
                    "الميزانية خلصت بالفعل! صرفت كامل المبلغ المحدد للشهر."
                } else {
                    "Your budget is already depleted! You’ve spent the full monthly limit."
                },
                verdict = BurnRateVerdict.DEFICIT,
                dailyRateMinor = dailyRate,
                targetDailyRateMinor = 0L,
                dailyRateDiffMinor = dailyRate,
                spentSoFarMinor = spendMinor,
                budgetMinor = budgetMinor,
                remainingBudgetMinor = 0L,
                remainingDays = remainingDays,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        }

        val dailyRateMinor = (spendMinor / elapsedDays.toLong()).coerceAtLeast(1L)
        val targetDailyRateMinor = if (remainingDays > 0) remainingBudgetMinor / remainingDays.toLong() else remainingBudgetMinor
        val dailyRateDiffMinor = dailyRateMinor - targetDailyRateMinor
        val daysUntilRunout = (remainingBudgetMinor / dailyRateMinor).toInt()
        val runoutDate = today.plusDays(daysUntilRunout.toLong())

        val digitsAr = useArabicDigits && isArabic

        return if (!runoutDate.isAfter(periodEndDate)) {
            val daysBeforeEnd = (periodEndDate.toEpochDay() - runoutDate.toEpochDay()).toInt().coerceAtLeast(0)
            val monthName = if (isArabic) {
                ARABIC_MONTHS.getOrElse(runoutDate.monthValue - 1) { "" }
            } else {
                ENGLISH_MONTHS.getOrElse(runoutDate.monthValue - 1) { "" }
            }
            val dayStr = NumberFormatter.formatInt(runoutDate.dayOfMonth, digitsAr)
            val beforeStr = NumberFormatter.formatInt(daysBeforeEnd, digitsAr)
            val summary = if (isArabic) {
                if (daysBeforeEnd > 0) {
                    "بمعدل صرفك الحالي، فلوسك هتخلص يوم $dayStr $monthName (قبل نهاية الشهر بـ $beforeStr يوم)."
                } else {
                    "بمعدل صرفك الحالي، فلوسك هتخلص في آخر يوم في الشهر بالضبط ($monthName $dayStr)."
                }
            } else {
                if (daysBeforeEnd > 0) {
                    "At your current pace, funds will run out on $monthName $dayStr ($beforeStr days before month end)."
                } else {
                    "At your current pace, funds will run out right on the last day of the month ($monthName $dayStr)."
                }
            }
            val verdict = if (daysBeforeEnd <= 3) BurnRateVerdict.TIGHT else BurnRateVerdict.DEFICIT
            BurnRateResult(
                status = BurnRateStatus.RUNOUT_BEFORE_END,
                summarySentence = summary,
                verdict = verdict,
                dailyRateMinor = dailyRateMinor,
                targetDailyRateMinor = targetDailyRateMinor,
                dailyRateDiffMinor = dailyRateDiffMinor,
                spentSoFarMinor = spendMinor,
                budgetMinor = budgetMinor,
                remainingBudgetMinor = remainingBudgetMinor,
                runoutDate = runoutDate,
                daysUntilRunout = daysUntilRunout,
                daysBeforeMonthEnd = daysBeforeEnd,
                remainingDays = remainingDays,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        } else {
            val projectedRemainingSpend = dailyRateMinor * remainingDays.toLong()
            val surplus = (remainingBudgetMinor - projectedRemainingSpend).coerceAtLeast(0L)
            val summary = if (isArabic) {
                "فلوسك هتكفي لآخر الشهر، وهيفضل معاك فائض لو فضلت بنفس المعدل."
            } else {
                "Your budget will last until month end, leaving a surplus at this pace."
            }
            val verdict = if (surplus < (budgetMinor * 0.05)) BurnRateVerdict.TIGHT else BurnRateVerdict.SAFE
            BurnRateResult(
                status = BurnRateStatus.SURPLUS_AT_END,
                summarySentence = summary,
                verdict = verdict,
                dailyRateMinor = dailyRateMinor,
                targetDailyRateMinor = targetDailyRateMinor,
                dailyRateDiffMinor = dailyRateDiffMinor,
                spentSoFarMinor = spendMinor,
                budgetMinor = budgetMinor,
                remainingBudgetMinor = remainingBudgetMinor,
                runoutDate = runoutDate,
                daysUntilRunout = daysUntilRunout,
                daysBeforeMonthEnd = 0,
                remainingDays = remainingDays,
                surplusMinor = surplus,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                pacePoints = pacePoints,
            )
        }
    }
}
