package com.qirshak.app.domain.beforebuy

import com.qirshak.app.core.util.NumberFormatter
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class BeforeBuyVerdict(val labelAr: String) {
    EMPTY("أدخل السعر"),
    SAFE("شراء آمن على ميزانيتك"),
    THINK_TWICE("فكّر مرتين"),
    DANGEROUS("ضغط عالي على الميزانية"),
    NO_FINANCIAL_DATA("بدون ميزانية أو دخل"),
}

data class BeforeBuyResult(
    val priceMinor: Long,
    val verdict: BeforeBuyVerdict,
    val remainingBudgetBeforeMinor: Long,
    val remainingBudgetAfterMinor: Long,
    val hasBudget: Boolean,
    val percentOfRemainingBudget: Double?,
    val dailyAllowanceBeforeMinor: Long,
    val dailyAllowanceAfterMinor: Long,
    val daysOfDailyAllowance: Double?,
    val workHoursEquivalent: Double?,
    val workDaysEquivalent: Double?,
    val remainingDaysInMonth: Int,
    val goalDelayDays: Int?,
    val goalTitle: String?,
    val summarySentence: String,
)

object BeforeBuyCalculator {

    const val DEFAULT_WORK_HOURS_PER_MONTH = 176
    const val DEFAULT_HOURS_PER_DAY = 8

    fun evaluate(
        priceMinor: Long,
        monthlyBudgetLimitMinor: Long,
        spentThisMonthMinor: Long,
        monthlyIncomeMinor: Long,
        dailyAllowanceMinor: Long,
        remainingDaysInMonth: Int,
        workingHoursPerMonth: Int = DEFAULT_WORK_HOURS_PER_MONTH,
        hoursPerWorkDay: Int = DEFAULT_HOURS_PER_DAY,
        trackedGoalTitle: String? = null,
        trackedGoalMonthlySavingMinor: Long = 0L,
        useArabicDigits: Boolean = true,
        isArabic: Boolean = true,
    ): BeforeBuyResult {
        val safeDays = remainingDaysInMonth.coerceAtLeast(1)
        val hasBudget = monthlyBudgetLimitMinor > 0L
        val remainingBefore = if (hasBudget) monthlyBudgetLimitMinor - spentThisMonthMinor else 0L
        val effectiveDailyBefore = when {
            dailyAllowanceMinor > 0L -> dailyAllowanceMinor
            hasBudget && remainingBefore > 0L -> remainingBefore / safeDays.toLong()
            else -> 0L
        }

        if (priceMinor <= 0L) {
            return BeforeBuyResult(
                priceMinor = 0L,
                verdict = BeforeBuyVerdict.EMPTY,
                remainingBudgetBeforeMinor = remainingBefore,
                remainingBudgetAfterMinor = remainingBefore,
                hasBudget = hasBudget,
                percentOfRemainingBudget = null,
                dailyAllowanceBeforeMinor = effectiveDailyBefore,
                dailyAllowanceAfterMinor = effectiveDailyBefore,
                daysOfDailyAllowance = null,
                workHoursEquivalent = null,
                workDaysEquivalent = null,
                remainingDaysInMonth = safeDays,
                goalDelayDays = null,
                goalTitle = trackedGoalTitle,
                summarySentence = if (isArabic) {
                    "اكتب سعر الحاجة اللي بتفكر تشتريها عشان نحسب أثرها قبل ما تدفع."
                } else {
                    "Enter the price of what you are thinking of buying to calculate its impact first."
                },
            )
        }

        val remainingAfter = if (hasBudget) remainingBefore - priceMinor else 0L
        val dailyAfter = if (hasBudget && remainingAfter > 0L) remainingAfter / safeDays.toLong() else 0L

        val percentOfRemaining = when {
            !hasBudget -> null
            remainingBefore > 0L -> (priceMinor.toDouble() / remainingBefore.toDouble()) * 100.0
            else -> 100.0
        }

        val daysOfAllowance = if (effectiveDailyBefore > 0L) {
            priceMinor.toDouble() / effectiveDailyBefore.toDouble()
        } else {
            null
        }

        val workHours = if (monthlyIncomeMinor > 0L && workingHoursPerMonth > 0) {
            val hourlyMinor = monthlyIncomeMinor.toDouble() / workingHoursPerMonth.toDouble()
            if (hourlyMinor > 0.0) priceMinor.toDouble() / hourlyMinor else null
        } else {
            null
        }
        val workDays = if (workHours != null && hoursPerWorkDay > 0) {
            workHours / hoursPerWorkDay.toDouble()
        } else {
            null
        }

        val goalDelayDays = if (!trackedGoalTitle.isNullOrBlank() && trackedGoalMonthlySavingMinor > 0L) {
            val dailyGoalPace = trackedGoalMonthlySavingMinor.toDouble() / 30.0
            if (dailyGoalPace > 0.0) ceil(priceMinor.toDouble() / dailyGoalPace).toInt().coerceAtLeast(1) else null
        } else {
            null
        }

        val verdict = when {
            !hasBudget && monthlyIncomeMinor <= 0L -> BeforeBuyVerdict.NO_FINANCIAL_DATA
            hasBudget && (remainingBefore <= 0L || remainingAfter < 0L || (percentOfRemaining ?: 0.0) > 50.0) ->
                BeforeBuyVerdict.DANGEROUS
            hasBudget && ((percentOfRemaining ?: 0.0) > 20.0 || (daysOfAllowance ?: 0.0) > 2.0) ->
                BeforeBuyVerdict.THINK_TWICE
            !hasBudget && monthlyIncomeMinor > 0L -> {
                val incomePct = (priceMinor.toDouble() / monthlyIncomeMinor.toDouble()) * 100.0
                when {
                    incomePct > 25.0 -> BeforeBuyVerdict.DANGEROUS
                    incomePct > 10.0 -> BeforeBuyVerdict.THINK_TWICE
                    else -> BeforeBuyVerdict.SAFE
                }
            }
            else -> BeforeBuyVerdict.SAFE
        }

        val digitsAr = useArabicDigits && isArabic
        val summary = when (verdict) {
            BeforeBuyVerdict.EMPTY -> if (isArabic) {
                "اكتب سعر الحاجة اللي بتفكر تشتريها عشان نحسب أثرها قبل ما تدفع."
            } else {
                "Enter the price of what you are thinking of buying to calculate its impact first."
            }
            BeforeBuyVerdict.NO_FINANCIAL_DATA -> if (isArabic) {
                "مفيش ميزانية أو دخل مسجل للشهر ده — أضف ميزانية أو دخل عشان التقييم يكون أدق."
            } else {
                "No budget or income is logged for this month yet -- add one for a more accurate assessment."
            }
            BeforeBuyVerdict.DANGEROUS -> {
                if (hasBudget && remainingBefore <= 0L) {
                    if (isArabic) {
                        "ميزانية الشهر خلصت بالفعل؛ المشتريات دي هتزود العجز."
                    } else {
                        "This month’s budget is already exhausted; this purchase will increase the deficit."
                    }
                } else if (hasBudget && remainingAfter < 0L) {
                    val overStr = NumberFormatter.formatMinorAmount(-remainingAfter, "EGP", digitsAr, isArabicLocale = isArabic)
                    if (isArabic) {
                        "المبلغ ده أكبر من المتبقي في ميزانيتك وهيعمل عجز $overStr."
                    } else {
                        "This exceeds your remaining budget and creates a deficit of $overStr."
                    }
                } else {
                    val pctRounded = (percentOfRemaining ?: 0.0).roundToInt()
                    val pctStr = NumberFormatter.formatInt(pctRounded, digitsAr, isArabic)
                    if (isArabic) {
                        "المبلغ ده هياخد $pctStr٪ من المتبقي لباقي الشهر — قرار مكلف جدًا."
                    } else {
                        "This takes $pctStr% of what’s left for the rest of the month -- a very costly choice."
                    }
                }
            }
            BeforeBuyVerdict.THINK_TWICE -> {
                val daysStr = daysOfAllowance?.let {
                    NumberFormatter.formatDouble(it, 1, digitsAr, isArabic)
                }
                if (daysStr != null) {
                    if (isArabic) {
                        "يعادل صرف $daysStr يوم من حدك اليومي؛ فكّر لو تقدر تأجله أو تقلل التكلفة."
                    } else {
                        "Equals $daysStr days of your daily allowance -- consider waiting or finding a cheaper option."
                    }
                } else {
                    if (isArabic) {
                        "المبلغ ده يمثل نسبة واضحة من دخلك وميزانيتك، استنى شوية قبل القرار."
                    } else {
                        "This represents a noticeable share of your income and budget -- take a moment before deciding."
                    }
                }
            }
            BeforeBuyVerdict.SAFE -> {
                if (hasBudget) {
                    val remAfterStr = NumberFormatter.formatMinorAmount(remainingAfter, "EGP", digitsAr, isArabicLocale = isArabic)
                    if (isArabic) {
                        "في نطاق الآمان — هيفضل معاك $remAfterStr لباقي الشهر."
                    } else {
                        "Within a safe range -- you’ll still have $remAfterStr left for the rest of the month."
                    }
                } else {
                    if (isArabic) {
                        "نسبة بسيطة مقارنة بدخلك الشهري."
                    } else {
                        "A small share compared to your monthly income."
                    }
                }
            }
        }

        return BeforeBuyResult(
            priceMinor = priceMinor,
            verdict = verdict,
            remainingBudgetBeforeMinor = remainingBefore,
            remainingBudgetAfterMinor = remainingAfter,
            hasBudget = hasBudget,
            percentOfRemainingBudget = percentOfRemaining,
            dailyAllowanceBeforeMinor = effectiveDailyBefore,
            dailyAllowanceAfterMinor = dailyAfter,
            daysOfDailyAllowance = daysOfAllowance,
            workHoursEquivalent = workHours,
            workDaysEquivalent = workDays,
            remainingDaysInMonth = safeDays,
            goalDelayDays = goalDelayDays,
            goalTitle = trackedGoalTitle,
            summarySentence = summary,
        )
    }
}
