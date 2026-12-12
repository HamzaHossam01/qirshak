package com.qirshak.app.domain.notification

import android.content.Context
import org.json.JSONObject

/**
 * Package names that posted a notification recently, kept for seven days.
 *
 * Only the package name and the time are stored, never any notification text, and only
 * to let a person pick their bank from a list instead of typing a package name.
 */
object RecentNotificationApps {

    private const val PREFS = "qirshak_recent_notification_apps"
    private const val KEY = "apps"
    private const val MAX_ENTRIES = 120
    const val RETENTION_DAYS = 7L
    private const val RETENTION_MILLIS = RETENTION_DAYS * 24L * 60L * 60L * 1000L

    @Synchronized
    fun record(context: Context, packageName: String, now: Long = System.currentTimeMillis()) {
        if (packageName.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = read(prefs)
        current[packageName] = now
        val pruned = current.entries
            .filter { it.value >= now - RETENTION_MILLIS }
            .sortedByDescending { it.value }
            .take(MAX_ENTRIES)
        val json = JSONObject()
        pruned.forEach { (pkg, at) -> runCatching { json.put(pkg, at) } }
        prefs.edit().putString(KEY, json.toString()).apply()
    }

    @Synchronized
    fun recent(context: Context, now: Long = System.currentTimeMillis()): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return read(prefs).entries
            .filter { it.value >= now - RETENTION_MILLIS }
            .sortedByDescending { it.value }
            .map { it.key }
    }

    private fun read(prefs: android.content.SharedPreferences): MutableMap<String, Long> {
        val raw = prefs.getString(KEY, null) ?: return mutableMapOf()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return mutableMapOf()
        val out = mutableMapOf<String, Long>()
        json.keys().forEach { key ->
            out[key] = json.optLong(key, 0L)
        }
        return out
    }
}
