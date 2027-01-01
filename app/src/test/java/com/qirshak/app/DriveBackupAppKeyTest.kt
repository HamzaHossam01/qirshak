package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPreviewResult
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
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
 * النسخة اللي بتروح درايف ونسخة الموبايل بيتقفلوا بمفتاح جوه التطبيق: نفس المفتاح على كل
 * الأجهزة، فموبايل جديد بيفتح الملف من غير كلمة سر ومن غير أي حاجة من الجهاز القديم.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DriveBackupAppKeyTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)
        prefsRepo = PreferencesRepository(context, testPreferencesStore(context))
        prefsRepo.clearAll()
        backupManager = BackupManager(db, prefsRepo, context)
    }

    @After
    fun tearDown() {
        db.close()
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

    /** النسخة التلقائية: من غير كلمة سر ومن غير مفتاح جهاز. */
    private fun automaticCopy(): ByteArray {
        val out = ByteArrayOutputStream()
        runBlocking { backupManager.exportBackup(out) }
        return out.toByteArray()
    }

    @Test
    fun theAutomaticCopyOpensWithoutAnyPasswordOrDeviceKey() = runBlocking {
        seedOneTransaction()
        val bytes = automaticCopy()

        assertTrue("النسخة التلقائية مقفولة بمفتاح التطبيق", BackupManager.isAppKeyProtected(bytes))
        assertFalse("مش محتاجة كلمة سر", BackupManager.isPasswordProtected(bytes))

        val preview = backupManager.previewBackup(ByteArrayInputStream(bytes), null)
        assertTrue("بتتفتح من غير أي كلمة سر", preview is BackupPreviewResult.Success)
        assertTrue((preview as BackupPreviewResult.Success).summary.transactionsCount >= 1)
    }

    @Test
    fun nothingInTheFileReadsAsText() = runBlocking {
        seedOneTransaction()
        val raw = String(automaticCopy(), Charsets.ISO_8859_1)
        assertFalse("اسم المتجر مش ظاهر", raw.contains("سوبر ماركت"))
        assertFalse("مفيش JSON ظاهر", raw.contains("transactions"))
        assertFalse("مفيش ZIP ظاهر", raw.startsWith("PK"))
    }

    @Test
    fun thePhoneKeepsItsOwnLockedCopy() = runBlocking {
        seedOneTransaction()
        val file = backupManager.writeLocalCopy()
        assertTrue("اتكتبت نسخة محلية", file != null && file!!.length() > 0L)

        val bytes = file!!.readBytes()
        assertTrue("النسخة المحلية مقفولة بنفس مفتاح التطبيق", BackupManager.isAppKeyProtected(bytes))
        val preview = backupManager.previewBackup(ByteArrayInputStream(bytes), null)
        assertTrue("وبتتفتح عادي", preview is BackupPreviewResult.Success)
    }

    @Test
    fun aPasswordCanBeAddedAndItTakesOver() = runBlocking {
        seedOneTransaction()
        val out = ByteArrayOutputStream()
        backupManager.exportBackup(out, password = "كلمة-سر-قوية")
        val bytes = out.toByteArray()

        assertTrue("مقفولة بكلمة السر", BackupManager.isPasswordProtected(bytes))
        assertFalse("مش بمفتاح التطبيق", BackupManager.isAppKeyProtected(bytes))
        assertTrue(
            "بتتفتح بالكلمة",
            backupManager.previewBackup(ByteArrayInputStream(bytes), "كلمة-سر-قوية")
                is BackupPreviewResult.Success,
        )
        assertTrue(
            "والكلمة الغلط ما بتفتحش",
            backupManager.previewBackup(ByteArrayInputStream(bytes), "كلمة-تانية-تماما")
                is BackupPreviewResult.Failure,
        )
    }

    @Test
    fun anEmptyPhoneIsRecognisedAsEmpty() = runBlocking {
        assertTrue("جهاز جديد مفيهوش بيانات", backupManager.localDataIsEmpty())
        seedOneTransaction()
        assertFalse("بعد ما تتحط حركة مبقاش فاضي", backupManager.localDataIsEmpty())
    }
}
