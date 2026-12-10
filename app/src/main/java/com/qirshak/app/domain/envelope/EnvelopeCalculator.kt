package com.qirshak.app.domain.envelope

/**
 * ظروف: money that is not the user's own (a جمعية, other people's cash, house money).
 * It lives beside the personal ledger, never inside it, so it can never leak into
 * the spendable balance or the budget maths.
 */
data class EnvelopeEntryRecord(
    val amountMinor: Long,
    val createdAt: Long,
)

data class EnvelopeBalance(
    val depositedMinor: Long,
    val spentMinor: Long,
) {
    val balanceMinor: Long get() = depositedMinor - spentMinor
}

object EnvelopeCalculator {

    fun balance(entries: List<EnvelopeEntryRecord>): EnvelopeBalance {
        var deposited = 0L
        var spent = 0L
        entries.forEach { entry ->
            if (entry.amountMinor >= 0L) deposited += entry.amountMinor else spent += -entry.amountMinor
        }
        return EnvelopeBalance(depositedMinor = deposited, spentMinor = spent)
    }

    fun totalBalance(perEnvelope: List<List<EnvelopeEntryRecord>>): Long =
        perEnvelope.sumOf { balance(it).balanceMinor }

    fun spentBetween(entries: List<EnvelopeEntryRecord>, fromMillis: Long, toMillis: Long): Long =
        entries.filter { it.amountMinor < 0L && it.createdAt in fromMillis until toMillis }
            .sumOf { -it.amountMinor }

    /** Signed amount for a movement: deposits are positive, spends negative. */
    fun signedAmount(amountMinor: Long, isSpend: Boolean): Long =
        if (isSpend) -kotlin.math.abs(amountMinor) else kotlin.math.abs(amountMinor)
}
