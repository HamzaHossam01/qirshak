package com.qirshak.app.domain.parser

import com.qirshak.app.core.util.DateNormalizer
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ReceiptParseResult(
    val amountMinor: Long?,
    val merchant: String,
    val dateMillis: Long?,
    val suggestedCategoryId: Long,
    val confidence: Float,
    val rawText: String,
)

class ReceiptOcrParser(
    private val categorizer: SmartCategorizer = SmartCategorizer(),
) {

    private val totalKeywords = listOf(
        "grand total", "total due", "amount due", "net total", "net amount",
        "total", "amount", "sum", "subtotal", "to pay",
        "الإجمالي", "الاجمالي", "المجموع", "الصافي", "المطلوب"
    )

    private val ignoreMerchantLines = listOf(
        "tax invoice", "invoice", "receipt", "welcome", "vat", "cashier", "tel",
        "phone", "date", "time", "qty", "item", "price", "فاتورة", "ضريبية", "مرحبا"
    )

    private val numberRegex = Regex("""([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)""")
    private val dateRegex = Regex("""(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{4}[/\-.]\d{1,2}[/\-.]\d{1,2})""")
    private val timeRegex = Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b""")
    private val namedMonthDateRegex = Regex("""(\d{1,2}\s+[A-Za-z\u0600-\u06FF]+\s+\d{2,4})""")

    fun parse(
        rawText: String,
        rules: List<CategoryRuleEntity> = emptyList(),
    ): ReceiptParseResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val merchant = extractMerchant(lines)
        val dateMillis = extractDate(rawText)
        val (amountMinor, foundNearKeyword) = extractTotalAmount(lines)
        val suggestedCategoryId = RuleEngine.matchCategory(merchant, rules)
            ?: RuleEngine.matchCategory(rawText, rules)
            ?: categorizer.suggestFromDictionary("$merchant $rawText", TransactionType.EXPENSE)

        var confidence = 0.4f
        if (amountMinor != null && amountMinor > 0L) confidence += 0.25f
        if (foundNearKeyword) confidence += 0.25f
        if (merchant.isNotBlank()) confidence += 0.10f

        return ReceiptParseResult(
            amountMinor = amountMinor,
            merchant = merchant.ifBlank { "فاتورة" },
            dateMillis = dateMillis,
            suggestedCategoryId = suggestedCategoryId,
            confidence = confidence.coerceIn(0f, 1f),
            rawText = rawText,
        )
    }

    private fun extractMerchant(lines: List<String>): String {
        for (line in lines.take(5)) {
            val lower = line.lowercase()
            val digitsCount = line.count { it.isDigit() }
            if (digitsCount > line.length / 2) continue
            if (ignoreMerchantLines.any { lower == it || lower.startsWith("$it:") }) continue
            if (line.length >= 3) return line.take(50)
        }
        return ""
    }

    private fun extractTotalAmount(lines: List<String>): Pair<Long?, Boolean> {
        val keywordCandidates = mutableListOf<Long>()
        val allCandidates = mutableListOf<Long>()

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase()
            val hasTotalWord = totalKeywords.any { lower.contains(it) } && !lower.contains("subtotal")

            val numsOnLine = extractNumbersFromLine(line)
            allCandidates.addAll(numsOnLine)

            if (hasTotalWord) {
                if (numsOnLine.isNotEmpty()) {
                    keywordCandidates.addAll(numsOnLine)
                } else if (i + 1 < lines.size) {
                    keywordCandidates.addAll(extractNumbersFromLine(lines[i + 1]))
                }
            }
        }

        val bestKeyword = keywordCandidates.maxOrNull()
        if (bestKeyword != null) return bestKeyword to true

        // Fallback to largest reasonable monetary number (< 10,000,000 EGP)
        val fallback = allCandidates.filter { it in 100L..1_000_000_000L }.maxOrNull()
        return fallback to false
    }

    private fun extractNumbersFromLine(line: String): List<Long> {
        val normalized = NumberFormatter.normalizeToLatinDigits(line)
        // Strip dates and times before scanning for amounts so dates with dots/slashes don't pollute totals
        val stripped = dateRegex.replace(normalized, " ")
            .let { timeRegex.replace(it, " ") }
        return numberRegex.findAll(stripped).mapNotNull { match ->
            val raw = match.groupValues[1]
            // Avoid long integer barcodes/tax registration numbers (> 6 digits without decimal/comma)
            if (!raw.contains('.') && !raw.contains(',') && raw.length > 6) return@mapNotNull null
            NumberFormatter.parseAmountToMinor(raw)?.takeIf { it >= 100L }
        }.toList()
    }

    private fun extractDate(rawText: String): Long? {
        val normalized = NumberFormatter.normalizeToLatinDigits(rawText)
        val match = dateRegex.find(normalized)
        if (match != null) {
            DateNormalizer.parseDate(match.groupValues[1])?.let { return it }
            val token = match.groupValues[1].replace('-', '/').replace('.', '/')
            val formatters = listOf(
                DateTimeFormatter.ofPattern("d/M/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yy"),
                DateTimeFormatter.ofPattern("yyyy/M/d"),
            )
            for (fmt in formatters) {
                val date = runCatching { LocalDate.parse(token, fmt) }.getOrNull()
                if (date != null && date.year in 2018..2035) {
                    return date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            }
        }
        val namedMatch = namedMonthDateRegex.find(normalized)
        if (namedMatch != null) {
            DateNormalizer.parseDate(namedMatch.groupValues[1])?.let { return it }
        }
        return null
    }
}
