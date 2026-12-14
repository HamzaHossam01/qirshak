package com.qirshak.app.core.util

import android.content.Context
import com.qirshak.app.data.local.QirshakDatabase
import java.io.File

/**
 * Moves a database that cannot be opened out of the way instead of deleting it. The old files
 * stay on the device under a timestamped name, so nothing the person entered is destroyed by a
 * recovery.
 */
object Recovery {

    fun startFresh(context: Context) {
        val db = context.getDatabasePath(QirshakDatabase.DB_NAME)
        val stamp = System.currentTimeMillis()
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            runCatching {
                val file = File(db.path + suffix)
                if (file.exists()) file.renameTo(File(db.path + suffix + ".kept-" + stamp))
            }
        }
    }
}
