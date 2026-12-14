package com.qirshak.app.core.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.qirshak.app.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A plain-text trail of the launch, written before anything else in the app runs.
 *
 * Every line is appended and flushed immediately, so a process that is killed without warning
 * still leaves the last thing it reached. Two copies are kept: the app-specific external folder
 * (/Android/data/com.qirshak.app/files/startup.log) and, where the system allows it without any
 * permission, a copy in the public Downloads folder that any file manager can open.
 */
object StartupLog {

    private const val FILE_NAME = "startup.log"
    private const val PUBLIC_NAME = "qirshak-startup.log"
    private const val MAX_LINES = 400

    private val lock = Any()
    private val lines = ArrayDeque<String>()
    private var logFile: File? = null
    private var publicUri: Uri? = null

    fun init(context: Context) {
        synchronized(lock) {
            if (logFile != null) return
            val ctx = context.applicationContext
            val dir = runCatching { ctx.getExternalFilesDir(null) }.getOrNull() ?: ctx.filesDir
            val file = File(dir, FILE_NAME)
            runCatching { if (file.length() > 64_000L) file.delete() }
            logFile = file
            // Lines written before the file existed (attachBaseContext runs first) go in now.
            runCatching { if (lines.isNotEmpty()) file.appendText(lines.joinToString("\n", postfix = "\n")) }
            write("== qirshak startup log ==")
            write("versionCode=" + BuildConfig.VERSION_CODE + " versionName=" + BuildConfig.VERSION_NAME)
            write("device=" + Build.MANUFACTURER + " " + Build.MODEL + " sdk=" + Build.VERSION.SDK_INT)
            write("log file=" + file.absolutePath)
            mirrorToPublicDownloads(ctx)
        }
    }

    fun line(text: String) {
        synchronized(lock) { write(text) }
    }

    fun throwable(tag: String, error: Throwable) {
        synchronized(lock) {
            write("$tag THREW " + error.javaClass.name + ": " + error.message)
            error.stackTraceToString().lineSequence().take(40).forEach { write("    at $it") }
        }
    }

    fun tail(maxLines: Int = 24): String {
        synchronized(lock) {
            return lines.toList().takeLast(maxLines).joinToString("\n")
        }
    }

    fun filePath(): String = logFile?.absolutePath ?: "(not initialised)"

    fun publicPath(): String = if (publicUri != null) {
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath + "/" + PUBLIC_NAME
    } else {
        "(unavailable)"
    }

    /** Catches anything that kills the process after this point and records it before dying. */
    fun installFatalHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                synchronized(lock) {
                    write("FATAL on thread " + thread.name)
                    write(error.javaClass.name + ": " + error.message)
                    error.stackTraceToString().lineSequence().take(60).forEach { write("    at $it") }
                }
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(text: String) {
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val entry = "$stamp $text"
        lines.addLast(entry)
        while (lines.size > MAX_LINES) lines.removeFirst()
        runCatching {
            logFile?.appendText(entry + "\n")
        }
        runCatching {
            val uri = publicUri ?: return@runCatching
            val ctx = publicContext ?: return@runCatching
            ctx.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(lines.joinToString("\n").toByteArray())
                out.flush()
            }
        }
    }

    private var publicContext: Context? = null

    private fun mirrorToPublicDownloads(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val resolver = context.contentResolver
            val existing = resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads._ID),
                MediaStore.Downloads.DISPLAY_NAME + "=?",
                arrayOf(PUBLIC_NAME),
                null,
            )?.use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
            val uri = if (existing != null) {
                Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, existing.toString())
            } else {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, PUBLIC_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }
            if (uri != null) {
                publicContext = context
                publicUri = uri
                write("public copy=" + publicPath())
            }
        }
    }
}
