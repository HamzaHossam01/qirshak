package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.ui.components.FeatureIntroStore
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.screens.DriveRestoreScreen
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

/** شاشة «استرجاع من نسخ درايف» في الحالتين: من غير كلمة سر، ولما الملف المختار يكون مقفول بيها. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h1500dp-mdpi")
class DriveRestorePasswordPromptRenderTest {

    private fun render(fileName: String, state: DriveBackupsUiState) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        // الشرح الترحيبي بيتشال عشان ما يغطّيش الشاشة.
        FeatureIntroStore.markSeen(context, FeatureIntros.BACKUP_RESTORE)
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            QirshakTheme { Screen(state) }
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
        val dir = File("/tmp/drive-restore")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        controller.pause().stop().destroy()
    }

    @Composable
    private fun Screen(state: DriveBackupsUiState) {
        DriveRestoreScreen(
            state = state,
            onRefresh = {},
            onPick = {},
            onBackupNow = {},
            onPickWithPassword = { _, _ -> },
            onSetDrivePassword = {},
            onPasswordDismissed = {},
            onDismissError = {},
            onBack = {},
        )
    }

    private val items = listOf(
        DriveBackupItemUi(id = "f1", name = "Qirshak-backup-2026-12-16.qirshak", sizeBytes = 812_345L, createdAtMillis = 1_797_000_000_000L),
    )

    @Test
    fun noPassword() = render(
        "restore-no-password.png",
        DriveBackupsUiState(items = items, signedInEmail = "hamza@example.com", passwordSet = false),
    )

    @Test
    fun passwordPromptOpensForALockedCopy() = render(
        "restore-password-prompt.png",
        DriveBackupsUiState(
            items = items,
            signedInEmail = "hamza@example.com",
            passwordSet = true,
            passwordRequiredFor = "f1",
        ),
    )
}
