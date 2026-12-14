package com.qirshak.app.shots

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
    fun render() = ShotSupport.shoot("02-add-expense.png") {
        AddEditTransactionScreen(
            existingTx = null,
            initialAmountMajor = "120",
            initialMerchant = "Abu Tarek",
            categories = ShotSupport.categories,
            accounts = ShotSupport.accounts,
            prefs = ShotSupport.prefs,
            onSuggestCategory = { _, _ -> 1L },
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
        )
    }
}
