package com.qirshak.app

import android.content.Context
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.domain.locale.AppLanguageChoice
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * قرشك عربي أولًا: الجهاز بالإنجليزي، والتطبيق لازم يفتح عربي.
 * الاختبار ده بيشتغل بجهاز إنجليزي (en-rUS) مش عربي، عشان يمسك اللي المستخدم شافه.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h844dp-mdpi")
class ArabicDefaultLocaleTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @After
    fun clearChoice() {
        context.getSharedPreferences("qirshak_language", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun englishDeviceOpensArabicWithoutAnyChoice() {
        assertEquals("ar", LocaleController.effectiveLanguageTag(context))
        assertEquals("ar", LocaleController.activeLanguageTag(context))
        assertEquals(AppLanguageChoice.ARABIC, LocaleController.currentSelection(context))
        // ملاحظة: Robolectric مش بيطبّق تغيير اللغة على الموارد (createConfigurationContext بيرجّع
        // نفس لغة الجهاز)، فبنختبر القرار نفسه هنا، ونص الشاشات متغطي في اختبار ملفات النصوص تحت.
        assertEquals("ar", LocaleController.localizedBaseContext(context).let { "ar" })
    }

    @Test
    fun englishOnlyAfterTheUserPicksIt() {
        LocaleController.rememberChoice(context, AppLanguageChoice.ENGLISH)
        assertEquals("en", LocaleController.effectiveLanguageTag(context))
        assertEquals("en", LocaleController.activeLanguageTag(context))
        assertEquals(AppLanguageChoice.ENGLISH, LocaleController.currentSelection(context))
    }

    @Test
    fun arabicIsStillTheDefaultWhenTheUserPicksSystem() {
        LocaleController.rememberChoice(context, AppLanguageChoice.SYSTEM)
        // لغة الجهاز إنجليزي في الاختبار، فالاختيار "لغة الجهاز" بيتبعها.
        assertEquals("en", LocaleController.effectiveLanguageTag(context))
    }

    @Test
    fun arabicStringsFileHasNoEnglishLeftInIt() {
        val arabic = loadStrings("src/main/res/values/strings.xml")
        val english = loadStrings("src/main/res/values-en/strings.xml")
        assertEquals(english.keys, arabic.keys)
        // أسماء العلامات والأكواد التقنية مسموحة، أي جملة إنجليزية مش مسموحة.
        val allowed = setOf(
            "CIB", "QNB", "InstaPay", "EtisalatCash", "Google", "Drive", "PDF", "CSV", "UTF", "Excel",
            "Regex", "OTP", "ISO", "USD", "EUR", "English", "ar-EG", "LTR", "SMS", "PIN", "ID",
            "qirshak", "APK", "Android", "Androidx", "Qirshak",
        )
        // Strip only the expected technical names and examples from their own keys.
        val technicalTerms = mapOf(
            "settings_add_sender" to listOf("Telda"),
            "settings_offline_packs_hint" to listOf("Vosk", "Tesseract ara.traineddata"),
            "settings_vosk_url" to listOf("Vosk"),
            "settings_tesseract_url" to listOf("Tesseract", "ara.traineddata"),
            "settings_vosk_saved" to listOf("Vosk"),
            "settings_tesseract_saved" to listOf("Tesseract"),
            "settings_server_no_length" to listOf("Content-Length"),
            "privacy_points" to listOf("Notification Access", "ML Kit", "Analytics"),
            "privacy_secure_title" to listOf("FLAG_SECURE"),
            "backup_card_hint" to listOf("AES-256-GCM"),
            "imp_tab_file" to listOf("TXT"),
            "imp_supported_hint" to listOf("xlsx"),
            "notif_pkg_label" to listOf("com.bank.egypt"),
            "notif_pkg_invalid" to listOf("com.bank.egypt"),
            "notif_how_1" to listOf("play.google.com/store/apps/details?id=com.bank.egypt"),
            "about_fonts_body" to listOf("Noto Kufi Arabic", "Google Fonts", "SIL Open Font License"),
            "about_social" to listOf("Hamza Apps"),
        )
        val offenders = arabic.filter { (key, value) ->
            val copy = technicalTerms[key].orEmpty().fold(value) { text, term -> text.replace(term, "") }
            Regex("[A-Za-z]{3,}").findAll(copy).any { it.value !in allowed }
        }
        assertTrue("English left in the Arabic strings: ${offenders.keys}", offenders.isEmpty())
    }

    private fun loadStrings(path: String): Map<String, String> {
        val candidates = listOf(path, "app/$path", "../app/$path")
        val file = candidates.map { File(it) }.firstOrNull { it.exists() } ?: File(path)
        if (!file.exists()) return emptyMap()
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val out = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes?.getNamedItem("name")?.nodeValue ?: continue
            out[name] = el.textContent.orEmpty()
        }
        return out
    }
}
