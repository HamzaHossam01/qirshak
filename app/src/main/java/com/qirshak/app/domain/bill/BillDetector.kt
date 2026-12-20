package com.qirshak.app.domain.bill

import java.time.LocalDate

/**
 * Credit-card bill SMS detector.
 *
 * Built from the Egyptian bank SMS research (see docs: bank table + rules). The detector is
 * bank-agnostic on purpose: statement/bill/due/minimum words + an Egyptian-currency amount +
 * a payment date carry the decision, and a known bank sender only adds confidence.
 *
 * Pipeline order matters: normalize -> identify sender -> exclude -> extract -> score -> decide.
 */
enum class Confidence { CERTAIN, LIKELY, NEEDS_CONFIRMATION, NOT_A_BILL }

data class Money(val amount: Double, val currency: String)

data class Signal(val code: String, val weight: Int, val evidence: String)

data class SmsIn(val body: String, val sender: String?, val receivedAt: LocalDate)

data class BillResult(
    val confidence: Confidence,
    val bank: BankId?,
    val totalDue: Money?,
    val minimumDue: Money?,
    val dueDate: LocalDate?,
    val dueDateAmbiguous: Boolean,
    val yearInferred: Boolean,
    val cardLast4: String?,
    val score: Int,
    val signals: List<Signal>,
    val excludedBy: String? = null,
    val securityFlag: Boolean = false,
)

enum class BillSmsPolicy { DOCUMENTED, UNVERIFIED, NOT_SENT }

enum class DateStyle { DAY_FIRST, MONTH_FIRST, AMBIGUOUS }

enum class BankId {
    NBE, CIB, BANQUE_MISR, QNB_ALAHALI, HSBC_EG, ALEXBANK, BANQUE_DU_CAIRE,
    AAIB, ADIB_EG, EBANK, UNITED_BANK, MASHREQ_EG, NBK_EG, FABMISR, OTHER,
}

data class BankProfile(
    val id: BankId,
    val senderIds: List<String>,
    val nameTokens: List<String>,
    val policy: BillSmsPolicy,
    val dateStyle: DateStyle = DateStyle.AMBIGUOUS,
)

object BankRegistry {

    val banks: List<BankProfile> = listOf(
        BankProfile(BankId.NBE, listOf("NBE", "ALAHLY", "NBE-EG"), listOf("البنك الاهلي", "الاهلي المصري"), BillSmsPolicy.UNVERIFIED),
        BankProfile(BankId.CIB, listOf("CIB", "CIBEG"), listOf("التجاري الدولي", "cib"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.BANQUE_MISR, listOf("BANQUEMISR", "BM", "MISR", "BM ONLINE"), listOf("بنك مصر"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.QNB_ALAHALI, listOf("QNB", "QNBALAHLI"), listOf("qnb", "كيو ان بي"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.HSBC_EG, listOf("HSBC"), listOf("hsbc"), BillSmsPolicy.NOT_SENT),
        BankProfile(BankId.ALEXBANK, listOf("ALEXBANK"), listOf("بنك الاسكندريه", "alex bank"), BillSmsPolicy.UNVERIFIED),
        BankProfile(BankId.BANQUE_DU_CAIRE, listOf("BDC", "BANQUEDUCAIRE"), listOf("بنك القاهره"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.AAIB, listOf("AAIB", "ARABAFRICAN"), listOf("العربي الافريقي", "arab african"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.ADIB_EG, listOf("ADIB"), listOf("ابوظبي الاسلامي", "adib"), BillSmsPolicy.UNVERIFIED),
        BankProfile(BankId.EBANK, listOf("EBANK"), listOf("ebank"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.UNITED_BANK, listOf("UB", "THEUB"), listOf("المصرف المتحد"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.MASHREQ_EG, listOf("SHREQ", "MASHREQ"), listOf("mashreq", "المشرق"), BillSmsPolicy.DOCUMENTED),
        BankProfile(BankId.NBK_EG, listOf("NBK"), listOf("الكويت الوطني"), BillSmsPolicy.UNVERIFIED),
        BankProfile(BankId.FABMISR, listOf("FAB"), listOf("ابوظبي الاول", "fabmisr"), BillSmsPolicy.UNVERIFIED),
    )

    fun detect(sender: String?, text: String): BankProfile? {
        val s = Normalize.text(sender ?: "")
        if (s.isNotEmpty()) {
            for (p in banks) {
                if (p.senderIds.any { s.contains(Normalize.text(it)) }) return p
            }
        }
        for (p in banks) {
            if (p.nameTokens.any { text.contains(Normalize.text(it)) }) return p
        }
        return null
    }
}

object Normalize {

    private val INVISIBLES = Regex("[\\u200B-\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
    private val TASHKEEL = Regex("[\\u064B-\\u0652\\u0670\\u0640]")
    private val SPACES = Regex("\\s+")

    private val LETTER_MAP: Map<Char, Char> = mapOf(
        'أ' to 'ا', 'إ' to 'ا', 'آ' to 'ا', 'ٱ' to 'ا',
        'ى' to 'ي', 'ة' to 'ه', 'ؤ' to 'و', 'ئ' to 'ي',
        '،' to ',', '؛' to ';', '؟' to '?', '٬' to ',', '٫' to '.',
    )

    fun text(raw: String): String {
        val cleaned = TASHKEEL.replace(INVISIBLES.replace(raw, ""), "")
        val sb = StringBuilder(cleaned.length)
        for (ch in cleaned) {
            val out = when {
                ch in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                ch in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                LETTER_MAP.containsKey(ch) -> LETTER_MAP.getValue(ch)
                else -> ch
            }
            sb.append(out)
        }
        return SPACES.replace(sb.toString().lowercase(), " ").trim()
    }

    fun isArabicLetter(c: Char): Boolean = c in '\u0621'..'\u064A'
}

private data class Keyword(val code: String, val text: String, val weight: Int)

private fun kw(code: String, text: String, weight: Int): Keyword =
    Keyword(code, Normalize.text(text), weight)

private val POSITIVE: List<Keyword> = listOf(
    kw("STMT_ISSUED", "تم إصدار كشف الحساب", 3),
    kw("STMT", "كشف الحساب", 3),
    kw("STMT", "كشف حساب", 3),
    kw("STMT", "statement", 3),
    kw("BILL", "فاتورة البطاقة", 2),
    kw("BILL", "bill", 2),
    kw("BILL", "فاتورة", 2),
    kw("DUE_TOTAL", "المبلغ المستحق", 3),
    kw("DUE_TOTAL", "إجمالي المستحق", 3),
    kw("DUE_TOTAL", "الرصيد المستحق", 3),
    kw("DUE_TOTAL", "المستحق", 2),
    kw("DUE_TOTAL", "amount due", 3),
    kw("DUE_TOTAL", "due", 2),
    kw("DUE_TOTAL", "total due", 3),
    kw("DUE_TOTAL", "outstanding", 2),
    kw("DUE_TOTAL", "el mosta7ak", 3),
    kw("DUE_TOTAL", "elmosta7ak", 3),
    kw("MIN", "الحد الأدنى", 3),
    kw("MIN", "الحد الأدنى للسداد", 3),
    kw("MIN", "minimum due", 3),
    kw("MIN", "min. payment", 3),
    kw("MIN", "min payment", 3),
    kw("MIN", "minimum payment", 3),
    kw("MIN", "el 7d el adna", 3),
    kw("MIN", "el7d eladna", 3),
    kw("DUE_DATE", "تاريخ السداد", 2),
    kw("DUE_DATE", "تاريخ الاستحقاق", 2),
    kw("DUE_DATE", "تاريخ استحقاق الدفع", 2),
    kw("DUE_DATE", "ميعاد السداد", 2),
    kw("DUE_DATE", "due date", 2),
    kw("DUE_DATE", "due before", 2),
    kw("DUE_DATE", "due on", 2),
    kw("DUE_DATE", "tarikh el sdad", 2),
    kw("PAY_PLEASE", "برجاء السداد", 2),
    kw("PAY_PLEASE", "يرجى السداد", 2),
    kw("PAY_PLEASE", "سدد قبل", 2),
    kw("PAY_PLEASE", "please pay", 2),
    kw("CARD", "بطاقة الائتمان", 2),
    kw("CARD", "بطاقة ائتمان", 2),
    kw("CARD", "بطاقتك الائتمانية", 2),
    kw("CARD", "البطاقة الائتمانية", 2),
    kw("CARD", "credit card", 2),
    kw("CARD", "el beta2a el e2tesadya", 2),
    kw("CLOSING", "الرصيد الختامي", 2),
    kw("CLOSING", "closing balance", 2),
)

private data class Exclusion(
    val code: String,
    val phrases: List<String>,
    val onlyWhenNoStatementWords: Boolean = false,
    val security: Boolean = false,
)

private val EXCLUSIONS: List<Exclusion> = listOf(
    // Order is precedence: the most specific verdict wins before a broader one can claim the message.
    Exclusion(
        "PHISHING",
        listOf(
            "تحديث بياناتك", "حدث بياناتك", "verify your", "update your details",
            "bit.ly", "tinyurl", "اضغط على الرابط", "click the link",
        ),
        security = true,
    ),
    Exclusion("OTP", listOf("otp", "one time password", "كود التحقق", "كود", "رمز التحقق", "لا تشارك", "do not share")),
    Exclusion("PASSWORD", listOf("كلمة المرور", "كلمة السر", "password")),
    Exclusion("DECLINED", listOf("تم رفض", "فشل", "لم يتم", "declined", "failed", "insufficient")),
    Exclusion(
        "PAYMENT_OK",
        listOf(
            "تم السداد", "تم سداد", "تم استلام", "شكرا لسداد", "تم ايداع",
            "payment received", "payment successful", "credited",
        ),
    ),
    Exclusion("TRANSFER", listOf("تم تحويل", "حوالة", "instapay", "انستاباي")),
    Exclusion("MARKETING", listOf("عرض خاص", "تقسيط", "قسط", "0%", "offer", "installment"), onlyWhenNoStatementWords = true),
    Exclusion(
        "PURCHASE",
        listOf(
            "تم خصم", "تم شراء", "مشتريات", "سحب نقدي",
            "was charged", "charged for", "debited", "purchase of", "spent", "transaction of",
        ),
        onlyWhenNoStatementWords = true,
    ),
    Exclusion(
        "BALANCE",
        listOf(
            "الرصيد المتاح", "المتاح", "الحد الائتماني",
            "available bal", "available balance", "available limit", "bal.",
        ),
        onlyWhenNoStatementWords = true,
    ),
)

private val DIGIT_THEN_CODE = Regex("(\\d)\\s*(egp|l\\.e|le|e£|£e|eg£|جم|ج\\.م|جنيه)")
private val CODE_THEN_DIGIT = Regex("(egp|l\\.e|le|جم|ج\\.م)\\s*(\\d)")

/** Splits a currency code glued to a digit so amount boundaries stay clean. */
fun separateCurrency(text: String): String =
    CODE_THEN_DIGIT.replace(DIGIT_THEN_CODE.replace(text, "$1 $2"), "$1 $2")

private val AMOUNT_RE = Regex("""(?<![\p{L}\d/.:*#-])(\d{1,3}(?:,\d{3})+(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)(?![\p{L}\d/.:*#-])""")

private data class AmountHit(val value: Double, val currency: String?, val start: Int, val end: Int)

private val CURRENCY_TOKENS = listOf(
    "egp", "ج.م", "جم", "جنيه", "جنيهات", "l.e", "le", "e£", "£e", "eg£", "pounds",
)

private fun parseNumber(raw: String): Double {
    val hasComma = raw.contains(',')
    val hasDot = raw.contains('.')
    val normalized = when {
        hasComma && hasDot ->
            if (raw.lastIndexOf(',') > raw.lastIndexOf('.')) raw.replace(".", "").replace(',', '.')
            else raw.replace(",", "")
        hasComma -> {
            val parts = raw.split(',')
            if (parts.size == 2 && parts[1].length == 3) raw.replace(",", "") else raw.replace(',', '.')
        }
        else -> raw
    }
    return normalized.toDoubleOrNull() ?: 0.0
}

private fun currencyNear(text: String, start: Int, end: Int): String? {
    val from = maxOf(0, start - 14)
    val to = minOf(text.length, end + 14)
    val window = text.substring(from, to)
    for (token in CURRENCY_TOKENS) {
        var idx = window.indexOf(token)
        while (idx >= 0) {
            val before = if (idx == 0) ' ' else window[idx - 1]
            val afterIdx = idx + token.length
            val after = if (afterIdx >= window.length) ' ' else window[afterIdx]
            if (!Normalize.isArabicLetter(before) && !Normalize.isArabicLetter(after)) return token
            idx = window.indexOf(token, idx + 1)
        }
    }
    return null
}

private val CARD_CONTEXT = listOf("cc", "card", "بطاقه", "ending", "رقم", "منتهيه").map { Normalize.text(it) }

private fun looksLikeCardDigits(text: String, start: Int, raw: String): Boolean {
    if (raw.length != 4 || raw.contains(',') || raw.contains('.')) return false
    val window = text.substring(maxOf(0, start - 12), start)
    return CARD_CONTEXT.any { window.contains(it) }
}

private fun findAmounts(text: String): List<AmountHit> =
    AMOUNT_RE.findAll(text).mapNotNull { m ->
        val raw = m.value
        if (looksLikeCardDigits(text, m.range.first, raw)) return@mapNotNull null
        val value = parseNumber(raw)
        if (value <= 0.0) null
        else AmountHit(value, currencyNear(text, m.range.first, m.range.last + 1), m.range.first, m.range.last + 1)
    }.toList()

private val TOTAL_ANCHORS = listOf(
    "بقيمة", "بمبلغ", "إجمالي", "المستحق", "الرصيد المستحق",
    "total", "amount due", "due amount", "bill", "statement", "outstanding",
    "closing balance", "الرصيد الختامي", "el mosta7ak", "elmosta7ak",
).map { Normalize.text(it) }

private val MIN_ANCHORS = listOf(
    "الحد الأدنى", "minimum", "min. payment", "min payment", "min due", "minimum due",
    "el 7d el adna", "el7d eladna",
).map { Normalize.text(it) }

private val IGNORE_ANCHORS = listOf(
    "المتاح", "الرصيد المتاح", "available", "limit", "الحد الائتماني", "previous balance", "رصيد سابق",
).map { Normalize.text(it) }

private enum class AnchorKind { TOTAL, MIN, IGNORE }

private fun anchorBefore(text: String, index: Int): Pair<AnchorKind, String>? {
    val window = text.substring(maxOf(0, index - 45), index)
    var best: Pair<AnchorKind, String>? = null
    var bestPos = -1
    fun scan(list: List<String>, kind: AnchorKind) {
        for (a in list) {
            val p = window.lastIndexOf(a)
            if (p > bestPos) {
                bestPos = p
                best = kind to a
            }
        }
    }
    scan(TOTAL_ANCHORS, AnchorKind.TOTAL)
    scan(MIN_ANCHORS, AnchorKind.MIN)
    scan(IGNORE_ANCHORS, AnchorKind.IGNORE)
    return best
}

private data class DateHit(
    val date: LocalDate,
    val ambiguous: Boolean,
    val yearInferred: Boolean,
    val raw: String,
    val start: Int,
    val end: Int,
)

private val YMD_RE = Regex("""(?<!\d)(\d{4})[/\-.](\d{1,2})[/\-.](\d{1,2})(?!\d)""")
private val DMY_RE = Regex("""(?<!\d)(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{2,4})(?!\d)""")
private val DM_SHORT_RE = Regex("""(?<!\d)(\d{1,2})[/\-](\d{1,2})(?![\d/\-.])""")
private val AR_MONTH_RE = Regex("""(?<!\d)(\d{1,2})\s*(يناير|فبراير|مارس|ابريل|مايو|يونيو|يوليو|اغسطس|سبتمبر|اكتوبر|نوفمبر|ديسمبر)\s*(\d{2,4})?""")
private val EN_MONTH_RE = Regex("""(?<!\d)(\d{1,2})[\s\-/]*(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*[\s\-/]*(\d{2,4})?""", RegexOption.IGNORE_CASE)
private val RELATIVE_RE = Regex("""(?:خلال|بعد|within|in)\s*(\d{1,2})\s*(?:يوم|ايام|days?)""")

private val AR_MONTHS = mapOf(
    "يناير" to 1, "فبراير" to 2, "مارس" to 3, "ابريل" to 4, "مايو" to 5, "يونيو" to 6,
    "يوليو" to 7, "اغسطس" to 8, "سبتمبر" to 9, "اكتوبر" to 10, "نوفمبر" to 11, "ديسمبر" to 12,
)
private val EN_MONTHS = mapOf(
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
    "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
)

private fun overlaps(a: IntRange, b: IntRange): Boolean =
    a.first <= b.last && b.first <= a.last

private fun fullYear(y: Int): Int = if (y < 100) (if (y <= 69) 2000 + y else 1900 + y) else y

private fun buildDate(y: Int, m: Int, d: Int): LocalDate? =
    try {
        LocalDate.of(y, m, d)
    } catch (e: Exception) {
        // تاريخ مش موجود في التقويم (زي 30 فبراير) جاي من رسالة بنك: بنتجاهله
        // بدل ما نرمي استثناء ونضيّع الرسالة كلها.
        null
    }

private fun findDates(text: String, receivedAt: LocalDate, style: DateStyle): List<DateHit> {
    val hits = mutableListOf<DateHit>()
    val used = mutableListOf<IntRange>()

    for (m in YMD_RE.findAll(text)) {
        val y = m.groupValues[1].toInt()
        val d = buildDate(y, m.groupValues[2].toInt(), m.groupValues[3].toInt()) ?: continue
        hits += DateHit(d, false, false, m.value, m.range.first, m.range.last + 1)
        used += m.range
    }

    for (m in DMY_RE.findAll(text)) {
        if (used.any { overlaps(it, m.range) }) continue
        val a = m.groupValues[1].toInt()
        val b = m.groupValues[2].toInt()
        val y = fullYear(m.groupValues[3].toInt())
        val ambiguous = a <= 12 && b <= 12
        val (day, month) = when {
            a > 12 -> a to b
            b > 12 -> b to a
            style == DateStyle.MONTH_FIRST -> b to a
            else -> a to b
        }
        val d = buildDate(y, month, day) ?: continue
        hits += DateHit(d, ambiguous && style == DateStyle.AMBIGUOUS, false, m.value, m.range.first, m.range.last + 1)
        used += m.range
    }

    for (m in AR_MONTH_RE.findAll(text)) {
        if (used.any { overlaps(it, m.range) }) continue
        val day = m.groupValues[1].toInt()
        val month = AR_MONTHS[m.groupValues[2]] ?: continue
        val yearRaw = m.groupValues[3]
        var year = if (yearRaw.isBlank()) receivedAt.year else fullYear(yearRaw.toInt())
        val inferred = yearRaw.isBlank()
        var d = buildDate(year, month, day) ?: continue
        if (inferred && d.isBefore(receivedAt.minusDays(45))) {
            year += 1
            d = buildDate(year, month, day) ?: continue
        }
        hits += DateHit(d, false, inferred, m.value, m.range.first, m.range.last + 1)
        used += m.range
    }

    for (m in EN_MONTH_RE.findAll(text)) {
        if (used.any { overlaps(it, m.range) }) continue
        val day = m.groupValues[1].toInt()
        val month = EN_MONTHS[m.groupValues[2].lowercase()] ?: continue
        val yearRaw = m.groupValues[3]
        var year = if (yearRaw.isBlank()) receivedAt.year else fullYear(yearRaw.toInt())
        val inferred = yearRaw.isBlank()
        var d = buildDate(year, month, day) ?: continue
        if (inferred && d.isBefore(receivedAt.minusDays(45))) {
            year += 1
            d = buildDate(year, month, day) ?: continue
        }
        hits += DateHit(d, false, inferred, m.value, m.range.first, m.range.last + 1)
        used += m.range
    }

    for (m in DM_SHORT_RE.findAll(text)) {
        if (used.any { overlaps(it, m.range) }) continue
        val a = m.groupValues[1].toInt()
        val b = m.groupValues[2].toInt()
        if (a > 31 || b > 31) continue
        val (day, month) = when {
            a > 12 -> a to b
            b > 12 -> b to a
            style == DateStyle.MONTH_FIRST -> b to a
            else -> a to b
        }
        var d = buildDate(receivedAt.year, month, day) ?: continue
        if (d.isBefore(receivedAt.minusDays(45))) d = buildDate(receivedAt.year + 1, month, day) ?: continue
        hits += DateHit(d, a <= 12 && b <= 12 && style == DateStyle.AMBIGUOUS, true, m.value, m.range.first, m.range.last + 1)
        used += m.range
    }

    for (m in RELATIVE_RE.findAll(text)) {
        val days = m.groupValues[1].toInt()
        hits += DateHit(receivedAt.plusDays(days.toLong()), false, true, m.value, m.range.first, m.range.last + 1)
    }

    return hits.sortedBy { it.start }
}

private val DUE_CONTEXT = listOf("سداد", "استحقاق", "ميعاد", "قبل", "due", "before", "payment date").map { Normalize.text(it) }

private fun isDueContext(text: String, hit: DateHit): Boolean {
    val window = text.substring(maxOf(0, hit.start - 30), minOf(text.length, hit.end + 30))
    return DUE_CONTEXT.any { window.contains(it) }
}

private val MASKED_CARD = Regex("""(?:[*x]{2,}[\s-]*){1,4}(\d{4})(?!\d)""")
private val ENDING_CARD = Regex("""(?:ending(?:\s*with)?|رقم البطاقه|بطاقه رقم|card|cc)\s*[#*\s]*(\d{4})(?!\d)""")

private fun cardLast4(text: String): String? =
    MASKED_CARD.find(text)?.groupValues?.get(1)
        ?: ENDING_CARD.find(text)?.groupValues?.get(1)

object BillDetector {

    private val STRONG_CODES = setOf("STMT_ISSUED", "STMT", "BILL", "MIN", "CLOSING")

    fun classify(sms: SmsIn): BillResult {
        val text = separateCurrency(Normalize.text(sms.body))
        val bank = BankRegistry.detect(sms.sender, text)
        val signals = mutableListOf<Signal>()

        val hits = POSITIVE.filter { text.contains(it.text) }.distinctBy { it.code }
        val strong = hits.any { it.code in STRONG_CODES }
        hits.forEach { signals += Signal(it.code, it.weight, it.text) }
        val keywordScore = hits.sumOf { it.weight }.coerceAtMost(12)

        // Stage 3: exclusions run before scoring, so a purchase alert that mentions a card never scores.
        for (ex in EXCLUSIONS) {
            val phrase = ex.phrases.firstOrNull { text.contains(Normalize.text(it)) } ?: continue
            if (ex.onlyWhenNoStatementWords && strong) continue
            return BillResult(
                confidence = Confidence.NOT_A_BILL,
                bank = bank?.id,
                totalDue = null,
                minimumDue = null,
                dueDate = null,
                dueDateAmbiguous = false,
                yearInferred = false,
                cardLast4 = cardLast4(text),
                score = keywordScore,
                signals = signals + Signal(ex.code, -100, phrase),
                excludedBy = ex.code,
                securityFlag = ex.security,
            )
        }

        // Stage 4: amounts, each bound to the anchor word before it.
        var total: Money? = null
        var minimum: Money? = null
        val unanchored = mutableListOf<Money>()

        for (a in findAmounts(text)) {
            val money = Money(a.value, a.currency ?: if (bank != null) "egp" else "unknown")
            when (anchorBefore(text, a.start)?.first) {
                AnchorKind.TOTAL -> if (total == null) total = money
                AnchorKind.MIN -> if (minimum == null) minimum = money
                AnchorKind.IGNORE -> Unit
                null -> unanchored += money
            }
        }

        var amountAmbiguous = false
        if (total == null && minimum != null && unanchored.size == 1) total = unanchored.first()
        if (total == null && minimum == null) {
            if (unanchored.size == 1) total = unanchored.first()
            else if (unanchored.size > 1) amountAmbiguous = true
        }

        // Stage 4: dates.
        val dates = findDates(text, sms.receivedAt, bank?.dateStyle ?: DateStyle.AMBIGUOUS)
        val dueHit = dates.firstOrNull { isDueContext(text, it) } ?: dates.singleOrNull()

        // Stage 5: score.
        var score = keywordScore
        if (total != null) {
            score += 3
            signals += Signal("AMOUNT_TOTAL", 3, total!!.amount.toString())
        }
        if (minimum != null) {
            score += 2
            signals += Signal("AMOUNT_MIN", 2, minimum!!.amount.toString())
        }
        if (dueHit != null) {
            score += 2
            signals += Signal("DUE_DATE_FOUND", 2, dueHit.raw)
        }
        if (bank != null) {
            score += 2
            signals += Signal("KNOWN_BANK", 2, bank.id.name)
        }
        if (dueHit?.ambiguous == true) {
            score -= 2
            signals += Signal("DATE_AMBIGUOUS", -2, dueHit.raw)
        }
        if (total?.currency == "unknown") {
            score -= 2
            signals += Signal("CURRENCY_UNKNOWN", -2, "unknown")
        }
        if (bank?.policy == BillSmsPolicy.NOT_SENT) {
            score -= 2
            signals += Signal("POLICY_CONFLICT", -2, bank.id.name)
        }

        val hasMoney = total != null || minimum != null
        val hasDate = dueHit != null

        val confidence = when {
            amountAmbiguous -> Confidence.NEEDS_CONFIRMATION
            bank?.policy == BillSmsPolicy.NOT_SENT && hasMoney && hasDate -> Confidence.NEEDS_CONFIRMATION
            score >= 10 && hasMoney && hasDate && bank != null && dueHit?.ambiguous == false -> Confidence.CERTAIN
            score >= 8 && hasMoney && (hasDate || minimum != null) -> Confidence.LIKELY
            score >= 5 -> Confidence.NEEDS_CONFIRMATION
            else -> Confidence.NOT_A_BILL
        }

        return BillResult(
            confidence = confidence,
            bank = bank?.id,
            totalDue = total,
            minimumDue = minimum,
            dueDate = dueHit?.date,
            dueDateAmbiguous = dueHit?.ambiguous ?: false,
            yearInferred = dueHit?.yearInferred ?: false,
            cardLast4 = cardLast4(text),
            score = score,
            signals = signals,
        )
    }
}
