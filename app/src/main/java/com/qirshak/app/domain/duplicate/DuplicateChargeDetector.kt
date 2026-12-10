package com.qirshak.app.domain.duplicate

/**
 * A charge as the duplicate detector sees it: no Room or Android types, so it stays
 * unit-testable and reusable by any screen.
 */
data class ChargeRecord(
    val id: Long,
    val amountMinor: Long,
    val label: String,
    val timestamp: Long,
    val isExpense: Boolean = true,
)

data class DuplicatePair(
    val firstId: Long,
    val secondId: Long,
    val amountMinor: Long,
    val label: String,
    val minutesApart: Long,
)

/**
 * Flags two expense entries that look like the same charge logged twice: same amount,
 * same merchant/source label, close together in time. It never deletes anything.
 */
object DuplicateChargeDetector {

    const val DEFAULT_WINDOW_MINUTES = 10L

    fun findDuplicates(
        records: List<ChargeRecord>,
        windowMinutes: Long = DEFAULT_WINDOW_MINUTES,
    ): List<DuplicatePair> {
        if (records.size < 2) return emptyList()
        val windowMillis = windowMinutes.coerceAtLeast(1L) * 60_000L
        val sorted = records
            .filter { it.isExpense && it.amountMinor > 0L }
            .sortedBy { it.timestamp }

        val pairs = mutableListOf<DuplicatePair>()
        val used = mutableSetOf<Long>()
        for (i in sorted.indices) {
            val first = sorted[i]
            if (used.contains(first.id)) continue
            val key = keyOf(first)
            if (key.isEmpty()) continue
            val match = sorted.drop(i + 1).firstOrNull { candidate ->
                !used.contains(candidate.id) &&
                    candidate.amountMinor == first.amountMinor &&
                    keyOf(candidate) == key &&
                    candidate.timestamp - first.timestamp <= windowMillis
            } ?: continue
            used += first.id
            used += match.id
            pairs += DuplicatePair(
                firstId = first.id,
                secondId = match.id,
                amountMinor = first.amountMinor,
                label = first.label.trim(),
                minutesApart = ((match.timestamp - first.timestamp) / 60_000L).coerceAtLeast(0L),
            )
        }
        return pairs.sortedByDescending { it.minutesApart }
    }

    private fun keyOf(record: ChargeRecord): String =
        record.label.trim().lowercase().replace(Regex("\\s+"), " ")
}
