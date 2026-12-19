package com.qirshak.app

import android.app.Application
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.ocr.TesseractArabicReader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * قراءة صورة الفاتورة لازم تفشل بهدوء لما المحرك مش قادر يشتغل (مكتبة ناقصة على الجهاز،
 * أو صورة مش مقروءة). قبل كده إنشاء المحرك كان بره الحارس، فالفشل كان بيقفل التطبيق
 * ويرجّع المستخدم للشاشة الرئيسية.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar-rEG")
class ReceiptImageSafetyTest {

    @Test
    fun `reading a photo returns null instead of throwing when the engine cannot start`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val reader = TesseractArabicReader(context)

        val text = runBlocking { reader.read(bitmap) }

        // على بيئة الاختبار مفيش مكتبة Tesseract أصلية، فالمتوقع null مش استثناء.
        assertNull("الفشل بيرجع null بدل ما يرمي", text)
    }
}
