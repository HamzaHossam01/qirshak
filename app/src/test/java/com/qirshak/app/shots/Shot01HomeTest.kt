package com.qirshak.app.shots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.ui.components.DashNavBar
import com.qirshak.app.ui.screens.HomeScreen
import com.qirshak.app.ui.viewmodel.DashboardSummaryUi
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Home screen, English, 390x2600 (the hero image and the first gallery shot). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h2600dp-mdpi")
class Shot01HomeTest {

    @Test
    fun render() = renderScreen("01-home.png")

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h2600dp-mdpi")
    fun renderArabic() = renderScreen("ar/01-home.png")

    private fun renderScreen(fileName: String) = ShotSupport.shoot(fileName) {
        val rtl = fileName.startsWith("ar/")
        val navItems = if (rtl) ShotSupport.navItems.zip(listOf("الرئيسية", "المصاريف", "الميزانيات", "الأقساط", "المزيد")) { item, label -> item.copy(label = label) } else ShotSupport.navItems
        Scaffold(
            bottomBar = { DashNavBar(items = navItems, selectedIndex = 0, onSelect = {}) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                HomeScreen(
                    summary = DashboardSummaryUi(
                        monthExpensesEgpMinor = 482000,
                        monthIncomeEgpMinor = 900000,
                        todayExpensesEgpMinor = 15450,
                        monthlyInstallmentsEgpMinor = 53333,
                        fiscalHeader = "",
                        recentTransactions = ShotSupport.txs,
                    ),
                    categories = ShotSupport.categories,
                    accounts = ShotSupport.accounts,
                    prefs = ShotSupport.prefs,
                    needsReviewCount = 2,
                    forecast = ForecastResult.InsufficientData(3),
                    weeklySummary = WeeklySummaryGenerator.generate(
                        ShotSupport.txs,
                        ShotSupport.categories,
                    ),
                    dailyRule = ShotSupport.dailyRule,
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
