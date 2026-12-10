package com.qirshak.app.domain.parser

import com.qirshak.app.core.util.DateNormalizer
import com.qirshak.app.core.util.NumberNormalizer
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine

class TextStatementParser(
    private val smartCategorizer: SmartCategorizer = SmartCategorizer(),
    private val smsParser: SmsTransactionParser = SmsTransactionParser(),
) {

    fun parse(
        content: String,
        rules: List<CategoryRuleEntity> = emptyList(),
    ): List<ParsedTransaction> {
        val lines = content.lines().map { it.trim() }.filter { it.length >= 4 }
        if (lines.isEmpty()) return emptyList()

        val results = mutableListOf<ParsedTransaction>()

        // 1. Try SMS pattern matching first if text contains bank SMS keywords
        val smsBlocks = splitIntoSmsBlocks(content)
        if (smsBlocks.size > 1 || isSmsLike(content)) {
            for (block in smsBlocks) {
                val outcome = smsParser.parse(block)
                if (outcome is SmsParseOutcome.Parsed) {
                    val desc = outcome.merchant.ifBlank { outcome.sender.ifBlank { "عملية بنكية" } }
                    val categoryId = RuleEngine.matchCategory(desc, rules)
                        ?: smartCategorizer.suggestFromDictionary(desc, outcome.type)

                    results.add(
                        ParsedTransaction(
                            date = System.currentTimeMillis(),
                            amount = outcome.amountMinor,
                            description = desc,
                            suggestedCategory = categoryId,
                            isExpense = outcome.type == TransactionType.EXPENSE,
                            rawLine = block,
                        )
                    )
                }
            }
        }

        if (results.isNotEmpty()) return results

        // 2. Line by line flexible pattern extraction: Date + Amount + Description
        val dateRegex = Regex("""\b([0-9٠-٩]{1,4}[/\-.][0-9٠-٩]{1,2}[/\-.][0-9٠-٩]{1,4})\b""")

        for (line in lines) {
            // Find date in line
            val dateMatch = dateRegex.find(line)
            val dateMillis = dateMatch?.let { DateNormalizer.parseDate(it.value) } ?: System.currentTimeMillis()

            // Find amount in line
            val amountParsed = extractAmountFromLine(line) ?: continue
            val isExpense = if (amountParsed.isNegative) true else !isCreditText(line)

            // Extract description: remove date and amount tokens
            val desc = cleanLineDescription(line, dateMatch?.value)

            val categoryId = RuleEngine.matchCategory(desc, rules)
                ?: smartCategorizer.suggestFromDictionary(
                    desc,
                    if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME
                )

            results.add(
                ParsedTransaction(
                    date = dateMillis,
                    amount = amountParsed.amountMinor,
                    description = desc,
                    suggestedCategory = categoryId,
                    isExpense = isExpense,
                    rawLine = line,
                )
            )
        }

        return results
    }

    private fun extractAmountFromLine(line: String): com.qirshak.app.core.util.ParsedAmount? {
        val tokens = line.split("""[\s\t,;]+""".toRegex())
        for (token in tokens) {
            val parsed = NumberNormalizer.parseAmount(token)
            if (parsed != null && parsed.amountMinor in 1..100_000_000_00L) {
                return parsed
            }
        }
        return null
    }

    private fun cleanLineDescription(line: String, dateString: String?): String {
        var s = line
        if (dateString != null) {
            s = s.replace(dateString, " ")
        }
        return s.replace("""(?i)\b(EGP|LE|USD|SAR|AED|EUR|ج\.م|جنيه)\b""".toRegex(), " ")
            .replace("""[-+]?[0-9٠-٩]+(?:[.,٫٬][0-9٠-٩]+)?""".toRegex(), " ")
            .replace("""\s+""".toRegex(), " ")
            .trim()
            .ifBlank { "حركة كشف حساب" }
    }

    private fun splitIntoSmsBlocks(content: String): List<String> {
        val parts = content.split("""\n\s*\n""".toRegex()).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size > 1) return parts

        val regex = Regex("""(?m)^(?=(?:تم خصم|تم سحب|تم تحويل|تم إيداع|عزيزي العميل|CIB|NBE|QNB|BM|InstaPay|Vodafone Cash|Card ending|debited|credited))""")
        val split = content.split(regex).map { it.trim() }.filter { it.isNotEmpty() }
        return if (split.size > 1) split else listOf(content)
    }

    private fun isSmsLike(text: String): Boolean {
        val lower = text.lowercase()
        return listOf("تم خصم", "تم سحب", "debited", "credited", "instapay", "cib", "nbe", "بنك", "بطاقة").any { lower.contains(it) }
    }

    private fun isCreditText(text: String): Boolean {
        val lower = text.lowercase()
        return listOf("دائن", "إيداع", "ايداع", "وارد", "مرتب", "راتب", "تحويل وارد", "credit", "deposit", "salary", "refund", "received").any {
            lower.contains(it)
        }
    }
}
