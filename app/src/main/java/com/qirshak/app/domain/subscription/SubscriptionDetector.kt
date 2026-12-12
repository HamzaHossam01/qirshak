// /app/src/main/java/com/example/domain/subscription/SubscriptionDetector.kt
package com.qirshak.app.domain.subscription

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToLong

enum class SubscriptionCadence(val labelAr: String, val nominalDays: Int) {
    WEEKLY("أسبوعي", 7),
    MONTHLY("شهري", 30),
    QUARTERLY("ربع سنوي", 90),
    YEARLY("سنوي", 365),
    ;

    companion object {
        fun fromString(value: String): SubscriptionCadence =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MONTHLY
    }
}

enum class SubscriptionStatus(val labelAr: String) {
    SUGGESTED("مقترح"),
    CONFIRMED("مؤكد"),
    DISMISSED("متجاهل"),
    ;

    companion object {
        fun fromString(value: String): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SUGGESTED
    }
}

data class DetectedSubscription(
    val merchantKey: String,
    val displayName: String,
    val amountMinor: Long,
    val cadence: SubscriptionCadence,
    val lastChargeDateEpochDay: Long,
    val nextExpectedDateEpochDay: Long,
    val confidence: Double,
    val transactionIds: List<Long>,
    val intervals: List<Int>,
)

data class SubscriptionTotals(
    val monthlyTotalMinor: Long,
    val annualTotalMinor: Long,
    val count: Int,
)

object SubscriptionDetector {

    private val EXCLUDED_KEYWORDS = listOf(
        "سحب", "atm", "تحويل", "راتب", "ايداع", "إيداع",
        "transfer", "withdraw", "deposit", "salary", "payroll",
    )

    fun normalizeMerchant(raw: String): String {
        var text = raw.trim()
        if (text.isEmpty()) return ""

        // Strip dates (e.g. 2026/05/12, 12-05-2026)
        text = text.replace("\\b\\d{1,4}[/\\-.]\\d{1,2}[/\\-.]\\d{1,4}\\b".toRegex(), " ")

        // Strip reference numbers or card markers (e.g. #12345, *1234, 4+ digits)
        text = text.replace("#\\d+".toRegex(), " ")
        text = text.replace("[*•xX]{2,}\\d{2,4}".toRegex(), " ")
        text = text.replace("\\b\\d{4,}\\b".toRegex(), " ")

        // Strip common domain suffixes (e.g. spotify.com, netflix.eg)
        text = text.replace("\\.(com|net|org|eg|co|app|io)\\b".toRegex(RegexOption.IGNORE_CASE), " ")

        // Remove Arabic tashkeel & tatweel
        text = text.replace("[\u064B-\u065F\u0670\u0640]".toRegex(), "")

        // Unify Arabic letters
        text = text.replace("[أإآٱ]".toRegex(), "ا")
        text = text.replace("[ى]".toRegex(), "ي")
        text = text.replace("[ة]".toRegex(), "ه")

        // Lowercase Latin
        text = text.lowercase()

        // Replace non-word / non-arabic characters with spaces
        text = text.replace("[^a-z0-9\u0621-\u064A]".toRegex(), " ")

        // Collapse multiple spaces
        return text.replace("\\s+".toRegex(), " ").trim()
    }

    fun isExcluded(merchantKey: String): Boolean {
        val lower = merchantKey.lowercase()
        return EXCLUDED_KEYWORDS.any { lower.contains(it) }
    }

    fun calculateNextExpectedDate(lastChargeDateEpochDay: Long, cadence: SubscriptionCadence): Long {
        val lastLocal = LocalDate.ofEpochDay(lastChargeDateEpochDay)
        return when (cadence) {
            SubscriptionCadence.WEEKLY -> lastLocal.plusWeeks(1).toEpochDay()
            SubscriptionCadence.MONTHLY -> lastLocal.plusMonths(1).toEpochDay()
            SubscriptionCadence.QUARTERLY -> lastLocal.plusMonths(3).toEpochDay()
            SubscriptionCadence.YEARLY -> lastLocal.plusYears(1).toEpochDay()
        }
    }

    fun areSimilarMerchantKeys(keyA: String, keyB: String): Boolean {
        if (keyA == keyB) return true
        val a = keyA.trim()
        val b = keyB.trim()
        if (a.length < 4 || b.length < 4) return false
        val shorter = if (a.length <= b.length) a else b
        val longer = if (a.length <= b.length) b else a
        if (longer.startsWith("$shorter ") || longer.contains(" $shorter ") || longer.endsWith(" $shorter")) {
            return true
        }
        return shorter.length >= 5 && longer.startsWith(shorter)
    }

    fun detect(
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        rates: Map<String, Double> = emptyMap(),
        maxLookbackMonths: Long = 12,
        referenceDate: LocalDate = LocalDate.now(),
    ): List<DetectedSubscription> {
        val cutoffDay = referenceDate.minusMonths(maxLookbackMonths).toEpochDay()
        val expenses = transactions.filter { tx ->
            tx.type == TransactionType.EXPENSE && tx.amount > 0L
        }

        val grouped = LinkedHashMap<String, MutableList<Pair<TransactionEntity, Long>>>()
        for (tx in expenses) {
            val epochDay = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate().toEpochDay()
            if (epochDay < cutoffDay) continue
            val key = normalizeMerchant(tx.merchant)
            if (key.length < 2 || isExcluded(key)) continue
            val txAmount = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
            val compatibleBucketKey = grouped.entries.firstOrNull { (existingKey, bucketItems) ->
                if (!areSimilarMerchantKeys(existingKey, key)) return@firstOrNull false
                val bucketMedian = medianOf(bucketItems.map { CurrencyConverter.toEgpMinor(it.first.amount, it.first.currency, rates) })
                areAmountsClose(txAmount, bucketMedian)
            }?.key
            val targetKey = compatibleBucketKey ?: key
            grouped.getOrPut(targetKey) { mutableListOf() }.add(tx to epochDay)
        }

        // Canonicalize merged keys to the shortest common key
        val mergedGroups = LinkedHashMap<String, MutableList<Pair<TransactionEntity, Long>>>()
        for ((k, items) in grouped) {
            val existingSimilar = mergedGroups.entries.firstOrNull { (mk, mItems) ->
                if (!areSimilarMerchantKeys(mk, k)) return@firstOrNull false
                val mMedian = medianOf(mItems.map { CurrencyConverter.toEgpMinor(it.first.amount, it.first.currency, rates) })
                val kMedian = medianOf(items.map { CurrencyConverter.toEgpMinor(it.first.amount, it.first.currency, rates) })
                areAmountsClose(kMedian, mMedian)
            }
            if (existingSimilar != null) {
                val canonical = if (k.length < existingSimilar.key.length) k else existingSimilar.key
                if (canonical != existingSimilar.key) {
                    val prev = mergedGroups.remove(existingSimilar.key).orEmpty()
                    mergedGroups[canonical] = (prev + items).toMutableList()
                } else {
                    existingSimilar.value.addAll(items)
                }
            } else {
                mergedGroups[k] = items
            }
        }

        val results = mutableListOf<DetectedSubscription>()

        for ((key, items) in mergedGroups) {
            // Require at least 3 recurring charges before suggesting a subscription
            if (items.size < 3) continue
            val sorted = items.sortedBy { it.second }
            val dates = sorted.map { it.second }
            val amounts = sorted.map { (tx, _) ->
                CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
            }

            val medianAmount = medianOf(amounts)
            if (medianAmount <= 0L) continue

            // Exclude if any amount differs by > 20%
            val exceedsLimit = amounts.any { amt ->
                val diff = abs(amt - medianAmount)
                diff.toDouble() / medianAmount.toDouble() > 0.20
            }
            if (exceedsLimit) continue

            // Check if amounts are close (<= 10% or <= 500 minor units / 5 EGP)
            val allClose = amounts.all { amt -> areAmountsClose(amt, medianAmount) }
            if (!allClose) continue

            val intervals = mutableListOf<Int>()
            for (i in 1 until dates.size) {
                intervals.add((dates[i] - dates[i - 1]).toInt())
            }
            if (intervals.isEmpty()) continue

            val medianInterval = medianOfInts(intervals)
            val cadence = matchCadence(medianInterval, intervals) ?: continue

            val minInterval = intervals.minOrNull() ?: medianInterval
            val maxInterval = intervals.maxOrNull() ?: medianInterval
            val isIrregular = (maxInterval - minInterval) >= 3

            var conf = when {
                amounts.size >= 4 && amounts.all { it == medianAmount } -> 0.9
                amounts.size >= 4 -> 0.85
                amounts.size == 3 -> 0.7
                else -> 0.5
            }
            if (isIrregular) {
                conf -= 0.1
            }
            conf = conf.coerceIn(0.1, 1.0)

            val lastDate = dates.last()
            val nextExpected = calculateNextExpectedDate(lastDate, cadence)

            // Display name: pick the raw merchant string that appears most frequently
            val displayName = sorted.map { it.first.merchant.trim() }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: key

            results.add(
                DetectedSubscription(
                    merchantKey = key,
                    displayName = displayName,
                    amountMinor = medianAmount,
                    cadence = cadence,
                    lastChargeDateEpochDay = lastDate,
                    nextExpectedDateEpochDay = nextExpected,
                    confidence = (conf * 100).roundToLong() / 100.0,
                    transactionIds = sorted.map { it.first.id },
                    intervals = intervals,
                ),
            )
        }

        return results.sortedByDescending { it.confidence }
    }

    private fun areAmountsClose(amount: Long, referenceMedian: Long): Boolean {
        if (referenceMedian <= 0L || amount <= 0L) return false
        val diff = abs(amount - referenceMedian)
        return diff <= 500L || (diff.toDouble() / referenceMedian.toDouble() <= 0.10)
    }

    private fun matchCadence(medianInterval: Int, intervals: List<Int>): SubscriptionCadence? {
        val candidate = when (medianInterval) {
            in 6..8 -> SubscriptionCadence.WEEKLY
            in 26..35 -> SubscriptionCadence.MONTHLY
            in 80..100 -> SubscriptionCadence.QUARTERLY
            in 350..380 -> SubscriptionCadence.YEARLY
            else -> return null
        }
        val minInt = intervals.minOrNull() ?: return null
        val maxInt = intervals.maxOrNull() ?: return null
        val spread = maxInt - minInt
        val consistent = when (candidate) {
            SubscriptionCadence.WEEKLY -> minInt >= 4 && maxInt <= 10 && spread <= 4
            SubscriptionCadence.MONTHLY -> minInt >= 24 && maxInt <= 37 && spread <= 10
            SubscriptionCadence.QUARTERLY -> minInt >= 75 && maxInt <= 105 && spread <= 18
            SubscriptionCadence.YEARLY -> minInt >= 340 && maxInt <= 390 && spread <= 25
        }
        return if (consistent) candidate else null
    }

    fun calculateTotals(
        subscriptions: List<com.qirshak.app.data.local.entity.SubscriptionEntity>,
        rates: Map<String, Double> = emptyMap(),
    ): SubscriptionTotals {
        var monthlyMinor = 0L
        for (sub in subscriptions) {
            val egpAmount = CurrencyConverter.toEgpMinor(sub.amount, sub.currency, rates)
            val m = toMonthlyMinor(egpAmount, sub.cadence)
            monthlyMinor += m
        }
        val annualMinor = monthlyMinor * 12L
        return SubscriptionTotals(
            monthlyTotalMinor = monthlyMinor,
            annualTotalMinor = annualMinor,
            count = subscriptions.size,
        )
    }

    fun toMonthlyMinor(amountMinor: Long, cadenceStr: String): Long {
        val cadence = SubscriptionCadence.fromString(cadenceStr)
        return when (cadence) {
            SubscriptionCadence.WEEKLY -> (amountMinor * 4.33).roundToLong()
            SubscriptionCadence.MONTHLY -> amountMinor
            SubscriptionCadence.QUARTERLY -> (amountMinor / 3.0).roundToLong()
            SubscriptionCadence.YEARLY -> (amountMinor / 12.0).roundToLong()
        }
    }

    private fun medianOf(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val s = values.sorted()
        val mid = s.size / 2
        return if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2L
    }

    private fun medianOfInts(values: List<Int>): Int {
        if (values.isEmpty()) return 0
        val s = values.sorted()
        val mid = s.size / 2
        return if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2
    }
}
