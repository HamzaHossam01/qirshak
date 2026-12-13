package com.qirshak.app.core.util

import android.content.Context
import com.qirshak.app.data.local.DatabaseEncryption
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.worker.DriveBackupWorker
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * Everything the app used to do in Application.onCreate, moved here so that it runs after the
 * first frame and every step is guarded: a failure here can slow the app down or skip a job, but
 * it can no longer stop the app from opening.
 */
object StartupTasks {

    fun runAfterFirstFrame(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { DatabaseEncryption.clearPlainBackup(appContext) }
            runCatching {
                val db = GlobalContext.get().get<QirshakDatabase>()
                QirshakDatabase.seedDefaults(db)
                WorkScheduler.rescheduleAllJameyaReminders(appContext, db)
            }
            runCatching { WorkScheduler.scheduleDefaultJobs(appContext) }
            runCatching {
                val prefs = GlobalContext.get().get<PreferencesRepository>().getSnapshot()
                if (prefs.driveBackupEnabled && prefs.driveBackupEmail.isNotBlank()) {
                    DriveBackupWorker.schedule(appContext)
                }
            }
        }
    }
}
