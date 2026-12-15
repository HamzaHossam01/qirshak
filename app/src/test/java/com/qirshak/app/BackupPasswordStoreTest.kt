package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPasswordStore
import com.qirshak.app.data.local.QirshakDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/**
 * نسخة درايف لازم تفتح على موبايل تاني. يعني الملف بيتشفّر بكلمة سر المستخدم (QIRSHAK_ENC)،
 * مش بمفتاح الجهاز (QIRSHAK_DK) اللي مبيخرجش من الموبايل اللي عمله.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class BackupPasswordStoreTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        backupManager = BackupManager(db, com.qirshak.app.data.preferences.PreferencesRepository(context), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `the password survives the keystore wrap and comes back whole`() {
        org.junit.Assume.assumeTrue("needs a real Android Keystore", hasRealKeystore())
        val password = "Qirshak-Pass-2026"
        val wrapped = BackupPasswordStore.wrap(password)
        assertNotNull(wrapped)
        assertNotEquals("the stored value must not be the password itself", password, wrapped)
        assertTrue("the stored value must not contain the password", !wrapped!!.contains(password))
        assertEquals(password, BackupPasswordStore.unwrap(wrapped))
    }

    @Test
    fun `an empty or damaged stored value reads as no password`() {
        assertNull(BackupPasswordStore.unwrap(null))
        assertNull(BackupPasswordStore.unwrap(""))
        assertNull(BackupPasswordStore.unwrap("not-base64-at-all"))
    }

    @Test
    fun `a password backup carries the portable header, not the device key one`() = runBlocking {
        org.junit.Assume.assumeTrue("needs a real Android Keystore", hasRealKeystore())
        val portable = ByteArrayOutputStream().also { backupManager.exportBackup(it, "Qirshak-Pass-2026") }.toByteArray()
        val deviceKey = ByteArrayOutputStream().also {
            backupManager.exportBackup(it, password = null, useDeviceKey = true)
        }.toByteArray()

        assertTrue(
            "a password backup must start with the portable header",
            portable.startsWithBytes("QIRSHAK_ENC".toByteArray(Charsets.US_ASCII)),
        )
        assertTrue(
            "the device-key copy keeps its own header",
            deviceKey.startsWithBytes("QIRSHAK_DK".toByteArray(Charsets.US_ASCII)),
        )
    }

    @Test
    fun `the google-account copy opens with nothing typed`() = runBlocking {
        val plain = ByteArrayOutputStream().also {
            backupManager.exportBackup(it, password = null, useDeviceKey = false)
        }.toByteArray()
        val result = backupManager.previewBackup(java.io.ByteArrayInputStream(plain), null)
        assertTrue("a copy made for the Google-account path must open with no password", result is com.qirshak.app.data.backup.BackupPreviewResult.Success)
    }

    @Test
    fun `the password copy opens only with its password`() = runBlocking {
        val protected = ByteArrayOutputStream().also {
            backupManager.exportBackup(it, "Qirshak-Pass-2026")
        }.toByteArray()
        val withoutPassword = backupManager.previewBackup(java.io.ByteArrayInputStream(protected), null)
        val wrongPassword = backupManager.previewBackup(java.io.ByteArrayInputStream(protected), "not-the-password")
        val rightPassword = backupManager.previewBackup(java.io.ByteArrayInputStream(protected), "Qirshak-Pass-2026")
        assertTrue(withoutPassword !is com.qirshak.app.data.backup.BackupPreviewResult.Success)
        assertTrue(wrongPassword !is com.qirshak.app.data.backup.BackupPreviewResult.Success)
        assertTrue(rightPassword is com.qirshak.app.data.backup.BackupPreviewResult.Success)
    }

    @Test
    fun `a wrong password never changes the file`() = runBlocking {
        val dir = java.io.File(context.cacheDir, "pw-test").apply { mkdirs() }
        val file = java.io.File(dir, "Qirshak-backup-test.qirshak")
        java.io.FileOutputStream(file).use { backupManager.exportBackup(it, "Qirshak-Pass-2026") }
        val before = file.readBytes()
        repeat(3) {
            file.inputStream().use { backupManager.previewBackup(it, "wrong-" + it) }
        }
        val after = file.readBytes()
        assertTrue("the Drive copy must survive a wrong password untouched", before.contentEquals(after))
    }
}

private fun ByteArray.startsWithBytes(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

/**
 * مسار الـKeystore محتاج جهاز حقيقي. في Robolectric مفيش Android Keystore، وبنكتشفه من
 * بصمة البيئة بدل ما نلمس الـKeystore نفسه — لمسه هناك بيعمل hang للتيست.
 */
private fun hasRealKeystore(): Boolean =
    !android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) &&
        !android.os.Build.HARDWARE.contains("robolectric", ignoreCase = true)
