package com.qirshak.app.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.qirshak.app.core.util.KoinAccess
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.notification.NotificationIngestGuard
import com.qirshak.app.domain.notification.NotificationWhitelistFilter
import com.qirshak.app.domain.notification.RecentNotificationApps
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

    /**
     * Apps that have a notification on screen right now, as package name to app label.
     * This is how a person finds the real package name of their bank without typing it:
     * the bank posts a notification, and it shows up here.
     */
    fun packagesPostingNow(context: Context): List<Pair<String, String>> {
        val activeNow = QirshakNotificationListenerService.current()
            ?.let { service -> runCatching { service.activeNotificationPackages() }.getOrElse { emptyList() } }
            .orEmpty()
        val packages = (RecentNotificationApps.recent(context) + activeNow).distinct()
        val pm = context.packageManager
        return packages
            .filter { it != context.packageName }
            // The list is how a person finds their bank. The operating system, messaging apps and
            // the store are not banks: offering them is how a system notification got enabled and
            // every number in it became an expense.
            .filterNot { NotificationWhitelistFilter.isBlockedPackage(it) }
            .distinct()
            .sorted()
            .map { pkg ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrNull()
                pkg to (label ?: pkg)
            }
    }
}

class QirshakNotificationListenerService : NotificationListenerService(), KoinComponent {

    companion object {
        @Volatile
        private var liveInstance: QirshakNotificationListenerService? = null

        fun current(): QirshakNotificationListenerService? = liveInstance
    }

    /** Package names with a notification posted right now; read only, nothing else. */
    fun activeNotificationPackages(): List<String> {
        val active = runCatching { activeNotifications }.getOrNull() ?: return emptyList()
        return active.mapNotNull { it?.packageName }.distinct()
    }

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
        runCatching { KoinAccess.ensureStarted(this) }
        liveInstance = this
        serviceScope.launch {
            enabledWhitelist = prefsRepo.getSnapshot().whitelistedNotificationPackages
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // The system owns this callback: nothing in here may take the process down.
        runCatching { handleNotification(sbn) }
    }

    private fun handleNotification(sbn: StatusBarNotification?) {
        if (sbn == null) return

        // Never inspect our own notifications
        val pkg = sbn.packageName
        if (pkg == applicationContext.packageName) return

        // Package name only, kept seven days, so the person can pick their bank from a
        // list instead of typing a package name. No notification content is touched here.
        RecentNotificationApps.record(applicationContext, pkg)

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

        // One notification, one fingerprint. A bank app posts the same notification again when it
        // updates it or when it wakes up, and the listener is handed the same notification again
        // after it reconnects; the repeat must not become a second expense or a second alert.
        val fingerprint = NotificationIngestGuard.fingerprint(pkg, title, combinedBody, postedAt)
        if (NotificationIngestGuard.seenOrRecord(applicationContext, fingerprint)) return

        serviceScope.launch {
            val result = repository.parseAndSaveNotification(
                rawBody = combinedBody,
                packageName = pkg,
                timestampMillis = postedAt,
                notifyUser = true,
            )
            when (result) {
                is SmsSaveResult.Saved -> QirshakWidgetUpdater.updateAll(applicationContext)
                // Not understood as a money movement: kept in the in-app log, never filed and
                // never posted back as an expense.
                is SmsSaveResult.Ignored -> NotificationIngestGuard.recordDropped(
                    context = applicationContext,
                    packageName = pkg,
                    reason = result.reason.name,
                    text = combinedBody,
                )
                is SmsSaveResult.Duplicate -> Unit
            }
        }
    }

    override fun onDestroy() {
        if (liveInstance === this) liveInstance = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
