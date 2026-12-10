package com.qirshak.app.domain.pricewatch

import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToLong

data class MonthlyMedianPoint(
    val yearMonth: String,
    val labelAr: String,
    val medianPricePerUnitMinor: Long,
    val sampleCount: Int,
)

data class PriceInflationSummary(
    val watchId: Long,
    val hasEnoughData: Boolean,
    val insufficientMessage: String?,
    val latestUnitPriceMinor: Long?,
    val firstMonthMedianMinor: Long?,
    val lastMonthMedianMinor: Long?,
    val overallChangePercent: Double?,
    val lastMonthMoMPercent: Double?,
    val monthlySeries: List<MonthlyMedianPoint>,
)

data class TopInflatedWatchPreview(
    val watch: PriceWatchEntity,
    val overallChangePercent: Double,
)

/**
 * Pure Kotlin monthly median and inflation calculator for Band 3.
 * Zero Android framework imports.
 */
object PriceInflationCalculator {

    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )

    private val englishMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    fun calculateUnitPrice(totalAmountMinor: Long, quantity: Double): Long {
        val safeTotal = totalAmountMinor.coerceAtLeast(0L)
        return if (quantity > 0.0) {
            (safeTotal / quantity).roundToLong()
        } else {
            safeTotal
        }
    }

    fun calculateMedian(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val n = sorted.size
        return if (n % 2 == 1) {
            sorted[n / 2]
        } else {
            (sorted[n / 2 - 1] + sorted[n / 2]) / 2L
        }
    }

    fun summarize(
        watchId: Long,
        points: List<PricePointEntity>,
        useArabicDigits: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        isArabic: Boolean = true,
    ): PriceInflationSummary {
        val insufficientText = if (isArabic) "محتاج شهرين على الأقل" else "Need at least 2 months"
        val watchPoints = points.filter { it.watchId == watchId }.sortedBy { it.date }
        if (watchPoints.isEmpty()) {
            return PriceInflationSummary(
                watchId = watchId,
                hasEnoughData = false,
                insufficientMessage = insufficientText,
                latestUnitPriceMinor = null,
                firstMonthMedianMinor = null,
                lastMonthMedianMinor = null,
                overallChangePercent = null,
                lastMonthMoMPercent = null,
                monthlySeries = emptyList(),
            )
        }

        val grouped = watchPoints.groupBy { point ->
            val date = Instant.ofEpochMilli(point.date).atZone(zoneId).toLocalDate()
            YearMonth.of(date.year, date.monthValue)
        }

        val monthsList = if (isArabic) arabicMonths else englishMonths
        val series = grouped.entries
            .sortedBy { it.key }
            .map { (ym, monthPoints) ->
                val median = calculateMedian(monthPoints.map { it.pricePerUnit })
                val monthName = monthsList[ym.monthValue - 1]
                val yearStr = NumberFormatter.formatInt(ym.year, useArabicDigits, isArabic)
                MonthlyMedianPoint(
                    yearMonth = ym.toString(),
                    labelAr = "$monthName $yearStr",
                    medianPricePerUnitMinor = median,
                    sampleCount = monthPoints.size,
                )
            }

        val latestUnit = watchPoints.last().pricePerUnit
        if (series.size < 2) {
            return PriceInflationSummary(
                watchId = watchId,
                hasEnoughData = false,
                insufficientMessage = insufficientText,
                latestUnitPriceMinor = latestUnit,
                firstMonthMedianMinor = series.firstOrNull()?.medianPricePerUnitMinor,
                lastMonthMedianMinor = series.lastOrNull()?.medianPricePerUnitMinor,
                overallChangePercent = null,
                lastMonthMoMPercent = null,
                monthlySeries = series,
            )
        }

        val firstMedian = series.first().medianPricePerUnitMinor
        val lastMedian = series.last().medianPricePerUnitMinor
        val prevMedian = series[series.size - 2].medianPricePerUnitMinor

        val overallPct = if (firstMedian > 0L) {
            ((lastMedian - firstMedian).toDouble() / firstMedian.toDouble()) * 100.0
        } else null

        val momPct = if (prevMedian > 0L) {
            ((lastMedian - prevMedian).toDouble() / prevMedian.toDouble()) * 100.0
        } else null

        return PriceInflationSummary(
            watchId = watchId,
            hasEnoughData = true,
            insufficientMessage = null,
            latestUnitPriceMinor = latestUnit,
            firstMonthMedianMinor = firstMedian,
            lastMonthMedianMinor = lastMedian,
            overallChangePercent = overallPct,
            lastMonthMoMPercent = momPct,
            monthlySeries = series,
        )
    }

    fun topInflatedWatch(
        watches: List<PriceWatchEntity>,
        points: List<PricePointEntity>,
        useArabicDigits: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        isArabic: Boolean = true,
    ): TopInflatedWatchPreview? {
        return watches.mapNotNull { watch ->
            val summary = summarize(watch.id, points, useArabicDigits, zoneId, isArabic)
            val pct = summary.overallChangePercent
            if (summary.hasEnoughData && pct != null && pct > 0.0) {
                TopInflatedWatchPreview(watch = watch, overallChangePercent = pct)
            } else null
        }.maxByOrNull { it.overallChangePercent }
    }
}
