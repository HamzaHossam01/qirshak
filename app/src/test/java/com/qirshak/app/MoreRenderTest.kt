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
class MoreRenderTest {

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                com.qirshak.app.ui.screens.MoreScreen(
                    needsReviewCount = 3,
                    prefs = com.qirshak.app.data.preferences.UserPreferences(useArabicDigits = false),
                    onOpenGold = {},
                    onOpenSavingsGoals = {},
                    onOpenStats = {},
                    onOpenRules = {},
                    onOpenReview = {},
                    onOpenBackup = {},
                    onOpenPrivacy = {},
                    onOpenNotificationAccess = {},
                    onOpenSettings = {},
                    onOpenAbout = {},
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
        controller.pause().stop().destroy()
    }

    @Test(timeout = 120_000)
    fun renderMoreLight() = render(ThemeMode.LIGHT, "more-light.png")

    @Test(timeout = 120_000)
    fun renderMoreDark() = render(ThemeMode.DARK, "more-dark.png")

    @Test(timeout = 120_000)
    fun renderSettingsLight() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.SettingsScreen(
                    prefs = com.qirshak.app.data.preferences.UserPreferences(useArabicDigits = false),
                    accounts = listOf(
                        com.qirshak.app.data.local.entity.AccountEntity(id = 1, name = "كاش", last4 = null),
                        com.qirshak.app.data.local.entity.AccountEntity(id = 2, name = "فيزا CIB", last4 = "4412"),
                    ),
                    smsPatterns = listOf(
                        com.qirshak.app.data.local.entity.SmsPatternEntity(id = 1, senderId = "CIB", regex = "شراء بمبلغ", fieldsMapping = "{}"),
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
                    onSaveOptionalTesseractPath = {},
                    onBack = {},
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
        FileOutputStream(File(dir, "settings-light.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }
}
