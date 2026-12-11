package com.qirshak.app.domain.receipt

import kotlin.math.roundToLong

/**
 * One line the user typed on a receipt: name, optional quantity, and the price
 * of the whole line. Prices stay as the raw text the user typed until it parses,
 * so a half-typed "12." never wipes what they wrote.
 */
data class ReceiptItemDraft(
    val name: String = "",
    val quantityText: String = "",
    val priceText: String = "",
)

/** A line that is ready to be stored. */
data class TransactionItemInput(
    val name: String,
    val quantity: Double?,
    val lineTotalMinor: Long,
    val unitHint: String? = null,
)

/**
 * Pure helpers for the receipt line editor. The screen keeps the drafts; this
 * object answers the only three questions it needs: what does a price mean, what
 * do the lines add up to, and how far is that from the transaction total.
 */
object ReceiptItemsCalculator {

    /** Parses a typed price into minor units. Accepts "12", "12.5", "12,50". */
    fun parsePriceMinor(text: String): Long? {
        val cleaned = text.trim().replace(" ", "").replace("\u00A0", "").replace(",", ".")
        if (cleaned.isEmpty()) return null
        if (cleaned.count { it == '.' } > 1) return null
        if (cleaned.any { !it.isDigit() && it != '.' }) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0.0) return null
        return (value * 100).roundToLong()
    }

    /** Parses a typed quantity. Blank or unparsable means "no quantity". */
    fun parseQuantity(text: String): Double? {
        val cleaned = text.trim().replace(" ", "").replace(",", ".")
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0) value else null
    }

    /** True when the line has enough in it to be stored. */
    fun isComplete(draft: ReceiptItemDraft): Boolean =
        draft.name.isNotBlank() && (parsePriceMinor(draft.priceText) ?: 0L) > 0L

    /** Sum of every line that parses. Lines with no price contribute nothing. */
    fun sumMinor(drafts: List<ReceiptItemDraft>): Long =
        drafts.sumOf { parsePriceMinor(it.priceText) ?: 0L }

    /**
     * How far the lines are from the typed total. Positive means the lines add up
     * to more than the total, negative means there is an amount still unaccounted for.
     */
    fun differenceMinor(sumMinor: Long, totalMinor: Long): Long = sumMinor - totalMinor

    /** Drops empty rows and turns the rest into storable lines, in order. */
    fun toInputs(drafts: List<ReceiptItemDraft>): List<TransactionItemInput> =
        drafts.mapNotNull { draft ->
            val price = parsePriceMinor(draft.priceText) ?: return@mapNotNull null
            if (price <= 0L) return@mapNotNull null
            TransactionItemInput(
                name = draft.name.trim(),
                quantity = parseQuantity(draft.quantityText),
                lineTotalMinor = price,
            )
        }

    /** Builds editable drafts back from stored lines, for the edit screen. */
    fun toDrafts(inputs: List<TransactionItemInput>): List<ReceiptItemDraft> =
        inputs.map { input ->
            ReceiptItemDraft(
                name = input.name,
                quantityText = input.quantity?.let { formatQuantity(it) } ?: "",
                priceText = formatMinor(input.lineTotalMinor),
            )
        }

    fun formatMinor(minor: Long): String {
        val whole = minor / 100
        val cents = (minor % 100).toInt()
        return if (cents == 0) whole.toString() else String.format(java.util.Locale.US, "%d.%02d", whole, cents)
    }

    private fun formatQuantity(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}
