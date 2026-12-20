package com.qirshak.app.domain.notification

import android.content.Context
import com.qirshak.app.core.util.NumberFormatter
import org.json.JSONArray
import org.json.JSONObject

/**
 * The gate every notification passes through before it can become a transaction.
 *
 * A bank app does not post one notification once: it posts it, updates it, and posts the same
 * text again when it wakes up or when the listener reconnects. Each of those deliveries used to
 * be read as a fresh expense and posted back to the person as a second notification. The
 * fingerprint below (package + title + text + the notification's own post time) makes a repeat
 * delivery of the same notification a no-op, and the short log keeps the notifications that were
 * dropped, with the reason, so nothing is lost silently.
 *
 * Nothing here reads a notification: the listener hands over the text it already extracted.
 */
object NotificationIngestGuard {

    private const val PREFS = "qirshak_notification_ingest"
    private const val KEY_SEEN = "seen"
    private const val KEY_LOG = "log"

    /** A delivered notification is remembered for a day; the same one never counts twice. */
    private const val SEEN_RETENTION_MILLIS = 24L * 60L * 60L * 1000L
    private const val SEEN_MAX_ENTRIES = 500

    /** The in-app log of notifications that were dropped, newest first. */
    const val LOG_MAX_ENTRIES = 60
    const val LOG_PREVIEW_CHARS = 160

    data class DroppedEntry(
        val at: Long,
        val packageName: String,
        val reason: String,
        val preview: String,
    )

    /** Package + title + text + the notification's own post time: one delivery, one fingerprint. */
    fun fingerprint(packageName: String, title: String, body: String, postTimeMillis: Long): String {
        val canonical = listOf(
            packageName.trim().lowercase(),
            title.trim(),
            body.trim().replace(Regex("\\s+"), " "),
            postTimeMillis.toString(),
        ).joinToString("|")
        return NumberFormatter.sha256(canonical)
    }

    /**
     * True when this exact notification was already handled. Records it otherwise, so the second
     * delivery is dropped before any parsing happens and no second notification is posted.
     */
    @Synchronized
    fun seenOrRecord(context: Context, fingerprint: String, now: Long = System.currentTimeMillis()): Boolean {
        if (fingerprint.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = readMap(prefs.getString(KEY_SEEN, null))
        val already = seen[fingerprint]?.let { it >= now - SEEN_RETENTION_MILLIS } == true
        if (already) return true
        seen[fingerprint] = now
        val pruned = seen.entries
            .filter { it.value >= now - SEEN_RETENTION_MILLIS }
            .sortedByDescending { it.value }
            .take(SEEN_MAX_ENTRIES)
        val json = JSONObject()
        pruned.forEach { (key, at) -> runCatching { json.put(key, at) } }
        prefs.edit().putString(KEY_SEEN, json.toString()).apply()
        return false
    }

    /**
     * A notification that did not become a transaction. Kept locally, with the reason, instead of
     * being guessed into an expense. Never leaves the device and is never shown as a notification.
     */
    @Synchronized
    fun recordDropped(
        context: Context,
        packageName: String,
        reason: String,
        text: String,
        now: Long = System.currentTimeMillis(),
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = readArray(prefs.getString(KEY_LOG, null))
        val entry = JSONObject()
            .put("at", now)
            .put("pkg", packageName)
            .put("reason", reason)
            .put("text", text.trim().take(LOG_PREVIEW_CHARS))
        val next = JSONArray()
        next.put(entry)
        for (i in 0 until minOf(current.length(), LOG_MAX_ENTRIES - 1)) {
            next.put(current.opt(i))
        }
        prefs.edit().putString(KEY_LOG, next.toString()).apply()
    }

    fun droppedLog(context: Context): List<DroppedEntry> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = readArray(prefs.getString(KEY_LOG, null))
        val out = ArrayList<DroppedEntry>(raw.length())
        for (i in 0 until raw.length()) {
            val item = raw.optJSONObject(i) ?: continue
            out += DroppedEntry(
                at = item.optLong("at", 0L),
                packageName = item.optString("pkg", ""),
                reason = item.optString("reason", ""),
                preview = item.optString("text", ""),
            )
        }
        return out
    }

    @Synchronized
    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun readMap(raw: String?): MutableMap<String, Long> {
        if (raw.isNullOrBlank()) return mutableMapOf()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return mutableMapOf()
        val out = mutableMapOf<String, Long>()
        json.keys().forEach { key -> out[key] = json.optLong(key, 0L) }
        return out
    }

    private fun readArray(raw: String?): JSONArray =
        if (raw.isNullOrBlank()) JSONArray() else runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
}
