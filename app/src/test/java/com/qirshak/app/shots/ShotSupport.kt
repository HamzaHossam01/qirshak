package com.qirshak.app.shots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.dailyrule.DailyRuleStatus
import com.qirshak.app.ui.components.DashNavItem
import com.qirshak.app.ui.theme.QirshakTheme
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream

/**
 * Shared fixtures for the English site screenshots.
 *
 * Every screen lives in its own test class so a slow render can be isolated in CI.
 * Images land in app/build/en-shots, which the workflow uploads as an artifact.
 */
object ShotSupport {

    val categories = listOf(
        CategoryEntity(id = 1, name = "Food & Drink", icon = "restaurant", colorHex = "#E06D44", isDefault = false),
        CategoryEntity(id = 2, name = "Transport", icon = "directions_car", colorHex = "#2E86C1", isDefault = false),
        CategoryEntity(id = 3, name = "Bills", icon = "receipt", colorHex = "#7D5BA6", isDefault = false),
        CategoryEntity(id = 4, name = "Coffee", icon = "coffee", colorHex = "#C98B3C", isDefault = false),
    )

    val accounts = listOf(
        AccountEntity(id = 1, name = "Cash"),
        AccountEntity(id = 2, name = "CIB Visa", last4 = "4412"),
    )

    val prefs = UserPreferences(useArabicDigits = false)

    private val now = System.currentTimeMillis()

    val txs = listOf(
        TransactionEntity(id = 1, amount = 12000, categoryId = 1, merchant = "Abu Tarek", timestamp = now - 3_600_000L),
        TransactionEntity(id = 2, amount = 4500, categoryId = 2, merchant = "Uber", timestamp = now - 7_200_000L),
        TransactionEntity(id = 3, amount = 8000, categoryId = 3, merchant = "Vodafone", timestamp = now - 10_800_000L),
        TransactionEntity(id = 4, amount = 1500, categoryId = 4, merchant = "Coffee", timestamp = now - 14_400_000L),
        TransactionEntity(id = 5, amount = 22000, categoryId = 1, merchant = "Supermarket", timestamp = now - 86_400_000L),
        TransactionEntity(id = 6, amount = 6000, categoryId = 2, merchant = "Uber", timestamp = now - 172_800_000L),
    )

    val dailyRule = DailyRuleResult(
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

    val navItems = listOf(
        DashNavItem(label = "Home", icon = Icons.Outlined.Home, testTag = "nav_home"),
        DashNavItem(label = "Expenses", icon = Icons.AutoMirrored.Outlined.ReceiptLong, testTag = "nav_expenses"),
        DashNavItem(label = "Budgets", icon = Icons.Outlined.AccountBalanceWallet, testTag = "nav_budgets"),
        DashNavItem(label = "Installments", icon = Icons.Outlined.CalendarMonth, testTag = "nav_installments"),
        DashNavItem(label = "More", icon = Icons.Outlined.Apps, testTag = "nav_more"),
    )

    private fun viewLayoutDirection(activity: ComponentActivity) {
        activity.window.decorView.layoutDirection = activity.resources.configuration.layoutDirection
    }

    fun shoot(fileName: String, captureDialog: Boolean = false, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        viewLayoutDirection(activity)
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
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        if (captureDialog) {
            val dialog = requireNotNull(ShadowDialog.getLatestDialog()) { "The Compose dialog did not open" }
            val panel = requireNotNull(dialog.window).decorView
            panel.measure(
                View.MeasureSpec.makeMeasureSpec((metrics.widthPixels * 0.88f).toInt(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.AT_MOST),
            )
            val w = panel.measuredWidth
            val h = panel.measuredHeight
            check(w > 0 && h > 0)
            panel.layout(0, 0, w, h)
            shadowOf(Looper.getMainLooper()).idle()
            canvas.drawColor(0x66000000)
            canvas.save()
            canvas.translate((metrics.widthPixels - w) / 2f, (metrics.heightPixels - h) / 2f)
            panel.draw(canvas)
            canvas.restore()
        }
        val dir = File("build/en-shots")
        val target = File(dir, fileName)
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }
}
