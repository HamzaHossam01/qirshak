package com.qirshak.app

import android.Manifest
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
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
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
 * Sharing a bank message to Qirshak has to be the only step: the text another app hands over is
 * read and filed by the same parser and the same duplicate guard as a pasted message, with
 * nothing typed in between.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class SharedMessageAutoParseTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

    private val shared = "تم خصم مبلغ ٣٥٠٫٧٥ جنيه من بطاقة رقم ١٢٣٤ لدى صيدلية العزبي الرصيد المتاح ٥٠٠٠ جنيه"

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
        prefsRepo = PreferencesRepository(context)
        prefsRepo.clearAll()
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
    fun `a shared bank message is filed with the amount and merchant read out of it`() = runBlocking {
        val result = repository.parseAndSaveSms(
            rawBody = shared,
            sender = "",
            notifyUser = false,
        )
        assertTrue(result is SmsSaveResult.Saved)
        val saved = db.transactionDao().getAllSnapshot().single()
        assertEquals(35_075L, saved.amount)
        assertEquals(TransactionSource.SMS, saved.source)
        assertTrue(saved.merchant.contains("العزبي"))
    }

    @Test
    fun `sharing the same message twice files it once`() = runBlocking {
        repository.parseAndSaveSms(rawBody = shared, sender = "", notifyUser = false)
        val second = repository.parseAndSaveSms(rawBody = shared, sender = "", notifyUser = false)
        assertEquals(SmsSaveResult.Duplicate, second)
        assertEquals(1, db.transactionDao().getAllSnapshot().size)
    }

    @Test
    fun `text that is not a transaction is ignored instead of filed`() = runBlocking {
        val result = repository.parseAndSaveSms(
            rawBody = "كود التحقق الخاص بك هو 123456، متشاركوش مع حد.",
            sender = "",
            notifyUser = false,
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertEquals(0, db.transactionDao().getAllSnapshot().size)
    }

    @Test
    fun `the same charge from a bank notification and a shared message is filed once`() = runBlocking {
        val fromNotification = repository.parseAndSaveNotification(
            rawBody = shared,
            packageName = "com.cibeg.ddc1.digitalbanking.live",
            notifyUser = false,
        )
        assertTrue("notification was not filed: $fromNotification", fromNotification is SmsSaveResult.Saved)
        val afterNotification = db.transactionDao().getAllSnapshot()
        assertEquals("rows after the notification: $afterNotification", 1, afterNotification.size)
        val row = afterNotification.single()
        val window = 18L * 60 * 60 * 1000
        assertTrue(
            "guard did not match a notification row: $row",
            db.transactionDao().existsCrossSourceDuplicate(
                amount = row.amount,
                type = row.type.name,
                minTs = row.timestamp - window,
                maxTs = row.timestamp + window,
                source = TransactionSource.SMS.name,
            ),
        )
        val fromShare = repository.parseAndSaveSms(
            rawBody = shared,
            sender = "",
            notifyUser = false,
        )
        assertEquals(
            "share result: $fromShare rows: ${db.transactionDao().getAllSnapshot()}",
            SmsSaveResult.Duplicate,
            fromShare,
        )
        assertEquals(1, db.transactionDao().getAllSnapshot().size)
    }
}
