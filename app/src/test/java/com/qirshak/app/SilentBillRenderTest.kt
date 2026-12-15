package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.platform.LocalContext
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.subscription.SubscriptionTotals
import com.qirshak.app.ui.screens.SilentBillScreen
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

/** رندر لشاشة الفاتورة الصامتة (الاشتراكات) عشان صفحة الموقع. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h844dp-mdpi")
class SilentBillRenderTest {

    private fun epochDay(daysFromToday: Long): Long =
        LocalDate.now().toEpochDay() + daysFromToday

    private val subs = listOf(
        SubscriptionEntity(
            id = 1,
            merchantKey = "netflix",
            displayName = "نتفليكس",
            amount = 16500,
            cadence = "MONTHLY",
            lastChargeDate = epochDay(-12),
            nextExpectedDate = epochDay(18),
            confidence = 0.92,
            status = "CONFIRMED",
            remindDaysBefore = 2,
            note = "",
        ),
        SubscriptionEntity(
            id = 2,
            merchantKey = "spotify",
            displayName = "سبوتيفاي",
            amount = 7900,
            cadence = "MONTHLY",
            lastChargeDate = epochDay(-20),
            nextExpectedDate = epochDay(10),
            confidence = 0.88,
            status = "CONFIRMED",
            remindDaysBefore = 2,
            note = "",
        ),
        SubscriptionEntity(
            id = 3,
            merchantKey = "vodafone",
            displayName = "فودافون كاش باقة",
            amount = 12000,
            cadence = "MONTHLY",
            lastChargeDate = epochDay(-27),
            nextExpectedDate = epochDay(3),
            confidence = 0.71,
            status = "SUGGESTED",
            remindDaysBefore = 2,
            note = "",
        ),
    )

    @Test(timeout = 120_000)
    fun renderSilentBill() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                SilentBillScreen(
                    subscriptions = subs,
                    totals = SubscriptionTotals(
                        monthlyTotalMinor = 36400,
                        annualTotalMinor = 436800,
                        count = subs.size,
                    ),
                    prefs = UserPreferences(useArabicDigits = false),
                    isLoading = false,
                    errorMessage = null,
                    onScan = {},
                    onConfirm = {},
                    onDismiss = {},
                    onDelete = {},
                    onRetry = {},
                    onBack = {},
                )
            }
        }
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
        FileOutputStream(File(dir, "silent-bill-light.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }
}
