package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.preferences.ThemeMode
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
class InputScreensRenderTest {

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

    private fun render(
        fileName: String,
        mode: ThemeMode = ThemeMode.LIGHT,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { QirshakTheme(themeMode = mode) { content() } }
        capture(activity, fileName)
        controller.pause().stop().destroy()
    }

    @Test(timeout = 120_000)
    fun renderAddEditDark() = render("addedit-dark.png", ThemeMode.DARK) {
        com.qirshak.app.ui.screens.AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "245.50",
            initialMerchant = "سوبر ماركت الأمانة",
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
    fun renderAddEdit() = render("addedit-light.png") {
        com.qirshak.app.ui.screens.AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "245.50",
            initialMerchant = "سوبر ماركت الأمانة",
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
    fun renderSmsPaste() = render("smspaste-light.png") {
        com.qirshak.app.ui.screens.SmsPasteScreen(
            prefs = prefs,
            onOpenNotificationAccess = {},
            onParseAndSave = { _, _, _ -> },
            onOpenTransaction = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun renderReviewInbox() = render("review-inbox-light.png") {
        com.qirshak.app.ui.screens.ReviewInboxScreen(
            transactions = listOf(
                com.qirshak.app.data.local.entity.TransactionEntity(
                    id = 1, amount = 24550, categoryId = 1, merchant = "سوبر ماركت الأمانة",
                    timestamp = System.currentTimeMillis() - 3600000, needsReview = true, confidence = 0.4f,
                    source = com.qirshak.app.data.local.entity.TransactionSource.SMS,
                ),
                com.qirshak.app.data.local.entity.TransactionEntity(
                    id = 2, amount = 8000, categoryId = 2, merchant = "أوبر",
                    timestamp = System.currentTimeMillis() - 7200000, needsReview = true, confidence = 0.5f,
                    source = com.qirshak.app.data.local.entity.TransactionSource.SMS,
                ),
            ),
            categories = cats,
            accounts = accounts,
            prefs = prefs,
            onApprove = {},
            onEdit = {},
            onBack = {},
        )
    }

    @Test(timeout = 120_000)
    fun renderStatementImport() = render("statement-import-light.png") {
        com.qirshak.app.ui.screens.StatementImportScreen(
            state = com.qirshak.app.ui.viewmodel.StatementImportUiState(),
            categories = cats,
            accounts = accounts,
            prefs = prefs,
            onParseText = { _, _ -> },
            onParseFile = { _, _ -> },
            onToggleRow = {},
            onSelectAll = {},
            onSelectNewOnly = {},
            onUpdateCategory = { _, _ -> },
            onSaveSelected = { _, _ -> },
            onClear = {},
            onBack = {},
        )
    }
}
