package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NotificationAccessRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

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
        prefsRepo.setWhitelistedNotificationPackages(BankAppWhitelist.defaultPackageSet())

        repository = QirshakRepository(
            context = context,
            db = db,
            prefsRepo = prefsRepo,
            categorizer = SmartCategorizer(db.merchantRuleDao()),
            smsParser = SmsTransactionParser(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `notification from non-whitelisted package is rejected and never stored`() = runBlocking {
        val result = repository.parseAndSaveNotification(
            rawBody = "تم خصم 500 جنيه لدى Uber من بطاقة 1234",
            packageName = "com.whatsapp",
            timestampMillis = 1_700_000_000_000L,
            notifyUser = false,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertTrue(repository.transactionsFlow.first().isEmpty())
    }

    @Test
    fun `notification from disabled bank package is rejected`() = runBlocking {
        prefsRepo.toggleWhitelistedNotificationPackage("com.cibeg.mobile", enabled = false)

        val result = repository.parseAndSaveNotification(
            rawBody = "EGP 320.00 charged on card xx1234 at Talabat",
            packageName = "com.cibeg.mobile",
            timestampMillis = 1_700_000_000_000L,
            notifyUser = false,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertTrue(repository.transactionsFlow.first().isEmpty())
    }

    @Test
    fun `notification from enabled whitelisted package is saved with NOTIFICATION source and OTP is never stored`() = runBlocking {
        val otpResult = repository.parseAndSaveNotification(
            rawBody = "كود التحقق OTP هو 918273 لتأكيد الدفع 450 جنيه",
            packageName = "com.egyptianbanks.instapay",
            timestampMillis = 1_700_000_000_000L,
            notifyUser = false,
        )
        assertEquals(SmsSaveResult.Ignored(IgnoreReason.OTP), otpResult)
        assertTrue(repository.transactionsFlow.first().isEmpty())

        val validResult = repository.parseAndSaveNotification(
            rawBody = "تم دفع 180 جنيه إلى Vodafone Bill عبر InstaPay",
            packageName = "com.egyptianbanks.instapay",
            timestampMillis = 1_700_000_060_000L,
            notifyUser = false,
        )
        assertTrue(validResult is SmsSaveResult.Saved)
        val saved = validResult as SmsSaveResult.Saved
        assertEquals(18000L, saved.tx.amount)
        assertEquals(TransactionSource.NOTIFICATION, saved.tx.source)

        val allTxs = repository.transactionsFlow.first()
        assertEquals(1, allTxs.size)
        assertEquals(TransactionSource.NOTIFICATION, allTxs.first().source)
    }
}
