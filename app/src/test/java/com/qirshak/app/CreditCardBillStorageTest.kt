package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.CreditCardBillEntity
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CreditCardBillStorageTest {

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
    fun statementIsStoredAsCommitmentAndNotAsExpense() = runBlocking {
        val result = repository.parseAndSaveSms(
            rawBody = "Dear customer, your card ****4321 statement is issued with total EGP 8500 , " +
                "minimum due is EGP 425.00 , due before 26/09/2025 For more info, call 12345",
            sender = "BANQUEMISR",
        )
        assertTrue(result is SmsSaveResult.Ignored)
        assertEquals(IgnoreReason.BILL_DETECTED, (result as SmsSaveResult.Ignored).reason)

        val bills = db.creditCardBillDao().getAllSnapshot()
        assertEquals(1, bills.size)
        val bill = bills.first()
        assertEquals(CreditCardBillEntity.STATUS_OPEN, bill.status)
        assertEquals(850000L, bill.totalDueMinor)
        assertEquals(42500L, bill.minimumDueMinor)
        assertEquals("4321", bill.cardLast4)
        assertEquals(3, bill.reminderDaysBefore)

        // The purchases behind a statement were already logged, so no transaction may be created.
        assertEquals(0, db.transactionDao().getAllSnapshot().size)
    }

    @Test
    fun purchaseAlertIsNotStoredAsBill() = runBlocking {
        val result = repository.parseAndSaveSms(
            rawBody = "Your credit card ending with#8016 was charged for EGP 118.00 at SAOOD MARKET on 24/11/25 at 18:27",
            sender = "CIB",
        )
        assertNull((result as? SmsSaveResult.Ignored)?.reason?.takeIf { it == IgnoreReason.BILL_DETECTED })
        assertEquals(0, db.creditCardBillDao().getAllSnapshot().size)
    }

    @Test
    fun messageThatNeedsConfirmationIsStoredForReview() = runBlocking {
        repository.parseAndSaveSms(
            rawBody = "HSBC: your credit card statement total due EGP 5,000 due 25/12",
            sender = "HSBC",
        )
        val bills = db.creditCardBillDao().getAllSnapshot()
        assertEquals(1, bills.size)
        assertEquals(CreditCardBillEntity.STATUS_NEEDS_CONFIRMATION, bills.first().status)

        val stored = repository.ingestCreditCardBill(
            rawBody = "HSBC: your credit card statement total due EGP 5,000 due 25/12",
            sender = "HSBC",
        )
        assertNull(stored) // the same message is never stored twice
    }

    @Test
    fun confirmingAndMarkingPaidMovesTheBillOutOfTheOpenList() = runBlocking {
        repository.ingestCreditCardBill(
            rawBody = "HSBC: your credit card statement total due EGP 5,000 due 25/12",
            sender = "HSBC",
        )
        val bill = db.creditCardBillDao().getAllSnapshot().first()
        repository.setCreditCardBillStatus(bill, CreditCardBillEntity.STATUS_OPEN)
        assertEquals(1, db.creditCardBillDao().getOpenSnapshot().size)

        repository.setCreditCardBillStatus(bill, CreditCardBillEntity.STATUS_PAID)
        assertEquals(0, db.creditCardBillDao().getOpenSnapshot().size)
        assertEquals(
            CreditCardBillEntity.STATUS_PAID,
            db.creditCardBillDao().getById(bill.id)?.status,
        )
    }

    @Test
    fun reminderDaysCanBeChanged() = runBlocking {
        repository.ingestCreditCardBill(
            rawBody = "CIB CC 4521 due 1,250 EGP by 25/12",
            sender = "CIB",
        )
        val bill = db.creditCardBillDao().getAllSnapshot().first()
        repository.setCreditCardBillReminderDays(bill, 5)
        assertEquals(5, db.creditCardBillDao().getById(bill.id)?.reminderDaysBefore)
        assertNotNull(repository.observeCreditCardBills().first())
    }
}
