package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.OnboardingRestoreScreen
import com.qirshak.app.ui.theme.QirshakTheme
import com.qirshak.app.ui.viewmodel.DriveBackupItemUi
import com.qirshak.app.ui.viewmodel.DriveBackupsUiState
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
@Config(sdk = [34], qualifiers = "ar-rEG-w480dp-h2600dp-mdpi")
class OnboardingDriveRenderTest {

    private fun render(
        fileName: String,
        prefs: UserPreferences,
        drive: DriveBackupsUiState,
        lang: String = "ar",
    ) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                OnboardingRestoreScreen(
                    prefs = prefs,
                    backupPreview = null,
                    isBackupBusy = false,
                    backupError = null,
                    onStartFresh = {},
                    onPreviewBackup = { _, _ -> },
                    onConfirmRestoreBackup = {},
                    onDismissBackupPreview = {},
                    onDismissBackupError = {},
                    driveBackups = drive,
                    onLoadDriveBackups = {},
                    onRestoreDriveBackup = { _, _ -> },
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
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun renderFirstRunDriveStep() {
        render(
            fileName = "onb-drive-step.png",
            prefs = UserPreferences(
                driveBackupMode = "password",
                driveBackupEnabled = false,
                driveBackupEmail = "hamza.hossam.2008@gmail.com",
            ),
            drive = DriveBackupsUiState(signedInEmail = "hamza.hossam.2008@gmail.com"),
        )
    }

    @Test
    fun renderFirstRunDriveOffer() {
        render(
            fileName = "onb-drive-offer.png",
            prefs = UserPreferences(
                driveBackupMode = "password",
                driveBackupEnabled = false,
                driveBackupEmail = "hamza.hossam.2008@gmail.com",
            ),
            drive = DriveBackupsUiState(
                signedInEmail = "hamza.hossam.2008@gmail.com",
                items = listOf(
                    DriveBackupItemUi(
                        id = "drive-file-id",
                        name = "Qirshak-2026-12-14.qirshak",
                        sizeBytes = 812_345L,
                        createdAtMillis = System.currentTimeMillis() - 86_400_000L,
                    ),
                ),
            ),
        )
    }
}
