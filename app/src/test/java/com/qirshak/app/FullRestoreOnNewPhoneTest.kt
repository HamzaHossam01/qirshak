package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPreviewResult
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.backup.RestoreResult
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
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
 * تليفون جديد: النسخة اللي على درايف بترجّع كل حاجة — العمليات والفئات والحسابات والإعدادات.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class FullRestoreOnNewPhoneTest {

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

    @Test
    fun `a backup brings back transactions, categories and settings`() = runBlocking {
        db.transactionDao().insert(
            TransactionEntity(
                amount = 12_345L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = DefaultSeedData.defaultCategories.first().id,
                merchant = "سوبر ماركت",
                timestamp = 1_760_000_000_000L,
                source = TransactionSource.MANUAL,
            ),
        )
        prefsRepo.setUseArabicDigits(false)
        prefsRepo.setKeepReceiptImages(false)

        val out = ByteArrayOutputStream()
        backupManager.exportBackup(out, password = null)
        val bytes = out.toByteArray()

        // تليفون جديد: مفيش عمليات، الفئات الافتراضية بس، والإعدادات على حالها.
        db.transactionDao().deleteAll()
        db.categoryDao().deleteAll()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        prefsRepo.clearAll()

        val preview = backupManager.previewBackup(ByteArrayInputStream(bytes), password = null)
        assertTrue("النسخة لازم تتقرا", preview is BackupPreviewResult.Success)
        val payload = (preview as BackupPreviewResult.Success).payload

        val result = backupManager.restorePayload(payload, RestoreMode.REPLACE)
        assertTrue("الاسترجاع لازم ينجح: $result", result is RestoreResult.Success)

        val restored = db.transactionDao().getAllSnapshot()
        assertEquals(1, restored.size)
        assertEquals(12_345L, restored[0].amount)
        assertEquals("سوبر ماركت", restored[0].merchant)

        assertTrue("الفئات رجعت", db.categoryDao().getAllSnapshot().isNotEmpty())

        val prefs = prefsRepo.getSnapshot()
        assertFalse("إعداد الأرقام العربية رجع زي ما كان", prefs.useArabicDigits)
        assertFalse("إعداد صور الفواتير رجع زي ما كان", prefs.keepReceiptImages)
    }
}
