package com.qirshak.app.shots

import com.qirshak.app.ui.screens.StatsScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Statistics screen, English, 390x1500. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
class Shot03StatsTest {

    @Test
    fun render() = renderScreen("03-statistics.png")

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h1500dp-mdpi")
    fun renderArabic() = renderScreen("ar/03-statistics.png")

    private fun renderScreen(fileName: String) = ShotSupport.shoot(fileName) {
        StatsScreen(
            transactions = ShotSupport.txs,
            categories = ShotSupport.categories,
            accounts = ShotSupport.accounts,
            prefs = ShotSupport.prefs,
            onBack = {},
        )
    }
}
