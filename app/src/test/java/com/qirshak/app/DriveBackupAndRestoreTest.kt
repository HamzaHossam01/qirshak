package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupPayload
import com.qirshak.app.data.backup.BackupPreviewResult
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.backup.RestoreResult
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class DriveBackupAndRestoreTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var backupManager: BackupManager

    private data class MockFile(val name: String, val modifiedAt: Long)

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)

        prefsRepo = PreferencesRepository(context)
        prefsRepo.clearAll()
        backupManager = BackupManager(db, prefsRepo, context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testPruneKeepLatestWhenUnderLimit() {
        val files = (1..5).map { idx ->
            MockFile(name = "qirshak_auto_2024010$idx.qirshak", modifiedAt = idx * 1000L)
        }
        val toPrune = BackupManager.selectFilesToPruneKeepLatest(
            items = files,
            keepCount = 8,
            nameOf = { it.name },
            timestampOf = { it.modifiedAt },
        )
        assertTrue("When count <= 8, no files should be pruned", toPrune.isEmpty())
    }

    @Test
    fun testPruneKeepLatestWhenExactlyAtLimit() {
        val files = (1..8).map { idx ->
            MockFile(name = "qirshak_auto_2024010$idx.qirshak", modifiedAt = idx * 1000L)
        }
        val toPrune = BackupManager.selectFilesToPruneKeepLatest(
            items = files,
            keepCount = 8,
            nameOf = { it.name },
            timestampOf = { it.modifiedAt },
        )
        assertTrue("When count == 8, no files should be pruned", toPrune.isEmpty())
    }

    @Test
    fun testPruneKeepLatestWhenExceedingLimit() {
        // 12 files: timestamps 1000 to 12000
        val files = (1..12).map { idx ->
            MockFile(name = "qirshak_auto_$idx.qirshak", modifiedAt = idx * 1000L)
        }
        val toPrune = BackupManager.selectFilesToPruneKeepLatest(
            items = files,
            keepCount = 8,
            nameOf = { it.name },
            timestampOf = { it.modifiedAt },
        )
        // Should prune oldest 4 (indices 1, 2, 3, 4 with timestamps 1000, 2000, 3000, 4000)
        assertEquals(4, toPrune.size)
        val prunedNames = toPrune.map { it.name }.toSet()
        assertTrue(prunedNames.contains("qirshak_auto_1.qirshak"))
        assertTrue(prunedNames.contains("qirshak_auto_2.qirshak"))
        assertTrue(prunedNames.contains("qirshak_auto_3.qirshak"))
        assertTrue(prunedNames.contains("qirshak_auto_4.qirshak"))
        assertFalse(prunedNames.contains("qirshak_auto_12.qirshak"))
    }

    @Test
    fun testBackupPayloadVersioningAndPreview() = runBlocking {
        val out = ByteArrayOutputStream()
        backupManager.exportBackup(out, password = null)

        val bytes = out.toByteArray()
        assertTrue("Exported backup must not be empty", bytes.isNotEmpty())

        val preview = backupManager.previewBackup(ByteArrayInputStream(bytes), password = null)
        assertTrue("Preview should succeed", preview is BackupPreviewResult.Success)

        val success = preview as BackupPreviewResult.Success
        assertEquals(BackupPayload.CURRENT_BACKUP_VERSION, success.summary.formatVersion)
        assertEquals(BackupPayload.CURRENT_SCHEMA_VERSION, success.summary.schemaVersion)
        assertTrue(success.summary.createdAt > 0L)
        assertEquals(DefaultSeedData.defaultAccounts.size, success.summary.accountsCount)
    }

    @Test
    fun testLegacyPayloadBackwardCompatibility() = runBlocking {
        // Legacy JSON without formatVersion, schemaVersion, or accountsCount
        val legacyJson = """
            {
                "backupVersion": 2,
                "exportedAt": 1690000000000,
                "transactionsCount": 0,
                "transactions": [],
                "categories": [],
                "accounts": [],
                "budgets": [],
                "installments": [],
                "installmentPayments": [],
                "rules": [],
                "categoryRules": [],
                "smsPatterns": [],
                "savingsGoals": []
            }
        """.trimIndent()

        val zipBytes = ByteArrayOutputStream().use { baos ->
            java.util.zip.ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("backup.json"))
                zos.write(legacyJson.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }

        val preview = backupManager.previewBackup(ByteArrayInputStream(zipBytes), password = null)
        assertTrue("Legacy payload v2 should be parsed successfully", preview is BackupPreviewResult.Success)

        val success = preview as BackupPreviewResult.Success
        assertEquals(2, success.summary.formatVersion)
        assertEquals(BackupPayload.CURRENT_SCHEMA_VERSION, success.summary.schemaVersion)
        assertEquals(1690000000000L, success.summary.createdAt)
    }

    @Test
    fun testAutoBackupErrorLoggingInPreferences() = runBlocking {
        assertNull(prefsRepo.preferencesFlow.first().lastAutoBackupError)
        assertEquals(0L, prefsRepo.preferencesFlow.first().lastAutoBackupErrorAt)

        val testError = "SecurityException: Permission denied to access Drive URI"
        val errorTime = System.currentTimeMillis()
        prefsRepo.recordAutoBackupError(testError, errorTime)

        val prefs = prefsRepo.preferencesFlow.first()
        assertEquals(testError, prefs.lastAutoBackupError)
        assertEquals(errorTime, prefs.lastAutoBackupErrorAt)

        // Clear error on successful backup
        prefsRepo.recordAutoBackupSuccess(errorTime + 1000L)
        val clearedPrefs = prefsRepo.preferencesFlow.first()
        assertNull(clearedPrefs.lastAutoBackupError)
        assertEquals(errorTime + 1000L, clearedPrefs.lastAutoBackupAt)
    }

    @Test
    fun testOnboardingCompletedFlag() = runBlocking {
        assertFalse(prefsRepo.preferencesFlow.first().onboardingCompleted)
        prefsRepo.setOnboardingCompleted(true)
        assertTrue(prefsRepo.preferencesFlow.first().onboardingCompleted)
        prefsRepo.setOnboardingCompleted(false)
        assertFalse(prefsRepo.preferencesFlow.first().onboardingCompleted)
    }

    @Test
    fun testSwitchingProtectionTypeChangesTheNextUploadOnly() = runBlocking {
        // اللي بيتغير هو نوع الملف الجاي؛ مفيش ملفات بتتمسح وقت التغيير نفسه.
        prefsRepo.setDriveBackupMode(com.qirshak.app.data.backup.DriveBackupPolicy.MODE_GOOGLE)
        assertEquals(
            com.qirshak.app.data.backup.DriveUploadKind.GOOGLE_ACCOUNT,
            com.qirshak.app.data.backup.DriveBackupPolicy.decide("google", false, true, true),
        )
        prefsRepo.setDriveBackupMode(com.qirshak.app.data.backup.DriveBackupPolicy.MODE_PASSWORD)
        assertEquals(
            com.qirshak.app.data.backup.DriveUploadKind.PASSWORD,
            com.qirshak.app.data.backup.DriveBackupPolicy.decide("password", true, true, true),
        )
        assertEquals(
            "password",
            prefsRepo.getSnapshot().driveBackupMode,
        )
    }

    @Test
    fun testDecliningTheOfferIsRemembered() = runBlocking {
        assertFalse("a fresh install has not finished onboarding", prefsRepo.getSnapshot().onboardingCompleted)
        // ده اللي بيحصل لما يختار «ابدأ من الأول» في شاشة الاسترجاع.
        prefsRepo.setOnboardingCompleted(true)
        assertTrue("the offer must not come back after a decline", prefsRepo.getSnapshot().onboardingCompleted)
    }
}
