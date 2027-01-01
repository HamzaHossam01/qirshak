package com.qirshak.app

import android.Manifest
import android.app.Application
import android.app.NotificationManager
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
import com.qirshak.app.domain.notification.NotificationIngestGuard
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A notification becomes an expense only when it comes from a bank or wallet app the person
 * switched on AND the text is a money movement. Everything else is dropped, and the same
 * notification delivered twice is filed once and answered with one alert.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NotificationIngestPipelineTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

    private val cib = "com.cibeg.ddc1.digitalbanking.live"
    private val t0 = 1_700_000_000_000L

    @Before
    fun setup() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        context = app
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        db = Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
        db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        db.smsPatternDao().insertAll(DefaultSeedData.defaultSmsPatterns)
        prefsRepo = PreferencesRepository(context, testPreferencesStore(context))
        prefsRepo.clearAll()
        prefsRepo.setWhitelistedNotificationPackages(BankAppWhitelist.defaultPackageSet())
        NotificationIngestGuard.clear(context)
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
        NotificationIngestGuard.clear(context)
    }

    private fun notifications() = shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)

    @Test
    fun `a system notification never becomes an expense and never posts an alert`() = runBlocking {
        val result = repository.parseAndSaveNotification(
            rawBody = "Android System - تم تثبيت ٣ تطبيقات جديدة",
            packageName = "com.android.systemui",
            timestampMillis = t0,
            notifyUser = true,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertTrue(repository.transactionsFlow.first().isEmpty())
        assertEquals(0, notifications().size())
    }

    @Test
    fun `a whitelisted messaging app is still never read`() = runBlocking {
        prefsRepo.setWhitelistedNotificationPackages(BankAppWhitelist.defaultPackageSet() + "com.whatsapp")
        val result = repository.parseAndSaveNotification(
            rawBody = "WhatsApp - ابعت ٣ جنيه",
            packageName = "com.whatsapp",
            timestampMillis = t0,
            notifyUser = true,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertTrue(repository.transactionsFlow.first().isEmpty())
    }

    @Test
    fun `a bank app notification with a number but no money cue is dropped`() = runBlocking {
        val result = repository.parseAndSaveNotification(
            rawBody = "CIB - تحديث ٣ رسايل جديدة في صندوق الوارد",
            packageName = cib,
            timestampMillis = t0,
            notifyUser = true,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertTrue(repository.transactionsFlow.first().isEmpty())
        assertEquals(0, notifications().size())
    }

    @Test
    fun `a real bank notification is filed once with the right amount`() = runBlocking {
        val body = "CIB - تم خصم ٢٥٠٫٥٠ جنيه من بطاقة تنتهي بـ 4321 لدى Carrefour والرصيد المتاح 5000 جنيه"
        val first = repository.parseAndSaveNotification(
            rawBody = body,
            packageName = cib,
            timestampMillis = t0,
            notifyUser = true,
        )
        assertTrue(first is SmsSaveResult.Saved)
        val saved = first as SmsSaveResult.Saved
        assertEquals(25050L, saved.tx.amount)
        assertEquals(TransactionSource.NOTIFICATION, saved.tx.source)
        assertEquals(1, notifications().size())
    }

    @Test
    fun `the same notification delivered twice is filed once and alerts once`() = runBlocking {
        val body = "CIB - تم خصم 180 جنيه لدى Talabat"
        val first = repository.parseAndSaveNotification(body, cib, t0, notifyUser = true)
        val second = repository.parseAndSaveNotification(body, cib, t0, notifyUser = true)

        assertTrue(first is SmsSaveResult.Saved)
        assertEquals(SmsSaveResult.Duplicate, second)
        assertEquals(1, repository.transactionsFlow.first().size)
        assertEquals(1, notifications().size())
    }

    @Test
    fun `a bank app re-posting the same notification minutes later does not file a second one`() = runBlocking {
        val body = "CIB - تم خصم 180 جنيه لدى Talabat"
        val first = repository.parseAndSaveNotification(body, cib, t0, notifyUser = true)
        val reposted = repository.parseAndSaveNotification(body, cib, t0 + 8 * 60_000L, notifyUser = true)

        assertTrue(first is SmsSaveResult.Saved)
        assertEquals(SmsSaveResult.Duplicate, reposted)
        assertEquals(1, repository.transactionsFlow.first().size)
        assertEquals(1, notifications().size())
    }

    @Test
    fun `two real purchases at the same shop for the same amount are both filed`() = runBlocking {
        val first = repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat، رقم العملية 445566778",
            cib,
            t0,
            notifyUser = false,
        )
        val second = repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat، رقم العملية 445566779",
            cib,
            t0 + 4 * 60_000L,
            notifyUser = false,
        )

        assertTrue(first is SmsSaveResult.Saved)
        assertTrue(second is SmsSaveResult.Saved)
        assertEquals(2, repository.transactionsFlow.first().size)
    }

    @Test
    fun `two real purchases minutes apart with no reference are both filed`() = runBlocking {
        repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:10",
            cib,
            t0,
            notifyUser = false,
        )
        repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:25",
            cib,
            t0 + 6 * 60_000L,
            notifyUser = false,
        )

        assertEquals(2, repository.transactionsFlow.first().size)
    }

    @Test
    fun `the same text with another reference is a second transaction`() = runBlocking {
        repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat رقم العملية 445566778",
            cib,
            t0,
            notifyUser = false,
        )
        repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat رقم العملية 445566779",
            cib,
            t0 + 3 * 60_000L,
            notifyUser = false,
        )

        assertEquals(2, repository.transactionsFlow.first().size)
    }

    @Test
    fun `an update that adds the balance to the same notification stays one transaction`() = runBlocking {
        val first = repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat",
            cib,
            t0,
            notifyUser = false,
        )
        val updated = repository.parseAndSaveNotification(
            "CIB - تم خصم 180 جنيه لدى Talabat. الرصيد المتاح 4820 جنيه",
            cib,
            t0 + 5 * 60_000L,
            notifyUser = false,
        )

        assertTrue(first is SmsSaveResult.Saved)
        assertEquals(SmsSaveResult.Duplicate, updated)
        assertEquals(1, repository.transactionsFlow.first().size)
    }

    @Test
    fun `two different purchases in a row are both filed`() = runBlocking {
        repository.parseAndSaveNotification("CIB - تم خصم 180 جنيه لدى Talabat", cib, t0, notifyUser = false)
        repository.parseAndSaveNotification("CIB - تم خصم 240 جنيه لدى Talabat", cib, t0 + 60_000L, notifyUser = false)
        assertEquals(2, repository.transactionsFlow.first().size)
    }
}
