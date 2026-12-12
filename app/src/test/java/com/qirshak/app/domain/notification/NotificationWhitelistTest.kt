package com.qirshak.app.domain.notification

import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.domain.parser.SmsParseOutcome
import com.qirshak.app.domain.parser.SmsTransactionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationWhitelistTest {

    private val parser = SmsTransactionParser()

    @Test
    fun `default whitelist holds the verified Egyptian banks and wallets`() {
        val ids = BankAppWhitelist.defaultApps.map { it.id }.toSet()
        assertEquals(18, BankAppWhitelist.defaultApps.size)
        assertTrue(
            ids.containsAll(
                listOf(
                    "nbe", "bm", "cib", "qnb", "alex", "bdc", "aaib", "ca", "adib", "fibe", "enbd",
                    "instapay", "fawry", "ana_vodafone", "phonecash", "etisalat_money", "orange_maxit", "we_pay",
                )
            )
        )
        // Every entry carries a real package name, and they are all distinct.
        assertEquals(BankAppWhitelist.defaultApps.size, BankAppWhitelist.defaultApps.map { it.packageName }.toSet().size)
        BankAppWhitelist.defaultApps.forEach { app ->
            assertTrue(
                "package name looks real: ${app.packageName}",
                NotificationWhitelistFilter.isValidPackageName(app.packageName),
            )
        }
    }

    @Test
    fun `non-whitelisted package is ignored immediately`() {
        val enabled = BankAppWhitelist.defaultPackageSet()
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.whatsapp", enabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.google.android.gm", enabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.instagram.android", enabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess(null, enabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("   ", enabled))
    }

    @Test
    fun `disabled bank package is ignored even though it is in defaults`() {
        val enabledWithoutCib = BankAppWhitelist.defaultPackageSet() - "com.cibeg.ddc1.digitalbanking.live"
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.cibeg.ddc1.digitalbanking.live", enabledWithoutCib))
        assertTrue(NotificationWhitelistFilter.shouldProcess("com.ofss.obdx.and.nbe.com.eg", enabledWithoutCib))
    }

    @Test
    fun `custom added package is accepted when valid and enabled`() {
        assertTrue(NotificationWhitelistFilter.isValidPackageName("com.telda.app"))
        assertFalse(NotificationWhitelistFilter.isValidPackageName("telda"))
        assertFalse(NotificationWhitelistFilter.isValidPackageName("123.invalid"))

        val enabled = BankAppWhitelist.defaultPackageSet() + "com.telda.app"
        assertTrue(NotificationWhitelistFilter.shouldProcess("com.telda.app", enabled))
    }

    @Test
    fun `unified parser handles enabled bank notification and ignores OTP`() {
        val pkg = "com.cibeg.ddc1.digitalbanking.live"
        val enabled = BankAppWhitelist.defaultPackageSet()
        assertTrue(NotificationWhitelistFilter.shouldProcess(pkg, enabled))

        val label = BankAppWhitelist.labelForPackage(pkg)
        val parsed = parser.parse(
            rawBody = "تم خصم ٢٥٠.٥٠ جنيه من بطاقة تنتهي بـ 4321 لدى Carrefour والرصيد المتاح 5000 جنيه",
            sender = label,
            timestampMillis = 1_700_000_000_000L,
        )
        assertTrue(parsed is SmsParseOutcome.Parsed)
        val tx = parsed as SmsParseOutcome.Parsed
        assertEquals(25050L, tx.amountMinor)
        assertEquals("EGP", tx.currency)
        assertEquals(TransactionType.EXPENSE, tx.type)
        assertEquals("4321", tx.cardLast4)

        val otp = parser.parse(
            rawBody = "رمز التحقق OTP الخاص بك هو 849201 لا تشاركه مع أحد",
            sender = label,
            timestampMillis = 1_700_000_000_000L,
        )
        assertEquals(SmsParseOutcome.Ignored(IgnoreReason.OTP), otp)
    }
}
