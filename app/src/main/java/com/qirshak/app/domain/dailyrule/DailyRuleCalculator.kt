package com.qirshak.app.domain.dailyrule

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.jameya.JameyaStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

enum class DailyRuleStatus {
    NO_BUDGET,
    DEPLETED,
    OK,
    OVERSPENT_TODAY,
}

data class DailyRuleResult(
    val status: DailyRuleStatus,
    val dailyAllowanceMinor: Long,
    val todaySpentMinor: Long,
    val todayRemainingMinor: Long,
    val todayOverspentByMinor: Long,
    val fiscalBudgetLimitMinor: Long?,
    val monthSpentMinor: Long,
    val remainingBudgetMinor: Long,
    val upcomingInstallmentsMinor: Long,
    val upcomingJameyasMinor: Long,
    val upcomingCommitmentsMinor: Long,
    val netAvailableMinor: Long,
    val daysRemaining: Int,
    val messageAr: String,
)

object DailyRuleCalculator {

    fun calculate(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        installments: List<InstallmentEntity>,
        installmentPayments: List<InstallmentPaymentEntity>,
        jameyas: List<JameyaEntity>,
        jameyaRounds: List<JameyaRoundEntity>,
        fiscalStartDay: Int,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        rates: Map<String, Double> = emptyMap(),
        useArabicDigits: Boolean = true,
        isArabic: Boolean = true,
    ): DailyRuleResult {
        val period = FiscalDateUtils.currentFiscalPeriod(fiscalStartDay, referenceDate, zoneId)
        val prevPeriod = FiscalDateUtils.previousFiscalPeriod(fiscalStartDay, referenceDate, zoneId)

        val todayStart = referenceDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val todayEnd = referenceDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val todaySpent = transactions
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in todayStart..todayEnd }
            .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }

        val monthSpent = transactions
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in period.startMillis..period.endMillis }
            .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }

        val budgetLimit = resolveEffectiveBudgetLimitEgp(
            budgets = budgets,
            transactions = transactions,
            prevStartMillis = prevPeriod.startMillis,
            prevEndMillis = prevPeriod.endMillis,
            rates = rates,
        )

        val upcomingInstallments = calculateUpcomingInstallmentsEgp(
            installments = installments,
            installmentPayments = installmentPayments,
            referenceDate = referenceDate,
            periodEndDate = period.endDate,
            zoneId = zoneId,
            rates = rates,
        )
        val upcomingJameyas = calculateUpcomingJameyasEgp(
            jameyas = jameyas,
            jameyaRounds = jameyaRounds,
            referenceDate = referenceDate,
            periodEndDate = period.endDate,
        ) { amountMinor, currency ->
            CurrencyConverter.toEgpMinor(amountMinor, currency, rates)
        }
        val upcomingTotal = upcomingInstallments + upcomingJameyas

        if (budgetLimit == null || budgetLimit <= 0L) {
            return DailyRuleResult(
                status = DailyRuleStatus.NO_BUDGET,
                dailyAllowanceMinor = 0L,
                todaySpentMinor = todaySpent,
                todayRemainingMinor = 0L,
                todayOverspentByMinor = 0L,
                fiscalBudgetLimitMinor = null,
                monthSpentMinor = monthSpent,
                remainingBudgetMinor = 0L,
                upcomingInstallmentsMinor = upcomingInstallments,
                upcomingJameyasMinor = upcomingJameyas,
                upcomingCommitmentsMinor = upcomingTotal,
                netAvailableMinor = 0L,
                daysRemaining = period.daysRemaining,
                messageAr = if (isArabic) "حدد ميزانية الشهر الأول" else "Set your monthly budget first",
            )
        }

        val monthSpentBeforeToday = (monthSpent - todaySpent).coerceAtLeast(0L)
        val remainingBeforeToday = budgetLimit - monthSpentBeforeToday
        val netAvailableBeforeToday = remainingBeforeToday - upcomingTotal

        val remainingBudgetNow = budgetLimit - monthSpent
        val netAvailableNow = remainingBudgetNow - upcomingTotal
        val daysRemaining = period.daysRemaining.coerceAtLeast(1)
        val digitsAr = useArabicDigits && isArabic

        if (netAvailableBeforeToday <= 0L) {
            val daysStr = NumberFormatter.formatInt(daysRemaining, digitsAr, isArabic)
            return DailyRuleResult(
                status = DailyRuleStatus.DEPLETED,
                dailyAllowanceMinor = 0L,
                todaySpentMinor = todaySpent,
                todayRemainingMinor = 0L,
                todayOverspentByMinor = 0L,
                fiscalBudgetLimitMinor = budgetLimit,
                monthSpentMinor = monthSpent,
                remainingBudgetMinor = remainingBudgetNow,
                upcomingInstallmentsMinor = upcomingInstallments,
                upcomingJameyasMinor = upcomingJameyas,
                upcomingCommitmentsMinor = upcomingTotal,
                netAvailableMinor = netAvailableNow,
                daysRemaining = daysRemaining,
                messageAr = if (isArabic) {
                    "الفلوس خلصت قبل آخر الشهر، باقي $daysStr يوم"
                } else {
                    "Funds ran out before month end, $daysStr days left"
                },
            )
        }

        val rawDaily = netAvailableBeforeToday / daysRemaining
        val flooredDaily = (rawDaily / 100L) * 100L
        val todayDiff = flooredDaily - todaySpent

        return when {
            flooredDaily <= 0L -> {
                val daysStr = NumberFormatter.formatInt(daysRemaining, digitsAr, isArabic)
                DailyRuleResult(
                    status = DailyRuleStatus.DEPLETED,
                    dailyAllowanceMinor = 0L,
                    todaySpentMinor = todaySpent,
                    todayRemainingMinor = 0L,
                    todayOverspentByMinor = 0L,
                    fiscalBudgetLimitMinor = budgetLimit,
                    monthSpentMinor = monthSpent,
                    remainingBudgetMinor = remainingBudgetNow,
                    upcomingInstallmentsMinor = upcomingInstallments,
                    upcomingJameyasMinor = upcomingJameyas,
                    upcomingCommitmentsMinor = upcomingTotal,
                    netAvailableMinor = netAvailableNow,
                    daysRemaining = daysRemaining,
                    messageAr = if (isArabic) {
                        "الفلوس خلصت قبل آخر الشهر، باقي $daysStr يوم"
                    } else {
                        "Funds ran out before month end, $daysStr days left"
                    },
                )
            }
            todayDiff < 0L -> {
                val overBy = abs(todayDiff)
                val overStr = NumberFormatter.formatMinorAmount(overBy, "EGP", digitsAr, isArabicLocale = isArabic)
                DailyRuleResult(
                    status = DailyRuleStatus.OVERSPENT_TODAY,
                    dailyAllowanceMinor = flooredDaily,
                    todaySpentMinor = todaySpent,
                    todayRemainingMinor = 0L,
                    todayOverspentByMinor = overBy,
                    fiscalBudgetLimitMinor = budgetLimit,
                    monthSpentMinor = monthSpent,
                    remainingBudgetMinor = remainingBudgetNow,
                    upcomingInstallmentsMinor = upcomingInstallments,
                    upcomingJameyasMinor = upcomingJameyas,
                    upcomingCommitmentsMinor = upcomingTotal,
                    netAvailableMinor = netAvailableNow,
                    daysRemaining = daysRemaining,
                    messageAr = if (isArabic) {
                        "اتجاوزت حد النهاردة بـ $overStr"
                    } else {
                        "Over today’s limit by $overStr"
                    },
                )
            }
            else -> {
                val remStr = NumberFormatter.formatMinorAmount(todayDiff, "EGP", digitsAr, isArabicLocale = isArabic)
                DailyRuleResult(
                    status = DailyRuleStatus.OK,
                    dailyAllowanceMinor = flooredDaily,
                    todaySpentMinor = todaySpent,
                    todayRemainingMinor = todayDiff,
                    todayOverspentByMinor = 0L,
                    fiscalBudgetLimitMinor = budgetLimit,
                    monthSpentMinor = monthSpent,
                    remainingBudgetMinor = remainingBudgetNow,
                    upcomingInstallmentsMinor = upcomingInstallments,
                    upcomingJameyasMinor = upcomingJameyas,
                    upcomingCommitmentsMinor = upcomingTotal,
                    netAvailableMinor = netAvailableNow,
                    daysRemaining = daysRemaining,
                    messageAr = if (isArabic) {
                        "مسموح لك النهاردة لسه $remStr"
                    } else {
                        "Still allowed today: $remStr"
                    },
                )
            }
        }
    }

    private fun resolveEffectiveBudgetLimitEgp(
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        prevStartMillis: Long,
        prevEndMillis: Long,
        rates: Map<String, Double>,
    ): Long? {
        if (budgets.isEmpty()) return null
        val overall = budgets.firstOrNull { it.categoryId == null }
        if (overall != null) {
            val baseLimit = CurrencyConverter.toEgpMinor(overall.monthlyLimit, overall.currency, rates)
            val rollover = if (overall.rolloverEnabled) {
                val prevSpent = transactions
                    .filter { it.type == TransactionType.EXPENSE && it.timestamp in prevStartMillis..prevEndMillis }
                    .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
                (baseLimit - prevSpent).coerceAtLeast(0L)
            } else {
                0L
            }
            return (baseLimit + rollover).coerceAtLeast(0L)
        }
        val summed = budgets.sumOf { CurrencyConverter.toEgpMinor(it.monthlyLimit, it.currency, rates) }
        return summed.takeIf { it > 0L }
    }

    fun calculateUpcomingInstallmentsEgp(
        installments: List<InstallmentEntity>,
        installmentPayments: List<InstallmentPaymentEntity>,
        referenceDate: LocalDate,
        periodEndDate: LocalDate,
        zoneId: ZoneId,
        rates: Map<String, Double>,
    ): Long {
        if (referenceDate >= periodEndDate) return 0L
        val tomorrow = referenceDate.plusDays(1)
        val instMap = installments.associateBy { it.id }
        var total = 0L
        for (payment in installmentPayments) {
            if (payment.paidDate != null) continue
            val inst = instMap[payment.installmentId] ?: continue
            val dueLocalDate = Instant.ofEpochMilli(payment.dueDate).atZone(zoneId).toLocalDate()
            if (!dueLocalDate.isBefore(tomorrow) && !dueLocalDate.isAfter(periodEndDate)) {
                total += CurrencyConverter.toEgpMinor(inst.monthlyAmount, "EGP", rates)
            }
        }
        return total
    }

    fun calculateUpcomingJameyasEgp(
        jameyas: List<JameyaEntity>,
        jameyaRounds: List<JameyaRoundEntity>,
        referenceDate: LocalDate,
        periodEndDate: LocalDate,
        toEgp: (Long, String) -> Long,
    ): Long {
        if (referenceDate >= periodEndDate) return 0L
        val tomorrowEpoch = referenceDate.plusDays(1).toEpochDay()
        val endEpoch = periodEndDate.toEpochDay()
        val activeJameyas = jameyas.filter { it.status == JameyaStatus.ACTIVE.name }.associateBy { it.id }
        var total = 0L
        for (round in jameyaRounds) {
            if (round.paidByMe) continue
            val jameya = activeJameyas[round.jameyaId] ?: continue
            if (round.dueDate in tomorrowEpoch..endEpoch) {
                total += toEgp(jameya.monthlyAmount, jameya.currency)
            }
        }
        return total
    }
}
