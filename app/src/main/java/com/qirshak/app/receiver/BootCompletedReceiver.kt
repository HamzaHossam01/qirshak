package com.qirshak.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.qirshak.app.core.util.KoinAccess
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.widget.QirshakWidgetUpdater
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Runs after a reboot and, more importantly, right after the app is installed or updated. It used
 * to resolve its dependencies through Koin inside a background coroutine with no catch at all, so
 * a missing graph or a database that would not open killed the whole process moments after the
 * first screen. Nothing here can throw out now: dependencies are looked up defensively, every
 * step is guarded, and the coroutine has an exception handler.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val action = intent.action ?: return
            if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
                return
            }
            val pendingResult = goAsync()
            val appCtx = context.applicationContext
            val handler = CoroutineExceptionHandler { _, error ->
                Log.w(TAG, "background work failed", error)
                runCatching { pendingResult.finish() }
            }
            CoroutineScope(SupervisorJob() + Dispatchers.IO + handler).launch {
                try {
                    KoinAccess.ensureStarted(appCtx)
                    runCatching { WorkScheduler.scheduleDefaultJobs(appCtx) }
                    val db = KoinAccess.getOrNull<QirshakDatabase>(appCtx)
                    if (db != null) {
                        runCatching { WorkScheduler.rescheduleAllJameyaReminders(appCtx, db) }
                    }
                    val prefsRepo = KoinAccess.getOrNull<PreferencesRepository>(appCtx)
                    val prefs = runCatching { prefsRepo?.getSnapshot() }.getOrNull()
                    if (prefs != null) {
                        runCatching {
                            if (prefs.dailySummaryEnabled) WorkScheduler.setDailySummaryEnabled(appCtx, true)
                        }
                        runCatching {
                            if (prefs.weeklySummaryNotifEnabled) {
                                WorkScheduler.setWeeklySummaryEnabled(appCtx, true, prefs.weekStartDay)
                            }
                        }
                        runCatching {
                            if (prefs.autoBackupEnabled && !prefs.autoBackupTreeUri.isNullOrBlank()) {
                                WorkScheduler.setAutoBackupEnabled(appCtx, true)
                            }
                        }
                    }
                    runCatching { QirshakWidgetUpdater.updateAll(appCtx) }
                } catch (error: Throwable) {
                    Log.w(TAG, "background work failed", error)
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "onReceive failed", error)
        }
    }

    private companion object {
        const val TAG = "QirshakBoot"
    }
}
