package com.qirshak.app

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.preferences.PreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.DayOfWeek

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class WeeklySummaryRobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var prefsRepo: PreferencesRepository

    @Before
    fun setup() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        context = app
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        prefsRepo = PreferencesRepository(context, testPreferencesStore(context))
        prefsRepo.clearAll()
    }

    @Test
    fun `weekStartDay defaults to Friday and persists changes cleanly`() = runBlocking {
        val initial = prefsRepo.getSnapshot()
        assertEquals(DayOfWeek.FRIDAY.value, initial.weekStartDay)
        assertFalse(initial.weeklySummaryNotifEnabled)

        prefsRepo.setWeekStartDay(DayOfWeek.SATURDAY.value)
        prefsRepo.setWeeklySummaryNotifEnabled(true)

        val updated = prefsRepo.getSnapshot()
        assertEquals(DayOfWeek.SATURDAY.value, updated.weekStartDay)
        assertTrue(updated.weeklySummaryNotifEnabled)
    }

    @Test
    fun `weekly summary notification supports privacy mask and lock-screen redaction`() {
        NotificationHelper.createChannels(context)
        NotificationHelper.showWeeklySummaryNotification(
            context = context,
            totalExpenseMinor = 250_000L,
            headline = "وفرت ٢٠٪ عن الأسبوع اللي فات",
            useArabicDigits = true,
            isPrivacyMaskEnabled = true,
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = shadowOf(nm).getNotification(4002)
        assertNotNull(notif)
        assertEquals(Notification.VISIBILITY_PRIVATE, notif.visibility)
        val text = notif.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertTrue(text.contains("••••"))
        val publicText = notif.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(publicText.any { it.isDigit() })
    }
}
