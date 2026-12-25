package com.qirshak.app

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * اختصارات الأيقونة (ضغط مطوّل): كل اختصار بيفتح مسار موجود في التطبيق فعلًا،
 * مفيش اختصار بيوعد بشاشة مش موجودة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LauncherShortcutsTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private data class Shortcut(
        val id: String,
        val route: String?,
        val targetClass: String?,
        val targetPackage: String?,
    )

    private fun readShortcuts(): List<Shortcut> {
        val parser = context.resources.getXml(R.xml.shortcuts)
        val shortcuts = mutableListOf<Shortcut>()
        var id: String? = null
        var route: String? = null
        var targetClass: String? = null
        var targetPackage: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "shortcut" -> {
                        id = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "shortcutId")
                        route = null
                        targetClass = null
                        targetPackage = null
                    }
                    "intent" -> {
                        targetPackage = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "targetPackage")
                        targetClass = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "targetClass")
                    }
                    "extra" -> {
                        val name = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")
                        if (name == NotificationHelper.EXTRA_OPEN_ROUTE) {
                            route = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "value")
                        }
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "shortcut") {
                    shortcuts += Shortcut(id.orEmpty(), route, targetClass, targetPackage)
                }
            }
            event = parser.next()
        }
        return shortcuts
    }

    @Test
    fun `every launcher shortcut opens a route the app already has`() {
        val knownRoutes = setOf("add_manual", "voice", "receipt", "expenses")
        val shortcuts = readShortcuts()

        assertTrue("فيه اختصارات", shortcuts.size >= 4)
        assertEquals("مفيش اختصار مكرر", shortcuts.size, shortcuts.map { it.id }.toSet().size)
        shortcuts.forEach { shortcut ->
            assertNotNull("${shortcut.id}: مسار", shortcut.route)
            assertTrue(
                "${shortcut.id}: المسار ${shortcut.route} مش مسار معروف",
                shortcut.route in knownRoutes,
            )
            assertEquals("com.qirshak.app", shortcut.targetPackage)
            assertEquals("com.qirshak.app.MainActivity", shortcut.targetClass)
        }
    }

    @Test
    fun `the manifest points the launcher at the shortcuts file`() {
        val info = context.packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            PackageManager.GET_META_DATA,
        )

        assertNotNull(info.metaData)
        assertEquals(R.xml.shortcuts, info.metaData.getInt("android.app.shortcuts"))
    }
}
