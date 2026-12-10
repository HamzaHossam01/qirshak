package com.qirshak.app.domain.debt

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import java.net.URLEncoder
import kotlin.math.min

enum class DebtDirection(val labelAr: String) {
    THEY_OWE_ME("ليّا"),
    I_OWE_THEM("علَيّ"),
}

enum class DebtStatus(val labelAr: String) {
    OPEN("مفتوح"),
    SETTLED("خالص"),
}

data class DebtSummary(
    val debt: DebtEntity,
    val direction: DebtDirection,
    val status: DebtStatus,
    val paidMinor: Long,
    val remainingMinor: Long,
    val overpaidMinor: Long,
    val isOverpaid: Boolean,
    val progressRatio: Float,
    val paidPercent: Double,
    val paymentsCount: Int,
)

data class DebtLedgerTotals(
    val theyOweMeOpenEgpMinor: Long,
    val iOweThemOpenEgpMinor: Long,
    val netBalanceEgpMinor: Long,
    val theyOweMeOpenCount: Int,
    val iOweThemOpenCount: Int,
)

object DebtCalculator {

    fun parseDirection(raw: String): DebtDirection =
        runCatching { DebtDirection.valueOf(raw) }.getOrDefault(DebtDirection.THEY_OWE_ME)

    fun parseStatus(raw: String): DebtStatus =
        runCatching { DebtStatus.valueOf(raw) }.getOrDefault(DebtStatus.OPEN)

    fun summarizeDebt(
        debt: DebtEntity,
        payments: List<DebtPaymentEntity>,
    ): DebtSummary {
        val relevant = payments.filter { it.debtId == debt.id }
        val paid = relevant.sumOf { it.amount.coerceAtLeast(0L) }
        val target = debt.amount.coerceAtLeast(0L)
        val remaining = (target - paid).coerceAtLeast(0L)
        val overpaid = (paid - target).coerceAtLeast(0L)
        val isOverpaid = overpaid > 0L
        val ratio = if (target > 0L) {
            (min(paid, target).toDouble() / target.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            1f
        }
        val pct = if (target > 0L) {
            ((paid.toDouble() / target.toDouble()) * 100.0).coerceAtLeast(0.0)
        } else {
            100.0
        }
        return DebtSummary(
            debt = debt,
            direction = parseDirection(debt.direction),
            status = parseStatus(debt.status),
            paidMinor = paid,
            remainingMinor = remaining,
            overpaidMinor = overpaid,
            isOverpaid = isOverpaid,
            progressRatio = ratio,
            paidPercent = pct,
            paymentsCount = relevant.size,
        )
    }

    fun summarizeLedger(
        debts: List<DebtEntity>,
        allPayments: List<DebtPaymentEntity>,
        rates: Map<String, Double> = emptyMap(),
    ): DebtLedgerTotals {
        val grouped = allPayments.groupBy { it.debtId }
        var theyOweMeEgp = 0L
        var iOweThemEgp = 0L
        var theyOweCount = 0
        var iOweCount = 0

        for (debt in debts) {
            val status = parseStatus(debt.status)
            if (status != DebtStatus.OPEN) continue
            val summary = summarizeDebt(debt, grouped[debt.id].orEmpty())
            val remainingEgp = CurrencyConverter.toEgpMinor(
                amountMinor = summary.remainingMinor,
                currency = debt.currency,
                ratesMap = rates,
            )
            when (summary.direction) {
                DebtDirection.THEY_OWE_ME -> {
                    theyOweMeEgp += remainingEgp
                    theyOweCount++
                }
                DebtDirection.I_OWE_THEM -> {
                    iOweThemEgp += remainingEgp
                    iOweCount++
                }
            }
        }
        return DebtLedgerTotals(
            theyOweMeOpenEgpMinor = theyOweMeEgp,
            iOweThemOpenEgpMinor = iOweThemEgp,
            netBalanceEgpMinor = theyOweMeEgp - iOweThemEgp,
            theyOweMeOpenCount = theyOweCount,
            iOweThemOpenCount = iOweCount,
        )
    }

    fun buildReminderMessage(
        summary: DebtSummary,
        useArabicDigits: Boolean,
        isArabic: Boolean = true,
    ): String {
        val debt = summary.debt
        val name = debt.personName.trim().ifBlank { if (isArabic) "صاحبي" else "my friend" }
        val desc = debt.note.trim().ifBlank { if (isArabic) "السلفة" else "the loan" }
        val digitsAr = useArabicDigits && isArabic
        val remainingText = NumberFormatter.formatNotificationAmount(
            amountMinor = if (summary.remainingMinor > 0L) summary.remainingMinor else debt.amount,
            currencyCode = debt.currency,
            useArabicDigits = digitsAr,
            isArabicLocale = isArabic,
        )
        return if (summary.paidMinor > 0L && summary.remainingMinor > 0L) {
            val paidText = NumberFormatter.formatNotificationAmount(
                amountMinor = summary.paidMinor,
                currencyCode = debt.currency,
                useArabicDigits = digitsAr,
                isArabicLocale = isArabic,
            )
            val totalText = NumberFormatter.formatNotificationAmount(
                amountMinor = debt.amount,
                currencyCode = debt.currency,
                useArabicDigits = digitsAr,
                isArabicLocale = isArabic,
            )
            if (isArabic) {
                "يا $name، باقي $remainingText من $desc (اتدفع $paidText من أصل $totalText). لما تحب نحسبها سوا قولي."
            } else {
                "Hey $name, $remainingText is still remaining for $desc ($paidText paid out of $totalText). Let me know when you’d like to settle up."
            }
        } else {
            if (isArabic) {
                "يا $name، فاكر الـ $remainingText بتاعة $desc؟ لما تحب نحسبها سوا قولي."
            } else {
                "Hey $name, quick reminder about the $remainingText for $desc. Let me know whenever you’d like to settle up."
            }
        }
    }

    fun normalizeWhatsAppPhone(phoneRaw: String?): String? {
        if (phoneRaw.isNullOrBlank()) return null
        val latin = NumberFormatter.normalizeToLatinDigits(phoneRaw).trim()
        val hasPlus = latin.startsWith("+")
        val digitsOnly = buildString {
            for (ch in latin) {
                if (ch in '0'..'9') append(ch)
            }
        }
        if (digitsOnly.length < 8) return null
        return when {
            hasPlus -> digitsOnly
            digitsOnly.startsWith("00") && digitsOnly.length > 10 -> digitsOnly.drop(2)
            digitsOnly.startsWith("01") && digitsOnly.length == 11 -> "2$digitsOnly"
            digitsOnly.startsWith("20") && digitsOnly.length >= 11 -> digitsOnly
            else -> digitsOnly
        }
    }

    fun buildWhatsAppUrl(phoneRaw: String?, message: String): String? {
        val phoneDigits = normalizeWhatsAppPhone(phoneRaw) ?: return null
        val encodedText = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/$phoneDigits?text=$encodedText"
    }
}
