package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.ui.screens.HomeScreen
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h1500dp-mdpi")
class HomeDashboardRenderTest {

    private val cats = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#FF8A00"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "car", colorHex = "#1E6BFF"),
        CategoryEntity(id = 3, name = "فواتير", icon = "receipt", colorHex = "#8B5CF6"),
    )

    private val now = System.currentTimeMillis()

    private val txs = listOf(
        TransactionEntity(id = 1, amount = 12000, categoryId = 1, merchant = "أبو طارق", timestamp = now - 3_600_000L),
        TransactionEntity(id = 2, amount = 4500, categoryId = 2, merchant = "أوبر", timestamp = now - 7_200_000L),
        TransactionEntity(id = 3, amount = 8000, categoryId = 3, merchant = "فودافون", timestamp = now - 10_800_000L),
        TransactionEntity(id = 4, amount = 1500, categoryId = 1, merchant = "قهوة", timestamp = now - 14_400_000L),
    )

    private val rule = DailyRuleResult(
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
        messageAr = "تصرف 245.50 النهاردة",
    )

    private fun render(mode: ThemeMode, fileName: String, bills: List<com.qirshak.app.data.local.entity.CreditCardBillEntity> = emptyList()) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                HomeScreen(
                    summary = DashboardSummaryUi(
                        monthExpensesEgpMinor = 482000,
                        monthIncomeEgpMinor = 900000,
                        todayExpensesEgpMinor = 15450,
                        monthlyInstallmentsEgpMinor = 53333,
                        fiscalHeader = "الخميس 10 ديسمبر",
                        recentTransactions = txs,
                    ),
                    categories = cats,
                    accounts = emptyList(),
                    prefs = UserPreferences(useArabicDigits = false),
                    needsReviewCount = 2,
                    creditCardBills = bills,
                    forecast = ForecastResult.InsufficientData(3),
                    weeklySummary = WeeklySummaryGenerator.generate(txs, cats),
                    dailyRule = rule,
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
        shadowOf(Looper.getMainLooper()).idle()
        val view: View = activity.window.decorView
        val metrics = activity.resources.displayMetrics
        val widthSpec = View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
        shadowOf(Looper.getMainLooper()).idle()
        val bitmap = Bitmap.createBitmap(metrics.widthPixels, metrics.heightPixels, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/tmp/dash")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun renderEllemmaLight() = renderEllemma(ThemeMode.LIGHT, "ellemma-light.png")

    private fun renderEllemma(mode: ThemeMode, fileName: String) {
        val session = com.qirshak.app.data.local.entity.EllemmaSessionEntity(
            id = 1L, title = "فاتورة عشاء الأربع", totalMinor = 64000,
        )
        val people = listOf(
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "يوسف", position = 0),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "أحمد", paidMinor = 10667, position = 1),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "كريم", position = 2),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "مصطفى", paidMinor = 10667, position = 3),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "حسن", position = 4),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = 1L, name = "عمر", position = 5),
        )
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                com.qirshak.app.ui.screens.EllemmaScreen(
                    sessions = listOf(session),
                    allPeople = people,
                    prefs = UserPreferences(useArabicDigits = false),
                    onSave = { _, _, _, _, _ -> },
                    onDelete = {},
                    onBack = {},
                    initialEditingId = 1L,
                )
            }
        }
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
        FileOutputStream(File(dir, fileName)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderEllemmaDark() = renderEllemma(ThemeMode.DARK, "ellemma-dark.png")

    @Test
    fun renderEllemmaEdit() {
        val people = listOf(
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = -1L, name = "يوسف", position = 0),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = -1L, name = "أحمد", paidMinor = 10667, position = 1),
            com.qirshak.app.data.local.entity.EllemmaPersonEntity(sessionId = -1L, name = "كريم", position = 2),
        )
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.EllemmaScreen(
                    sessions = emptyList(),
                    allPeople = people,
                    prefs = UserPreferences(useArabicDigits = false),
                    onSave = { _, _, _, _, _ -> },
                    onDelete = {},
                    onBack = {},
                    initialEditingId = -1L,
                )
            }
        }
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
        FileOutputStream(File(dir, "ellemma-edit.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderReport() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.MonthlyReportScreen(
                    transactions = txs,
                    categories = cats,
                    budgets = listOf(
                        com.qirshak.app.data.local.entity.BudgetEntity(categoryId = null, monthlyLimit = 700000),
                    ),
                    prefs = UserPreferences(useArabicDigits = false),
                    onBack = {},
                )
            }
        }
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
        FileOutputStream(File(dir, "report-light.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderReportExport() {
        val data = com.qirshak.app.domain.monthlyreport.MonthlyReportCalculator.calculate(
            year = 2026,
            month = 12,
            spends = listOf(
                com.qirshak.app.domain.monthlyreport.DatedSpend(1, 13500),
                com.qirshak.app.domain.monthlyreport.DatedSpend(3, 8000),
                com.qirshak.app.domain.monthlyreport.DatedSpend(5, 4500),
            ),
            categorySpends = listOf(
                com.qirshak.app.domain.monthlyreport.CategorySpend(1, "أكل وشرب", 13500),
                com.qirshak.app.domain.monthlyreport.CategorySpend(3, "فواتير", 8000),
                com.qirshak.app.domain.monthlyreport.CategorySpend(2, "مواصلات", 4500),
            ),
            incomeMinor = 900000,
            budgetLimitMinor = 700000,
            previousMonthSpentMinor = 21000,
            today = java.time.LocalDate.of(2026, 12, 10),
            monthLabel = "ديسمبر 2026",
            monthLabelEn = "December 2026",
        )
        val bitmap = com.qirshak.app.core.util.MonthlyReportRenderer.render(
            data = data,
            useArabicDigits = false,
            isArabic = true,
            categorySpends = listOf(
                com.qirshak.app.domain.monthlyreport.CategorySpend(1, "أكل وشرب", 13500),
                com.qirshak.app.domain.monthlyreport.CategorySpend(3, "فواتير", 8000),
                com.qirshak.app.domain.monthlyreport.CategorySpend(2, "مواصلات", 4500),
            ),
        )
        val dir = File("/tmp/dash")
        dir.mkdirs()
        FileOutputStream(File(dir, "report-export.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun capture(activity: ComponentActivity, fileName: String) {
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
        FileOutputStream(File(dir, fileName)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderPermissions() {
        // The screen resolves its preferences through Koin, so the graph has to exist for the
        // render test to stand on its own instead of relying on another test having started it.
        if (org.koin.core.context.GlobalContext.getOrNull() == null) {
            org.koin.core.context.startKoin {
                org.koin.android.ext.koin.androidContext(
                    androidx.test.core.app.ApplicationProvider.getApplicationContext(),
                )
                modules(com.qirshak.app.di.qirshakModule)
            }
        }
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.PermissionsWelcomeScreen(onDone = {})
            }
        }
        capture(activity, "permissions-light.png")
    }

    @Test
    fun renderReportWithNav() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                androidx.compose.material3.Scaffold(
                    bottomBar = {
                        com.qirshak.app.ui.components.DashNavBar(
                            items = listOf(
                                com.qirshak.app.ui.components.DashNavItem("الرئيسية", Icons.Filled.Home, "nav_home"),
                                com.qirshak.app.ui.components.DashNavItem("الحركات", Icons.AutoMirrored.Filled.ReceiptLong, "nav_expenses"),
                                com.qirshak.app.ui.components.DashNavItem("الميزانية", Icons.Filled.AccountBalanceWallet, "nav_budgets"),
                                com.qirshak.app.ui.components.DashNavItem("التقسيط", Icons.Filled.CalendarMonth, "nav_installments"),
                                com.qirshak.app.ui.components.DashNavItem("المزيد", Icons.Filled.Apps, "nav_more"),
                            ),
                            selectedIndex = 3,
                            onSelect = {},
                        )
                    },
                ) { padding ->
                    androidx.compose.foundation.layout.Box(
                        Modifier.padding(padding),
                    ) {
                        com.qirshak.app.ui.screens.MonthlyReportScreen(
                            transactions = txs,
                            categories = cats,
                            budgets = listOf(
                                com.qirshak.app.data.local.entity.BudgetEntity(categoryId = null, monthlyLimit = 700000),
                            ),
                            prefs = UserPreferences(useArabicDigits = false),
                            onBack = {},
                        )
                    }
                }
            }
        }
        capture(activity, "report-with-nav.png")
    }

    @Test
    fun renderExpenses() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.ExpensesScreen(
                    transactions = txs,
                    categories = cats,
                    accounts = emptyList(),
                    prefs = UserPreferences(useArabicDigits = false),
                    onOpenTransaction = {},
                )
            }
        }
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
        FileOutputStream(File(dir, "expenses-light.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun renderHomeLight() = render(ThemeMode.LIGHT, "home-light.png")

    @Test
    fun renderHomeDark() = render(ThemeMode.DARK, "home-dark.png")

    private fun renderInstallments(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                com.qirshak.app.ui.screens.InstallmentsScreen(
                    installments = listOf(
                        com.qirshak.app.data.local.entity.InstallmentEntity(
                            id = 1, title = "لابتوب", totalAmount = 3_600_000, monthlyAmount = 300_000,
                            startDate = now, dayOfMonth = 5, monthsCount = 12, paidCount = 4, categoryId = 3,
                        ),
                        com.qirshak.app.data.local.entity.InstallmentEntity(
                            id = 2, title = "تليفون", totalAmount = 1_800_000, monthlyAmount = 150_000,
                            startDate = now, dayOfMonth = 20, monthsCount = 12, paidCount = 9, categoryId = 3,
                        ),
                        com.qirshak.app.data.local.entity.InstallmentEntity(
                            id = 3, title = "غسالة", totalAmount = 900_000, monthlyAmount = 75_000,
                            startDate = now, dayOfMonth = 12, monthsCount = 12, paidCount = 0, categoryId = 3,
                        ),
                    ),
                    prefs = UserPreferences(useArabicDigits = false),
                    observePayments = { kotlinx.coroutines.flow.flowOf(emptyList()) },
                    onAddInstallment = { _, _, _, _, _ -> },
                    onMarkPaid = {},
                    onDeleteInstallment = {},
                    onOpenMonthBreakdown = {},
                )
            }
        }
        capture(activity, fileName)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h2600dp-mdpi")
    fun renderHomeFull() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    summary = DashboardSummaryUi(
                        monthExpensesEgpMinor = 482000,
                        monthIncomeEgpMinor = 900000,
                        todayExpensesEgpMinor = 15450,
                        monthlyInstallmentsEgpMinor = 53333,
                        fiscalHeader = "الخميس 10 ديسمبر",
                        recentTransactions = txs,
                    ),
                    categories = cats,
                    accounts = emptyList(),
                    prefs = UserPreferences(useArabicDigits = false),
                    needsReviewCount = 2,
                    forecast = ForecastResult.InsufficientData(3),
                    weeklySummary = WeeklySummaryGenerator.generate(txs, cats),
                    dailyRule = rule,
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
        capture(activity, "home-full.png")
    }

    @Test
    fun renderInstallmentsLight() = renderInstallments(ThemeMode.LIGHT, "installments-light.png")

    @Test
    fun renderInstallmentsDark() = renderInstallments(ThemeMode.DARK, "installments-dark.png")

    @Test
    fun renderHomeWithCommitments() {
        val today = java.time.LocalDate.now()
        val bills = listOf(
            com.qirshak.app.data.local.entity.CreditCardBillEntity(
                id = 1L,
                bankName = "بنك مصر",
                bankId = "BANQUE_MISR",
                totalDueMinor = 850000L,
                minimumDueMinor = 42500L,
                dueDateEpochDay = today.plusDays(5).toEpochDay(),
                cardLast4 = "4321",
                confidence = "CERTAIN",
                score = 14,
                rawBody = "statement is issued",
                status = com.qirshak.app.data.local.entity.CreditCardBillEntity.STATUS_OPEN,
                reminderDaysBefore = 3,
            ),
            com.qirshak.app.data.local.entity.CreditCardBillEntity(
                id = 2L,
                bankName = "CIB",
                bankId = "CIB",
                totalDueMinor = 2331758L,
                minimumDueMinor = 381317L,
                dueDateEpochDay = today.plusDays(12).toEpochDay(),
                cardLast4 = "8016",
                confidence = "NEEDS_CONFIRMATION",
                score = 6,
                rawBody = "possible bill",
                status = com.qirshak.app.data.local.entity.CreditCardBillEntity.STATUS_NEEDS_CONFIRMATION,
                reminderDaysBefore = 3,
            ),
        )
        render(ThemeMode.LIGHT, "home-commitments-light.png", bills)
    }
}
