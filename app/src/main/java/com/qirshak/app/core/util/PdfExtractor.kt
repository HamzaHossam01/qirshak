package com.qirshak.app.core.util

import android.content.Context
import android.net.Uri
import com.qirshak.app.R
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream

sealed class PdfExtractResult {
    data class Success(val text: String, val pages: Int = 0) : PdfExtractResult()
    data class Error(val message: String) : PdfExtractResult()
    data object LibraryNotAvailable : PdfExtractResult()
}

/**
 * كشف الحساب بييجي من البنك في الغالب ملف PDF، والنص اللي جواه هو نفسه نص الرسايل اللي
 * الاستيراد بيفهمه. القراءة هنا على الجهاز: PDFBox مدمج في التطبيق (نسخة أندرويد، من غير
 * أي كود أصلي ومن غير إنترنت)، وبيطلّع نص الصفحات اللي فيه طبقة نص أصلًا.
 *
 * الملفات المصوّرة (سكان) مالهاش طبقة نص، فبترجع [Error] برسالة واضحة بدل نص فاضي —
 * المستخدم يقدر يستخدم صورة بدل الـPDF في الحالة دي.
 */
object PdfExtractor {

    /** صفحات كتير أوي مش كشف حساب، وقراءتها بتاكل وقت من غير فايدة. */
    private const val MAX_PAGES = 120

    /** نص أطول من ده مش هيفيد المعاينة، وبيتقطع عند أول حد. */
    private const val MAX_TEXT_CHARS = 600_000

    @Volatile
    private var resourcesReady = false

    private fun ensureResources(context: Context) {
        if (resourcesReady) return
        synchronized(this) {
            if (resourcesReady) return
            // الموارد (خطوط العرض) مش محتاجة للقراءة، لكن تهيئتها مرة واحدة بتمنع أي
            // NoClassDefFoundError متأخر لو الكود احتاجها.
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            resourcesReady = true
        }
    }

    fun isPdfBoxAvailable(): Boolean = runCatching {
        Class.forName("com.tom_roush.pdfbox.pdmodel.PDDocument")
        true
    }.getOrDefault(false)

    fun extractText(context: Context, uri: Uri): PdfExtractResult {
        ensureResources(context)
        val locCtx = LocaleController.localizedContext(context)
        val stream = runCatching { locCtx.contentResolver.openInputStream(uri) }.getOrNull()
            ?: return PdfExtractResult.Error(locCtx.getString(R.string.pdf_open_error))
        return stream.use { extractText(locCtx, it) }
    }

    fun extractText(context: Context, stream: InputStream): PdfExtractResult {
        ensureResources(context)
        val locCtx = LocaleController.localizedContext(context)
        return try {
            PDDocument.load(stream).use { document ->
                if (document.isEncrypted) {
                    // مقفول بكلمة سر: مفيش تخمين ولا كسر، ورسالة تقول للمستخدم يعمل إيه.
                    return PdfExtractResult.Error(locCtx.getString(R.string.pdf_locked))
                }
                val pages = document.numberOfPages
                if (pages <= 0) {
                    return PdfExtractResult.Error(locCtx.getString(R.string.pdf_empty))
                }
                val stripper = PDFTextStripper()
                stripper.sortByPosition = true
                if (pages > MAX_PAGES) {
                    stripper.startPage = 1
                    stripper.endPage = MAX_PAGES
                }
                val text = stripper.getText(document).orEmpty()
                val trimmed = text.trim()
                if (trimmed.isBlank()) {
                    // ملف مصوّر: مفيش طبقة نص أصلًا.
                    return PdfExtractResult.Error(locCtx.getString(R.string.pdf_no_text))
                }
                PdfExtractResult.Success(
                    text = trimmed.take(MAX_TEXT_CHARS),
                    pages = pages,
                )
            }
        } catch (locked: InvalidPasswordException) {
            PdfExtractResult.Error(locCtx.getString(R.string.pdf_locked))
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            PdfExtractResult.Error(
                locCtx.getString(R.string.pdf_process_error, error.message ?: error.javaClass.simpleName),
            )
        }
    }
}
