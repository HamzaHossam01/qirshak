package com.qirshak.app.domain.forecast

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

sealed class ForecastResult {
    data class InsufficientData(
        val daysWithData: Int,
        val requiredDays: Int = MIN_REQUIRED_DAYS,
    ) : ForecastResult()

    data class Available(
        val spentSoFarMinor: Long,
        val dailyAverageMinor: Long,
        val projectedEndOfMonthMinor: Long,
        val budgetLimitMinor: Long?,
        val remainingBudgetMinor: Long?,
        val runOutDate: LocalDate?,
        val daysElapsed: Int,
        val totalDaysInPeriod: Int,
        val isOverBudget: Boolean,
    ) : ForecastResult()

    companion object {
        const val MIN_REQUIRED_DAYS = 7
    }
}

object ForecastCalculator {

    fun calculate(
        transactions: List<TransactionEntity>,
        fiscalStartDay: Int,
        budgetLimitMinor: Long?,
        rates: Map<String, Double> = mapOf("EGP" to 1.0),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ForecastResult {
        val period = FiscalDateUtils.currentFiscalPeriod(
            startDay = fiscalStartDay,
            referenceDate = today,
            zoneId = zoneId,
        )
        val todayEndMillis = today.plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli() - 1L
        val effectiveEndMillis = minOf(period.endMillis, todayEndMillis)

        val periodExpenses = transactions.filter { tx ->
            tx.type == TransactionType.EXPENSE && tx.timestamp in period.startMillis..effectiveEndMillis
        }

        val distinctDays = periodExpenses
            .map { tx -> Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate() }
            .distinct()
            .size

        if (distinctDays < ForecastResult.MIN_REQUIRED_DAYS) {
            return ForecastResult.InsufficientData(daysWithData = distinctDays)
        }

        val spentSoFarMinor = periodExpenses.sumOf { tx ->
            CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
        }

        val elapsed = period.daysElapsed.coerceAtLeast(1)
        val totalDays = period.totalDays.coerceAtLeast(elapsed)
        val dailyAverageDouble = spentSoFarMinor.toDouble() / elapsed.toDouble()
        val dailyAverageMinor = dailyAverageDouble.roundToLong()
        val projectedEndOfMonthMinor = (dailyAverageDouble * totalDays.toDouble()).roundToLong()

        val validBudget = budgetLimitMinor?.takeIf { it > 0L }
        val remainingBudgetMinor = validBudget?.minus(spentSoFarMinor)
        val isOverBudget = validBudget != null && projectedEndOfMonthMinor > validBudget

        val runOutDate = if (validBudget != null && remainingBudgetMinor != null) {
            when {
                remainingBudgetMinor <= 0L -> today
                dailyAverageMinor > 0L -> {
                    val daysLeftAtCurrentPace = remainingBudgetMinor / dailyAverageMinor
                    val daysRemainingInPeriod = period.daysRemaining.toLong()
                    if (daysLeftAtCurrentPace < daysRemainingInPeriod) {
                        today.plusDays(daysLeftAtCurrentPace)
                    } else {
                        null
                    }
                }
                else -> null
            }
        } else {
            null
        }

        return ForecastResult.Available(
            spentSoFarMinor = spentSoFarMinor,
            dailyAverageMinor = dailyAverageMinor,
            projectedEndOfMonthMinor = projectedEndOfMonthMinor,
            budgetLimitMinor = validBudget,
            remainingBudgetMinor = remainingBudgetMinor,
            runOutDate = runOutDate,
            daysElapsed = elapsed,
            totalDaysInPeriod = totalDays,
            isOverBudget = isOverBudget,
        )
    }
}
