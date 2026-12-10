package com.qirshak.app.domain.parser

import com.qirshak.app.core.util.DateNormalizer
import com.qirshak.app.core.util.NumberNormalizer
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine

class CsvStatementParser(
    private val smartCategorizer: SmartCategorizer = SmartCategorizer(),
) {

    fun parse(
        content: String,
        rules: List<CategoryRuleEntity> = emptyList(),
    ): List<ParsedTransaction> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val delimiter = detectDelimiter(lines.take(5))
        val headerTokens = parseCsvLine(lines.first(), delimiter).map { it.trim().lowercase() }

        var colDate = findHeaderIndex(headerTokens, listOf("تاريخ", "التاريخ", "date", "trans date", "posting date", "transaction date", "وقت"))
        var colDesc = findHeaderIndex(headerTokens, listOf("بيان", "البيان", "الوصف", "وصف", "التاجر", "الجهة", "تفاصيل", "description", "details", "merchant", "narrative", "particulars", "remarks", "party"))
        var colDebit = findHeaderIndex(headerTokens, listOf("مدين", "منصرف", "سحب", "خصم", "debit", "withdrawal", "out", "dr"))
        var colCredit = findHeaderIndex(headerTokens, listOf("دائن", "وارد", "إيداع", "ايداع", "credit", "deposit", "in", "cr"))
        var colAmount = findHeaderIndex(headerTokens, listOf("مبلغ", "المبلغ", "amount", "value", "قيمة", "total"))

        val hasRecognizedHeaders = colDate >= 0 || colAmount >= 0 || colDebit >= 0 || colCredit >= 0
        val dataLines = if (hasRecognizedHeaders) lines.drop(1) else lines

        // If no headers, infer columns from first data line
        if (!hasRecognizedHeaders && lines.isNotEmpty()) {
            val sample = parseCsvLine(lines.first(), delimiter)
            sample.forEachIndexed { idx, col ->
                val trimmedCol = col.trim()
                if (colDate < 0 && DateNormalizer.parseDate(trimmedCol) != null) {
                    colDate = idx
                } else if (colAmount < 0 && NumberNormalizer.parseAmount(trimmedCol) != null) {
                    colAmount = idx
                } else if (colDesc < 0 && trimmedCol.length >= 2 && NumberNormalizer.parseAmount(trimmedCol) == null && DateNormalizer.parseDate(trimmedCol) == null) {
                    colDesc = idx
                }
            }
        }

        val results = mutableListOf<ParsedTransaction>()

        for (line in dataLines) {
            val cols = parseCsvLine(line, delimiter)
            if (cols.isEmpty() || cols.all { it.isBlank() }) continue

            var amountMinor: Long? = null
            var isExpense = true

            // 1. Separate Debit & Credit columns
            if (colDebit >= 0 && colDebit < cols.size && colCredit >= 0 && colCredit < cols.size) {
                val debitParsed = NumberNormalizer.parseAmount(cols[colDebit])
                val creditParsed = NumberNormalizer.parseAmount(cols[colCredit])

                if (debitParsed != null && debitParsed.amountMinor > 0L) {
                    amountMinor = debitParsed.amountMinor
                    isExpense = true
                } else if (creditParsed != null && creditParsed.amountMinor > 0L) {
                    amountMinor = creditParsed.amountMinor
                    isExpense = false
                }
            }

            // 2. Single Amount column
            if (amountMinor == null && colAmount >= 0 && colAmount < cols.size) {
                val amtParsed = NumberNormalizer.parseAmount(cols[colAmount])
                if (amtParsed != null && amtParsed.amountMinor > 0L) {
                    amountMinor = amtParsed.amountMinor
                    isExpense = if (amtParsed.isNegative) {
                        true
                    } else if (cols[colAmount].trim().startsWith("+")) {
                        false
                    } else {
                        !isCreditText(cols.joinToString(" "))
                    }
                }
            }

            // 3. Fallback across all columns
            if (amountMinor == null) {
                for ((idx, col) in cols.withIndex()) {
                    if (idx == colDate) continue
                    val candidate = NumberNormalizer.parseAmount(col)
                    if (candidate != null && candidate.amountMinor in 1..100_000_000_00L) {
                        amountMinor = candidate.amountMinor
                        isExpense = if (candidate.isNegative) true else !isCreditText(line)
                        break
                    }
                }
            }

            if (amountMinor == null || amountMinor <= 0L) continue

            val rawDate = if (colDate >= 0 && colDate < cols.size) cols[colDate] else ""
            val dateMillis = DateNormalizer.parseDate(rawDate) ?: System.currentTimeMillis()

            val rawDesc = if (colDesc >= 0 && colDesc < cols.size) {
                cols[colDesc].trim()
            } else {
                cols.filterIndexed { i, _ -> i != colDate && i != colAmount && i != colDebit && i != colCredit }
                    .joinToString(" ")
                    .trim()
            }
            val cleanDesc = cleanDescription(rawDesc.ifBlank { "حركة كشف حساب" })

            val categoryId = RuleEngine.matchCategory(cleanDesc, rules)
                ?: smartCategorizer.suggestFromDictionary(
                    cleanDesc,
                    if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME
                )

            results.add(
                ParsedTransaction(
                    date = dateMillis,
                    amount = amountMinor,
                    description = cleanDesc,
                    suggestedCategory = categoryId,
                    isExpense = isExpense,
                    rawLine = line,
                )
            )
        }

        return results
    }

    private fun detectDelimiter(sampleLines: List<String>): Char {
        val counts = mutableMapOf(',' to 0, '\t' to 0, ';' to 0, '|' to 0)
        for (line in sampleLines) {
            val clean = line.replace("\"[^\"]*\"".toRegex(), "")
            for (ch in counts.keys) {
                counts[ch] = (counts[ch] ?: 0) + clean.count { it == ch }
            }
        }
        return counts.maxByOrNull { it.value }?.key ?: ','
    }

    private fun findHeaderIndex(headers: List<String>, targets: List<String>): Int {
        for (target in targets) {
            val idx = headers.indexOfFirst { it.contains(target) }
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    tokens.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        tokens.add(sb.toString().trim())
        return tokens
    }

    private fun isCreditText(text: String): Boolean {
        val lower = text.lowercase()
        return listOf("دائن", "إيداع", "ايداع", "وارد", "مرتب", "راتب", "تحويل وارد", "credit", "deposit", "salary", "refund", "received").any {
            lower.contains(it)
        }
    }

    private fun cleanDescription(raw: String): String {
        return raw.replace("""[,\t;"]""".toRegex(), " ")
            .replace("""\b\d{1,4}[/\-.]\d{1,2}[/\-.]\d{1,4}\b""".toRegex(), "")
            .replace("""\b\d+(?:[.,]\d+)?\b""".toRegex(), "")
            .replace("""(?i)\b(EGP|LE|USD|SAR|AED|EUR|ج\.م|جنيه)\b""".toRegex(), "")
            .replace("""\s+""".toRegex(), " ")
            .trim()
            .ifBlank { raw.trim().ifBlank { "حركة كشف حساب" } }
    }
}
