package com.qirshak.app.core.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateNormalizer {

    private val arabicMonthMap = mapOf(
        "يناير" to 1, "فبراير" to 2, "مارس" to 3, "أبريل" to 4, "ابريل" to 4,
        "مايو" to 5, "يونيو" to 6, "يوليو" to 7, "أغسطس" to 8, "اغسطس" to 8,
        "سبتمبر" to 9, "أكتوبر" to 10, "اكتوبر" to 10, "نوفمبر" to 11, "ديسمبر" to 12,
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
        "january" to 1, "february" to 2, "march" to 3, "april" to 4,
        "june" to 6, "july" to 7, "august" to 8, "september" to 9,
        "october" to 10, "november" to 11, "december" to 12
    )

    // Formatter list ordered with Egyptian convention (day first when ambiguous)
    private val patternFormatters = listOf(
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "dd.MM.yyyy",
        "d/M/yyyy",
        "d-M-yyyy",
        "d/M/yy",
        "d-M-yy",
        "yyyy/MM/dd",
        "yyyy-M-d",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "dd/MM/yyyy HH:mm:ss",
        "dd/MM/yyyy HH:mm",
        "dd-MM-yyyy HH:mm:ss",
        "dd-MM-yyyy HH:mm",
    ).map { DateTimeFormatter.ofPattern(it, Locale.US) }

    fun parseDate(raw: String): Long? {
        val cleaned = NumberNormalizer.toLatinDigits(raw.trim())
            .replace("""[,\t]""".toRegex(), " ")
            .replace("""\s+""".toRegex(), " ")
            .trim()

        if (cleaned.isEmpty()) return null

        // Try standard formatters
        for (formatter in patternFormatters) {
            val ts = runCatching {
                if (formatter.toString().contains("HH")) {
                    LocalDateTime.parse(cleaned, formatter)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                } else {
                    LocalDate.parse(cleaned, formatter)
                        .atTime(12, 0)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }
            }.getOrNull()
            if (ts != null) return ts
        }

        // Try verbal/month-name date e.g. "15 مايو 2025" or "15 May 2025" or "15-May-2025"
        val tokens = cleaned.split(" ", "-", "/").filter { it.isNotBlank() }
        if (tokens.size >= 3) {
            val day = tokens[0].toIntOrNull()
            val month = arabicMonthMap[tokens[1].lowercase(Locale.ROOT)] ?: tokens[1].toIntOrNull()
            var year = tokens[2].toIntOrNull()
            if (year != null && year in 0..99) {
                year += 2000
            }
            if (day != null && month != null && year != null && year in 1990..2100 && month in 1..12 && day in 1..31) {
                return runCatching {
                    LocalDate.of(year, month, day)
                        .atTime(12, 0)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }.getOrNull()
            }
        }

        return null
    }
}
