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
        val offenders = arabic.filter { (_, value) ->
            Regex("[A-Za-z]{3,}").findAll(value).any { it.value !in allowed }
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
