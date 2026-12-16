package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPreviewResult
import com.qirshak.app.data.backup.DriveApi
import com.qirshak.app.data.backup.DriveBackupCoordinator
import com.qirshak.app.data.backup.DriveBackupResult
import com.qirshak.app.data.backup.DriveFile
import com.qirshak.app.data.backup.DriveRestorePrompt
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.backup.RestoreResult
import com.qirshak.app.data.backup.driveBackupSource
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.ui.DriveBackupWording
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * الحالات الأربعة لكلمة سر النسخة على درايف، من الرفع لحد الاسترجاع على موبايل جديد:
 *
 * 1. من غير كلمة سر: الملف بمفتاح التطبيق، والاسترجاع مش بيسأل عن حاجة، ومفيش كلام عن كلمة سر.
 * 2. بكلمة سر: الملف بيها، والاسترجاع بيسأل، والكلمة الغلط بتفشل من غير ما تبوّظ حاجة.
 * 3. الكلمة اتشالت بعد ما كانت موجودة: الرفعة الجديدة بترجع بمفتاح التطبيق، والكلام بيطابق.
 * 4. نسخة اترفعت قبل ما الكلمة تتشال: بتتفتح بكلمتها القديمة، ومن غيرها التطبيق بيقول إنه مش قادر.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DriveBackupPasswordStatesTest {

    private lateinit var context: Context
    /** النصوص العربية بالظبط، عشان الاختبار ما يتعلقش بلغة جهاز التشغيل. */
    private lateinit var arabic: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var backupManager: BackupManager

    private val phoneDbs = mutableListOf<QirshakDatabase>()

    private val strongPassword = "كلمة-سر-قوية"
    private val otherPassword = "كلمة-غلط-تماما"

    /** درايف وهمي بيحتفظ بالبايتات المرفوعة بالظبط. */
    private class CapturingDriveApi : DriveApi {
        var uploaded: ByteArray = ByteArray(0)

        override suspend fun findFolder(accessToken: String, name: String): String? = "folder-1"
        override suspend fun createFolder(accessToken: String, name: String): String = "folder-1"
        override suspend fun upload(
            accessToken: String,
            folderId: String,
            fileName: String,
            bytes: ByteArray,
        ): DriveFile {
            uploaded = bytes
            return DriveFile(id = "file-1", name = fileName, createdAtMillis = 1_000L, sizeBytes = bytes.size.toLong())
        }
        override suspend fun listFiles(accessToken: String, folderId: String): List<DriveFile> = emptyList()
        override suspend fun delete(accessToken: String, fileId: String) = Unit
        override suspend fun findInAppData(accessToken: String, name: String): DriveFile? = null
        override suspend fun uploadToAppData(
            accessToken: String,
            name: String,
            bytes: ByteArray,
            existingId: String?,
        ): DriveFile = DriveFile(id = "appdata", name = name, createdAtMillis = 0L)
        override suspend fun download(accessToken: String, fileId: String): ByteArray = uploaded
    }

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        arabic = context.createConfigurationContext(
            android.content.res.Configuration(context.resources.configuration).apply {
                setLocale(java.util.Locale("ar"))
            },
        )
        db = newDatabase()
        prefsRepo = PreferencesRepository(context)
        prefsRepo.clearAll()
        backupManager = BackupManager(db, prefsRepo, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun newDatabase(): QirshakDatabase = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
        .allowMainThreadQueries()
        .build()
        .also { database ->
            runBlocking {
                database.categoryDao().insertAll(DefaultSeedData.defaultCategories)
                database.accountDao().insertAll(DefaultSeedData.defaultAccounts)
                database.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)
            }
        }

    /** موبايل جديد: قاعدة بيانات فاضية ومفيش أي إعداد قديم. */
    private fun newPhone(): BackupManager {
        val phoneDb = newDatabase()
        phoneDbs += phoneDb
        val phonePrefs = PreferencesRepository(context)
        runBlocking { phonePrefs.clearAll() }
        return BackupManager(phoneDb, phonePrefs, context)
    }

    private fun seedOneTransaction() = runBlocking {
        db.transactionDao().insert(
            TransactionEntity(
                amount = 15000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "سوبر ماركت",
                note = "",
                timestamp = 1_797_000_000_000L,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            ),
        )
    }

    /** رفعة كاملة بنفس المسار اللي التطبيق بيستخدمه، وبترجّع البايتات اللي وصلت درايف. */
    private fun upload(password: String?): ByteArray = runBlocking {
        val api = CapturingDriveApi()
        val result = DriveBackupCoordinator(
            api = api,
            source = driveBackupSource(backupManager, password),
        ).run(accessToken = "token", folderId = "folder-1", enabled = true, password = password)
        assertTrue("الرفعة نجحت", result is DriveBackupResult.Success)
        api.uploaded
    }

    private fun text(resId: Int): String = arabic.getString(resId)

    private fun mentionsPassword(message: String): Boolean =
        message.contains("كلمة") || message.contains("سر") || message.lowercase().contains("password")

    // ---------- 1 ----------
    @Test
    fun withNoPasswordTheCopyIsAppKeyLockedAndNeedsNothingToRestore() = runBlocking {
        seedOneTransaction()
        val bytes = upload(null)

        assertTrue("مقفولة بمفتاح التطبيق", BackupManager.isAppKeyProtected(bytes))
        assertFalse("مش مقفولة بكلمة سر", BackupManager.isPasswordProtected(bytes))
        assertFalse("ومفيش سؤال كلمة سر", DriveRestorePrompt.needsPassword(bytes, null))

        val phone = newPhone()
        val preview = phone.previewBackup(ByteArrayInputStream(bytes), null)
        assertTrue("بتتفتح على موبايل جديد من غير أي حاجة", preview is BackupPreviewResult.Success)
        val restored = phone.restorePayload((preview as BackupPreviewResult.Success).payload, RestoreMode.REPLACE)
        assertTrue("والاسترجاع بينجح", restored is RestoreResult.Success)
        assertEquals(1, phoneDbs.last().transactionDao().getAllSnapshot().size)
    }

    @Test
    fun withNoPasswordNothingOnScreenMentionsAPassword() {
        val uploaded = text(DriveBackupWording.uploaded(passwordSet = false))
        assertTrue("بيقول إنها مشفّرة", uploaded.contains("مشفّرة"))
        assertTrue("وبتقول إنها بتتفتح على أي موبايل", uploaded.contains("أي موبايل"))
        assertFalse("ومفيش أي كلام عن كلمة سر: $uploaded", mentionsPassword(uploaded))

        val row = text(DriveBackupWording.passwordRow(passwordSet = false))
        assertTrue("السطر بيشرح الوضع الحالي", row.contains("مفتاح"))
        assertFalse("ومن غير ما يدّعي كلمة سر: $row", mentionsPassword(row))
    }

    // ---------- 2 ----------
    @Test
    fun withAPasswordTheCopyIsLockedByItAndARestoreAsksForIt() = runBlocking {
        seedOneTransaction()
        val bytes = upload(strongPassword)

        assertTrue("مقفولة بكلمة السر", BackupManager.isPasswordProtected(bytes))
        assertFalse("ومش بمفتاح التطبيق", BackupManager.isAppKeyProtected(bytes))
        assertTrue("والاسترجاع لازم يسأل", DriveRestorePrompt.needsPassword(bytes, null))
        assertFalse("ولو الكلمة مكتوبة مفيش سؤال تاني", DriveRestorePrompt.needsPassword(bytes, strongPassword))

        val phone = newPhone()
        val withoutPassword = phone.previewBackup(ByteArrayInputStream(bytes), null)
        assertTrue("من غير الكلمة مش بتتفتح", withoutPassword is BackupPreviewResult.Failure)
        assertTrue(
            "والرسالة بتقول إنها محتاجة كلمة سر",
            (withoutPassword as BackupPreviewResult.Failure).message == text(R.string.backup_err_password_required),
        )
        val withPassword = phone.previewBackup(ByteArrayInputStream(bytes), strongPassword)
        assertTrue("وبالكلمة بتتفتح", withPassword is BackupPreviewResult.Success)

        val row = text(DriveBackupWording.passwordRow(passwordSet = true))
        assertTrue("والسطر بيقول إن فيه كلمة سر", mentionsPassword(row))
    }

    @Test
    fun aWrongPasswordFailsCleanlyAndTheRightOneStillWorks() = runBlocking {
        seedOneTransaction()
        val bytes = upload(strongPassword)
        val phone = newPhone()

        val wrong = phone.previewBackup(ByteArrayInputStream(bytes), otherPassword)
        assertTrue("الكلمة الغلط بتفشل", wrong is BackupPreviewResult.Failure)
        assertEquals(
            "وبرسالة واضحة",
            text(R.string.backup_err_wrong_password_or_corrupt),
            (wrong as BackupPreviewResult.Failure).message,
        )
        // مفيش حاجة اتكتبت على الموبايل: لسه فاضي زي ما كان.
        assertEquals(0, phoneDbs.last().transactionDao().getAllSnapshot().size)
        assertTrue("والموبايل لسه فاضي زي ما كان", phone.localDataIsEmpty())

        val right = phone.previewBackup(ByteArrayInputStream(bytes), strongPassword)
        assertTrue("وبعد الغلط، الكلمة الصح لسه بتشتغل", right is BackupPreviewResult.Success)
        val restored = phone.restorePayload((right as BackupPreviewResult.Success).payload, RestoreMode.REPLACE)
        assertTrue(restored is RestoreResult.Success)
        assertEquals(1, phoneDbs.last().transactionDao().getAllSnapshot().size)
    }

    // ---------- 3 ----------
    @Test
    fun removingThePasswordMakesTheNextUploadAppKeyLockedAgain() = runBlocking {
        seedOneTransaction()
        val withPassword = upload(strongPassword)
        assertTrue(BackupManager.isPasswordProtected(withPassword))

        // الكلمة اتشالت: الرفعة اللي بعدها بترجع بمفتاح التطبيق.
        val afterRemoval = upload(null)
        assertTrue("بمفتاح التطبيق", BackupManager.isAppKeyProtected(afterRemoval))
        assertFalse("ومش بكلمة سر", BackupManager.isPasswordProtected(afterRemoval))
        assertFalse("ومفيش سؤال", DriveRestorePrompt.needsPassword(afterRemoval, null))

        val phone = newPhone()
        assertTrue(
            "وبتتفتح على موبايل جديد من غير كلمة",
            phone.previewBackup(ByteArrayInputStream(afterRemoval), null) is BackupPreviewResult.Success,
        )
        assertFalse(
            "والكلام بيطابق الواقع",
            mentionsPassword(text(DriveBackupWording.uploaded(passwordSet = false))),
        )
    }

    // ---------- 4 ----------
    @Test
    fun aCopyUploadedBeforeThePasswordWasSetStillRestoresAfterItIsRemoved() = runBlocking {
        seedOneTransaction()
        val beforePassword = upload(null)

        // بعدين اتحطت كلمة سر واترفعت نسخة بيها.
        upload(strongPassword)
        // وبعدين اتشالت تاني.
        upload(null)

        val phone = newPhone()
        val preview = phone.previewBackup(ByteArrayInputStream(beforePassword), null)
        assertTrue("النسخة القديمة لسه بتتفتح", preview is BackupPreviewResult.Success)
        val restored = phone.restorePayload((preview as BackupPreviewResult.Success).payload, RestoreMode.REPLACE)
        assertTrue(restored is RestoreResult.Success)
    }

    @Test
    fun aPasswordCopyCannotBeOpenedAfterThePasswordIsGoneAndTheAppSaysSo() = runBlocking {
        seedOneTransaction()
        val locked = upload(strongPassword)

        val phone = newPhone()
        val attempt = phone.previewBackup(ByteArrayInputStream(locked), null)
        assertTrue("من غير الكلمة القديمة مش بتتفتح", attempt is BackupPreviewResult.Failure)
        assertEquals(
            "والتطبيق بيقول كده بوضوح",
            text(R.string.backup_err_password_required),
            (attempt as BackupPreviewResult.Failure).message,
        )
        assertTrue(
            "وبالكلمة القديمة بتتفتح",
            phone.previewBackup(ByteArrayInputStream(locked), strongPassword) is BackupPreviewResult.Success,
        )
    }
}
