package com.qirshak.app.core.util

import android.content.Context

/**
 * الحراس اللي بيمنعوا شاشات الترحيب تظهر تاني.
 *
 * كلهم متحفظين على الجهاز، مش في الذاكرة، عشان ما يظهروش كل فتحة.
 */
object OnboardingGuards {

    private const val PREFS = "qirshak_onboarding"
    private const val KEY_PERMISSIONS_INTRO = "qirshak_permissions_intro_done"

    fun permissionsIntroDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PERMISSIONS_INTRO, false)

    fun markPermissionsIntroDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_PERMISSIONS_INTRO, true).apply()
    }
}
