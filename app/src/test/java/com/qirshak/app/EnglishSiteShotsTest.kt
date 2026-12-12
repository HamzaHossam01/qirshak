package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.subscription.SubscriptionTotals
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.ui.components.DashNavBar
import com.qirshak.app.ui.components.DashNavItem
import com.qirshak.app.ui.screens.AddEditTransactionScreen
import com.qirshak.app.ui.screens.HomeScreen
import com.qirshak.app.ui.screens.SettingsScreen
import com.qirshak.app.ui.screens.SilentBillScreen
import com.qirshak.app.ui.screens.StatsScreen
import com.qirshak.app.ui.theme.QirshakTheme
import com.qirshak.app.ui.viewmodel.DashboardSummaryUi
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * English screenshots for the site's "Screens" section.
 *
 * Renders the real composables (same code the app ships) with the English locale
 * at the same pixel width the site already uses (390), so the images can replace
 * the Arabic ones one for one. Output: app/build/reports/tests/testDebugUnitTest/en-shots
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EnglishSiteShotsTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "Food & Drink", icon = "restaurant", colorHex = "#E06D44"),
        CategoryEntity(id = 2, name = "Transport", icon = "directions_car", colorHex = "#2E86C1"),
        CategoryEntity(id = 3, name = "Bills", icon = "receipt", colorHex = "#7D5BA6"),
        CategoryEntity(id = 4, name = "Coffee", icon = "coffee", colorHex = "#C98B3C"),
    )

    private val accounts = listOf(
        AccountEntity(id = 1, name = "Cash"),
        AccountEntity(id = 2, name = "CIB Visa", last4 = "4412"),
    )

    private val now = System.currentTimeMillis()

    private val txs = listOf(
        TransactionEntity(id = 1, amount = 12000, categoryId = 1, merchant = "Abu Tarek", timestamp = now - 3_600_000L),
        TransactionEntity(id = 2, amount = 4500, categoryId = 2, merchant = "Uber", timestamp = now - 7_200_000L),
        TransactionEntity(id = 3, amount = 8000, categoryId = 3, merchant = "Vodafone", timestamp = now - 10_800_000L),
        TransactionEntity(id = 4, amount = 1500, categoryId = 4, merchant = "Coffee", timestamp = now - 14_400_000L),
        TransactionEntity(id = 5, amount = 22000, categoryId = 1, merchant = "Supermarket", timestamp = now - 86_400_000L),
        TransactionEntity(id = 6, amount = 6000, categoryId = 2, merchant = "Uber", timestamp = now - 172_800_000L),
    )

    private val prefs = UserPreferences(useArabicDigits = false)

    private val dailyRule = DailyRuleResult(
        status = DailyRuleStatus.OK,
        dailyAllowanceMinor = 40000,
        todaySpentMinor = 15450,
        todayRemainingMinor = 24550,
        todayOverspentByMinor = 0,
        fiscalBudgetLimitMinor = 700000,
        monthSpentMinor = 482000,
        remainingBudgetMinor = 218000,
        upcomingInstallmentsMinor = 53333,
        upcomingJameyasMinor = 0,
        upcomingCommitmentsMinor = 53333,
        netAvailableMinor = 164667,
        daysRemaining = 21,
        messageAr = "",
    )

    private val navItems = listOf(
        DashNavItem(label = "Home", icon = Icons.Outlined.Home, testTag = "nav_home"),
        DashNavItem(label = "Expenses", icon = Icons.AutoMirrored.Outlined.ReceiptLong, testTag = "nav_expenses"),
        DashNavItem(label = "Budgets", icon = Icons.Outlined.AccountBalanceWallet, testTag = "nav_budgets"),
        DashNavItem(label = "Installments", icon = Icons.Outlined.CalendarMonth, testTag = "nav_installments"),
        DashNavItem(label = "More", icon = Icons.Outlined.Apps, testTag = "nav_more"),
    )

    private fun shoot(fileName: String, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { QirshakTheme(themeMode = ThemeMode.LIGHT) { content() } }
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
        val dir = File("build/reports/tests/testDebugUnitTest/en-shots")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w390dp-h2600dp-mdpi")
    fun shot01Home() = shoot("01-home.png") {
        Scaffold(bottomBar = { DashNavBar(items = navItems, selectedIndex = 0, onSelect = {}) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                HomeScreen(
                    summary = DashboardSummaryUi(
                        monthExpensesEgpMinor = 482000,
                        monthIncomeEgpMinor = 900000,
                        todayExpensesEgpMinor = 15450,
                        monthlyInstallmentsEgpMinor = 53333,
                        fiscalHeader = "",
                        recentTransactions = txs,
                    ),
                    categories = categories,
                    accounts = accounts,
                    prefs = prefs,
                    needsReviewCount = 2,
                    forecast = ForecastResult.InsufficientData(3),
                    weeklySummary = WeeklySummaryGenerator.generate(txs, categories),
                    dailyRule = dailyRule,
                    onOpenTransaction = {},
                    onOpenAllExpenses = {},
                    onOpenReviewInbox = {},
                    onOpenGold = {},
                    onOpenSavingsGoals = {},
                    onOpenStats = {},
                    onOpenRules = {},
                    onOpenPrivacy = {},
                    onOpenNotificationAccess = {},
                    onOpenSettings = {},
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
    fun shot02AddExpense() = shoot("02-add-expense.png") {
        AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "120",
            initialMerchant = "Abu Tarek",
            categories = categories,
            accounts = accounts,
            prefs = prefs,
            onSuggestCategory = { _, _ -> 1L },
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
    fun shot03Stats() = shoot("03-statistics.png") {
        StatsScreen(
            transactions = txs,
            categories = categories,
            accounts = accounts,
            prefs = prefs,
            onBack = {},
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w390dp-h844dp-mdpi")
    fun shot04Subscriptions() {
        val epochDay = { days: Long -> LocalDate.now().toEpochDay() + days }
        val subs = listOf(
            SubscriptionEntity(
                id = 1,
                merchantKey = "netflix",
                displayName = "Netflix",
                amount = 16500,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-12),
                nextExpectedDate = epochDay(18),
                confidence = 0.92,
                status = "CONFIRMED",
                remindDaysBefore = 2,
                note = "",
            ),
            SubscriptionEntity(
                id = 2,
                merchantKey = "spotify",
                displayName = "Spotify",
                amount = 7900,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-20),
                nextExpectedDate = epochDay(10),
                confidence = 0.88,
                status = "CONFIRMED",
                remindDaysBefore = 2,
                note = "",
            ),
            SubscriptionEntity(
                id = 3,
                merchantKey = "vodafone",
                displayName = "Vodafone Cash bundle",
                amount = 12000,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-27),
                nextExpectedDate = epochDay(3),
                confidence = 0.71,
                status = "SUGGESTED",
                remindDaysBefore = 2,
                note = "",
            ),
        )
        shoot("04-subscriptions.png") {
            SilentBillScreen(
                subscriptions = subs,
                totals = SubscriptionTotals(
                    monthlyTotalMinor = 36400,
                    annualTotalMinor = 436800,
                    count = subs.size,
                ),
                prefs = prefs,
                isLoading = false,
                errorMessage = null,
                onScan = {},
                onConfirm = {},
                onDismiss = {},
                onDelete = {},
                onRetry = {},
                onBack = {},
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
    fun shot05Settings() = shoot("05-settings.png") {
        SettingsScreen(
            prefs = prefs,
            accounts = accounts,
            smsPatterns = listOf(
                SmsPatternEntity(id = 1, senderId = "CIB", regex = "Purchase amount", fieldsMapping = "{}"),
            ),
            onSetThemeMode = {},
            onSetAppIcon = {},
            onToggleArabicDigits = {},
            onSetSecondaryCurrency = { _, _ -> },
            onSetFiscalStartDay = {},
            onToggleKeepReceipts = {},
            onToggleDailySummary = {},
            onOpenNotificationAccess = {},
            onUpdateSmsSenders = {},
            onAddAccount = { _, _ -> },
            onToggleSmsPattern = {},
            onSaveOptionalVoskPath = {},
            onSaveOptionalTesseractPath = {},
            onBack = {},
        )
    }
}
