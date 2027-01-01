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
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.WidgetDataRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CryptoBackupManagerTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var backupManager: BackupManager
    private lateinit var widgetRepo: WidgetDataRepository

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
        backupManager = BackupManager(db, prefsRepo)
        widgetRepo = WidgetDataRepository(db, prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `encrypted backup exports with QIRSHAK_ENC header and restores cleanly`() = runBlocking {
        val now = 1746057600000L
        db.transactionDao().insert(
            TransactionEntity(
                amount = 25000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "سوبر ماركت تجربة",
                note = "شراء أسبوعي",
                timestamp = now,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            )
        )
        db.categoryRuleDao().insert(
            CategoryRuleEntity(pattern = "سوبر ماركت تجربة", categoryId = 2L)
        )
        db.budgetDao().insert(
            BudgetEntity(categoryId = null, monthlyLimit = 500000L, currency = "EGP")
        )
        db.savingsGoalDao().insert(
            SavingsGoalEntity(title = "هدف اختبار", targetAmountMinor = 1000000L, savedAmountMinor = 200000L)
        )

        val baos = ByteArrayOutputStream()
        backupManager.exportBackup(baos, "StrongPass123!")
        val encrypted = baos.toByteArray()

        // Verify QIRSHAK_ENC header
        val header = String(encrypted.copyOfRange(0, 12), Charsets.US_ASCII)
        assertEquals("QIRSHAK_ENC\u0001", header)

        // Wipe DB and verify restore
        db.transactionDao().deleteAll()
        db.categoryRuleDao().deleteAll()
        db.budgetDao().deleteAll()
        db.savingsGoalDao().deleteAll()

        val preview = backupManager.previewBackup(ByteArrayInputStream(encrypted), "StrongPass123!")
        assertTrue(preview is BackupPreviewResult.Success)
        val summary = (preview as BackupPreviewResult.Success).summary
        assertEquals(1, summary.transactionsCount)
        assertEquals(1, summary.rulesCount)
        assertEquals(1, summary.budgetsCount)
        assertEquals(1, summary.savingsGoalsCount)

        val res = backupManager.restorePayload(preview.payload, RestoreMode.REPLACE)
        assertTrue(res is RestoreResult.Success)
        assertEquals(1, db.transactionDao().getAllSnapshot().size)
        assertEquals("سوبر ماركت تجربة", db.transactionDao().getAllSnapshot().first().merchant)
        assertEquals(1, db.categoryRuleDao().getAllSnapshot().size)
    }

    @Test
    fun `wrong password fails decryption without modifying database`() = runBlocking {
        db.transactionDao().insert(
            TransactionEntity(
                amount = 10000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "مطعم محلي",
                note = "",
                timestamp = 1746057600000L,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            )
        )

        val baos = ByteArrayOutputStream()
        backupManager.exportBackup(baos, "CorrectPassword99")
        val encrypted = baos.toByteArray()

        val previewResult = backupManager.previewBackup(ByteArrayInputStream(encrypted), "WrongPassword99")
        assertTrue(previewResult is BackupPreviewResult.Failure)

        val restoreResult = backupManager.restoreBackup(ByteArrayInputStream(encrypted), "WrongPassword99")
        assertTrue(restoreResult is RestoreResult.Failure)
        assertEquals(1, db.transactionDao().getAllSnapshot().size)
    }

    @Test
    fun `corrupted ciphertext fails safely without wiping data`() = runBlocking {
        db.transactionDao().insert(
            TransactionEntity(
                amount = 10000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "قهوة محلي",
                note = "",
                timestamp = 1746057600000L,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            )
        )

        val baos = ByteArrayOutputStream()
        backupManager.exportBackup(baos, "CorrectPassword99")
        val corrupted = baos.toByteArray()
        // Corrupt a byte inside the ciphertext
        corrupted[corrupted.size - 5] = (corrupted[corrupted.size - 5].toInt() xor 0xFF).toByte()

        val result = backupManager.restoreBackup(ByteArrayInputStream(corrupted), "CorrectPassword99", RestoreMode.REPLACE)
        assertTrue(result is RestoreResult.Failure)
        assertEquals(1, db.transactionDao().getAllSnapshot().size)
    }

    @Test
    fun `merge mode deduplicates matching transactions and rules`() = runBlocking {
        val ts = 1746057600000L
        db.transactionDao().insert(
            TransactionEntity(
                amount = 5000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "كافيه النيل",
                note = "",
                timestamp = ts,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            )
        )
        db.categoryRuleDao().insert(CategoryRuleEntity(pattern = "كافيه النيل", categoryId = 1L))

        val baos = ByteArrayOutputStream()
        backupManager.exportBackup(baos, "MergePass123")
        val encrypted = baos.toByteArray()

        // Add another transaction locally before merging
        db.transactionDao().insert(
            TransactionEntity(
                amount = 7500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 3L,
                merchant = "مواصلات",
                note = "",
                timestamp = ts + 10000L,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            )
        )

        val mergeRes = backupManager.restoreBackup(ByteArrayInputStream(encrypted), "MergePass123", RestoreMode.MERGE)
        assertTrue(mergeRes is RestoreResult.Success)
        // Should still have 2 transactions (no duplicate for كافيه النيل) and 1 rule
        assertEquals(2, db.transactionDao().getAllSnapshot().size)
        assertEquals(1, db.categoryRuleDao().getAllSnapshot().size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `short password below 8 characters is rejected`() {
        runBlocking {
            val baos = ByteArrayOutputStream()
            backupManager.exportBackup(baos, "1234567")
        }
    }

    @Test
    fun `privacy mask preference persists and updates widget snapshot`() = runBlocking {
        prefsRepo.setPrivacyMaskEnabled(true)
        assertTrue(prefsRepo.getSnapshot().isPrivacyMaskEnabled)
        assertTrue(widgetRepo.loadSnapshot().isPrivacyMaskEnabled)
    }
}
