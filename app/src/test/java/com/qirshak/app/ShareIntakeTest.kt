package com.qirshak.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.ShareIntake
import com.qirshak.app.core.util.SharedIntake
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * اللي بيتبعت لقرشك من تطبيق تاني: كل نوع بيروح لشاشته الصح، والملف بينسخ لمخزن
 * التطبيق قبل ما الشاشة تفتح، واللي مش مفهوم بيترفض بهدوء بدل ما يفتح شاشة فاضية.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ShareIntakeTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun sendIntent(type: String): Intent =
        Intent(Intent.ACTION_SEND).setType(type)

    private fun tempFile(name: String, bytes: ByteArray): File =
        File(context.cacheDir, name).apply { writeBytes(bytes) }

    @Test
    fun `shared bank message text goes to the paste screen`() {
        val intent = sendIntent("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "  خصم 250.00 ج.م — كافيه  ")

        val intake = ShareIntake.read(context, intent)

        assertTrue("نص", intake is SharedIntake.Text)
        assertEquals("خصم 250.00 ج.م — كافيه", (intake as SharedIntake.Text).text)
    }

    @Test
    fun `a very long shared text is cut before it reaches the parser`() {
        val intent = sendIntent("text/plain").putExtra(Intent.EXTRA_TEXT, "ا".repeat(20_000))

        val intake = ShareIntake.read(context, intent) as SharedIntake.Text

        assertEquals(ShareIntake.MAX_SHARED_TEXT_CHARS, intake.text.length)
    }

    @Test
    fun `a shared picture is copied into the app cache and stays readable`() {
        val bytes = ByteArray(2_048) { (it % 251).toByte() }
        val source = tempFile("incoming.png", bytes)
        val intent = sendIntent("image/png").putExtra(Intent.EXTRA_STREAM, Uri.fromFile(source))

        val intake = ShareIntake.read(context, intent)

        assertTrue("صورة", intake is SharedIntake.Image)
        val file = (intake as SharedIntake.Image).file
        assertTrue("النسخة موجودة", file.exists())
        assertTrue("جوّه مخزن التطبيق", file.absolutePath.contains("share_intake"))
        assertTrue("الامتداد محفوظ", file.name.endsWith(".png"))
        assertArrayEqualsBytes(bytes, file.readBytes())
    }

    @Test
    fun `a shared pdf statement is copied and marked as a statement`() {
        val bytes = "%PDF-1.4\n%fake statement\n".toByteArray()
        val source = tempFile("statement.pdf", bytes)
        val intent = sendIntent("application/pdf").putExtra(Intent.EXTRA_STREAM, Uri.fromFile(source))

        val intake = ShareIntake.read(context, intent)

        assertTrue("كشف حساب", intake is SharedIntake.Pdf)
        val file = (intake as SharedIntake.Pdf).file
        assertTrue(file.exists())
        assertTrue(file.name.endsWith(".pdf"))
        assertArrayEqualsBytes(bytes, file.readBytes())
    }

    @Test
    fun `several shared pictures are all copied into the same import`() {
        val first = tempFile("first.png", ByteArray(64) { 1 })
        val second = tempFile("second.png", ByteArray(32) { 2 })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/png")
            .putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                arrayListOf(Uri.fromFile(first), Uri.fromFile(second)),
            )

        val intake = ShareIntake.read(context, intent)

        assertTrue("صور", intake is SharedIntake.Images)
        val files = (intake as SharedIntake.Images).files
        assertEquals("الاتنين", 2, files.size)
        assertTrue(files.all { it.exists() && it.length() > 0 })
    }

    @Test
    fun `sharing the maximum number of pictures keeps every one of them on disk`() {
        File(context.cacheDir, "share_intake").deleteRecursively()
        val uris = (1..ShareIntake.MAX_SHARED_IMAGES).map { index ->
            Uri.fromFile(tempFile("shot$index.png", ByteArray(128) { index.toByte() }))
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/png")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))

        val intake = ShareIntake.read(context, intent)

        assertTrue("صور", intake is SharedIntake.Images)
        val files = (intake as SharedIntake.Images).files
        assertEquals(ShareIntake.MAX_SHARED_IMAGES, files.size)
        assertTrue("كل صورة لسه موجودة على الجهاز", files.all { it.exists() && it.length() > 0 })
    }

    @Test
    fun `an octet stream that is not a pdf is refused instead of being parsed as one`() {
        val source = tempFile("archive.zip", byteArrayOf(1, 2, 3, 4))
        val intent = sendIntent("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, Uri.fromFile(source))

        assertNull(ShareIntake.read(context, intent))
    }

    @Test
    fun `an empty shared file is refused, not opened as a blank screen`() {
        val source = tempFile("empty.jpg", ByteArray(0))
        val intent = sendIntent("image/jpeg").putExtra(Intent.EXTRA_STREAM, Uri.fromFile(source))

        assertNull(ShareIntake.read(context, intent))
    }

    @Test
    fun `a share with no stream at all is ignored`() {
        assertNull(ShareIntake.read(context, sendIntent("image/*")))
    }

    @Test
    fun `an unrelated intent is not treated as a share`() {
        val plain = Intent(Intent.ACTION_MAIN).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "خصم 250")

        assertNull(ShareIntake.read(context, plain))
    }

    @Test
    fun `a file bigger than the limit is refused and nothing is left behind`() {
        File(context.cacheDir, "share_intake").deleteRecursively()
        val oversized = File(context.cacheDir, "huge.jpg")
        oversized.outputStream().use { out ->
            val chunk = ByteArray(1024 * 1024)
            repeat((ShareIntake.MAX_SHARED_FILE_BYTES / (1024 * 1024)).toInt() + 2) { out.write(chunk) }
        }
        val intent = sendIntent("image/jpeg").putExtra(Intent.EXTRA_STREAM, Uri.fromFile(oversized))

        val intake = ShareIntake.read(context, intent)

        assertNull("الحد بيوقف النسخ", intake)
        val dir = File(context.cacheDir, "share_intake")
        assertEquals("مفيش نسخة نصّية فاضلة", 0, dir.listFiles()?.count { it.name.startsWith("share-") } ?: 0)
    }

    private fun assertArrayEqualsBytes(expected: ByteArray, actual: ByteArray) {
        assertEquals("نفس البايتات", expected.size, actual.size)
        assertNotNull(actual)
        assertTrue("نفس المحتوى", expected.contentEquals(actual))
    }
}
