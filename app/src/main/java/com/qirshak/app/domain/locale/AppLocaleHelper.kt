package com.qirshak.app.domain.locale

enum class AppLanguageChoice(val languageTag: String?) {
    SYSTEM(null),
    ARABIC("ar"),
    ENGLISH("en"),
    ;

    companion object {
        fun fromLanguageTags(tags: String?): AppLanguageChoice {
            val clean = tags?.trim().orEmpty()
            if (clean.isEmpty()) return SYSTEM
            val primary = clean.substringBefore(',').substringBefore('-').substringBefore('_').lowercase()
            return when (primary) {
                "en" -> ENGLISH
                "ar" -> ARABIC
                else -> SYSTEM
            }
        }
    }
}

object AppLocaleHelper {

    /**
     * Resolves an arbitrary locale or language tag to one of our two supported app languages ("ar" or "en").
     * Any unsupported language falls back to Arabic ("ar") because res/values/ is Arabic.
     */
    fun resolveSupportedLanguageTag(languageTag: String?): String {
        val clean = languageTag?.trim().orEmpty()
        if (clean.isEmpty()) return "ar"
        val primary = clean
            .substringBefore(',')
            .substringBefore('-')
            .substringBefore('_')
            .lowercase()
        return when (primary) {
            "en" -> "en"
            "ar" -> "ar"
            else -> "ar"
        }
    }

    fun isArabicLanguageTag(languageTag: String?): Boolean =
        resolveSupportedLanguageTag(languageTag) == "ar"
}
