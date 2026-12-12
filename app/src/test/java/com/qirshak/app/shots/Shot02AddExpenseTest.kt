package com.qirshak.app.shots

import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.ui.screens.AddEditTransactionScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Add-expense screen, English, 390x1500. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h1500dp-mdpi")
class Shot02AddExpenseTest {

    @Test
    fun render() = renderScreen("02-add-expense.png")

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h1500dp-mdpi")
    fun renderArabic() = renderScreen("ar/02-add-expense.png")

    private fun renderScreen(fileName: String) = ShotSupport.shoot(fileName) {
        val arabic = fileName.startsWith("ar/")
        AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "120",
            initialMerchant = if (arabic) "أبو طارق" else "Abu Tarek",
            categories = if (arabic) {
                DefaultSeedData.defaultCategories.filter { it.id in listOf(1L, 3L, 5L) } +
                    ShotSupport.categories.last().copy(id = 100L, name = "قهوة")
            } else ShotSupport.categories,
            accounts = ShotSupport.accounts,
            prefs = ShotSupport.prefs,
            onSuggestCategory = { _, _ -> 1L },
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
        )
    }
}
