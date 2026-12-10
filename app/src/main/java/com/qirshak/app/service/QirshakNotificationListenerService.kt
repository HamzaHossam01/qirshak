package com.qirshak.app.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.notification.NotificationWhitelistFilter
import com.qirshak.app.widget.QirshakWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object NotificationAccessHelper {
    fun isNotificationAccessEnabled(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

class QirshakNotificationListenerService : NotificationListenerService(), KoinComponent {

    private val prefsRepo: PreferencesRepository by inject()
    private val repository: QirshakRepository by inject()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var enabledWhitelist: Set<String> = BankAppWhitelist.defaultPackageSet()

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            prefsRepo.preferencesFlow
                .map { it.whitelistedNotificationPackages }
                .distinctUntilChanged()
                .collect { packages ->
                    enabledWhitelist = packages
                }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceScope.launch {
            enabledWhitelist = prefsRepo.getSnapshot().whitelistedNotificationPackages
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        // Never inspect our own notifications
        val pkg = sbn.packageName
        if (pkg == applicationContext.packageName) return

        // CRITICAL PLAY POLICY & PRIVACY GATE:
        // Check whitelist BEFORE touching or reading any notification extras/text.
        if (!NotificationWhitelistFilter.shouldProcess(pkg, enabledWhitelist)) {
            return
        }

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim()
        val bodyText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        val combinedBody = listOf(title, bigText.ifEmpty { bodyText })
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" - ")

        if (combinedBody.isBlank()) return

        val postedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        serviceScope.launch {
            val result = repository.parseAndSaveNotification(
                rawBody = combinedBody,
                packageName = pkg,
                timestampMillis = postedAt,
                notifyUser = true,
            )
            if (result is SmsSaveResult.Saved) {
                QirshakWidgetUpdater.updateAll(applicationContext)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
