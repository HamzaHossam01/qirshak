package com.qirshak.app.shots

import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.domain.subscription.SubscriptionTotals
import com.qirshak.app.ui.screens.SilentBillScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Subscriptions ("silent bill") screen, English, 390x844. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w390dp-h844dp-mdpi")
class Shot04SubscriptionsTest {

    @Test
    fun render() = renderScreen("04-subscriptions.png")

    @Test
    @Config(qualifiers = "ar-rEG-ldrtl-w390dp-h844dp-mdpi")
    fun renderArabic() = renderScreen("ar/04-subscriptions.png")

    private fun renderScreen(fileName: String) {
        val arabic = fileName.startsWith("ar/")
        val epochDay = { days: Long -> LocalDate.now().toEpochDay() + days }
        val subs = listOf(
            SubscriptionEntity(
                id = 1,
                merchantKey = "netflix",
                displayName = "Netflix",
                amount = 16500,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-12),
                nextExpectedDate = epochDay(18),
                confidence = 0.92,
                status = "CONFIRMED",
                remindDaysBefore = 2,
                note = "",
            ),
            SubscriptionEntity(
                id = 2,
                merchantKey = "spotify",
                displayName = "Spotify",
                amount = 7900,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-20),
                nextExpectedDate = epochDay(10),
                confidence = 0.88,
                status = "CONFIRMED",
                remindDaysBefore = 2,
                note = "",
            ),
            SubscriptionEntity(
                id = 3,
                merchantKey = "vodafone",
                displayName = if (arabic) "باقة فودافون كاش" else "Vodafone Cash bundle",
                amount = 12000,
                cadence = "MONTHLY",
                lastChargeDate = epochDay(-27),
                nextExpectedDate = epochDay(3),
                confidence = 0.71,
                status = "SUGGESTED",
                remindDaysBefore = 2,
                note = "",
            ),
        )
        ShotSupport.shoot(fileName) {
            SilentBillScreen(
                subscriptions = subs,
                totals = SubscriptionTotals(
                    monthlyTotalMinor = 36400,
                    annualTotalMinor = 436800,
                    count = subs.size,
                ),
                prefs = ShotSupport.prefs,
                isLoading = false,
                errorMessage = null,
                onScan = {},
                onConfirm = {},
                onDismiss = {},
                onDelete = {},
                onRetry = {},
                onBack = {},
            )
        }
    }
}
