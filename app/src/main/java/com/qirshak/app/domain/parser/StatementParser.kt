package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine
import java.io.InputStream
import java.nio.charset.Charset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StatementParser(
    private val smartCategorizer: SmartCategorizer = SmartCategorizer(),
    private val smsParser: SmsTransactionParser = SmsTransactionParser(),
) {

    private val csvParser = CsvStatementParser(smartCategorizer)
    private val textParser = TextStatementParser(smartCategorizer, smsParser)

    companion object {
        const val MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024L // 5 MB
    }

    /**
     * Reads text from an InputStream, validating the 5MB file size limit and trying UTF-8 then Windows-1256.
     */
    fun readStreamWithEncoding(inputStream: InputStream, lengthBytes: Long? = null): Result<String> {
        if (lengthBytes != null && lengthBytes > MAX_FILE_SIZE_BYTES) {
            return Result.failure(IllegalArgumentException("الملف أكبر من ٥ ميجابايت. يُرجى اختيار ملف أصغر."))
        }

        val bytes = inputStream.use { it.readBytes() }
        if (bytes.size > MAX_FILE_SIZE_BYTES) {
            return Result.failure(IllegalArgumentException("الملف أكبر من ٥ ميجابايت. يُرجى اختيار ملف أصغر."))
        }

        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("الملف فارغ."))
        }

        // Try UTF-8 first
        val utf8Decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)

        val text = runCatching {
            utf8Decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        }.getOrElse {
            // Fallback to Windows-1256 (common Arabic legacy bank encoding)
            runCatching {
                String(bytes, Charset.forName("windows-1256"))
            }.getOrDefault(String(bytes, Charsets.UTF_8))
        }

        return Result.success(text.removePrefix("\uFEFF"))
    }

    /**
     * Core parser returning List<ParsedTransaction> as specified in البند ١.
     */
    fun parseTransactions(
        rawContent: String,
        rules: List<CategoryRuleEntity> = emptyList(),
    ): List<ParsedTransaction> {
        val trimmed = rawContent.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return emptyList()

        val isDelimited = trimmed.lines().any { line ->
            val nonQuoted = line.replace("\"[^\"]*\"".toRegex(), "")
            nonQuoted.contains(",") || nonQuoted.contains("\t") || nonQuoted.contains(";") || nonQuoted.contains("|")
        }

        return if (isDelimited) {
            val fromCsv = csvParser.parse(trimmed, rules)
            if (fromCsv.isNotEmpty()) fromCsv else textParser.parse(trimmed, rules)
        } else {
            textParser.parse(trimmed, rules)
        }
    }

    /**
     * High-level parse with duplicate detection against Room DB transactions and row selection.
     */
    suspend fun parseStatement(
        rawContent: String,
        existingTransactions: List<TransactionEntity> = emptyList(),
        categoryRules: List<CategoryRuleEntity> = emptyList(),
        rulesOverride: List<MerchantRuleEntity>? = null,
    ): StatementParseResult {
        val trimmed = rawContent.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return StatementParseResult(emptyList(), 0, 0, listOf("المحتوى فارغ أو لا يحتوي على حركات."))
        }

        // Convert any legacy rulesOverride to CategoryRuleEntity if provided
        val effectiveRules = if (rulesOverride != null && rulesOverride.isNotEmpty()) {
            rulesOverride.map {
                CategoryRuleEntity(
                    id = it.id,
                    pattern = it.pattern,
                    matchType = if (it.isRegex) "REGEX" else "CONTAINS",
                    categoryId = it.categoryId,
                    createdAt = System.currentTimeMillis(),
                    hitCount = it.hits,
                )
            }
        } else {
            categoryRules
        }

        val parsedTransactions = parseTransactions(trimmed, effectiveRules)

        if (parsedTransactions.isEmpty()) {
            return StatementParseResult(
                emptyList(),
                0,
                0,
                listOf("لم يتم العثور على أي حركات صالحة. تأكد من أن الملف أو النص يحتوي على مبالغ وتواريخ.")
            )
        }

        // Duplicate detection: match same date (calendar day), same amount, and same description (clean spaces/lowercase)
        val existingFingerprints = existingTransactions.map {
            computeFingerprint(it.timestamp, it.amount, it.merchant)
        }.toMutableSet()

        val finalRows = mutableListOf<ParsedStatementRow>()
        var duplicatesCount = 0

        parsedTransactions.forEachIndexed { idx, tx ->
            val fp = computeFingerprint(tx.date, tx.amount, tx.description)
            val isDup = existingFingerprints.contains(fp)

            if (isDup) {
                duplicatesCount++
                finalRows.add(tx.toParsedStatementRow(idx + 1, isDuplicate = true))
            } else {
                existingFingerprints.add(fp)
                finalRows.add(tx.toParsedStatementRow(idx + 1, isDuplicate = false))
            }
        }

        return StatementParseResult(
            rows = finalRows,
            totalCount = finalRows.size,
            duplicateCount = duplicatesCount,
            errors = emptyList(),
        )
    }

    fun parseFlexibleDate(raw: String): Long? = com.qirshak.app.core.util.DateNormalizer.parseDate(raw)

    private fun computeFingerprint(timestamp: Long, amountMinor: Long, merchant: String): String {
        val date = Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val normMerchant = RuleEngine.normalizeArabic(merchant)
        return "$date|$amountMinor|$normMerchant"
    }
}
