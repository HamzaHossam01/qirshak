package com.qirshak.app.shots

import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.ui.screens.SettingsScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Settings screen, English, 390x1500. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
class Shot05SettingsTest {

    @Test
    fun render() = ShotSupport.shoot("05-settings.png") {
        SettingsScreen(
            prefs = ShotSupport.prefs,
            accounts = ShotSupport.accounts,
            smsPatterns = listOf(
                SmsPatternEntity(id = 1, senderId = "CIB", regex = "Purchase amount", fieldsMapping = "{}"),
            ),
            onSetThemeMode = {},
            onSetAppIcon = {},
            onToggleArabicDigits = {},
            onSetSecondaryCurrency = { _, _ -> },
            onSetFiscalStartDay = {},
            onToggleKeepReceipts = {},
            onToggleDailySummary = {},
            onOpenNotificationAccess = {},
            onUpdateSmsSenders = {},
            onAddAccount = { _, _ -> },
            onToggleSmsPattern = {},
            onSaveOptionalVoskPath = {},
            onSaveOptionalTesseractPath = {},
            onBack = {},
        )
    }
}
