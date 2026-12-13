package com.qirshak.app

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.screens.SmsPasteScreen
import com.qirshak.app.ui.theme.QirshakTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Sharing a bank message to Qirshak is meant to be the only step. The screen has to read and file
 * the message on open, once, without waiting for a tap.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h900dp-mdpi")
class SharedMessageAutoParseTest {

    private val shared = "CIB: تم خصم مبلغ 250.00 جنيه من حسابك المنتهي 1234 لدى CARREFOUR"

    @Test
    fun `a shared message is filed as soon as the screen opens`() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        var calls = 0
        var received = ""
        controller.get().setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                SmsPasteScreen(
                    initialSmsText = shared,
                    autoParse = true,
                    prefs = UserPreferences(),
                    onOpenNotificationAccess = {},
                    onParseAndSave = { raw, _, _ ->
                        calls++
                        received = raw
                    },
                    onOpenTransaction = {},
                    onBack = {},
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, calls)
        assertTrue(received.contains("250"))
    }

    @Test
    fun `nothing is filed when the screen was opened without shared text`() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        var calls = 0
        controller.get().setContent {
            QirshakTheme(themeMode = ThemeMode.LIGHT) {
                SmsPasteScreen(
                    initialSmsText = "",
                    autoParse = true,
                    prefs = UserPreferences(),
                    onOpenNotificationAccess = {},
                    onParseAndSave = { _, _, _ -> calls++ },
                    onOpenTransaction = {},
                    onBack = {},
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, calls)
    }
}
