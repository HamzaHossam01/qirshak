package com.qirshak.app.domain.notification

import com.qirshak.app.core.util.NumberFormatter

/**
 * Decides whether a bank notification that just arrived is the same notification the app already
 * filed, or a second, real purchase.
 *
 * A bank app posts a notification, updates it, and posts it again when it wakes up. The repeat has
 * to stay one transaction. Two real purchases at the same shop, for the same price, minutes apart
 * have to stay two. Amount, direction and merchant alone cannot tell those apart: they are equal in
 * both cases, so the old rule swallowed the second purchase. What does tell them apart is written
 * in the notification itself:
 *
 * - a transaction reference (رقم العملية / مرجع / Ref / Txn). Two different references are two
 *   different purchases, whatever else matches. The same reference is the same purchase.
 * - the text. A repeat carries the same text, or the same text with something added to it (an
 *   updated notification that now also shows the balance). A second purchase carries a text that
 *   differs in something real — another time, another branch, another card.
 *
 * The account is checked first: two cards or two bank accounts can be charged the same amount at
 * the same shop in the same quarter of an hour, and those are two purchases as well.
 *
 * Pure Kotlin on purpose: every rule here is decided by a test, with no database and no Android.
 */
object NotificationRepeatDetector {

    /** One notification, reduced to what decides identity. */
    data class Notification(
        val accountId: Long,
        val amountMinor: Long,
        val type: String,
        val merchant: String,
        val rawText: String?,
    )

    /**
     * The reference itself: at least four characters after the reference word, with a letter in it
     * or at least five digits. A short number there is the amount, not a reference — reading it as
     * one would make two real purchases look identical.
     */
    private val referenceRegex = Regex(
        """(?i)(?<![A-Za-z\u0600-\u06FF])(?:رقم\s*العملي[ةه]|المرجع|مرجع|رقم\s*الفاتورة|فاتورة\s*رقم|reference|ref|txn|auth(?:orization)?\s*code|invoice)""" +
            """\s*(?:no\.?|number|id|#)?\s*[:#\-]?\s*([A-Za-z0-9]{4,})""",
    )

    private val separatorRegex = Regex("""[^0-9a-z\u0600-\u06FF]+""")

    /**
     * True when [incoming] is the same notification as [filed], not a second transaction.
     * Both carry the same amount and direction; that is what the caller has already matched.
     */
    fun isSameNotification(filed: Notification, incoming: Notification): Boolean {
        if (filed.accountId != incoming.accountId) return false
        if (filed.amountMinor != incoming.amountMinor) return false
        if (!filed.type.equals(incoming.type, ignoreCase = true)) return false

        val filedReferences = references(filed.rawText)
        val incomingReferences = references(incoming.rawText)
        if (filedReferences.isNotEmpty() && incomingReferences.isNotEmpty()) {
            return filedReferences == incomingReferences
        }

        val filedText = normalize(filed.rawText)
        val incomingText = normalize(incoming.rawText)
        if (filedText.isEmpty() || incomingText.isEmpty()) return false
        if (filedText == incomingText) return true

        // An updated notification only adds to the one before it: it never contradicts it. If the
        // text grew, it is the same notification with more on it — as long as the shop is the same,
        // because «Talabat» and «Talabat Express» are two different shops.
        val sameMerchant = filed.merchant.trim().equals(incoming.merchant.trim(), ignoreCase = true)
        return sameMerchant && (filedText.contains(incomingText) || incomingText.contains(filedText))
    }

    /** Every transaction reference written in [text], in a stable order. */
    fun references(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        val latin = NumberFormatter.normalizeToLatinDigits(text)
        val found = LinkedHashSet<String>()
        for (match in referenceRegex.findAll(latin)) {
            val token = match.groupValues.getOrNull(1).orEmpty()
            if (isReferenceShaped(token)) found.add(token.lowercase())
        }
        return found.sorted()
    }

    /** The text with its wording only: digits normalised, case dropped, punctuation and spacing gone. */
    fun normalize(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val latin = NumberFormatter.normalizeToLatinDigits(text).lowercase()
        return separatorRegex.replace(latin, " ").trim().replace(Regex("""\s+"""), " ")
    }

    /** A reference has a letter in it, or at least five digits; a three-digit amount is not one. */
    private fun isReferenceShaped(token: String): Boolean {
        if (token.length < 4) return false
        if (token.any { it.isLetter() }) return true
        return token.length >= 5 && token.all { it.isDigit() }
    }
}
