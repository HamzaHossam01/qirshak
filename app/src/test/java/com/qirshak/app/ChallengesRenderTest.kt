package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.domain.challenge.ChallengeDayStatus
import com.qirshak.app.data.local.entity.ChallengeEntity
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.ChallengesScreen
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
class ChallengesRenderTest {

    private val today = LocalDate.now().toEpochDay()

    private val cats = listOf(
        CategoryEntity(id = 1, name = "أكل وشرب", icon = "restaurant", colorHex = "#FF8A00"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "directions_car", colorHex = "#1E6BFF"),
    )

    private val challenges = listOf(
        ChallengeEntity(
            id = 1L,
            title = "تحدي بلا صرف أسبوع",
            startDate = today - 4,
            endDate = today + 3,
        ),
    )

    private val days = listOf(
        ChallengeDayEntity(id = 1L, challengeId = 1L, date = today - 4, status = ChallengeDayStatus.CLEAN.name),
        ChallengeDayEntity(id = 2L, challengeId = 1L, date = today - 3, status = ChallengeDayStatus.CLEAN.name),
        ChallengeDayEntity(id = 3L, challengeId = 1L, date = today - 2, status = ChallengeDayStatus.SPENT.name, spentAmount = 4500L),
        ChallengeDayEntity(id = 4L, challengeId = 1L, date = today - 1, status = ChallengeDayStatus.CLEAN.name),
    )

    private val achievements = listOf(
        AchievementEntity(id = 1L, key = "streak_3", unlockedAt = System.currentTimeMillis()),
    )

    private fun render(mode: ThemeMode, fileName: String) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = mode) {
                ChallengesScreen(
                    challenges = challenges,
                    allDays = days,
                    achievements = achievements,
                    categories = cats,
                    prefs = UserPreferences(useArabicDigits = false),
                    isLoading = false,
                    errorMessage = null,
                    onRetry = {},
                    onCreateChallenge = { _, _, _, _ -> },
                    onDeleteChallenge = {},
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
    fun renderChallengesLight() {
        render(ThemeMode.LIGHT, "challenges-light.png")
    }
}
