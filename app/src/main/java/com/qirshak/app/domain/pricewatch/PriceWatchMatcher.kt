package com.qirshak.app.domain.pricewatch

import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine

/**
 * Pure Kotlin matcher linking expense transactions to PriceWatch items via Arabic-normalized keywords.
 */
object PriceWatchMatcher {

    fun parseKeywords(rawKeywords: String, fallbackName: String): List<String> {
        val parsed = rawKeywords
            .split(',', '،', '\n', ';')
            .map { RuleEngine.normalizeArabic(it) }
            .filter { it.isNotEmpty() }
            .distinct()
        if (parsed.isNotEmpty()) return parsed
        val normalizedFallback = RuleEngine.normalizeArabic(fallbackName)
        return if (normalizedFallback.isNotEmpty()) listOf(normalizedFallback) else emptyList()
    }

    fun matchesTransaction(
        watch: PriceWatchEntity,
        tx: TransactionEntity,
    ): Boolean {
        if (tx.type != TransactionType.EXPENSE) return false
        if (watch.categoryId != null && tx.categoryId != watch.categoryId) return false
        val keywords = parseKeywords(watch.keywords, watch.name)
        if (keywords.isEmpty()) return false
        val haystack = RuleEngine.normalizeArabic(
            "${tx.merchant} ${tx.note} ${tx.rawText.orEmpty()}",
        )
        if (haystack.isEmpty()) return false
        return keywords.any { kw -> haystack.contains(kw) }
    }

    fun findMatchingWatches(
        watches: List<PriceWatchEntity>,
        tx: TransactionEntity,
        existingPoints: List<PricePointEntity>,
    ): List<PriceWatchEntity> {
        if (tx.type != TransactionType.EXPENSE) return emptyList()
        return watches.filter { watch ->
            val alreadyLinked = tx.id > 0L && existingPoints.any {
                it.watchId == watch.id && it.transactionId == tx.id
            }
            !alreadyLinked && matchesTransaction(watch, tx)
        }
    }

    fun findHistoricalMatches(
        watch: PriceWatchEntity,
        transactions: List<TransactionEntity>,
        existingPoints: List<PricePointEntity>,
    ): List<TransactionEntity> {
        val linkedTxIds = existingPoints
            .filter { it.watchId == watch.id && it.transactionId != null }
            .mapNotNull { it.transactionId }
            .toSet()
        return transactions
            .filter { tx ->
                tx.id > 0L && tx.id !in linkedTxIds && matchesTransaction(watch, tx)
            }
            .sortedByDescending { it.timestamp }
    }
}
