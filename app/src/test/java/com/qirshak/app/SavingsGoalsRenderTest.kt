package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.SavingsGoalsScreen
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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w393dp-h1500dp-mdpi")
class SavingsGoalsRenderTest {

    private val goals = listOf(
        SavingsGoalEntity(
            id = 1L,
            title = "لابتوب جديد",
            targetAmountMinor = 3000000L,
            savedAmountMinor = 1250000L,
            deadlineMillis = LocalDate.now().plusDays(120).atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli(),
            monthlyContributionMinor = 300000L,
            isPrimary = true,
        ),
        SavingsGoalEntity(
            id = 2L,
            title = "طوارئ",
            targetAmountMinor = 2000000L,
            savedAmountMinor = 400000L,
            monthlyContributionMinor = 200000L,
        ),
        SavingsGoalEntity(
            id = 3L,
            title = "سفر أسوان",
            targetAmountMinor = 800000L,
            savedAmountMinor = 800000L,
        ),
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                SavingsGoalsScreen(
                    goals = goals,
                    prefs = UserPreferences(useArabicDigits = false),
                    onAddGoal = { _, _, _, _, _, _ -> },
                    onContribute = { _, _ -> },
                    onDeleteGoal = {},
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
    fun renderSavingsLight() {
        render(ThemeMode.LIGHT, "savings-light.png")
    }
}
