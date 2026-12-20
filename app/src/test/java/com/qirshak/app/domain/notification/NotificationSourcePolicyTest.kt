package com.qirshak.app.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The listener reads a notification only when it comes from a bank or wallet app that the person
 * switched on. The operating system and apps that never send a bank transaction can never be part
 * of that list, even if one was added before this rule existed.
 */
class NotificationSourcePolicyTest {

    private val defaults = BankAppWhitelist.defaultPackageSet()

    @Test
    fun `the operating system is blocked even when it is in the enabled list`() {
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("android"))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("com.android.systemui"))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("com.android.settings"))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("com.google.android.gms"))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("com.google.android.packageinstaller"))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("com.samsung.android.app.settings"))

        val everythingEnabled = defaults + setOf("android", "com.android.systemui")
        assertFalse(NotificationWhitelistFilter.shouldProcess("android", everythingEnabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.android.systemui", everythingEnabled))
    }

    @Test
    fun `messaging and social apps are blocked even when they are in the enabled list`() {
        val everythingEnabled = defaults + setOf("com.whatsapp", "com.instagram.android", "com.google.android.gm")
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.whatsapp", everythingEnabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.instagram.android", everythingEnabled))
        assertFalse(NotificationWhitelistFilter.shouldProcess("com.google.android.gm", everythingEnabled))
        assertTrue(NotificationWhitelistFilter.isBlockedPackage("org.telegram.messenger"))
    }

    @Test
    fun `every verified bank and wallet is still allowed`() {
        BankAppWhitelist.defaultApps.forEach { app ->
            assertFalse("blocked by mistake: ${app.packageName}", NotificationWhitelistFilter.isBlockedPackage(app.packageName))
            assertTrue(NotificationWhitelistFilter.shouldProcess(app.packageName, defaults))
        }
    }

    @Test
    fun `a stored list is cleaned of blocked packages`() {
        val stored = defaults + setOf("android", "com.android.systemui", "com.whatsapp")
        val clean = NotificationWhitelistFilter.sanitize(stored)
        assertEquals(defaults, clean)
        assertFalse(clean.contains("com.android.systemui"))
    }

    @Test
    fun `a real bank that is not in the default list can still be added`() {
        val enabled = defaults + "com.telda.app"
        assertFalse(NotificationWhitelistFilter.isBlockedPackage("com.telda.app"))
        assertTrue(NotificationWhitelistFilter.shouldProcess("com.telda.app", enabled))
    }
}
