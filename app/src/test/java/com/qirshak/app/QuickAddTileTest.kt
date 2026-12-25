package com.qirshak.app

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.service.QuickAddTileService
import com.qirshak.app.service.quickAddIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * بلاطة شريط الإعدادات السريع: مسجّلة بالصلاحية الصح، وبتفتح نفس مسار «مصروف جديد» اللي
 * بيستخدمه اختصار الأيقونة — مش شاشة تانية.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class QuickAddTileTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `the tile opens the add-expense route`() {
        val intent = quickAddIntent(context)

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Intent.ACTION_MAIN, intent.action)
        assertEquals(
            "add_manual",
            intent.getStringExtra(NotificationHelper.EXTRA_OPEN_ROUTE),
        )
        assertTrue(
            "بتفتح النشاط من برّه التطبيق",
            (intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0,
        )
    }

    @Test
    fun `the tile service is declared with the quick settings permission and filter`() {
        val info = context.packageManager.getServiceInfo(
            ComponentName(context, QuickAddTileService::class.java),
            PackageManager.GET_META_DATA,
        )

        assertNotNull(info)
        assertEquals("android.permission.BIND_QUICK_SETTINGS_TILE", info.permission)
        assertTrue("مصدّرة للنظام", info.exported)

        val offered = context.packageManager.queryIntentServices(
            Intent("android.service.quicksettings.action.QS_TILE"),
            0,
        )
        assertTrue(
            "النظام بيلاقيها كبلاطة إعدادات سريعة",
            offered.any { it.serviceInfo?.name == QuickAddTileService::class.java.name },
        )
    }
}
