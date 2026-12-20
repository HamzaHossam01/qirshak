package com.qirshak.app.data.ocr

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads printed Arabic receipts on the device with Tesseract.
 *
 * The language data ships inside the APK, so this needs no network and no Play
 * Services. Everything here is best effort: a receipt that reads badly is
 * corrected by hand on the review screen, which stays the main way in.
 */
class TesseractArabicReader(private val context: Context) {

    private val dataDir: File by lazy { File(context.filesDir, "tesseract") }
    private val prepared = AtomicBoolean(false)

    /** Copies ara.traineddata out of the APK once, where Tesseract can open it. */
    private fun prepareData(): Boolean {
        if (prepared.get()) return true
        synchronized(this) {
            if (prepared.get()) return true
            val tessdata = File(dataDir, "tessdata")
            if (!tessdata.exists()) tessdata.mkdirs()
            val target = File(tessdata, ARABIC_DATA_FILE)
            if (!target.exists() || target.length() < MIN_DATA_BYTES) {
                runCatching {
                    context.assets.open("tessdata/$ARABIC_DATA_FILE").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }.onFailure { return false }
            }
            prepared.set(target.exists() && target.length() >= MIN_DATA_BYTES)
            return prepared.get()
        }
    }

    /**
     * Reads the picture and returns the raw text Tesseract saw, or null when the
     * language data is unavailable. Blank output comes back as an empty string.
     */
    suspend fun read(bitmap: Bitmap): String? = withContext(Dispatchers.Default) {
        if (!prepareData()) return@withContext null
        var api: TessBaseAPI? = null
        try {
            // الإنشاء نفسه جوه الحارس: لو المكتبة الأصلية مش موجودة على الجهاز،
            // الخطأ بيطلع هنا (UnsatisfiedLinkError) وبيتحوّل لـnull بدل ما يقفل التطبيق.
            val reader = TessBaseAPI()
            api = reader
            if (!reader.init(dataDir.absolutePath, ARABIC_LANGUAGE)) return@withContext null
            reader.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            reader.setImage(bitmap)
            reader.getUTF8Text().orEmpty()
        } catch (error: Throwable) {
            // أي فشل في المحرك الأصلي (مكتبة ناقصة أو ملف لغة تالف) بيرجع null،
            // والمستدعي بيقول للمستخدم إن الصورة مش مقروءة بدل ما التطبيق يقفل.
            null
        } finally {
            api?.let { created -> runCatching { created.recycle() } }
        }
    }

    companion object {
        const val ARABIC_LANGUAGE = "ara"
        private const val ARABIC_DATA_FILE = "ara.traineddata"
        private const val MIN_DATA_BYTES = 100_000L
    }
}
