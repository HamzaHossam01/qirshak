package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import com.qirshak.app.data.local.entity.ItemPriceEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.theme.QirshakTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h1500dp-mdpi")
class RemainingScreensRenderTest {

    private fun render(fileName: String, mode: ThemeMode = ThemeMode.LIGHT, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { QirshakTheme(themeMode = mode) { content() } }
        shadowOf(Looper.getMainLooper()).idle()
        val view: View = activity.window.decorView
        val metrics = activity.resources.displayMetrics
        view.measure(
            View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
        shadowOf(Looper.getMainLooper()).idle()
        val bitmap = Bitmap.createBitmap(metrics.widthPixels, metrics.heightPixels, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/tmp/dash")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }

    private val prefs = UserPreferences(useArabicDigits = false)

    private val categories = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#10B981"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "bus", colorHex = "#3B82F6"),
        CategoryEntity(id = 3, name = "فواتير", icon = "receipt", colorHex = "#F59E0B"),
    )

    private fun txs(): List<TransactionEntity> {
        val base = System.currentTimeMillis()
        return listOf(
            TransactionEntity(id = 1, amount = 4500, categoryId = 1, merchant = "كافيه البلد", timestamp = base - 3_600_000),
            TransactionEntity(id = 2, amount = 12000, categoryId = 2, merchant = "أوبر", timestamp = base - 7_200_000),
            TransactionEntity(id = 3, amount = 32000, categoryId = 3, merchant = "فودافون", timestamp = base - 90_000_000),
            TransactionEntity(id = 4, amount = 1500, categoryId = 1, merchant = "بقالة", timestamp = base - 95_000_000),
            TransactionEntity(id = 5, amount = 50000, categoryId = 3, merchant = "إيجار", timestamp = base - 200_000_000),
        )
    }

    @Test(timeout = 120_000)
    fun budgets() = render("budgets-light.png") {
        com.qirshak.app.ui.screens.BudgetsScreen(
            budgets = listOf(
                com.qirshak.app.ui.viewmodel.BudgetProgressUi(
                    budget = BudgetEntity(id = 1, categoryId = 1, monthlyLimit = 300_000),
                    categoryName = "أكل وشرب",
                    spentEgpMinor = 210_000,
                    limitEgpMinor = 300_000,
                    effectiveLimitEgpMinor = 300_000,
                    rolloverBonusEgpMinor = 0,
                    ratio = 0.7f,
                    remainingPerDayEgpMinor = 5_000,
                ),
                com.qirshak.app.ui.viewmodel.BudgetProgressUi(
                    budget = BudgetEntity(id = 2, categoryId = 2, monthlyLimit = 100_000, rolloverEnabled = true),
                    categoryName = "مواصلات",
                    spentEgpMinor = 118_000,
                    limitEgpMinor = 100_000,
                    effectiveLimitEgpMinor = 118_000,
                    rolloverBonusEgpMinor = 18_000,
                    ratio = 1f,
                    remainingPerDayEgpMinor = 0,
                ),
            ),
            categories = categories,
            prefs = prefs,
            onSaveBudget = { _, _, _, _ -> },
            onDeleteBudget = {},
        )
    }

    @Test(timeout = 120_000)
    fun dailyRule() = render("dailyrule-light.png") {
        com.qirshak.app.ui.screens.DailyRuleScreen(
            result = com.qirshak.app.domain.dailyrule.DailyRuleResult(
                status = com.qirshak.app.domain.dailyrule.DailyRuleStatus.OK,
                dailyAllowanceMinor = 15_000,
                todaySpentMinor = 4_200,
                todayRemainingMinor = 10_800,
                todayOverspentByMinor = 0,
                fiscalBudgetLimitMinor = 800_000,
                monthSpentMinor = 350_000,
                remainingBudgetMinor = 450_000,
                upcomingInstallmentsMinor = 120_000,
                upcomingJameyasMinor = 50_000,
                upcomingCommitmentsMinor = 170_000,
                netAvailableMinor = 280_000,
                daysRemaining = 12,
                messageAr = "فاضلك 108 جنيه تصرفهم النهاردة عشان تكمل الشهر مرتاح.",
            ),
            prefs = prefs,
            isLoading = false,
            errorMessage = null,
            onRetry = {},
            onOpenBudgets = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun smallChange() = render("smallchange-light.png") {
        com.qirshak.app.ui.screens.SmallChangeScreen(
            result = com.qirshak.app.domain.smallchange.SmallChangeResult(
                thresholdMinor = 2_500,
                smallExpensesCount = 24,
                totalSmallExpensesMinor = 42_000,
                totalExpensesMinor = 350_000,
                percentageOfTotalSpend = 12.0,
                averageSmallExpenseMinor = 1_750,
                dailyFrequency = 1.8,
                topMerchants = listOf("كافيه البلد" to 18_000, "سوبر ماركت" to 9_000, "كشك" to 4_500),
                peakDayOfWeek = java.time.DayOfWeek.FRIDAY,
                comparisonPercentageFromLastMonth = 8.5,
                summarySentence = "المصاريف الصغيرة خدت 12% من شهورك الشهر ده.",
            ),
            prefs = prefs,
            onThresholdChange = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun beforeBuy() = render("beforebuy-light.png") {
        com.qirshak.app.ui.screens.BeforeBuyScreen(
            monthlyBudgetLimitMinor = 800_000,
            spentThisMonthMinor = 350_000,
            monthlyIncomeMinor = 1_200_000,
            dailyAllowanceMinor = 15_000,
            remainingDaysInMonth = 12,
            trackedGoal = com.qirshak.app.data.local.entity.SavingsGoalEntity(
                id = 1,
                title = "لابتوب جديد",
                targetAmountMinor = 3_000_000,
                savedAmountMinor = 1_200_000,
                isPrimary = true,
            ),
            prefs = prefs,
            onLogAsExpense = { _, _ -> },
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun jameyaList() = render("jameya-light.png") {
        com.qirshak.app.ui.screens.JameyaListScreen(
            jameyas = listOf(
                com.qirshak.app.data.local.entity.JameyaEntity(
                    id = 1,
                    name = "جمعية الشغل",
                    monthlyAmount = 100_000,
                    membersCount = 8,
                    startDate = 20_000L,
                    payoutDayOfMonth = 5,
                    myTurnIndex = 3,
                ),
                com.qirshak.app.data.local.entity.JameyaEntity(
                    id = 2,
                    name = "جمعية العيلة",
                    monthlyAmount = 50_000,
                    membersCount = 5,
                    startDate = 20_100L,
                    payoutDayOfMonth = 20,
                    myTurnIndex = 1,
                ),
            ),
            allRounds = listOf(
                com.qirshak.app.data.local.entity.JameyaRoundEntity(id = 1, jameyaId = 1, roundNumber = 1, dueDate = 20_030L, paidByMe = true, paidDate = 20_031L),
                com.qirshak.app.data.local.entity.JameyaRoundEntity(id = 2, jameyaId = 1, roundNumber = 2, dueDate = 20_060L),
            ),
            prefs = prefs,
            isLoading = false,
            errorMessage = null,
            onRetrySync = {},
            onCreateJameya = { _, _, _, _, _, _, _, _, _ -> },
            onOpenDetail = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun exchangeRates() = render("exchangerates-light.png") {
        com.qirshak.app.ui.screens.ExchangeRatesScreen(
            rates = listOf(
                ExchangeRateCacheEntity("USD", "50.15", "1.0", "2026-12-11", "cbe", 1_700_000_000_000L),
                ExchangeRateCacheEntity("EUR", "54.20", "1.08", "2026-12-11", "cbe", 1_700_000_000_000L),
                ExchangeRateCacheEntity("SAR", "13.37", "0.266", "2026-12-11", "cbe", 1_700_000_000_000L),
                ExchangeRateCacheEntity("AED", "13.65", "0.272", "2026-12-11", "cbe", 1_700_000_000_000L),
            ),
            isSyncing = false,
            errorMessage = null,
            prefs = prefs,
            onRefresh = {},
            onDismissError = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun notificationAccess() = render("notificationaccess-light.png") {
        com.qirshak.app.ui.screens.NotificationAccessScreen(
            prefs = prefs,
            onAcceptDisclosure = {},
            onTogglePackage = { _, _ -> },
            onToggleAllDefaults = {},
            onAddCustomPackage = {},
            onRemoveCustomPackage = {},
            onOpenPasteFallback = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun privacy() = render("privacy-light.png") {
        com.qirshak.app.ui.screens.PrivacyScreen(
            prefs = prefs,
            onToggleBiometric = {},
            onToggleFlagSecure = {},
            onDeleteAllData = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun about() = render("about-light.png") {
        com.qirshak.app.ui.screens.AboutScreen(
            prefs = prefs,
            onOpenPrivacy = {},
            onOpenNotificationAccess = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun language() = render("language-light.png") {
        com.qirshak.app.ui.screens.LanguageScreen(onLanguageApplied = {}, onBack = {})
    }

    @Test(timeout = 120_000)
    fun voice() = render("voice-light.png") {
        com.qirshak.app.ui.screens.VoiceExpenseScreen(
            prefs = prefs,
            categories = categories,
            onParseTranscript = { error("not used while rendering") },
            onProceedToConfirm = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun unitPrice() = render("unitprice-light.png") {
        com.qirshak.app.ui.screens.UnitPriceScreen(
            itemPrices = listOf(
                ItemPriceEntity(id = 1, itemKey = "milk", displayName = "لبن جهينة 1 لتر", unit = "L", quantity = 1.0, totalMinor = 4_500, unitPriceMinor = 4_500),
                ItemPriceEntity(id = 2, itemKey = "milk", displayName = "لبن جهينة 1 لتر", unit = "L", quantity = 1.0, totalMinor = 5_200, unitPriceMinor = 5_200, recordedAt = System.currentTimeMillis() - 86_400_000L),
                ItemPriceEntity(id = 3, itemKey = "rice", displayName = "رز مصري 1 كيلو", unit = "KG", quantity = 1.0, totalMinor = 3_800, unitPriceMinor = 3_800),
            ),
            prefs = prefs,
            onAdd = { _, _, _, _, _ -> },
            onDelete = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun weeklySummary() = render("weeklysummary-light.png") {
        com.qirshak.app.ui.screens.WeeklySummaryScreen(
            transactions = txs(),
            categories = categories,
            prefs = prefs,
            isLoading = false,
            errorMessage = null,
            onRetry = {},
            onAddExpense = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun monthlyReport() = render("monthlyreport-light.png") {
        com.qirshak.app.ui.screens.MonthlyReportScreen(
            transactions = txs(),
            categories = categories,
            budgets = listOf(BudgetEntity(id = 1, categoryId = 1, monthlyLimit = 300_000)),
            prefs = prefs,
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun installmentMonth() = render("installmentmonth-light.png") {
        com.qirshak.app.ui.screens.InstallmentMonthScreen(
            result = com.qirshak.app.domain.installment.InstallmentMonthResult(
                targetMonth = java.time.YearMonth.of(2026, 12),
                totalDueThisMonthMinor = 240_000,
                paidThisMonthMinor = 100_000,
                remainingThisMonthMinor = 140_000,
                overduePastMonthsMinor = 50_000,
                totalRemainingLifetimeBalanceMinor = 1_800_000,
                activeInstallmentsCount = 2,
                items = listOf(
                    com.qirshak.app.domain.installment.InstallmentMonthItem(
                        installmentId = 1, title = "تليفزيون", amountMinor = 100_000, dueDay = 5,
                        dueDate = java.time.LocalDate.of(2026, 12, 5),
                        status = com.qirshak.app.domain.installment.InstallmentItemStatus.PAID,
                        monthsRemaining = 6, totalMonths = 12, paidCount = 6, paymentId = 1,
                    ),
                    com.qirshak.app.domain.installment.InstallmentMonthItem(
                        installmentId = 2, title = "غسالة", amountMinor = 140_000, dueDay = 20,
                        dueDate = java.time.LocalDate.of(2026, 12, 20),
                        status = com.qirshak.app.domain.installment.InstallmentItemStatus.UPCOMING,
                        monthsRemaining = 3, totalMonths = 9, paidCount = 6,
                    ),
                ),
            ),
            prefs = prefs,
            onMarkPaid = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun envelope() = render("envelope-light.png") {
        com.qirshak.app.ui.screens.EnvelopeScreen(
            envelopes = listOf(
                EnvelopeEntity(id = 1, name = "أكل", note = ""),
                EnvelopeEntity(id = 2, name = "مواصلات", note = ""),
            ),
            entries = listOf(
                EnvelopeEntryEntity(id = 1, envelopeId = 1, amountMinor = 200_000),
                EnvelopeEntryEntity(id = 2, envelopeId = 1, amountMinor = -45_000, note = "عزومة"),
                EnvelopeEntryEntity(id = 3, envelopeId = 2, amountMinor = 80_000),
            ),
            prefs = prefs,
            onCreate = { _, _ -> },
            onAddEntry = { _, _, _, _ -> },
            onDelete = {},
            onBack = {},
        )
    }
}
