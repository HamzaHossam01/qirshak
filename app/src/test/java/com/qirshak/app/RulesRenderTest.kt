package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.RulesScreen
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
@Config(sdk = [34], qualifiers = "ar-rEG-w393dp-h1500dp-mdpi")
class RulesRenderTest {

    private val cats = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#FF8A00"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "directions_car", colorHex = "#1E6BFF"),
    )

    private val rules = listOf(
        MerchantRuleEntity(id = 1, pattern = "أوبر", categoryId = 2, source = RuleSource.USER),
        MerchantRuleEntity(id = 2, pattern = "طلبات", categoryId = 1, source = RuleSource.LEARNED, hits = 12),
        MerchantRuleEntity(id = 3, pattern = "^فودافون.*", categoryId = 2, source = RuleSource.LEARNED, hits = 4, isRegex = true),
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                RulesScreen(
                    rules = rules,
                    categories = cats,
                    prefs = UserPreferences(useArabicDigits = false),
                    onSaveRule = { _, _, _ -> },
                    onDeleteRule = {},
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
    fun renderRulesLight() {
        render(ThemeMode.LIGHT, "rules-light.png")
    }
}
