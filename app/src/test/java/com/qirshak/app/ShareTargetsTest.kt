package com.qirshak.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * «مشاركة إلى قرشك» لازم تكون مسجّلة في المانيفست فعلًا: رسالة بنك، صورة، كشف حساب PDF،
 * وفتح كشف حساب من مدير الملفات. الاختبار بيسأل نظام أندرويد نفسه مين اللي بيتعرض.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ShareTargetsTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun qirshakOfferedFor(intent: Intent): Boolean =
        context.packageManager.queryIntentActivities(intent, 0)
            .any { it.activityInfo?.packageName == context.packageName }

    @Test
    fun `a shared bank message opens in Qirshak`() {
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
        assertTrue("رسالة نصية", qirshakOfferedFor(intent))
    }

    @Test
    fun `a shared picture opens in Qirshak`() {
        assertTrue("صورة", qirshakOfferedFor(Intent(Intent.ACTION_SEND).setType("image/jpeg")))
        assertTrue("سكرين شوت", qirshakOfferedFor(Intent(Intent.ACTION_SEND).setType("image/png")))
    }

    @Test
    fun `several shared pictures open in Qirshak`() {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/png")
        assertTrue("أكتر من صورة", qirshakOfferedFor(intent))
    }

    @Test
    fun `a shared statement pdf opens in Qirshak`() {
        assertTrue("PDF", qirshakOfferedFor(Intent(Intent.ACTION_SEND).setType("application/pdf")))
    }

    @Test
    fun `a statement opened from another app can come to Qirshak`() {
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(
            Uri.parse("content://com.android.providers.downloads.documents/document/42"),
            "application/pdf",
        )
        assertTrue("فتح كشف حساب", qirshakOfferedFor(intent))
    }
}
