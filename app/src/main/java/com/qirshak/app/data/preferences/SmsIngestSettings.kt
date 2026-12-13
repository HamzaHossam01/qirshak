package com.qirshak.app.data.preferences

import android.content.Context

/**
 * The person's own switch for reading bank messages as they arrive. Off until they turn it on,
 * stored on the device only, and checked before any message is touched.
 */
object SmsIngestSettings {

    private const val PREFS = "qirshak_sms_ingest"
    private const val KEY_ENABLED = "enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}
