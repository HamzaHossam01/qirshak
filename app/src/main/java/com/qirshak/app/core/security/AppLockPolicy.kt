// /app/src/main/java/com/example/core/security/AppLockPolicy.kt
package com.qirshak.app.core.security

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager

enum class DeviceLockCapability {
    BIOMETRIC_OR_CREDENTIAL,
    DEVICE_CREDENTIAL_FALLBACK,
    NO_DEVICE_LOCK,
}

object AppLockPolicy {

    const val BACKGROUND_LOCK_TIMEOUT_MS: Long = 30_000L

    fun shouldLockAfterBackground(
        lastBackgroundElapsedMs: Long,
        nowElapsedMs: Long,
        biometricLockEnabled: Boolean,
    ): Boolean {
        if (!biometricLockEnabled) return false
        if (lastBackgroundElapsedMs <= 0L) return false
        return (nowElapsedMs - lastBackgroundElapsedMs) >= BACKGROUND_LOCK_TIMEOUT_MS
    }

    fun resolveDeviceLockCapability(
        biometricStatus: Int,
        isDeviceSecure: Boolean,
    ): DeviceLockCapability = when {
        !isDeviceSecure -> DeviceLockCapability.NO_DEVICE_LOCK
        biometricStatus == BiometricManager.BIOMETRIC_SUCCESS -> DeviceLockCapability.BIOMETRIC_OR_CREDENTIAL
        else -> DeviceLockCapability.DEVICE_CREDENTIAL_FALLBACK
    }

    fun resolveFromContext(context: Context): DeviceLockCapability {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val biometricStatus = runCatching {
            BiometricManager.from(context).canAuthenticate(authenticators)
        }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE)

        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = runCatching { keyguard?.isDeviceSecure == true }.getOrDefault(false)

        return resolveDeviceLockCapability(
            biometricStatus = biometricStatus,
            isDeviceSecure = isDeviceSecure,
        )
    }

    /**
     * منع تصوير الشاشات قرار المستخدم: بيشتغل بس لما هو يشغّله من الإعدادات،
     * ومش بيتفرض لمجرد إنه شغّل قفل البصمة.
     */
    fun isWindowSecureRequired(
        biometricLockEnabled: Boolean,
        flagSecureEnabled: Boolean,
    ): Boolean = flagSecureEnabled
}
