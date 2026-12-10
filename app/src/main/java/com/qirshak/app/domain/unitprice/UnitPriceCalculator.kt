package com.qirshak.app.domain.unitprice

import kotlin.math.abs

/** Unit of measure used when comparing prices. Weight and volume normalise to kg and litre. */
enum class ItemUnit {
    KG, GRAM, LITRE, ML, PIECE;

    /** Quantity converted to the comparison base: kg for weight, litre for volume, piece for count. */
    fun toBase(quantity: Double): Double = when (this) {
        KG, LITRE, PIECE -> quantity
        GRAM, ML -> quantity / 1000.0
    }

    val isWeightOrVolume: Boolean get() = this != PIECE
}

enum class PriceDirection { UP, DOWN, SAME, FIRST_TIME }

data class PricePoint(
    val unitPriceMinor: Long,
    val recordedAt: Long,
)

data class PriceComparison(
    val direction: PriceDirection,
    val previousUnitPriceMinor: Long?,
    val currentUnitPriceMinor: Long,
    /** Absolute percentage change against the previous purchase, 0 when there is none. */
    val changePercent: Double,
)

object UnitPriceCalculator {

    /**
     * Price for one base unit (one kilo, one litre, or one piece).
     * Returns 0 when the quantity is not usable, so callers can hide the row instead of dividing by zero.
     */
    fun unitPriceMinor(totalMinor: Long, quantity: Double, unit: ItemUnit): Long {
        val base = unit.toBase(quantity)
        if (totalMinor <= 0L || base <= 0.0) return 0L
        return Math.round(totalMinor / base)
    }

    /**
     * Compares the newest purchase with the one before it. Points are expected newest first.
     */
    fun compare(pointsNewestFirst: List<PricePoint>): PriceComparison? {
        val current = pointsNewestFirst.firstOrNull() ?: return null
        val previous = pointsNewestFirst.getOrNull(1)
        if (previous == null || previous.unitPriceMinor <= 0L) {
            return PriceComparison(
                direction = PriceDirection.FIRST_TIME,
                previousUnitPriceMinor = null,
                currentUnitPriceMinor = current.unitPriceMinor,
                changePercent = 0.0,
            )
        }
        val diff = current.unitPriceMinor - previous.unitPriceMinor
        val percent = diff.toDouble() / previous.unitPriceMinor.toDouble() * 100.0
        val direction = when {
            diff > 0L -> PriceDirection.UP
            diff < 0L -> PriceDirection.DOWN
            else -> PriceDirection.SAME
        }
        return PriceComparison(
            direction = direction,
            previousUnitPriceMinor = previous.unitPriceMinor,
            currentUnitPriceMinor = current.unitPriceMinor,
            changePercent = abs(percent),
        )
    }

    /** Normalises a typed item name so "لبن جهينة" and " لبن  جهينة " compare as the same item. */
    fun itemKey(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
}
