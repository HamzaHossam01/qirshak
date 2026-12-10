package com.qirshak.app.domain.unitprice

/**
 * One line read off a receipt photo. Every field is nullable on purpose: the
 * OCR bridge only ever prefills, so anything the parser cannot read with
 * confidence stays null and the screen leaves that field blank for the user.
 */
data class ReceiptLineItem(
    val name: String?,
    val quantity: Double?,
    val lineTotalMinor: Long?,
    val unitHint: String? = null,
)

object ReceiptLineItemParser {

    /** Words that tell us a number is a quantity rather than a price. */
    private val unitWords = listOf(
        "كجم", "كيلوجرام", "كيلو", "جم", "جرام", "لتر", "مللي", "مل", "قطعة", "قطع", "عدد", "علبة", "كرتونة",
        "kg", "kgs", "g", "gr", "gram", "grams", "l", "lt", "ltr", "liter", "litre", "ml", "pcs", "pc", "piece", "pieces",
    )

    /** Whole-line markers: totals, tax, payment noise. */
    private val skipLineWords = listOf(
        "total", "subtotal", "sub total", "vat", "tax", "cash", "change", "discount", "invoice", "receipt",
        "date", "time", "tel", "phone", "cashier", "thank", "welcome", "card", "visa", "master",
        "الإجمالي", "الاجمالي", "المجموع", "الصافي", "ضريبة", "خصم", "كاش", "باقي", "الباقي",
        "فاتورة", "تاريخ", "وقت", "شكرا", "شكراً", "كارت", "فيزا", "الدفع",
    )

    private val numberRegex = Regex("""\d[\d,]*(?:\.\d{1,2})?""")
    private val currencyNoise = Regex("""(?i)(?<![\p{L}])(ج\.?\s?م|جنيه|egp|le)(?![\p{L}])""")
    private val letterRegex = Regex("""[\p{L}]""")

    fun parse(rawText: String): List<ReceiptLineItem> {
        if (rawText.isBlank()) return emptyList()
        val items = mutableListOf<ReceiptLineItem>()
        rawText.lines().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            val lower = line.lowercase()
            if (skipLineWords.any { containsToken(lower, it) }) return@forEach

            val numbers = numberRegex.findAll(line).map { it.value }.toList()
            if (numbers.isEmpty()) return@forEach

            val totalRaw = numbers.last()
            val totalMinor = parseMinor(totalRaw) ?: return@forEach
            if (totalMinor <= 0L) return@forEach

            val unitHint = unitWords.firstOrNull { containsToken(lower, it) }
            val quantity = if (unitHint != null && numbers.size >= 2) {
                numbers.first().replace(",", "").toDoubleOrNull()
            } else {
                null
            }

            val name = cleanName(line, numbers, unitHint)
            if (name == null && quantity == null) return@forEach

            items += ReceiptLineItem(
                name = name,
                quantity = quantity,
                lineTotalMinor = totalMinor,
                unitHint = unitHint,
            )
        }
        return items
    }

    /** Short latin tokens like "g" or "l" only count as whole words, never inside a name. */
    private fun containsToken(lowerLine: String, token: String): Boolean {
        val t = token.lowercase()
        return if (t.length <= 3 && t.all { it.code < 128 }) {
            Regex("(?<![a-z])${Regex.escape(t)}(?![a-z])").containsMatchIn(lowerLine)
        } else {
            lowerLine.contains(t)
        }
    }

    private fun cleanName(line: String, numbers: List<String>, unitHint: String?): String? {
        var text = line
        numbers.forEach { text = text.replace(it, " ") }
        currencyNoise.replace(text, " ").let { text = it }
        if (unitHint != null) {
            Regex(Regex.escape(unitHint), RegexOption.IGNORE_CASE).replace(text, " ").let { text = it }
        }
        text = text.replace(Regex("""[^\p{L}\s]"""), " ")
        text = text.replace(Regex("""\s+"""), " ").trim()
        val letters = letterRegex.findAll(text).count()
        return if (letters >= 2) text else null
    }

    private fun parseMinor(raw: String): Long? {
        val cleaned = raw.replace(",", "")
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 10_000_000.0) return null
        return Math.round(value * 100.0)
    }
}
