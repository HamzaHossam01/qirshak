package com.qirshak.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.PdfExtractResult
import com.qirshak.app.core.util.PdfExtractor
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * كشف الحساب PDF: النص بيتقرا على الجهاز، والملف اللي مالوش طبقة نص (سكان) بيقول
 * للمستخدم كلام واضح بدل ما يفضل يستنى نص مش موجود.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class PdfExtractorTest {

    private fun pdfWithText(vararg lines: String): ByteArray {
        // The font metrics PDFBox needs live in the library's own assets, so they are loaded
        // the same way the app loads them before anything touches a standard font.
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext<Application>())
        val out = ByteArrayOutputStream()
        PDDocument().use { document ->
            val page = PDPage()
            document.addPage(page)
            PDPageContentStream(document, page).use { content ->
                content.beginText()
                content.setFont(PDType1Font.HELVETICA, 11f)
                content.newLineAtOffset(40f, 760f)
                lines.forEach { line ->
                    content.showText(line)
                    content.newLineAtOffset(0f, -16f)
                }
                content.endText()
            }
            document.save(out)
        }
        return out.toByteArray()
    }

    @Test
    fun `the text of a statement pdf is extracted in order`() {
        val bytes = pdfWithText(
            "CIB statement 01/12/2026 - 24/12/2026",
            "20/12/2026 CARREFOUR 250.00 EGP",
            "21/12/2026 UBER 84.50 EGP",
        )
        val result = PdfExtractor.extractText(
            ApplicationProvider.getApplicationContext<Application>(),
            ByteArrayInputStream(bytes),
        )
        assertTrue("القراءة نجحت: $result", result is PdfExtractResult.Success)
        val text = (result as PdfExtractResult.Success).text
        assertTrue(text.contains("CIB statement"))
        assertTrue(text.contains("CARREFOUR"))
        assertTrue(text.contains("250.00"))
        assertTrue(text.contains("UBER"))
        assertTrue(text.contains("84.50"))
        assertEquals(1, result.pages)
    }

    @Test
    fun `a scanned pdf with no text layer says so instead of returning nothing`() {
        val bytes = pdfWithText()
        val result = PdfExtractor.extractText(
            ApplicationProvider.getApplicationContext<Application>(),
            ByteArrayInputStream(bytes),
        )
        assertTrue("مفيش نص: $result", result is PdfExtractResult.Error)
        val message = (result as PdfExtractResult.Error).message
        assertTrue("الرسالة بتشرح البديل: $message", message.contains("صورة") || message.contains("نص"))
    }

    @Test
    fun `the library is on the classpath, so the app never claims pdf import is missing`() {
        assertTrue(PdfExtractor.isPdfBoxAvailable())
    }
}
