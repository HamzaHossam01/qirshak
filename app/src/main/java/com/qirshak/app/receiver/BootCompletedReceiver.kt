package com.qirshak.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.widget.QirshakWidgetUpdater
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BootCompletedReceiver : BroadcastReceiver(), KoinComponent {

    private val prefsRepo: PreferencesRepository by inject()
    private val db: com.qirshak.app.data.local.QirshakDatabase by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WorkScheduler.scheduleDefaultJobs(appCtx)
                WorkScheduler.rescheduleAllJameyaReminders(appCtx, db)
                val prefs = prefsRepo.getSnapshot()
                if (prefs.dailySummaryEnabled) {
                    WorkScheduler.setDailySummaryEnabled(appCtx, true)
                }
                if (prefs.weeklySummaryNotifEnabled) {
                    WorkScheduler.setWeeklySummaryEnabled(appCtx, true, prefs.weekStartDay)
                }
                if (prefs.autoBackupEnabled && !prefs.autoBackupTreeUri.isNullOrBlank()) {
                    WorkScheduler.setAutoBackupEnabled(appCtx, true)
                }
                QirshakWidgetUpdater.updateAll(appCtx)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
