package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.DebtsScreen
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
class DebtsRenderTest {

    private val debts = listOf(
        DebtEntity(
            id = 1L,
            personName = "يوسف عبد الرحمن",
            phone = "00000000000",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 150000L,
            dueDate = LocalDate.now().plusDays(9).toEpochDay(),
            note = "نص قرض العربية",
        ),
        DebtEntity(
            id = 2L,
            personName = "أحمد سمير",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 40000L,
            dueDate = LocalDate.now().minusDays(3).toEpochDay(),
        ),
        DebtEntity(
            id = 3L,
            personName = "كريم مصطفى",
            direction = DebtDirection.I_OWE_THEM.name,
            amount = 90000L,
            note = "شقة الإيجار",
        ),
    )

    private val payments = listOf(
        DebtPaymentEntity(id = 1L, debtId = 1L, amount = 50000L, date = System.currentTimeMillis() - 5L * 86_400_000L, note = "دفعة أولى"),
        DebtPaymentEntity(id = 2L, debtId = 1L, amount = 25000L, date = System.currentTimeMillis() - 2L * 86_400_000L),
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                DebtsScreen(
                    debts = debts,
                    allPayments = payments,
                    prefs = UserPreferences(useArabicDigits = false),
                    isLoading = false,
                    errorMessage = null,
                    onRetry = {},
                    onCreateDebt = { _, _, _, _, _, _, _ -> },
                    onRecordPayment = { _, _, _, _, _ -> },
                    onDeletePayment = {},
                    onToggleSettled = { _, _ -> },
                    onDeleteDebt = {},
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
    fun renderDebtsLight() {
        render(ThemeMode.LIGHT, "debts-light.png")
    }
}
