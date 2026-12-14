package com.qirshak.app.diag

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import com.qirshak.app.core.util.StartupLog

/**
 * Runs before Application.onCreate, before any activity, before Koin: the first place the app
 * gets control at launch. It opens the startup log here, so if the process dies later there is
 * already a trail, and it installs the handler that records the exception that killed it.
 */
class DiagnosticProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        runCatching {
            val ctx = context?.applicationContext ?: return true
            StartupLog.init(ctx)
            StartupLog.installFatalHandler()
            StartupLog.line("provider onCreate reached")
        }.onFailure {
            // Nothing to log to yet; swallow so the provider itself cannot be the crash.
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
