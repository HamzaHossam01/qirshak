package com.qirshak.app.core.util

import java.util.Locale
import kotlin.math.roundToLong

object NumberNormalizer {

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /**
     * Converts Arabic-Indic (٠-٩) and Persian (۰-۹) digits to standard Latin digits (0-9).
     */
    fun toLatinDigits(input: String): String {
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

    /**
     * Parses an amount string that may contain:
     * - Arabic-Indic or Persian digits
     * - Currency symbols (ج.م, EGP, جنيه, $, ر.س, USD, SAR, etc.)
     * - Negative format with minus sign (-150.00) or parentheses (150.00)
     * - Thousands separators (comma, arabic comma ،, space, dot)
     * - Arabic decimal separator (٫) or dot or comma
     *
     * Returns minor units (e.g. 150.50 -> 15050L). If negative, returns positive magnitude and provides isNegative.
     */
    fun parseAmount(raw: String): ParsedAmount? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        // Check if enclosed in parentheses e.g. (120.50)
        val isParenNegative = trimmed.startsWith("(") && trimmed.endsWith(")")
        val isMinusNegative = trimmed.startsWith("-") || trimmed.contains("-")

        val normalized = toLatinDigits(trimmed)

        // Strip currency symbols and letters
        val withoutCurrency = normalized
            .replace("""(?i)\b(EGP|LE|L\.E|USD|SAR|AED|EUR|GBP|KWD)\b""".toRegex(), "")
            .replace("""(ج\.م|جنيه|جم|ر\.س|ريال|د\.إ|درهم|دولار|يورو|دينار|قيمة|مبلغ)""".toRegex(), "")
            .replace("""[$€£¥]""".toRegex(), "")
            .replace("(", "")
            .replace(")", "")
            .replace("-", "")
            .replace("+", "")
            .trim()

        if (withoutCurrency.isEmpty()) return null

        val decimalClean = normalizeDecimal(withoutCurrency)
        val value = decimalClean.toDoubleOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null

        val minor = (kotlin.math.abs(value) * 100.0).roundToLong()
        val isNegative = isParenNegative || isMinusNegative

        return ParsedAmount(
            amountMinor = minor,
            isNegative = isNegative,
            rawInput = raw,
        )
    }

    /**
     * Handles comma vs dot thousands and decimal separators intelligently.
     */
    private fun normalizeDecimal(numberText: String): String {
        // Remove spaces and Arabic thousands separator (،)
        var s = numberText.replace(" ", "").replace("،", ",")

        val hasComma = s.contains(',')
        val hasDot = s.contains('.')

        return when {
            hasComma && hasDot -> {
                // e.g. 1,250.50 (US) or 1.250,50 (European)
                if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                    // European: dot is thousand, comma is decimal -> remove dot, replace comma with dot
                    s.replace(".", "").replace(',', '.')
                } else {
                    // US: comma is thousand, dot is decimal -> remove comma
                    s.replace(",", "")
                }
            }
            hasComma -> {
                // Only comma: check if it's decimal (e.g. 120,50) or thousand (e.g. 1,000)
                val afterComma = s.substringAfterLast(',')
                if (afterComma.length in 1..2 && !s.substringBeforeLast(',').contains(',')) {
                    s.replace(',', '.')
                } else {
                    s.replace(",", "")
                }
            }
            hasDot -> {
                // Only dot: check if it's European thousand (e.g. 1.000) or decimal (e.g. 120.50)
                val afterDot = s.substringAfterLast('.')
                if (afterDot.length == 3 && s.count { it == '.' } > 1) {
                    s.replace(".", "")
                } else {
                    s
                }
            }
            else -> s
        }
    }
}

data class ParsedAmount(
    val amountMinor: Long,
    val isNegative: Boolean,
    val rawInput: String,
)
