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
        // column headers and receipt furniture that would otherwise read as an item
        "الصنف", "الاصناف", "الأصناف", "الكمية", "السعر", "الاجمالي", "الرقم الضريبي",
        "رقم الفاتورة", "كاشير", "العنوان", "موبايل", "فودافون", "انستاباي", "instapay",
        "qty", "price", "amount", "item", "items", "subtotal", "balance", "paid",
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

            val matches = numberRegex.findAll(line).toList()
            val numbers = matches.map { it.value }
            if (numbers.isEmpty()) return@forEach

            val unitHint = unitWords.firstOrNull { containsToken(lower, it) }
            val unitIndex = unitHint?.let { unitPosition(line, it) } ?: -1

            // The number sitting right before a unit is the quantity; the price is
            // whatever is left, and among those the money-shaped one wins.
            val quantityMatch = if (unitIndex >= 0) {
                matches.lastOrNull { it.range.last < unitIndex }
            } else {
                null
            }
            val priceCandidates = matches.filter { it !== quantityMatch }.map { it.value }
            val moneyLike = priceCandidates.filter { it.contains('.') || it.contains(',') }
            val totalRaw = moneyLike.lastOrNull() ?: priceCandidates.lastOrNull() ?: numbers.last()
            val totalMinor = parseMinor(totalRaw) ?: return@forEach
            if (totalMinor <= 0L) return@forEach

            val quantity = if (quantityMatch != null && priceCandidates.isNotEmpty()) {
                quantityMatch.value.replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 }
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

    /** Where the unit word starts, using whole-word matching for short latin tokens. */
    private fun unitPosition(line: String, unitHint: String): Int {
        val lower = line.lowercase()
        val token = unitHint.lowercase()
        return if (token.length <= 3 && token.all { it.code < 128 }) {
            Regex("(?<![a-z])${Regex.escape(token)}(?![a-z])").find(lower)?.range?.first ?: -1
        } else {
            lower.indexOf(token)
        }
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
