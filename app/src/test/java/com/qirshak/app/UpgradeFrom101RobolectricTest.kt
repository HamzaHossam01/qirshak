package com.qirshak.app

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import com.qirshak.app.ui.components.CategoryIconMapper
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
import java.time.LocalDate

/**
 * The first open after an upgrade, on data that was written by 1.0.1: rows carrying the old
 * source values only, a month start of 18, and a recurring charge that fell due while the app was
 * on the old version. Everything here must read that data without throwing, because it all runs
 * before the first frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class UpgradeFrom101RobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository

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
    fun `every source value from the previous release still reads back and labels`() = runBlocking {
        val now = System.currentTimeMillis()
        val oldSources = listOf(
            TransactionSource.MANUAL,
            TransactionSource.SMS,
            TransactionSource.NOTIFICATION,
            TransactionSource.VOICE,
            TransactionSource.RECEIPT,
        )
        oldSources.forEachIndexed { index, source ->
            db.transactionDao().insert(
                TransactionEntity(
                    amount = 1_000L + index,
                    categoryId = 1L,
                    merchant = "متجر $index",
                    timestamp = now - index * 60_000L,
                    source = source,
                ),
            )
        }
        val stored = db.transactionDao().getAllSnapshot()
        assertEquals(oldSources.size, stored.size)
        stored.forEach { tx ->
            // The label lookups run while the home screen is built, on the very first frame.
            assertTrue(LocaleController.localizedSourceLabel(tx.source, context).isNotBlank())
            assertTrue(CategoryIconMapper.sourceLabel(tx.source, context).isNotBlank())
        }
    }

    @Test
    fun `month start on the 18th computes every period without throwing`() {
        val start = LocalDate.of(2026, 1, 1)
        for (day in 0..400) {
            val period = FiscalDateUtils.currentFiscalPeriod(18, start.plusDays(day.toLong()))
            assertTrue(period.totalDays >= 1)
            assertTrue(period.daysRemaining >= 1)
            assertTrue(period.daysElapsed >= 1)
            assertTrue(period.endDate.isAfter(period.startDate))
            FiscalDateUtils.formatFiscalHeader(period, useArabicDigits = false, isArabic = true)
            FiscalDateUtils.previousFiscalPeriod(18, start.plusDays(day.toLong()))
        }
    }

    @Test
    fun `a recurring charge that fell due while on the old release is logged once on the first open`() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        val due = today - 3
        db.subscriptionDao().insertSubscription(
            SubscriptionEntity(
                merchantKey = "netflix",
                displayName = "نتفليكس",
                amount = 16_500L,
                cadence = "MONTHLY",
                lastChargeDate = due - 30,
                nextExpectedDate = due,
                confidence = 0.9,
                status = "CONFIRMED",
            ),
        )
        val added = repository.autoLogDueSubscriptions(today)
        assertEquals(1, added)
        val logged = db.transactionDao().getAllSnapshot().filter {
            it.source == TransactionSource.SUBSCRIPTION
        }
        assertEquals(1, logged.size)
        // A second run the same day must not add it again.
        assertEquals(0, repository.autoLogDueSubscriptions(today))
        assertEquals(
            1,
            db.transactionDao().getAllSnapshot().count { it.source == TransactionSource.SUBSCRIPTION },
        )
    }

    @Test
    fun `a hand entered charge on the due day is not duplicated`() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        val due = today - 1
        val atNine = LocalDate.ofEpochDay(due).atTime(9, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        db.transactionDao().insert(
            TransactionEntity(
                amount = 16_500L,
                categoryId = 1L,
                merchant = "نتفليكس",
                timestamp = atNine,
                source = TransactionSource.MANUAL,
            ),
        )
        db.subscriptionDao().insertSubscription(
            SubscriptionEntity(
                merchantKey = "netflix",
                displayName = "نتفليكس",
                amount = 16_500L,
                cadence = "MONTHLY",
                lastChargeDate = due - 30,
                nextExpectedDate = due,
                confidence = 0.9,
                status = "CONFIRMED",
            ),
        )
        val added = repository.autoLogDueSubscriptions(today)
        assertEquals(0, added)
        assertEquals(
            1,
            db.transactionDao().getAllSnapshot().count { it.amount == 16_500L },
        )
    }
}
