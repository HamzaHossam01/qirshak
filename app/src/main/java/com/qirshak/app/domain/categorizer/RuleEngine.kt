package com.qirshak.app.domain.categorizer

import com.qirshak.app.data.local.dao.CategoryRuleDao
import com.qirshak.app.data.local.entity.CategoryRuleEntity

object RuleEngine {

    // Regex matching Arabic diacritics / tashkeel: Fatha, Damma, Kasra, Sukun, Shadda, Tanween, Tatweel
    private val TASHKEEL_REGEX = Regex("""[\u064B-\u065F\u0670\u0640]""")

    /**
     * Normalizes Arabic text for consistent rule matching:
     * 1. Strips Tashkeel (harakat / diacritics / tatweel).
     * 2. Unifies Alif forms (أ, إ, آ, ٱ -> ا).
     * 3. Unifies Yaa forms (ى, ئ -> ي).
     * 4. Unifies Taa Marbuta (ة -> ه).
     * 5. Lowercases Latin characters.
     * 6. Collapses multiple whitespace.
     */
    fun normalizeArabic(input: String): String {
        if (input.isBlank()) return ""
        val withoutTashkeel = TASHKEEL_REGEX.replace(input, "")
        val sb = StringBuilder(withoutTashkeel.length)
        for (ch in withoutTashkeel) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى', 'ئ' -> sb.append('ي')
                'ة' -> sb.append('ه')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
            .lowercase()
            .replace("""\s+""".toRegex(), " ")
            .trim()
    }

    /**
     * Matches the normalized description against rules, sorting by longest pattern first.
     * Returns the matched categoryId or null if no rule matched.
     */
    fun matchCategory(
        rawDescription: String,
        rules: List<CategoryRuleEntity>,
    ): Long? {
        val normalizedDesc = normalizeArabic(rawDescription)
        if (normalizedDesc.isEmpty() || rules.isEmpty()) return null

        // Sort by longest pattern length first to ensure more specific rules match before general ones
        val sortedRules = rules.sortedByDescending { it.pattern.length }

        for (rule in sortedRules) {
            val normalizedPattern = normalizeArabic(rule.pattern)
            if (normalizedPattern.isNotEmpty() && normalizedDesc.contains(normalizedPattern)) {
                return rule.categoryId
            }
        }
        return null
    }

    /**
     * Resolves category using Room database snapshot of rules, or falls back to null.
     */
    suspend fun resolveCategory(
        rawDescription: String,
        dao: CategoryRuleDao?,
    ): Long? {
        if (dao == null || rawDescription.isBlank()) return null
        val rules = dao.getAllSnapshot()
        return matchCategory(rawDescription, rules)
    }
}
