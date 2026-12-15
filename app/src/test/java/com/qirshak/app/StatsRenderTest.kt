package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.StatsScreen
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
class StatsRenderTest {

    private val cats = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#FF8A00"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "directions_car", colorHex = "#1E6BFF"),
        CategoryEntity(id = 3, name = "فواتير", icon = "receipt_long", colorHex = "#8B5CF6"),
        CategoryEntity(id = 4, name = "قهوة", icon = "restaurant", colorHex = "#00A86B"),
    )

    private val accounts = listOf(
        AccountEntity(id = 1, name = "كاش"),
        AccountEntity(id = 2, name = "بنك مصر"),
    )

    private val now = System.currentTimeMillis()

    private val txs = listOf(
        TransactionEntity(id = 1, amount = 12000, categoryId = 1, merchant = "أبو طارق", timestamp = now - 3_600_000L, source = TransactionSource.MANUAL),
        TransactionEntity(id = 2, amount = 4500, categoryId = 2, merchant = "أوبر", timestamp = now - 7_200_000L, source = TransactionSource.SMS),
        TransactionEntity(id = 3, amount = 8000, categoryId = 3, merchant = "فودافون", timestamp = now - 10_800_000L, source = TransactionSource.NOTIFICATION),
        TransactionEntity(id = 4, amount = 1500, categoryId = 4, merchant = "قهوة", timestamp = now - 14_400_000L),
        TransactionEntity(id = 5, amount = 22000, categoryId = 1, merchant = "سوبر ماركت", timestamp = now - 86_400_000L),
        TransactionEntity(id = 6, amount = 6000, categoryId = 2, merchant = "أوبر", timestamp = now - 172_800_000L),
        TransactionEntity(id = 7, amount = 3000, categoryId = 4, merchant = "قهوة", timestamp = now - 259_200_000L),
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                StatsScreen(
                    transactions = txs,
                    categories = cats,
                    accounts = accounts,
                    prefs = UserPreferences(useArabicDigits = false),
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
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test(timeout = 120_000)
    fun renderStatsLight() {
        render(ThemeMode.LIGHT, "stats-light.png")
    }

    @Test(timeout = 120_000)
    fun renderStatsDark() {
        render(ThemeMode.DARK, "stats-dark.png")
    }
}
