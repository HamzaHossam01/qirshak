package com.qirshak.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.qirshak.app.widget.QirshakWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DateChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_DATE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                QirshakWidgetUpdater.updateAll(appCtx)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
