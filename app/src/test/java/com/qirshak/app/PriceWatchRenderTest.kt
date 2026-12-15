package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.PriceWatchDetailScreen
import com.qirshak.app.ui.screens.PriceWatchListScreen
import com.qirshak.app.ui.theme.QirshakTheme
import kotlinx.coroutines.flow.flowOf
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
class PriceWatchRenderTest {

    private val now = System.currentTimeMillis()

    private val watches = listOf(
        PriceWatchEntity(id = 1, name = "زيت عافية", keywords = "زيت,عافية", unitLabel = "لتر", createdAt = now - 90L * 86400000),
        PriceWatchEntity(id = 2, name = "رز مصري", keywords = "رز,أرز", unitLabel = "كيلو", createdAt = now - 60L * 86400000),
        PriceWatchEntity(id = 3, name = "لبن جهينة", keywords = "لبن,جهينة", unitLabel = "لتر", createdAt = now - 30L * 86400000),
    )

    private val points = listOf(
        PricePointEntity(id = 1, watchId = 1, pricePerUnit = 4200, quantity = 1.0, totalAmount = 4200, date = now - 80L * 86400000),
        PricePointEntity(id = 2, watchId = 1, pricePerUnit = 5100, quantity = 1.0, totalAmount = 5100, date = now - 20L * 86400000),
        PricePointEntity(id = 3, watchId = 2, pricePerUnit = 2800, quantity = 1.0, totalAmount = 2800, date = now - 70L * 86400000),
        PricePointEntity(id = 4, watchId = 2, pricePerUnit = 3400, quantity = 1.0, totalAmount = 3400, date = now - 15L * 86400000),
        PricePointEntity(id = 5, watchId = 3, pricePerUnit = 3500, quantity = 1.0, totalAmount = 3500, date = now - 40L * 86400000),
        PricePointEntity(id = 6, watchId = 3, pricePerUnit = 3300, quantity = 1.0, totalAmount = 3300, date = now - 5L * 86400000),
    )

    private val prefs = UserPreferences(useArabicDigits = false)

    private fun render(mode: ThemeMode, fileName: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) { content() }
        }
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200))
        }
        val view: View = activity.window.decorView
        val metrics = activity.resources.displayMetrics
        val widthSpec = View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200))
        }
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
    fun renderListLight() {
        render(ThemeMode.LIGHT, "pricewatch-light.png") {
            PriceWatchListScreen(
                watches = watches,
                allPoints = points,
                categories = emptyList(),
                prefs = prefs,
                isLoading = false,
                errorMessage = null,
                onRetry = {},
                onCreateWatch = { _, _, _, _ -> },
                onOpenDetail = {},
                onBack = {},
            )
        }
    }

    @Test(timeout = 120_000)
    fun renderListDark() {
        render(ThemeMode.DARK, "pricewatch-dark.png") {
            PriceWatchListScreen(
                watches = watches,
                allPoints = points,
                categories = emptyList(),
                prefs = prefs,
                isLoading = false,
                errorMessage = null,
                onRetry = {},
                onCreateWatch = { _, _, _, _ -> },
                onOpenDetail = {},
                onBack = {},
            )
        }
    }

    @Test(timeout = 120_000)
    fun renderDetailLight() {
        render(ThemeMode.LIGHT, "pricewatch-detail-light.png") {
            PriceWatchDetailScreen(
                watchId = 1,
                watch = watches[0],
                pointsFlow = flowOf(points.filter { it.watchId == 1L }),
                prefs = prefs,
                isLoading = false,
                errorMessage = null,
                onClearError = {},
                onAddManualPoint = { _, _, _, _, _ -> },
                onDeletePoint = {},
                onDeleteWatch = {},
                onPreviewBackfill = { emptyList() },
                onApplyBackfill = { _, _ -> },
                onBack = {},
            )
        }
    }
}
