package com.qirshak.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.WidgetDataRepository
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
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
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DailyRuleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository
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

        repository = QirshakRepository(
            context = context,
            db = db,
            prefsRepo = prefsRepo,
            categorizer = SmartCategorizer(db.merchantRuleDao()),
            smsParser = SmsTransactionParser(),
        )
        widgetRepo = WidgetDataRepository(db, prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `widget snapshot computes daily rule factoring upcoming installments and jameyas and privacy flag`() = runBlocking {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val period = FiscalDateUtils.currentFiscalPeriod(1, today, zone)

        // Start with no budget
        val emptySnap = widgetRepo.loadSnapshot(zone)
        assertEquals(DailyRuleStatus.NO_BUDGET, emptySnap.dailyRule.status)

        // Add overall monthly budget of 30,000 EGP
        repository.saveBudget(
            BudgetEntity(
                categoryId = null,
                monthlyLimit = 3_000_000L, // 30,000 EGP
                currency = "EGP",
                rolloverEnabled = false,
            ),
        )

        // Add an expense today of 200 EGP
        repository.saveTransaction(
            TransactionEntity(
                amount = 20_000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "سوبرماركت",
                timestamp = System.currentTimeMillis(),
            ),
        )

        // Add an upcoming installment within the same period if tomorrow <= period.endDate
        if (today.isBefore(period.endDate)) {
            val tomorrow = today.plusDays(1)
            repository.addInstallment(
                InstallmentEntity(
                    title = "لابتوب",
                    totalAmount = 500_000L,
                    monthlyAmount = 100_000L, // 1,000 EGP
                    startDate = tomorrow.atStartOfDay(zone).toInstant().toEpochMilli(),
                    // The due day has to be tomorrow's real day of the month. Clamping it to 28
                    // put the due date in the past on the 29th, 30th and 31st, so the fixture asked
                    // for an upcoming commitment that had already fallen due and the assertion below
                    // failed for three days every month. The guard above already skips the days
                    // where tomorrow belongs to the next fiscal period.
                    dayOfMonth = tomorrow.dayOfMonth,
                    monthsCount = 5,
                    paidCount = 0,
                    categoryId = 13L,
                ),
            )
            repository.createJameya(
                name = "جمعية العيلة",
                monthlyAmountMinor = 100_000L, // 1,000 EGP
                currency = "EGP",
                startDateEpochDay = tomorrow.toEpochDay(),
                payoutDayOfMonth = tomorrow.dayOfMonth,
                myTurnIndex = 1,
                reminderDaysBefore = 2,
                note = "",
                members = listOf(
                    QirshakRepository.JameyaMemberInput("أنا", null, 1),
                    QirshakRepository.JameyaMemberInput("أحمد", null, 2),
                ),
            )
        }

        prefsRepo.setPrivacyMaskEnabled(true)
        val snap = widgetRepo.loadSnapshot(zone)
        assertTrue(snap.isPrivacyMaskEnabled)
        assertEquals(DailyRuleStatus.OK, snap.dailyRule.status)
        assertEquals(20_000L, snap.dailyRule.todaySpentMinor)
        if (today.isBefore(period.endDate)) {
            assertTrue(snap.dailyRule.upcomingCommitmentsMinor >= 200_000L)
        }
    }
}
