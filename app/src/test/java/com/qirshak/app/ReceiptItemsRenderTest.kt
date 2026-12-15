package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.domain.receipt.TransactionItemInput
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
@Config(sdk = [34], qualifiers = "ar-rEG-w393dp-h1400dp-mdpi")
class ReceiptItemsRenderTest {

    private val prefs = com.qirshak.app.data.preferences.UserPreferences(useArabicDigits = false)

    private val cats = listOf(
        com.qirshak.app.data.local.entity.CategoryEntity(id = 1, name = "طعام", icon = "restaurant", colorHex = "#F59E0B"),
        com.qirshak.app.data.local.entity.CategoryEntity(id = 2, name = "مواصلات", icon = "directions_car", colorHex = "#3B82F6"),
        com.qirshak.app.data.local.entity.CategoryEntity(id = 3, name = "فواتير", icon = "receipt", colorHex = "#EF4444"),
    )

    private val accounts = listOf(
        com.qirshak.app.data.local.entity.AccountEntity(id = 1, name = "كاش", last4 = null),
        com.qirshak.app.data.local.entity.AccountEntity(id = 2, name = "فيزا CIB", last4 = "4412"),
    )

    private val items = listOf(
        TransactionItemInput(name = "طماطم", quantity = 2.0, lineTotalMinor = 3000),
        TransactionItemInput(name = "لبن جهينة", quantity = 1.0, lineTotalMinor = 1850),
    )

    private fun capture(activity: ComponentActivity, fileName: String) {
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

    private fun render(fileName: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { QirshakTheme(themeMode = ThemeMode.LIGHT) { content() } }
        capture(activity, fileName)
        controller.pause().stop().destroy()
    }

    @Test(timeout = 120_000)
    fun renderReceiptWithItemsMatchingTheTotal() = render("addedit-items-light.png") {
        com.qirshak.app.ui.screens.AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "48.50",
            initialMerchant = "سوبر ماركت الأمانة",
            existingItems = items,
            categories = cats,
            accounts = accounts,
            prefs = prefs,
            onSuggestCategory = { _, _ -> 1L },
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun renderReceiptWithItemsThatDoNotAddUp() = render("addedit-items-diff-light.png") {
        com.qirshak.app.ui.screens.AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "50",
            initialMerchant = "بقالة النور",
            existingItems = items,
            categories = cats,
            accounts = accounts,
            prefs = prefs,
            onSuggestCategory = { _, _ -> 1L },
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
        )
    }
}
