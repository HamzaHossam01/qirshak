package com.qirshak.app.core.util

import android.content.Context
import android.net.Uri
import com.qirshak.app.R
import java.io.InputStream

sealed class PdfExtractResult {
    data class Success(val text: String) : PdfExtractResult()
    data class Error(val message: String) : PdfExtractResult()
    data object LibraryNotAvailable : PdfExtractResult()
}

/**
 * Extracts plain text from PDF files using reflection if `pdfbox-android` is available.
 * If not present in the runtime classpath, safely returns [PdfExtractResult.LibraryNotAvailable]
 * so the UI can inform the user to paste the statement text or use CSV/TXT.
 */
object PdfExtractor {

    private const val PDFBOX_DOC_CLASS = "com.tom_roush.pdfbox.pdmodel.PDDocument"
    private const val PDFBOX_STRIPPER_CLASS = "com.tom_roush.pdfbox.text.PDFTextStripper"

    fun isPdfBoxAvailable(): Boolean = runCatching {
        Class.forName(PDFBOX_DOC_CLASS)
        true
    }.getOrDefault(false)

    fun extractText(context: Context, uri: Uri): PdfExtractResult {
        if (!isPdfBoxAvailable()) {
            return PdfExtractResult.LibraryNotAvailable
        }
        val locCtx = LocaleController.localizedContext(context)

        return try {
            val docClass = Class.forName(PDFBOX_DOC_CLASS)
            val stripperClass = Class.forName(PDFBOX_STRIPPER_CLASS)

            val inputStream: InputStream = locCtx.contentResolver.openInputStream(uri)
                ?: return PdfExtractResult.Error(locCtx.getString(R.string.pdf_open_error))

            inputStream.use { stream ->
                val loadMethod = docClass.getMethod("load", InputStream::class.java)
                val document = loadMethod.invoke(null, stream)

                try {
                    val stripper = stripperClass.getDeclaredConstructor().newInstance()
                    val getTextMethod = stripperClass.getMethod("getText", docClass)
                    val text = getTextMethod.invoke(stripper, document) as? String ?: ""
                    PdfExtractResult.Success(text.trim())
                } finally {
                    val closeMethod = docClass.getMethod("close")
                    closeMethod.invoke(document)
                }
            }
        } catch (e: ClassNotFoundException) {
            PdfExtractResult.LibraryNotAvailable
        } catch (e: NoClassDefFoundError) {
            PdfExtractResult.LibraryNotAvailable
        } catch (e: Exception) {
            PdfExtractResult.Error(
                locCtx.getString(R.string.pdf_process_error, e.localizedMessage ?: locCtx.getString(R.string.unknown))
            )
        }
    }
}
