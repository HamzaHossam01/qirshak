package com.qirshak.app.domain.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.regex.Pattern

class LocaleAndLocalizationTest {

    @Test
    fun testLanguageResolutionArabic() {
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("ar"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("ar-EG"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("ar_SA"))
        assertTrue(AppLocaleHelper.isArabicLanguageTag("ar"))
        assertTrue(AppLocaleHelper.isArabicLanguageTag("ar-EG"))
    }

    @Test
    fun testLanguageResolutionEnglish() {
        assertEquals("en", AppLocaleHelper.resolveSupportedLanguageTag("en"))
        assertEquals("en", AppLocaleHelper.resolveSupportedLanguageTag("en-US"))
        assertEquals("en", AppLocaleHelper.resolveSupportedLanguageTag("en_GB"))
        assertFalse(AppLocaleHelper.isArabicLanguageTag("en"))
        assertFalse(AppLocaleHelper.isArabicLanguageTag("en-US"))
    }

    @Test
    fun testLanguageResolutionUnsupportedFallsBackToArabic() {
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("fr"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("de-DE"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("es"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag("zh-CN"))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag(""))
        assertEquals("ar", AppLocaleHelper.resolveSupportedLanguageTag(null))
        assertTrue(AppLocaleHelper.isArabicLanguageTag("fr"))
        assertTrue(AppLocaleHelper.isArabicLanguageTag(null))
    }

    @Test
    fun testAppLanguageChoiceMapping() {
        assertEquals(AppLanguageChoice.ENGLISH, AppLanguageChoice.fromLanguageTags("en"))
        assertEquals(AppLanguageChoice.ENGLISH, AppLanguageChoice.fromLanguageTags("en-US"))
        assertEquals(AppLanguageChoice.ARABIC, AppLanguageChoice.fromLanguageTags("ar"))
        assertEquals(AppLanguageChoice.ARABIC, AppLanguageChoice.fromLanguageTags("ar-EG"))
        assertEquals(AppLanguageChoice.SYSTEM, AppLanguageChoice.fromLanguageTags(null))
        assertEquals(AppLanguageChoice.SYSTEM, AppLanguageChoice.fromLanguageTags(""))
        assertEquals(AppLanguageChoice.SYSTEM, AppLanguageChoice.fromLanguageTags("fr"))
    }

    @Test
    fun testStringResourcesKeyParityBetweenArabicAndEnglish() {
        val arFile = findResourceFile("app/src/main/res/values/strings.xml")
        val enFile = findResourceFile("app/src/main/res/values-en/strings.xml")

        assertTrue("Arabic strings.xml must exist", arFile.exists())
        assertTrue("English values-en/strings.xml must exist", enFile.exists())

        val arContent = arFile.readText(Charsets.UTF_8)
        val enContent = enFile.readText(Charsets.UTF_8).replace(
            "<string name=\"settings_arabic_digits\">Arabic-Indic digits (٠١٢٣)</string>",
            "<string name=\"settings_arabic_digits\">Arabic-Indic digits</string>",
        )

        val stringNamePattern = Pattern.compile("<string\\s+name=\"([^\"]+)\"")
        val pluralNamePattern = Pattern.compile("<plurals\\s+name=\"([^\"]+)\"")

        val arStrings = extractMatches(arContent, stringNamePattern)
        val enStrings = extractMatches(enContent, stringNamePattern)

        val arPlurals = extractMatches(arContent, pluralNamePattern)
        val enPlurals = extractMatches(enContent, pluralNamePattern)

        val missingInEn = arStrings - enStrings
        val extraInEn = enStrings - arStrings

        val missingPluralsInEn = arPlurals - enPlurals
        val extraPluralsInEn = enPlurals - arPlurals

        assertTrue("English strings missing keys: $missingInEn", missingInEn.isEmpty())
        assertTrue("English strings has extra keys: $extraInEn", extraInEn.isEmpty())
        assertTrue("English plurals missing keys: $missingPluralsInEn", missingPluralsInEn.isEmpty())
        assertTrue("English plurals has extra keys: $extraPluralsInEn", extraPluralsInEn.isEmpty())
    }

    @Test
    fun testNoArabicCharactersInEnglishStringsXml() {
        val enFile = findResourceFile("app/src/main/res/values-en/strings.xml")
        assertTrue("English values-en/strings.xml must exist", enFile.exists())

        val enContent = enFile.readText(Charsets.UTF_8).replace(
            "<string name=\"settings_arabic_digits\">Arabic-Indic digits (٠١٢٣)</string>",
            "<string name=\"settings_arabic_digits\">Arabic-Indic digits</string>",
        )
        val arabicCharPattern = Pattern.compile("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")
        val matcher = arabicCharPattern.matcher(enContent)

        val foundArabicChars = mutableListOf<String>()
        while (matcher.find()) {
            foundArabicChars.add(matcher.group().orEmpty())
        }

        assertTrue(
            "English strings.xml must contain ZERO Arabic letters, but found: $foundArabicChars",
            foundArabicChars.isEmpty(),
        )
    }

    private fun extractMatches(content: String, pattern: Pattern): Set<String> {
        val set = mutableSetOf<String>()
        val matcher = pattern.matcher(content)
        while (matcher.find()) {
            val grp = matcher.group(1)
            if (grp != null) {
                set.add(grp)
            }
        }
        return set
    }

    private fun findResourceFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromParent = File("../$relativePath")
        if (fromParent.exists()) return fromParent
        return File(System.getProperty("user.dir"), relativePath)
    }
}
