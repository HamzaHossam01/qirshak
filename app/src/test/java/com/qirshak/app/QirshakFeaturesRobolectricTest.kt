package com.qirshak.app

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.core.util.AppIconManager
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.GoldPriceCacheEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.AppIconChoice
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.WidgetDataRepository
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class QirshakFeaturesRobolectricTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: QirshakDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var repository: QirshakRepository
    private lateinit var widgetRepo: WidgetDataRepository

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
        widgetRepo = WidgetDataRepository(db = db, prefsRepo = prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `theme mode enum parsing and datastore persistence cover all four modes`() = runBlocking {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("UNKNOWN"))

        for (mode in ThemeMode.entries) {
            prefsRepo.setThemeMode(mode)
            assertEquals(mode, prefsRepo.getSnapshot().themeMode)
        }

        prefsRepo.setUseArabicDigits(false)
        assertFalse(prefsRepo.getSnapshot().useArabicDigits)
        prefsRepo.setUseArabicDigits(true)
        assertTrue(prefsRepo.getSnapshot().useArabicDigits)
    }

    @Test
    fun `notification channels match exact four channel specs`() {
        NotificationHelper.createChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val expense = manager.getNotificationChannel(NotificationHelper.CHANNEL_EXPENSE_LOGGED)
        val budget = manager.getNotificationChannel(NotificationHelper.CHANNEL_BUDGET_ALERTS)
        val installments = manager.getNotificationChannel(NotificationHelper.CHANNEL_INSTALLMENTS_DUE)
        val daily = manager.getNotificationChannel(NotificationHelper.CHANNEL_DAILY_SUMMARY)

        assertNotNull(expense)
        assertEquals(NotificationManager.IMPORTANCE_LOW, expense.importance)

        assertNotNull(budget)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, budget.importance)

        assertNotNull(installments)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, installments.importance)

        assertNotNull(daily)
        assertEquals(NotificationManager.IMPORTANCE_LOW, daily.importance)
    }

    @Test
    fun `notifications format arabic digits and redact amounts on lock screen public version`() {
        NotificationHelper.createChannels(context)

        // Money is Western digits app-wide (design rule, 8:02 PM), even when the user picked Arabic digits.
        assertEquals("150 جنيه", NumberFormatter.formatNotificationAmount(15000L, "EGP", useArabicDigits = true))
        assertEquals("247.50 جنيه", NumberFormatter.formatNotificationAmount(24750L, "EGP", useArabicDigits = false))

        NotificationHelper.showTransactionLoggedNotification(
            context = context,
            txId = 42L,
            amountMinor = 25000L,
            currency = "EGP",
            merchant = "كارفور مصر",
            categoryName = "تسوق",
            categoryIconKey = "shopping_cart",
            categoryColorHex = "#2FDB6E",
            budgetSummaryText = "ميزانية ديسمبر ٥٠٠ جنيه من ١٬٠٠٠ جنيه، ٥٠٪",
            budgetPercentUsed = 50,
            useArabicDigits = true,
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = shadowOf(nm).getNotification(1042)
        assertNotNull(posted)
        assertEquals(Notification.VISIBILITY_PRIVATE, posted.visibility)
        assertNotNull(posted.publicVersion)
        val publicText = posted.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse("Public lock-screen version must not expose amounts or digits", publicText.any { it.isDigit() })
        assertTrue(publicText.contains("تسوق"))
    }

    @Test
    fun `budget alert threshold triggers once per 80 and 100 threshold and snooze persists`() = runBlocking {
        val periodStart = 1_700_000_000_000L
        assertTrue(prefsRepo.markBudgetAlertSentIfNew(1L, periodStart, 80))
        assertFalse(prefsRepo.markBudgetAlertSentIfNew(1L, periodStart, 80))
        assertTrue(prefsRepo.markBudgetAlertSentIfNew(1L, periodStart, 100))
        assertFalse(prefsRepo.markBudgetAlertSentIfNew(1L, periodStart, 100))
        assertFalse(prefsRepo.markBudgetAlertSentIfNew(1L, periodStart, 80))

        // Saving expenses against an overall budget posts budget alert cleanly once per threshold
        NotificationHelper.createChannels(context)
        repository.saveBudget(
            BudgetEntity(
                categoryId = null,
                monthlyLimit = 100_000L, // 1000 EGP
                currency = "EGP",
                rolloverEnabled = false,
            ),
        )
        val now = System.currentTimeMillis()
        repository.saveTransaction(
            TransactionEntity(
                amount = 85_000L, // 850 EGP -> 85%
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "سوبر ماركت",
                note = "",
                timestamp = now,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            ),
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted80 = shadowOf(nm).allNotifications.count { it.channelId == NotificationHelper.CHANNEL_BUDGET_ALERTS }
        assertEquals(1, posted80)

        prefsRepo.snoozeInstallmentUntil(7L, now + 86_400_000L)
        assertEquals(now + 86_400_000L, prefsRepo.getSnapshot().snoozedInstallmentsUntil[7L])
        prefsRepo.clearInstallmentSnooze(7L)
        assertNull(prefsRepo.getSnapshot().snoozedInstallmentsUntil[7L])
    }

    @Test
    fun `savings goals crud and widget data repository unified snapshot calculations`() = runBlocking {
        prefsRepo.setThemeMode(ThemeMode.PURE_WHITE)
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val period = FiscalDateUtils.currentFiscalPeriod(1, LocalDate.now(zone), zone)

        repository.saveBudget(
            BudgetEntity(categoryId = null, monthlyLimit = 500_000L, currency = "EGP", rolloverEnabled = false),
        )
        repository.saveTransaction(
            TransactionEntity(
                amount = 150_000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "كارفور",
                note = "",
                timestamp = now,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            ),
        )
        repository.addInstallment(
            InstallmentEntity(
                title = "لابتوب",
                totalAmount = 120_0000L,
                monthsCount = 12,
                monthlyAmount = 100_000L,
                startDate = now + 86_400_000L,
                dayOfMonth = LocalDate.now(zone).plusDays(1).dayOfMonth,
                paidCount = 2,
                categoryId = 13L,
            ),
        )
        db.goldDao().upsertPrices(
            listOf(GoldPriceCacheEntity(id = 24, karat = 24, pricePerGramEgp = 4500.0, fetchedAt = now, source = "test")),
        )
        val goalId = repository.saveSavingsGoal(
            SavingsGoalEntity(
                title = "صندوق الطوارئ",
                targetAmountMinor = 100_000L,
                savedAmountMinor = 25_000L,
                deadlineMillis = null,
                createdAt = now,
            ),
        )
        val goal = repository.savingsGoalsFlow.first().first { it.id == goalId }
        repository.contributeToSavingsGoal(goal, 25_000L)

        val snapshot = widgetRepo.loadSnapshot(zone)
        assertEquals(ThemeMode.PURE_WHITE, snapshot.themeMode)
        assertTrue(snapshot.hasMonthlyBudget)
        assertEquals(150_000L, snapshot.monthSpentEgpMinor)
        assertEquals(500_000L, snapshot.monthBudgetLimitEgpMinor)
        assertEquals(30, snapshot.monthBudgetPercent)
        assertEquals(FiscalDateUtils.periodMonthName(period), snapshot.fiscalMonthName)
        assertEquals(150_000L, snapshot.todaySpentEgpMinor)
        assertEquals(1, snapshot.recentTransactions.size)
        assertEquals("كارفور", snapshot.recentTransactions.first().merchant)
        assertNotNull(snapshot.nextInstallment)
        assertEquals("لابتوب", snapshot.nextInstallment?.title)
        assertEquals(4500.0, snapshot.gold24Egp, 0.1)
        assertEquals(7, snapshot.weeklyDays.size)
        assertEquals(150_000L, snapshot.weeklyTotalEgpMinor)
        assertEquals(1, snapshot.savingsGoals.size)
        assertEquals(50, snapshot.savingsGoals.first().percent)
    }

    @Test
    fun `switching app icon toggles launcher aliases with DONT_KILL_APP without wiping data and loads new logos`() = runBlocking {
        assertEquals(AppIconChoice.WALLET_C2, AppIconChoice.fromStored(null))
        assertEquals(AppIconChoice.WALLET_C2, prefsRepo.getSnapshot().appIcon)

        val now = System.currentTimeMillis()
        val txId = repository.saveTransaction(
            TransactionEntity(
                amount = 12_500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "قهوة الصباح",
                note = "",
                timestamp = now,
                source = TransactionSource.MANUAL,
                accountId = 1L,
            ),
        )
        assertTrue(txId > 0L)

        // Switch from default LauncherC2 to LauncherC1
        AppIconManager.applyIconChoice(context, AppIconChoice.COINS_C1)
        prefsRepo.setAppIcon(AppIconChoice.COINS_C1)

        val pm = context.packageManager
        val c1Comp = AppIconManager.componentNameFor(context, AppIconChoice.COINS_C1)
        val c2Comp = AppIconManager.componentNameFor(context, AppIconChoice.WALLET_C2)
        val mainComp = ComponentName(context.packageName, MainActivity::class.java.name)

        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(c1Comp))
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, pm.getComponentEnabledSetting(c2Comp))
        assertEquals(AppIconChoice.COINS_C1, AppIconManager.activeIconChoice(context))
        assertEquals(AppIconChoice.COINS_C1, prefsRepo.getSnapshot().appIcon)
        assertTrue(pm.getComponentEnabledSetting(mainComp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED)

        // Switch back to LauncherC2 and verify all user data remains intact
        AppIconManager.applyIconChoice(context, AppIconChoice.WALLET_C2)
        prefsRepo.setAppIcon(AppIconChoice.WALLET_C2)

        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(c2Comp))
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, pm.getComponentEnabledSetting(c1Comp))
        assertEquals(AppIconChoice.WALLET_C2, AppIconManager.activeIconChoice(context))
        assertEquals(1, repository.transactionsFlow.first().size)
        assertEquals("قهوة الصباح", repository.transactionsFlow.first().first().merchant)

        // Verify converted logo drawables and monochrome notification status icon load cleanly
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.qirshak_c1_light_logo_))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.qirshak_c1_dark_logo_))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.qirshak_c2_light_logo_))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.qirshak_c2_dark_logo_))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_stat_qirshak))
    }

    @Test
    fun `statement batch insert saves transactions and updates flow`() = runBlocking {
        val now = System.currentTimeMillis()
        val txs = listOf(
            TransactionEntity(
                amount = 25000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "سوبرماركت كازيون",
                timestamp = now,
                source = TransactionSource.MANUAL,
            ),
            TransactionEntity(
                amount = 1200000L,
                currency = "EGP",
                type = TransactionType.INCOME,
                categoryId = 17L,
                merchant = "مرتب شهر مايو",
                timestamp = now,
                source = TransactionSource.MANUAL,
            ),
        )

        val count = repository.saveTransactionsBatch(txs)
        assertEquals(2, count)

        val all = repository.getAllTransactionsSnapshot()
        assertEquals(2, all.size)
        assertTrue(all.any { it.merchant == "سوبرماركت كازيون" })
        assertTrue(all.any { it.merchant == "مرتب شهر مايو" })
    }

    @Test
    fun `rules management add edit delete and teach me updates existing transactions`() = runBlocking {
        // 1. Insert initial transaction with default category (قهوة الصباح -> 1L أكل ومطاعم)
        val initialId = repository.saveTransaction(
            TransactionEntity(
                amount = 4500L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                merchant = "قهوة الصباح",
                timestamp = System.currentTimeMillis(),
                source = TransactionSource.MANUAL,
            )
        )
        val initialTx = repository.getTransactionById(initialId)
        assertNotNull(initialTx)
        assertEquals(1L, initialTx!!.categoryId)

        // 2. "علّمني" action teaches that "قهوة الصباح" belongs to category 10L (ترفيه)
        val taughtRule = repository.teachMerchantRule("قهوة الصباح", 10L)
        assertEquals(10L, taughtRule.categoryId)
        assertEquals(RuleSource.USER, taughtRule.source)

        // Existing transaction with merchant "قهوة الصباح" should have been updated to category 10L
        val updatedTx = repository.getTransactionById(initialTx.id)
        assertNotNull(updatedTx)
        assertEquals(10L, updatedTx!!.categoryId)

        // 3. Edit the rule to point to category 16L (أخرى)
        repository.updateRule(taughtRule.copy(categoryId = 16L))
        val rulesAfterEdit = repository.getRulesSnapshot()
        val edited = rulesAfterEdit.firstOrNull { it.pattern == "قهوة الصباح" }
        assertNotNull(edited)
        assertEquals(16L, edited!!.categoryId)

        // 4. Delete rule
        repository.deleteRule(edited)
        val rulesAfterDelete = repository.getRulesSnapshot()
        assertFalse(rulesAfterDelete.any { it.pattern == "قهوة الصباح" })
    }
}
