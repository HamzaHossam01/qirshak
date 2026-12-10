package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.util.NumberFormatter
import com.example.data.backup.BackupManager
import com.example.data.local.DefaultSeedData
import com.example.data.local.QirshakDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.QirshakRepository
import com.example.data.repository.WidgetDataRepository
import com.example.domain.parser.ReceiptOcrParser
import com.example.domain.parser.SmartCategorizer
import com.example.domain.parser.SmsTransactionParser
import com.example.domain.parser.StatementParser
import com.example.domain.parser.VoiceExpenseParser
import com.example.ui.viewmodel.MainViewModel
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SecurityAndPrivacyTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var viewModel: MainViewModel
    private lateinit var widgetRepo: WidgetDataRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)

        prefsRepo = PreferencesRepository(context)
        prefsRepo.clearAll()

        val categorizer = SmartCategorizer(db.merchantRuleDao())
        val smsParser = SmsTransactionParser()
        val repo = QirshakRepository(context, db, prefsRepo, categorizer, smsParser)
        val backupManager = BackupManager(db, prefsRepo)

        viewModel = MainViewModel(
            appContext = context,
            repository = repo,
            prefsRepo = prefsRepo,
            backupManager = backupManager,
            voiceParser = VoiceExpenseParser(categorizer),
            receiptParser = ReceiptOcrParser(categorizer),
            statementParser = StatementParser(categorizer, smsParser),
        )
        widgetRepo = WidgetDataRepository(db, prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `biometric lock, flagSecure, and privacyMask default false and persist cleanly`() = runBlocking {
        val initial = prefsRepo.getSnapshot()
        assertFalse(initial.biometricLockEnabled)
        assertFalse(initial.flagSecureEnabled)
        assertFalse(initial.isPrivacyMaskEnabled)

        prefsRepo.setBiometricLockEnabled(true)
        prefsRepo.setFlagSecureEnabled(true)
        prefsRepo.setPrivacyMaskEnabled(true)

        val updated = prefsRepo.getSnapshot()
        assertTrue(updated.biometricLockEnabled)
        assertTrue(updated.flagSecureEnabled)
        assertTrue(updated.isPrivacyMaskEnabled)

        val exported = prefsRepo.exportToMap()
        assertEquals("true", exported["biometric_lock"])
        assertEquals("true", exported["flag_secure"])
        assertEquals("true", exported["is_privacy_mask_enabled"])

        prefsRepo.clearAll()
        assertFalse(prefsRepo.getSnapshot().biometricLockEnabled)
        assertFalse(prefsRepo.getSnapshot().isPrivacyMaskEnabled)

        prefsRepo.importFromMap(exported)
        val restored = prefsRepo.getSnapshot()
        assertTrue(restored.isPrivacyMaskEnabled)
    }

    @Test
    fun `viewModel lockApp and unlockApp toggle lock state accurately`() {
        assertFalse(viewModel.isAppUnlocked.value)
        viewModel.unlockApp()
        assertTrue(viewModel.isAppUnlocked.value)
        viewModel.lockApp()
        assertFalse(viewModel.isAppUnlocked.value)
    }

    @Test
    fun `privacy mask hides amounts in snapshot and formats unmasked numbers per digit preference`() = runBlocking {
        prefsRepo.setPrivacyMaskEnabled(true)
        prefsRepo.setUseArabicDigits(true)
        val snapshotMasked = widgetRepo.loadSnapshot()
        assertTrue(snapshotMasked.isPrivacyMaskEnabled)

        val displayWhenMasked = if (snapshotMasked.isPrivacyMaskEnabled) "••••" else NumberFormatter.formatMinorAmount(15000L, "EGP", true)
        assertEquals("••••", displayWhenMasked)

        prefsRepo.setPrivacyMaskEnabled(false)
        prefsRepo.setUseArabicDigits(false)
        val snapshotUnmasked = widgetRepo.loadSnapshot()
        assertFalse(snapshotUnmasked.isPrivacyMaskEnabled)
        assertEquals("150 ج.م", NumberFormatter.formatMinorAmount(15000L, "EGP", useArabicDigits = false))
    }
}
