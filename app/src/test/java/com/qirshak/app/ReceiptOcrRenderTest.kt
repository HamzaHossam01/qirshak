package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.domain.parser.ReceiptParseResult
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
@Config(sdk = [34], qualifiers = "ar-rEG-w393dp-h1200dp-mdpi")
class ReceiptOcrRenderTest {

    private val prefs = com.qirshak.app.data.preferences.UserPreferences(useArabicDigits = false)

    private val cats = listOf(
        com.qirshak.app.data.local.entity.CategoryEntity(id = 1, name = "طعام", icon = "restaurant", colorHex = "#F59E0B"),
    )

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
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test(timeout = 120_000)
    fun renderReceiptScreen() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                com.qirshak.app.ui.screens.ReceiptOcrScreen(
                    prefs = prefs,
                    categories = cats,
                    onParseOcrText = { ReceiptParseResult(null, "", null, 1L, 0f, "") },
                    onProceedToConfirm = { _, _ -> },
                    onBack = {},
                )
            }
        }
        capture(activity, "receipt-tesseract-light.png")
        controller.pause().stop().destroy()
    }
}
