package com.qirshak.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.qirshak.app.core.util.KoinAccess
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.widget.QirshakWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.LocalDate
import java.time.ZoneId

class NotificationActionReceiver : BroadcastReceiver(), KoinComponent {

    private val db: QirshakDatabase by inject()
    private val repository: QirshakRepository by inject()
    private val prefsRepo: PreferencesRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        // A notification action can start the process on its own: never assume Koin is up.
        runCatching { KoinAccess.ensureStarted(context) }
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        val pendingResult = goAsync()

        CoroutineScope(
            SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, error ->
                Log.w("QirshakNotifAction", "action failed", error)
            },
        ).launch {
            try {
                when (action) {
                    NotificationHelper.ACTION_DELETE_TX -> {
                        val txId = intent.getLongExtra(NotificationHelper.EXTRA_TX_ID, -1L)
                        if (txId > 0L) {
                            repository.getTransactionById(txId)?.let { tx ->
                                repository.deleteTransaction(tx)
                            }
                            QirshakWidgetUpdater.updateAll(context.applicationContext)
                        }
                    }

                    NotificationHelper.ACTION_MARK_INSTALLMENT_PAID -> {
                        val instId = intent.getLongExtra(NotificationHelper.EXTRA_INSTALLMENT_ID, -1L)
                        if (instId > 0L) {
                            val inst = db.installmentDao().getAllSnapshot().firstOrNull { it.id == instId }
                            if (inst != null) {
                                repository.markInstallmentPaid(inst)
                                prefsRepo.clearInstallmentSnooze(instId)
                                QirshakWidgetUpdater.updateAll(context.applicationContext)
                            }
                        }
                    }

                    NotificationHelper.ACTION_SNOOZE_INSTALLMENT -> {
                        val instId = intent.getLongExtra(NotificationHelper.EXTRA_INSTALLMENT_ID, -1L)
                        if (instId > 0L) {
                            val tomorrowMorning = LocalDate.now()
                                .plusDays(1)
                                .atTime(8, 30)
                                .atZone(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                            prefsRepo.snoozeInstallmentUntil(instId, tomorrowMorning)
                        }
                    }

                    NotificationHelper.ACTION_DISMISS_SUBSCRIPTION -> {
                        val subId = intent.getLongExtra(NotificationHelper.EXTRA_SUBSCRIPTION_ID, -1L)
                        if (subId > 0L) {
                            val sub = db.subscriptionDao().getById(subId)
                            if (sub != null) {
                                db.subscriptionDao().updateSubscription(sub.copy(status = "DISMISSED"))
                            }
                        }
                    }

                    NotificationHelper.ACTION_ACK_SUBSCRIPTION -> {
                        // Just cancel notification below
                    }
                }
                if (notifId > 0) {
                    NotificationHelper.cancelNotification(context.applicationContext, notifId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
