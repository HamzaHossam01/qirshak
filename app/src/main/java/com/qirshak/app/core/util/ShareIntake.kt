package com.qirshak.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import java.util.Locale

/**
 * اللي المستخدم بيبعته لقرشك من تطبيق تاني (زرار «مشاركة»).
 *
 * - نص رسالة بنك → شاشة لصق الرسالة زي ما هي.
 * - صورة (سكرين شوت رسايل أو صورة فاتورة) → شاشة قراءة الصورة على الجهاز.
 * - ملف PDF (كشف حساب) → استيراد كشف الحساب.
 *
 * الملفات بتتنسخ لمخزن التطبيق المؤقت قبل ما الشاشة تفتح: إذن القراءة اللي التطبيق التاني
 * بيديه لينا بيخلص مع النشاط، والنسخة دي بتفضل متاحة لو الشاشة اتعادت.
 */
sealed interface SharedIntake {
    data class Text(val text: String) : SharedIntake
    data class Image(val file: File) : SharedIntake
    /** أكتر من صورة في مشاركة واحدة: سكرين شوتات رسايل ورا بعضها. */
    data class Images(val files: List<File>) : SharedIntake
    data class Pdf(val file: File) : SharedIntake
}

object ShareIntake {

    /** نص المشاركة بيتقص قبل ما يوصل للمحلّل: مش هنستقبل ملف نصي بحجم تطبيق. */
    const val MAX_SHARED_TEXT_CHARS = 4_000

    /** صورة أو كشف حساب أكبر من كده مش محتاجينه، والنسخ بيتوقف عند الحد. */
    const val MAX_SHARED_FILE_BYTES = 24L * 1024L * 1024L

    private const val DIR_NAME = "share_intake"

    /** سقف الصور في مشاركة واحدة: أكتر من كده مش مشاركة، وقراءة كل صورة بتاخد وقت. */
    const val MAX_SHARED_IMAGES = 6

    /**
     * عدد النسخ اللي بتفضل في المخزن المؤقت. لازم يبقى أكبر من MAX_SHARED_IMAGES: التنضيف
     * بيحصل بعد كل نسخة، فلو الحد أقل من عدد صور المشاركة الواحدة كان بيمسح أول صور
     * المشاركة قبل ما الشاشة تقراها.
     */
    private const val KEEP_FILES = MAX_SHARED_IMAGES + 4

    fun read(context: Context, intent: Intent?): SharedIntake? {
        if (intent == null) return null
        // «افتح باستخدام» على كشف حساب من مدير الملفات أو من التنزيلات: نفس مسار المشاركة.
        if (intent.action == Intent.ACTION_VIEW) {
            val viewed = intent.data ?: return null
            val looksLikePdf = intent.type?.equals("application/pdf", ignoreCase = true) == true ||
                viewed.lastPathSegment?.endsWith(".pdf", ignoreCase = true) == true
            if (!looksLikePdf) return null
            val file = copySharedFile(
                context = context,
                uri = viewed,
                mimeType = "application/pdf",
                suggestedName = viewed.lastPathSegment,
            ) ?: return null
            return SharedIntake.Pdf(file)
        }
        if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            val type = intent.type?.lowercase(Locale.US).orEmpty()
            if (!type.startsWith("image/")) return null
            val uris = sharedStreamUris(intent)
            if (uris.isEmpty()) return null
            val files = uris.take(MAX_SHARED_IMAGES).mapNotNull { uri ->
                copySharedFile(context, uri, type)
            }
            return when {
                files.isEmpty() -> null
                files.size == 1 -> SharedIntake.Image(files.first())
                else -> SharedIntake.Images(files)
            }
        }
        if (intent.action != Intent.ACTION_SEND) return null
        val type = intent.type?.lowercase(Locale.US).orEmpty()
        return when {
            type == "text/plain" -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                if (text.isBlank()) null else SharedIntake.Text(text.take(MAX_SHARED_TEXT_CHARS))
            }
            type.startsWith("image/") -> {
                val file = copySharedFile(context, intent, type) ?: return null
                SharedIntake.Image(file)
            }
            type == "application/pdf" || type == "application/octet-stream" -> {
                val file = copySharedFile(context, intent, type) ?: return null
                if (!file.name.lowercase(Locale.US).endsWith(".pdf")) {
                    file.delete()
                    null
                } else {
                    SharedIntake.Pdf(file)
                }
            }
            else -> null
        }
    }

    /**
     * بينسخ الملف المشارك لمخزن مؤقت خاص بالتطبيق. بيرجع null لو مفيش ملف، أو الملف أكبر
     * من الحد، أو القراءة فشلت — الشاشة بتفتح عادي من غير الصورة في الحالة دي.
     */
    fun copySharedFile(context: Context, intent: Intent, mimeType: String): File? {
        val uri = sharedStreamUri(intent) ?: return null
        return copySharedFile(context, uri, mimeType, intent.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Suppress("DEPRECATION")
    fun sharedStreamUri(intent: Intent): Uri? =
        intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri

    @Suppress("DEPRECATION")
    fun sharedStreamUris(intent: Intent): List<Uri> =
        intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            ?.filterNotNull()
            .orEmpty()

    fun copySharedFile(
        context: Context,
        uri: Uri,
        mimeType: String,
        suggestedName: String? = null,
    ): File? {
        val dir = File(context.cacheDir, DIR_NAME).apply { mkdirs() }
        val extension = extensionFor(mimeType, suggestedName, uri)
        val target = File(dir, "share-${System.currentTimeMillis()}$extension")
        val copied = runCatching {
            val source = context.contentResolver.openInputStream(uri) ?: return@runCatching false
            source.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_SHARED_FILE_BYTES) return@runCatching false
                        output.write(buffer, 0, read)
                    }
                }
            }
            true
        }.getOrDefault(false)
        if (!copied || target.length() <= 0L) {
            target.delete()
            return null
        }
        prune(dir, keep = target)
        return target
    }

    /** بيمسح النسخ القديمة: الملف المشارك بيتقرا مرة واحدة ومش محتاج يفضل على الجهاز. */
    private fun prune(dir: File, keep: File) {
        runCatching {
            val files = dir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
            files.drop(KEEP_FILES).forEach { if (it.absolutePath != keep.absolutePath) it.delete() }
        }
    }

    private fun extensionFor(mimeType: String, suggestedName: String?, uri: Uri): String {
        val fromName = suggestedName?.substringAfterLast('.', "")?.lowercase(Locale.US).orEmpty()
        if (fromName.length in 1..5 && fromName.all { it.isLetterOrDigit() }) {
            return ".$fromName"
        }
        return when {
            mimeType == "image/png" -> ".png"
            mimeType == "image/webp" -> ".webp"
            mimeType == "image/heic" || mimeType == "image/heif" -> ".heic"
            mimeType.startsWith("image/") -> ".jpg"
            mimeType == "application/pdf" -> ".pdf"
            else -> {
                val lastSegment = uri.lastPathSegment?.substringAfterLast('.', "").orEmpty()
                if (lastSegment.equals("pdf", ignoreCase = true)) ".pdf" else ".bin"
            }
        }
    }
}
