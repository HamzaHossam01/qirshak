package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.GoldHoldingEntity
import com.qirshak.app.data.preferences.GoldHistoryPoint
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.ui.screens.GoldScreen
import com.qirshak.app.ui.theme.QirshakTheme
import com.qirshak.app.ui.viewmodel.GoldScreenUiState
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
class GoldRenderTest {

    private val now = System.currentTimeMillis()

    private val state = GoldScreenUiState(
        basePrice24Egp = 4300.0,
        effective24Egp = 4429.0,
        effective21Egp = 3875.0,
        effective18Egp = 3322.0,
        goldPoundEgp = 35432.0,
        lastFetchedAt = now,
        sourceName = "goldapi.io",
        premiumPercent = 3.0,
        holdings = listOf(
            GoldHoldingEntity(id = 1, karat = 21, grams = 12.5, buyPricePerGram = 3600.0, buyDate = now - 86400000L * 200, note = "سبيكة"),
        ),
        totalHoldingsCostEgp = 45000.0,
        totalHoldingsValueEgp = 48437.5,
        historyPoints = (0..6).map { GoldHistoryPoint(timestamp = now - (6 - it) * 86400000L, price24Egp = 4200.0 + it * 20) },
        useArabicDigits = false,
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                GoldScreen(
                    state = state,
                    isSyncing = false,
                    syncMessage = null,
                    onRefresh = {},
                    onUpdatePremium = {},
                    onSetManual24 = {},
                    onAddHolding = { _, _, _, _ -> },
                    onDeleteHolding = {},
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
    fun renderGoldLight() {
        render(ThemeMode.LIGHT, "gold-light.png")
    }
}
