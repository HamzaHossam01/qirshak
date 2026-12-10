package com.qirshak.app.domain.ellemma

/**
 * Pure Kotlin calculator for "اللمة": splitting one bill between a group.
 * No Android framework imports allowed, so it stays unit-testable.
 *
 * Money is handled in minor units (piasters) to avoid rounding drift.
 */
data class EllemmaPersonInput(
    val name: String,
    /** Extra amount this person carries (+) or is excused from (-), i.e. العزومة. */
    val adjustmentMinor: Long = 0L,
    /** What this person has already handed over towards the bill. */
    val paidMinor: Long = 0L,
)

data class EllemmaShare(
    val name: String,
    val shareMinor: Long,
    val paidMinor: Long,
) {
    /** Positive = owed money back, negative = still owes, zero = settled. */
    val balanceMinor: Long get() = paidMinor - shareMinor
}

data class EllemmaTransfer(
    val fromName: String,
    val toName: String,
    val amountMinor: Long,
)

data class EllemmaPlan(
    val totalMinor: Long,
    val baseShareMinor: Long,
    val shares: List<EllemmaShare>,
    val transfers: List<EllemmaTransfer>,
    /** People who still owe their share, biggest debt first. */
    val unpaid: List<EllemmaShare>,
    val collectedMinor: Long,
    val outstandingMinor: Long,
) {
    val isSettled: Boolean get() = transfers.isEmpty()
}

object EllemmaCalculator {

    fun plan(totalMinor: Long, people: List<EllemmaPersonInput>): EllemmaPlan {
        if (totalMinor <= 0L || people.isEmpty()) {
            return EllemmaPlan(
                totalMinor = totalMinor.coerceAtLeast(0L),
                baseShareMinor = 0L,
                shares = people.map { EllemmaShare(it.name, 0L, it.paidMinor) },
                transfers = emptyList(),
                unpaid = emptyList(),
                collectedMinor = people.sumOf { it.paidMinor },
                outstandingMinor = 0L,
            )
        }

        val count = people.size
        val base = totalMinor / count
        val remainder = totalMinor % count

        // Even split first, then the odd piasters go to the earliest people.
        val raw = people.mapIndexed { index, person ->
            val even = base + if (index < remainder) 1L else 0L
            even + person.adjustmentMinor
        }.toMutableList()

        reconcile(raw, totalMinor)

        val shares = people.mapIndexed { index, person ->
            EllemmaShare(
                name = person.name,
                shareMinor = raw[index],
                paidMinor = person.paidMinor.coerceAtLeast(0L),
            )
        }

        return EllemmaPlan(
            totalMinor = totalMinor,
            baseShareMinor = base,
            shares = shares,
            transfers = settle(shares),
            unpaid = shares.filter { it.balanceMinor < 0L }
                .sortedBy { it.balanceMinor },
            collectedMinor = shares.sumOf { it.paidMinor },
            outstandingMinor = shares.filter { it.balanceMinor < 0L }
                .sumOf { -it.balanceMinor },
        )
    }

    /**
     * Adjustments and zero-clamping can leave the shares not adding up to the total.
     * Push any difference onto the people who can still absorb it, biggest share first.
     */
    private fun reconcile(shares: MutableList<Long>, totalMinor: Long) {
        shares.indices.forEach { if (shares[it] < 0L) shares[it] = 0L }
        var diff = totalMinor - shares.sum()
        var guard = 0
        while (diff != 0L && guard < 1000) {
            guard++
            val index = if (diff > 0L) {
                shares.indices.maxByOrNull { shares[it] } ?: break
            } else {
                shares.indices.filter { shares[it] > 0L }.maxByOrNull { shares[it] } ?: break
            }
            val step = if (diff > 0L) diff else maxOf(diff, -shares[index])
            shares[index] += step
            diff -= step
        }
    }

    /**
     * Fewest-transfer settlement: match the biggest debtor with the biggest creditor
     * repeatedly. Produces at most (people - 1) transfers.
     */
    private fun settle(shares: List<EllemmaShare>): List<EllemmaTransfer> {
        data class Bucket(val name: String, var amount: Long)

        val debtors = shares.filter { it.balanceMinor < 0L }
            .map { Bucket(it.name, -it.balanceMinor) }
            .sortedByDescending { it.amount }
            .toMutableList()
        val creditors = shares.filter { it.balanceMinor > 0L }
            .map { Bucket(it.name, it.balanceMinor) }
            .sortedByDescending { it.amount }
            .toMutableList()

        val transfers = mutableListOf<EllemmaTransfer>()
        var di = 0
        var ci = 0
        while (di < debtors.size && ci < creditors.size) {
            val debtor = debtors[di]
            val creditor = creditors[ci]
            val amount = minOf(debtor.amount, creditor.amount)
            if (amount > 0L) {
                transfers += EllemmaTransfer(debtor.name, creditor.name, amount)
                debtor.amount -= amount
                creditor.amount -= amount
            }
            if (debtor.amount == 0L) di++
            if (creditor.amount == 0L) ci++
        }
        return transfers
    }
}
