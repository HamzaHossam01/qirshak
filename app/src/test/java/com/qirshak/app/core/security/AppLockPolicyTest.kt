package com.qirshak.app.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {

    @Test
    fun `screenshot blocking is off unless the person turns it on`() {
        assertFalse(AppLockPolicy.isWindowSecureRequired(biometricLockEnabled = false, flagSecureEnabled = false))
        assertFalse(AppLockPolicy.isWindowSecureRequired(biometricLockEnabled = true, flagSecureEnabled = false))
        assertTrue(AppLockPolicy.isWindowSecureRequired(biometricLockEnabled = false, flagSecureEnabled = true))
        assertTrue(AppLockPolicy.isWindowSecureRequired(biometricLockEnabled = true, flagSecureEnabled = true))
    }
}
