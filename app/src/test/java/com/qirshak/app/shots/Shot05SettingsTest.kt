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
    fun showUpdaterDownloading() = ShotSupport.shoot("updater-downloading.png", captureDialog = true) {
        com.qirshak.app.ui.update.UpdateNoticeDialog(
            notice = com.qirshak.app.ui.update.UpdateNotice.DOWNLOADING,
            onClose = {},
            onAction = {},
            downloadedBytes = 1_900_000L,
            totalBytes = 10_400_000L,
        )
    }

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h1500dp-mdpi")
    fun showUpdaterDownloadingArabic() = ShotSupport.shoot("ar/updater-downloading.png", captureDialog = true) {
        com.qirshak.app.ui.update.UpdateNoticeDialog(
            notice = com.qirshak.app.ui.update.UpdateNotice.DOWNLOADING,
            onClose = {},
            onAction = {},
            downloadedBytes = 1_900_000L,
            totalBytes = 10_400_000L,
        )
    }

    @Test
    fun showUpdaterPrompt() = ShotSupport.shoot("updater-available.png", captureDialog = true) {
        com.qirshak.app.ui.update.UpdateNoticeDialog(
            com.qirshak.app.ui.update.UpdateNotice.AVAILABLE, onClose = {}, onAction = {},
        )
    }

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h1500dp-mdpi")
    fun showUpdaterInstallerArabic() = ShotSupport.shoot("ar/updater-install.png", captureDialog = true) {
        com.qirshak.app.ui.update.UpdateNoticeDialog(
            com.qirshak.app.ui.update.UpdateNotice.SAVED, onClose = {}, onAction = {},
        )
    }

    @Test
    fun render() = renderScreen("05-settings.png")

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h1500dp-mdpi")
    fun renderArabic() = renderScreen("ar/05-settings.png")

    private fun renderScreen(fileName: String) = ShotSupport.shoot(fileName) {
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
            onSaveOptionalTesseractPath = {},
            onBack = {},
        )
    }
}
