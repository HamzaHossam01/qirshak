package com.qirshak.app.core.util

import android.content.Context
import android.os.Process
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Remembers the last time the app died, so the next open can say what happened instead of
 * closing again with nothing to go on.
 *
 * The report is written to the app's own private storage the moment the process goes down, read
 * on the next start, and deleted as soon as the person dismisses it. Nothing leaves the device.
 */
object CrashGuard {

    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 8_000

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    /** Replaces the default handler, keeps the one that was there, and writes before dying. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = buildString {
                    append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                    append('\n')
                    append("thread: ")
                    append(thread.name)
                    append('\n')
                    append(error.stackTraceToString())
                }
                file(appContext).writeText(text.take(MAX_CHARS))
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
            }
        }
    }

    fun hasReport(context: Context): Boolean =
        file(context).let { it.exists() && it.length() > 0L }

    fun read(context: Context): String =
        runCatching { file(context).readText() }.getOrDefault("")

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
