package com.qirshak.app.domain.parser

import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.TransactionType

sealed class SmsParseOutcome {
    data class Parsed(
        val amountMinor: Long,
        val currency: String,
        val type: TransactionType,
        val merchant: String,
        val cardLast4: String?,
        val balanceMinor: Long?,
        val confidence: Float,
        val needsReview: Boolean,
        val smsHash: String,
        val sender: String,
    ) : SmsParseOutcome()

    data class Ignored(val reason: IgnoreReason) : SmsParseOutcome()
}

enum class IgnoreReason {
    OTP,
    PROMO_OR_NO_TRANSACTION,
    NO_AMOUNT,
    BILL_DETECTED,
}

class SmsTransactionParser {

    private val otpKeywords = listOf(
        "otp", "one time password", "one-time password", "verification code",
        "security code", "passcode", "رمز التحقق", "كود التحقق", "رمز التفعيل",
        "كلمة المرور لمرة واحدة", "الرقم السري المتغير", "لا تشارك", "do not share",
        "never share", "cvv", "pin code", "كود التأكيد"
    )

    private val promoKeywords = listOf(
        "عرض خاص", "خصومات تصل", "احصل على كاش باك", "قسط مع", "اشترك الآن",
        "special offer", "limited time", "apply now", "win ", "discount up to",
        "كاش باك يصل", "عند الشراء", "كاش باك", "تحديث التطبيق", "صيانة مجدولة"
    )

    private val debitKeywords = listOf(
        "خصم", "تم خصم", "مشتريات", "عملية شراء", "شراء", "سحب", "تم سحب",
        "دفع", "تم دفع", "تم تحويل", "تحويل صادر", "سداد", "تم سداد",
        "debited", "debit", "purchase", "purchased", "withdrawal", "withdrawn",
        "spent", "paid", "pos", "atm", "charged", "payment to", "sent"
    )

    private val creditKeywords = listOf(
        "إيداع", "ايداع", "تم إيداع", "تم ايداع", "تحويل وارد", "تم استلام",
        "استلمت", "إضافة", "تم إضافة", "راتب", "مرتب", "استرداد",
        "credited", "credit", "deposited", "deposit", "received", "salary", "refund"
    )

    private val balanceKeywords = listOf(
        "رصيد", "الرصيد", "رصيدك", "متاح", "المتاح", "balance", "avail bal", "available bal"
    )

    private val currencyRegex = Regex(
        """(?i)([0-9٠-٩]+(?:[.,٫٬][0-9٠-٩]{1,3})*(?:[.,٫٬][0-9٠-٩]{1,2})?)\s*(EGP|LE|L\.E|جنيه|ج\.م|جم|USD|\$|SAR|ر\.س|ريال|AED|د\.إ|درهم|EUR|€)"""
    )

    private val currencyBeforeAmountRegex = Regex(
        """(?i)(EGP|LE|L\.E|USD|\$|SAR|AED|EUR|€)\s*([0-9٠-٩]+(?:[.,٫٬][0-9٠-٩]{1,3})*(?:[.,٫٬][0-9٠-٩]{1,2})?)"""
    )

    private val cardLast4Regex = Regex(
        """(?i)(?:card|ending|xx|x{2,4}|\*{2,4}|بطاقة|كارت|تنتهي بـ?|رقم)\s*[*xX#\-\s]*([0-9٠-٩]{4})\b"""
    )

    private val balanceRegex = Regex(
        """(?i)(?:balance|avail\.?\s*bal|الرصيد(?:\s*المتاح)?|رصيدك(?:\s*الحالي)?|رصيد\s+\S+(?:\s+\S+)?)\s*[:\-]?\s*(?:EGP|LE|USD|SAR|AED|EUR)?\s*([0-9٠-٩]+(?:[.,٫٬][0-9٠-٩]{1,3})*(?:[.,٫٬][0-9٠-٩]{1,2})?)\s*(?:EGP|جنيه|ج\.م|USD|SAR|AED|EUR)?"""
    )

    private val cardPhrases = listOf("بطاقة", "كارت", "card", "رقم الكارت", "ائتمان")

    private val merchantMarkers = listOf(" عند ", " لدى ", " at ")

    private val referenceWords = listOf(
        "مرجع", "المرجع", "رقم العمليه", "رقم العملية", "عمليه رقم", "عملية رقم",
        "رقم الفاتورة", "فاتورة رقم", "reference", "ref no", "ref:", "ref#",
        "transaction", "txn", "invoice no", "auth code",
    )

    private val merchantStopWords = setOf(
        "يوم", "في", "بتاريخ", "على", "الساعة", "المتاح", "الرصيد", "رصيدك", "للمزيد", "اتصل",
        "on", "at", "date", "card", "bal", "avail", "available", "balance",
    )

    private val merchantAtRegex = Regex(
        """(?i)(?:\bat\b|\bfrom\b|\bto\b|\bin\b|لدى|من|عند|إلى|الى|بـ)\s+([A-Za-z\u0600-\u06FF0-9\s&'\-_/.]{2,40}?)(?=\s+(?:on|at|date|bal|avail|card|بتاريخ|الرصيد|في|بمبلغ|يوم|\d{2}/\d{2})|[.,;\n]|$)"""
    )

    fun parse(
        rawBody: String,
        sender: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
        customPatterns: List<SmsPatternEntity> = emptyList(),
    ): SmsParseOutcome {
        val body = rawBody.trim()
        if (body.isEmpty()) return SmsParseOutcome.Ignored(IgnoreReason.NO_AMOUNT)
        val lower = body.lowercase()

        // 1. Ignore OTP messages strictly (even if they contain numbers)
        if (otpKeywords.any { lower.contains(it) }) {
            return SmsParseOutcome.Ignored(IgnoreReason.OTP)
        }

        val normalizedBody = NumberFormatter.normalizeToLatinDigits(body)
        val hasDebit = debitKeywords.any { lower.contains(it) }
        val hasCredit = creditKeywords.any { lower.contains(it) }

        // 2. Ignore promotional / non-financial notifications unless an explicit executed transaction verb is present
        val hasExecutedVerb = listOf(
            "تم خصم", "تم سحب", "تم دفع", "تم تحويل", "تم إيداع", "تم استلام", "تم سداد",
            "debited", "credited", "withdrawn", "spent", "paid", "received", "sent"
        ).any { lower.contains(it) }
        if (promoKeywords.any { lower.contains(it) } && !hasExecutedVerb) {
            return SmsParseOutcome.Ignored(IgnoreReason.PROMO_OR_NO_TRANSACTION)
        }

        // 3. Try user-configured custom regex pattern matching sender first
        val matchingCustom = customPatterns.filter {
            it.enabled && sender.contains(it.senderId, ignoreCase = true)
        }
        for (pattern in matchingCustom) {
            val regex = runCatching { Regex(pattern.regex) }.getOrNull() ?: continue
            // الأرقام العربية بفواصلها (١٬٢٥٠٫٥٠) بتتحول لأرقام لاتينية قبل المطابقة، لأن
            // نمط المستخدم بيكتب الفاصلة العادية. لو النمط نفسه مكتوب بأرقام عربية، بنجرّبه
            // على النص زي ما هو.
            val match = regex.find(normalizedBody) ?: regex.find(body)
            if (match != null && match.groupValues.size >= 2) {
                val amtStr = match.groupValues[1]
                val amountMinor = NumberFormatter.parseAmountToMinor(amtStr)
                if (amountMinor != null && amountMinor > 0L) {
                    val currency = extractCurrencyCode(body)
                    val type = inferType(lower, pattern.fieldsMapping)
                    val merchant = match.groupValues.getOrNull(3)?.trim().orEmpty()
                        .ifEmpty { extractMerchant(body, sender) }
                    val cardLast4 = extractCardLast4(normalizedBody)
                    val balanceMinor = extractBalance(normalizedBody)
                    val hash = computeSmsHash(sender, normalizedBody, timestampMillis)
                    return SmsParseOutcome.Parsed(
                        amountMinor = amountMinor,
                        currency = currency,
                        type = type,
                        merchant = merchant,
                        cardLast4 = cardLast4,
                        balanceMinor = balanceMinor,
                        confidence = 0.92f,
                        needsReview = false,
                        smsHash = hash,
                        sender = sender,
                    )
                }
            }
        }

        // 4. Generic heuristic extraction
        val balanceMatch = balanceRegex.find(normalizedBody)
        val balanceRange = balanceMatch?.groups?.get(1)?.range

        val amountResult = extractPrimaryAmount(body, normalizedBody, balanceRange)
            ?: return SmsParseOutcome.Ignored(IgnoreReason.NO_AMOUNT)

        val (amountMinor, currency) = amountResult
        if (amountMinor <= 0L) return SmsParseOutcome.Ignored(IgnoreReason.NO_AMOUNT)

        // A transaction needs a money cue inside the text itself: a currency written with the
        // amount, or a debit/credit verb. The sender is not a cue. A notification always carries
        // an app name, so trusting the sender turned any number in any notification — a count of
        // updates, a version, a download percentage — into an expense of that many pounds.
        val hasCurrencyCue = currencyRegex.containsMatchIn(body) || currencyBeforeAmountRegex.containsMatchIn(body)
        if (!hasDebit && !hasCredit && !hasCurrencyCue) {
            return SmsParseOutcome.Ignored(IgnoreReason.PROMO_OR_NO_TRANSACTION)
        }

        val type = when {
            hasCredit && !hasDebit -> TransactionType.INCOME
            hasDebit -> TransactionType.EXPENSE
            lower.contains("salary") || lower.contains("مرتب") -> TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }

        val merchant = extractMerchant(body, sender)
        val cardLast4 = extractCardLast4(normalizedBody)
        val balanceMinor = balanceMatch?.groupValues?.getOrNull(1)
            ?.let { NumberFormatter.parseAmountToMinor(it) }

        var confidence = 0.40f
        if (hasDebit || hasCredit) confidence += 0.25f
        if (currency != "EGP" || currencyRegex.containsMatchIn(body) || currencyBeforeAmountRegex.containsMatchIn(body)) {
            confidence += 0.15f
        }
        if (merchant.isNotBlank() && merchant != sender) confidence += 0.15f
        if (cardLast4 != null || balanceMinor != null) confidence += 0.05f
        confidence = confidence.coerceIn(0f, 1f)

        val hash = computeSmsHash(sender, normalizedBody, timestampMillis)
        return SmsParseOutcome.Parsed(
            amountMinor = amountMinor,
            currency = currency,
            type = type,
            merchant = merchant.ifBlank { sender.ifBlank { "عملية بنكية" } },
            cardLast4 = cardLast4,
            balanceMinor = balanceMinor,
            confidence = confidence,
            needsReview = confidence < 0.70f,
            smsHash = hash,
            sender = sender,
        )
    }

    private fun extractPrimaryAmount(
        originalBody: String,
        normalizedBody: String,
        balanceRange: IntRange?,
    ): Pair<Long, String>? {
        // Prefer amount paired with currency symbol and NOT inside balance phrase
        for (match in currencyRegex.findAll(originalBody)) {
            val numStr = match.groupValues[1]
            val curStr = match.groupValues[2]
            if (isOverlappingBalance(normalizedBody, numStr, balanceRange)) continue
            val minor = NumberFormatter.parseAmountToMinor(numStr)
            if (minor != null && minor > 0L) {
                return minor to normalizeCurrencyToken(curStr)
            }
        }
        for (match in currencyBeforeAmountRegex.findAll(originalBody)) {
            val curStr = match.groupValues[1]
            val numStr = match.groupValues[2]
            if (isOverlappingBalance(normalizedBody, numStr, balanceRange)) continue
            val minor = NumberFormatter.parseAmountToMinor(numStr)
            if (minor != null && minor > 0L) {
                return minor to normalizeCurrencyToken(curStr)
            }
        }
        // Fallback: a standalone number, never one that belongs to a reference or a date. A
        // transaction reference is often longer than the amount and used to be read as one.
        val standalone = Regex("""\b([0-9]+(?:[.,][0-9]{1,2})?)\b""")
        for (match in standalone.findAll(normalizedBody)) {
            val range = match.range
            if (balanceRange != null && range.first >= balanceRange.first - 2 && range.last <= balanceRange.last + 2) {
                continue
            }
            if (followsReferenceWord(normalizedBody, range.first)) continue
            val valStr = match.groupValues[1]
            if (valStr.length == 4 && valStr.toIntOrNull() in 1900..2100) continue
            val minor = NumberFormatter.parseAmountToMinor(valStr)
            if (minor != null && minor >= 100L) {
                return minor to extractCurrencyCode(originalBody)
            }
        }
        return null
    }

    /** The number that follows «رقم العملية / مرجع / reference» is an id, never the amount. */
    private fun followsReferenceWord(normalizedBody: String, index: Int): Boolean {
        if (index <= 0) return false
        val window = normalizedBody.substring(maxOf(0, index - 28), index).lowercase()
        return referenceWords.any { window.contains(it) }
    }

    private fun isOverlappingBalance(normalized: String, rawNum: String, balanceRange: IntRange?): Boolean {
        if (balanceRange == null) return false
        val lat = NumberFormatter.normalizeToLatinDigits(rawNum)
        val idx = normalized.indexOf(lat)
        if (idx < 0) return false
        return idx in (balanceRange.first - 2)..(balanceRange.last + 2)
    }

    private fun extractCurrencyCode(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("usd") || lower.contains("$") || lower.contains("دولار") -> "USD"
            lower.contains("sar") || lower.contains("ر.س") || lower.contains("ريال") -> "SAR"
            lower.contains("aed") || lower.contains("د.إ") || lower.contains("درهم") -> "AED"
            lower.contains("eur") || lower.contains("€") || lower.contains("يورو") -> "EUR"
            else -> "EGP"
        }
    }

    private fun normalizeCurrencyToken(token: String): String = when (token.lowercase()) {
        "usd", "$" -> "USD"
        "sar", "ر.س", "ريال" -> "SAR"
        "aed", "د.إ", "درهم" -> "AED"
        "eur", "€" -> "EUR"
        else -> "EGP"
    }

    private fun inferType(lowerBody: String, mappingJson: String): TransactionType {
        if (mappingJson.contains("\"INCOME\"")) return TransactionType.INCOME
        if (mappingJson.contains("\"EXPENSE\"")) return TransactionType.EXPENSE
        val hasCredit = creditKeywords.any { lowerBody.contains(it) }
        val hasDebit = debitKeywords.any { lowerBody.contains(it) }
        return if (hasCredit && !hasDebit) TransactionType.INCOME else TransactionType.EXPENSE
    }

    private fun extractCardLast4(normalizedBody: String): String? =
        cardLast4Regex.find(normalizedBody)?.groupValues?.getOrNull(1)

    private fun extractBalance(normalizedBody: String): Long? =
        balanceRegex.find(normalizedBody)?.groupValues?.getOrNull(1)
            ?.let { NumberFormatter.parseAmountToMinor(it) }

    private fun extractMerchant(body: String, sender: String): String {
        // «عند/لدى/at» بتسبق اسم المتجر مباشرة، و«من/from» ممكن تسبق «بطاقة الائتمان»،
        // فبنقرا اللي بعد «عند» الأول عشان مانرجّعش اسم الكارت كأنه متجر.
        merchantAfterMarker(body)?.let { return it.take(50) }
        val fallback = merchantAtRegex.find(body)?.groupValues?.getOrNull(1)
            ?.replace(Regex("""[*#]+"""), "")
            ?.trim()
            .orEmpty()
        if (fallback.length >= 2 && isUsableMerchant(fallback)) return fallback.take(50)
        return sender.trim().take(40)
    }

    /**
     * اسم المتجر اللي بعد «عند» أو «لدى» أو «at»: بناخد الكلمات لحد أول كلمة وقف
     * (يوم، الساعة، المتاح...) بدل regex بحدود كلمة، لأن حدود الكلمة مش بتشتغل
     * صح على الحروف العربية في كل الحالات.
     */
    private fun merchantAfterMarker(body: String): String? {
        for (marker in merchantMarkers) {
            val idx = body.indexOf(marker, ignoreCase = true)
            if (idx < 0) continue
            val rest = body.substring(idx + marker.length).trim()
            if (rest.isEmpty()) continue
            val kept = ArrayList<String>()
            for (word in rest.split(Regex("""\s+"""))) {
                val clean = word.trim().trimEnd('.', ',', ';', ':')
                if (clean.isEmpty() || clean.lowercase() in merchantStopWords) break
                kept.add(clean)
                if (kept.size >= 5) break
            }
            val candidate = kept.joinToString(" ").replace(Regex("""[*#]+"""), "").trim()
            if (candidate.length >= 2 && isUsableMerchant(candidate)) return candidate
        }
        return null
    }

    private fun isUsableMerchant(candidate: String): Boolean {
        val lower = candidate.lowercase()
        if (balanceKeywords.any { lower.contains(it) }) return false
        return cardPhrases.none { lower.contains(it) }
    }

    companion object {
        fun computeSmsHash(sender: String, body: String, timestampMillis: Long): String {
            // Minute-level bucket prevents identical SMS duplicates within the same minute
            val minuteBucket = timestampMillis / 60_000L
            val canonical = "${sender.trim().lowercase()}|${body.trim().replace(Regex("\\s+"), " ")}|$minuteBucket"
            return NumberFormatter.sha256(canonical)
        }
    }
}
