package com.qirshak.app.domain.ledger

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.currency.CurrencyMath
import java.math.BigDecimal

/**
 * إجمالي اللي ظاهر على الشاشة، مش إجمالي كل حاجة: لو فلترت على قسم أو بحثت باسم تاجر،
 * الأرقام دي بتتحسب على الناتج بس، وكلها بالجنيه عشان تتجمع مع بعض.
 *
 * The totals of what is on screen, not of everything: a filter or a search narrows the sum
 * too. Amounts in another currency are converted to EGP so they can be added together.
 */
data class LedgerTotals(
    val count: Int,
    val expenseMinor: Long,
    val incomeMinor: Long,
    val convertedFromOtherCurrencies: Boolean,
) {
    val netMinor: Long get() = incomeMinor - expenseMinor

    val isEmpty: Boolean get() = count == 0
}

object LedgerTotalsCalculator {

    /**
     * صافي كل حساب: الداخل ناقص الخارج، بالجنيه. مش «رصيد» لأن التطبيق مابيعرفش رصيد
     * افتتاحي للحساب، فالتسمية في الشاشة «صافي الحركة».
     *
     * Net movement per account: income minus expense, in EGP. Not a "balance": the app has no
     * opening balance for an account, so the screen calls it net movement.
     */
    fun netByAccount(
        transactions: List<TransactionEntity>,
        ratesToEgp: Map<String, BigDecimal> = CurrencyMath.DEFAULT_RATES_TO_EGP,
    ): Map<Long, Long> {
        val out = LinkedHashMap<Long, Long>()
        transactions.forEach { tx ->
            val currency = tx.currency.trim().uppercase()
            val egpMinor = if (currency == "EGP") {
                tx.amount
            } else {
                CurrencyMath.toEgpMinor(tx.amount, currency, ratesToEgp)
            }
            val signed = when (tx.type) {
                TransactionType.INCOME -> egpMinor
                TransactionType.EXPENSE -> -egpMinor
            }
            out[tx.accountId] = (out[tx.accountId] ?: 0L) + signed
        }
        return out
    }

    fun totals(
        transactions: List<TransactionEntity>,
        ratesToEgp: Map<String, BigDecimal> = CurrencyMath.DEFAULT_RATES_TO_EGP,
    ): LedgerTotals {
        var expense = 0L
        var income = 0L
        var converted = false
        transactions.forEach { tx ->
            val currency = tx.currency.trim().uppercase()
            val egpMinor = if (currency == "EGP") {
                tx.amount
            } else {
                converted = true
                CurrencyMath.toEgpMinor(tx.amount, currency, ratesToEgp)
            }
            when (tx.type) {
                TransactionType.EXPENSE -> expense += egpMinor
                TransactionType.INCOME -> income += egpMinor
            }
        }
        return LedgerTotals(
            count = transactions.size,
            expenseMinor = expense,
            incomeMinor = income,
            convertedFromOtherCurrencies = converted,
        )
    }
}
