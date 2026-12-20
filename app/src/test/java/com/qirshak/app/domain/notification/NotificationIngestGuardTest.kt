package com.qirshak.app.domain.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationIngestGuardTest {

    private lateinit var context: Context
    private val t0 = 1_700_000_000_000L

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        NotificationIngestGuard.clear(context)
    }

    @Test
    fun `one notification delivery is only ever handled once`() {
        val fp = NotificationIngestGuard.fingerprint("com.cibeg.ddc1.digitalbanking.live", "CIB", "تم خصم 250 جنيه", t0)
        assertFalse(NotificationIngestGuard.seenOrRecord(context, fp, t0))
        assertTrue(NotificationIngestGuard.seenOrRecord(context, fp, t0 + 2_000L))
    }

    @Test
    fun `a different post time is a different delivery, and the text decides`() {
        val first = NotificationIngestGuard.fingerprint("com.cibeg.ddc1.digitalbanking.live", "CIB", "تم خصم 250 جنيه", t0)
        val later = NotificationIngestGuard.fingerprint("com.cibeg.ddc1.digitalbanking.live", "CIB", "تم خصم 250 جنيه", t0 + 60_000L)
        assertFalse(NotificationIngestGuard.seenOrRecord(context, first, t0))
        assertFalse(NotificationIngestGuard.seenOrRecord(context, later, t0 + 60_000L))
    }

    @Test
    fun `whitespace and case in the same notification do not make a new one`() {
        val a = NotificationIngestGuard.fingerprint("com.egyptianbanks.instapay", "InstaPay", "تم  دفع 180 جنيه", t0)
        val b = NotificationIngestGuard.fingerprint("com.egyptianbanks.instapay", "InstaPay", "تم دفع 180 جنيه", t0)
        assertEquals(a, b)
    }

    @Test
    fun `a dropped notification is kept with its reason and preview`() {
        NotificationIngestGuard.recordDropped(context, "com.android.systemui", "PROMO_OR_NO_TRANSACTION", "تم تثبيت ٣ تطبيقات", t0)
        val log = NotificationIngestGuard.droppedLog(context)
        assertEquals(1, log.size)
        assertEquals("com.android.systemui", log.first().packageName)
        assertEquals("PROMO_OR_NO_TRANSACTION", log.first().reason)
        assertTrue(log.first().preview.contains("تطبيقات"))
    }

    @Test
    fun `the log keeps the newest first and stays bounded`() {
        repeat(NotificationIngestGuard.LOG_MAX_ENTRIES + 5) { index ->
            NotificationIngestGuard.recordDropped(context, "com.cibeg.ddc1.digitalbanking.live", "NO_AMOUNT", "نص $index", t0 + index)
        }
        val log = NotificationIngestGuard.droppedLog(context)
        assertEquals(NotificationIngestGuard.LOG_MAX_ENTRIES, log.size)
        assertEquals("نص ${NotificationIngestGuard.LOG_MAX_ENTRIES + 4}", log.first().preview)
    }
}
