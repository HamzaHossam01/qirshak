package com.qirshak.app.shots

import com.qirshak.app.data.local.DefaultSeedData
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
        val customCoffee = ShotSupport.categories.last().copy(
            id = 100L, name = if (fileName.startsWith("ar/")) "قهوة" else "Coffee",
        )
        val categoryIds = mapOf(1L to 1L, 2L to 3L, 3L to 5L, 4L to customCoffee.id)
        StatsScreen(
            transactions = ShotSupport.txs.map { it.copy(categoryId = categoryIds.getValue(it.categoryId)) },
            categories = DefaultSeedData.defaultCategories.filter { it.id in listOf(1L, 3L, 5L) } + customCoffee,
            accounts = ShotSupport.accounts,
            prefs = ShotSupport.prefs,
            onBack = {},
        )
    }
}
