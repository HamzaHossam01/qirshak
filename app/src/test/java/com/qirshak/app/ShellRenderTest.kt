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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.ui.components.DashNavBar
import com.qirshak.app.ui.components.DashNavItem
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

/**
 * رندر على مستوى الـshell: نفس ترتيب MainActivity (Scaffold + الناف بار + زرار الإضافة العائم + الرئيسية)
 * عشان نتأكد إن الزرار مش بيركب فوق أي كلام.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h844dp-mdpi")
class ShellRenderTest {

    private val cats = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#E06D44"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "directions_car", colorHex = "#2E86C1"),
    )

    private val now = System.currentTimeMillis()

    private val txs = listOf(
        TransactionEntity(id = 1, amount = 12000, categoryId = 1, merchant = "أبو طارق", timestamp = now - 3_600_000L),
        TransactionEntity(id = 2, amount = 4500, categoryId = 2, merchant = "أوبر", timestamp = now - 7_200_000L),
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

    private val navItems = listOf(
        DashNavItem(label = "الرئيسية", icon = Icons.Filled.Home, testTag = "tab_home"),
        DashNavItem(label = "المصروفات", icon = Icons.Filled.ReceiptLong, testTag = "tab_expenses"),
        DashNavItem(label = "التقارير", icon = Icons.Filled.Insights, testTag = "tab_stats"),
        DashNavItem(label = "الذهب", icon = Icons.Filled.Savings, testTag = "tab_gold"),
        DashNavItem(label = "المزيد", icon = Icons.Filled.Apps, testTag = "tab_more"),
    )

    @Test
    fun renderShellHomeDark() = renderShell(ThemeMode.DARK, "shell-home-dark.png")

    @Test
    fun renderShellHomeLight() = renderShell(ThemeMode.LIGHT, "shell-home-light.png")

    private fun renderShell(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                Scaffold(
                    bottomBar = {
                        DashNavBar(
                            items = navItems,
                            selectedIndex = 0,
                            onSelect = {},
                            action = {
                                androidx.compose.material3.Surface(
                                    onClick = {},
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    color = com.qirshak.app.ui.theme.LocalDashColors.current.accent,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("main_add_fab"),
                                ) {
                                    androidx.compose.foundation.layout.Box(
                                        contentAlignment = androidx.compose.ui.Alignment.Center,
                                    ) {
                                        androidx.compose.material3.Text("+", color = androidx.compose.ui.graphics.Color(0xFF0D1311))
                                    }
                                }
                            },
                        )
                    },
                ) { padding ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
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
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }
}
