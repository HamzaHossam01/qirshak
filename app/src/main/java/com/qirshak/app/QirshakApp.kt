package com.qirshak.app

import android.app.Application
import androidx.work.Configuration
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.di.qirshakModule
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class QirshakApp : Application(), Configuration.Provider {

    private val database: QirshakDatabase by inject()

    /** قرشك عربي أولًا: بنلفّ الـContext بالعربي (أو باختيار المستخدم) قبل أي شاشة. */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(
            com.qirshak.app.core.util.LocaleController.localizedBaseContext(newBase),
        )
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        // Written down before anything else, so a start that dies still leaves its reason behind
        // and the next open can show it instead of closing again.
        com.qirshak.app.core.util.CrashGuard.install(this)
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@QirshakApp)
                workManagerFactory()
                modules(qirshakModule)
            }
        }
        // نفس الاختيار بنطبّقه على AppCompat كمان، عشان أي شاشة أو Activity تتبني تاخد اللغة الصح.
        com.qirshak.app.core.util.LocaleController.applySelection(
            com.qirshak.app.core.util.LocaleController.currentSelection(this),
        )
        // A report from the last start means the app died before the first frame. This run keeps
        // the essentials only (language, notifications, the database) so it can get far enough to
        // show that report.
        val safeMode = com.qirshak.app.core.util.CrashGuard.hasReport(this)
        runCatching { NotificationHelper.createChannels(this) }
        CoroutineScope(Dispatchers.IO).launch {
            // The encrypted database opened in an earlier run, so the plaintext copy the migration
            // left behind is no longer needed and must not stay on the device.
            runCatching { com.qirshak.app.data.local.DatabaseEncryption.clearPlainBackup(this@QirshakApp) }
            if (safeMode) return@launch
            // Nothing in here may take the process down before the first frame: a database that
            // cannot be opened is reported by the screens that need it, not by a dead app.
            runCatching { QirshakDatabase.seedDefaults(database) }
            runCatching { WorkScheduler.rescheduleAllJameyaReminders(this@QirshakApp, database) }
        }
        if (!safeMode) {
            runCatching { WorkScheduler.scheduleDefaultJobs(this) }
            // الباك أب على درايف شغال بس لو المستخدم فعّله وربط حسابه.
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val prefs = org.koin.core.context.GlobalContext.get()
                        .get<com.qirshak.app.data.preferences.PreferencesRepository>()
                        .getSnapshot()
                    if (prefs.driveBackupEnabled && prefs.driveBackupEmail.isNotBlank()) {
                        com.qirshak.app.worker.DriveBackupWorker.schedule(this@QirshakApp)
                    }
                }
            }
        }
    }
}
