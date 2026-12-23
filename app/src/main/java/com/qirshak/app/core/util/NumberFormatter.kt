package com.qirshak.app.core.util

import com.qirshak.app.domain.currency.CurrencyCatalog
import com.qirshak.app.domain.currency.CurrencyMath
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

object NumberFormatter {

    /**
     * لغة الواجهة الحالية. LocaleController بيظبط الـLocale مع كل Context (وعشان كده
     * اسم الشهر والتاريخ بيتبعوا لغة التطبيق)، والكود اللي مالوش Context بياخد اللغة
     * من هنا بدل ما يفترض العربي. قبل كده كل نداء ماكانش بيحدد اللغة كان بيرسم
     * «ج.م» جوه واجهة إنجليزية.
     */
    fun defaultIsArabicLocale(): Boolean =
        Locale.getDefault().language.startsWith("ar")

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toDisplayDigits(input: String, useArabicDigits: Boolean): String {
        // Direction 2 digit rule: money, counts and percentages are always Western.
        // Dates and times of day keep the locale's digits and do not come through here.
        return normalizeToLatinDigits(input)
        @Suppress("UNREACHABLE_CODE")
        if (!useArabicDigits) return normalizeToLatinDigits(input)
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeToLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                '٫' -> sb.append('.')
                '٬' -> sb.append(',')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatMinorAmount(
        amountMinor: Long,
        currencyCode: String = "EGP",
        useArabicDigits: Boolean = true,
        includeSymbol: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
        decimals: Int = -1,
    ): String {
        val resolvedDecimals = if (decimals >= 0) decimals else CurrencyCatalog.decimalsFor(currencyCode)
        val safeDecimals = resolvedDecimals.coerceIn(0, 4)
        val bd = BigDecimal.valueOf(amountMinor).movePointLeft(safeDecimals)
        return formatBigDecimalAmount(
            amount = bd,
            currencyCode = currencyCode,
            useArabicDigits = useArabicDigits,
            includeSymbol = includeSymbol,
            isArabicLocale = isArabicLocale,
            decimals = safeDecimals,
        )
    }

    fun formatBigDecimalAmount(
        amount: BigDecimal,
        currencyCode: String = "EGP",
        useArabicDigits: Boolean = true,
        includeSymbol: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
        decimals: Int = -1,
    ): String {
        val resolvedDecimals = if (decimals >= 0) decimals else CurrencyCatalog.decimalsFor(currencyCode)
        val safeDecimals = resolvedDecimals.coerceIn(0, 4)
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val rounded = amount.setScale(safeDecimals, RoundingMode.HALF_EVEN)
        val stripped = rounded.stripTrailingZeros()
        val hasFraction = safeDecimals > 0 && stripped.scale() > 0
        val pattern = if (hasFraction) {
            "#,##0." + "0".repeat(safeDecimals)
        } else {
            "#,##0"
        }
        val formatted = DecimalFormat(pattern, symbols).format(
            if (hasFraction) rounded else rounded.setScale(0, RoundingMode.HALF_EVEN),
        )
        val effectiveArabicDigits = useArabicDigits && isArabicLocale
        val localized = toDisplayDigits(formatted, effectiveArabicDigits)
        if (!includeSymbol) return localized
        // عزل ثنائي الاتجاه: الرقم والعملة يتقروا زي ما اتكتبوا (الرقم الأول وبعده العملة)
        // بدل ما الاتجاه العربي يقلبهم لـ«ج.م 260».
        return "\u2066$localized ${currencySymbol(currencyCode, isArabicLocale)}\u2069"
    }

    fun formatMajorAmount(
        amountMajor: Double,
        currencyCode: String = "EGP",
        useArabicDigits: Boolean = true,
        includeSymbol: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
    ): String {
        val safeAmount = if (amountMajor.isFinite()) BigDecimal.valueOf(amountMajor) else BigDecimal.ZERO
        return formatBigDecimalAmount(
            amount = safeAmount,
            currencyCode = currencyCode,
            useArabicDigits = useArabicDigits,
            includeSymbol = includeSymbol,
            isArabicLocale = isArabicLocale,
        )
    }

    fun formatInt(value: Int, useArabicDigits: Boolean = true, isArabicLocale: Boolean = defaultIsArabicLocale()): String =
        toDisplayDigits(value.toString(), useArabicDigits && isArabicLocale)

    fun formatDouble(
        value: Double,
        decimals: Int = 1,
        useArabicDigits: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
    ): String {
        val pattern = if (decimals <= 0) "#,##0" else "#,##0." + "#".repeat(decimals)
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val formatted = DecimalFormat(pattern, symbols).format(value)
        return toDisplayDigits(formatted, useArabicDigits && isArabicLocale)
    }

    fun formatPercent(
        value: Double,
        useArabicDigits: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
    ): String {
        val rounded = value.roundToLong().toInt()
        val pctSuffix = if (isArabicLocale) "٪" else "%"
        return "${toDisplayDigits(rounded.toString(), useArabicDigits && isArabicLocale)}$pctSuffix"
    }

    fun formatNotificationAmount(
        amountMinor: Long,
        currencyCode: String = "EGP",
        useArabicDigits: Boolean = true,
        isArabicLocale: Boolean = defaultIsArabicLocale(),
    ): String {
        val effectiveArabicDigits = useArabicDigits && isArabicLocale
        val safeDecimals = CurrencyCatalog.decimalsFor(currencyCode).coerceIn(0, 4)
        val major = CurrencyMath.minorToMajor(amountMinor, currencyCode)
            .setScale(safeDecimals, RoundingMode.HALF_EVEN)
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = if (effectiveArabicDigits) '٬' else ','
            decimalSeparator = if (effectiveArabicDigits) '٫' else '.'
        }
        val hasFraction = safeDecimals > 0 && major.stripTrailingZeros().scale() > 0
        val pattern = if (hasFraction) "#,##0." + "0".repeat(safeDecimals) else "#,##0"
        val formatted = DecimalFormat(pattern, symbols).format(
            if (hasFraction) major else major.setScale(0, RoundingMode.HALF_EVEN),
        )
        val localized = toDisplayDigits(formatted, effectiveArabicDigits)
        val upper = currencyCode.trim().uppercase(Locale.US)
        val unit = if (isArabicLocale) {
            when (upper) {
                "EGP" -> "جنيه"
                "USD" -> "دولار"
                "SAR" -> "ريال"
                "AED" -> "درهم"
                "EUR" -> "يورو"
                else -> CurrencyCatalog.symbolFor(upper, isArabic = true)
            }
        } else {
            upper
        }
        return "$localized $unit"
    }

    fun currencySymbol(code: String, isArabicLocale: Boolean = defaultIsArabicLocale()): String =
        CurrencyCatalog.symbolFor(code, isArabicLocale)

    fun currencyLabel(code: String, isArabicLocale: Boolean = defaultIsArabicLocale()): String =
        CurrencyCatalog.fullLabel(code, isArabicLocale)

    fun parseAmountToMinor(raw: String, currencyCode: String): Long? =
        parseAmountToMinor(raw, CurrencyCatalog.decimalsFor(currencyCode))

    fun parseAmountToMinor(raw: String, decimals: Int = 2): Long? {
        val cleaned = normalizeToLatinDigits(raw)
            .replace("[^0-9.,]".toRegex(), "")
            .trim()
        if (cleaned.isEmpty()) return null
        val normalized = normalizeDecimalSeparators(cleaned)
        val bd = normalized.toBigDecimalOrNull() ?: return null
        return bd.movePointRight(decimals.coerceIn(0, 4))
            .setScale(0, RoundingMode.HALF_EVEN)
            .toLong()
    }

    fun normalizeDecimalSeparators(numberText: String): String {
        val trimmed = numberText.trim()
        val hasComma = trimmed.contains(',')
        val hasDot = trimmed.contains('.')
        return when {
            hasComma && hasDot -> {
                if (trimmed.lastIndexOf(',') > trimmed.lastIndexOf('.')) {
                    trimmed.replace(".", "").replace(',', '.')
                } else {
                    trimmed.replace(",", "")
                }
            }
            hasComma -> {
                val afterComma = trimmed.substringAfterLast(',')
                if (afterComma.length in 1..2) {
                    trimmed.replace(',', '.')
                } else {
                    trimmed.replace(",", "")
                }
            }
            else -> trimmed
        }
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
