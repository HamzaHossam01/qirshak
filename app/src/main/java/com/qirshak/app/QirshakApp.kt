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

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@QirshakApp)
                workManagerFactory()
                modules(qirshakModule)
            }
        }
        // قرشك عربي أولًا: لو المستخدم ما اختارش لغة بنفسه، التطبيق يفتح بالعربي
        // حتى لو لغة الجهاز إنجليزي. شاشة اللغة تقدر تغيّر الاختيار في أي وقت.
        if (androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().isEmpty) {
            com.qirshak.app.core.util.LocaleController.applySelection(
                com.qirshak.app.domain.locale.AppLanguageChoice.ARABIC,
            )
        }
        NotificationHelper.createChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            QirshakDatabase.seedDefaults(database)
            WorkScheduler.rescheduleAllJameyaReminders(this@QirshakApp, database)
        }
        WorkScheduler.scheduleDefaultJobs(this)
        // الباك أب على درايف شغال بس لو المستخدم فعّله وربط حسابه.
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = org.koin.core.context.GlobalContext.get()
                .get<com.qirshak.app.data.preferences.PreferencesRepository>()
                .getSnapshot()
            if (prefs.driveBackupEnabled && prefs.driveBackupEmail.isNotBlank()) {
                com.qirshak.app.worker.DriveBackupWorker.schedule(this@QirshakApp)
            }
        }
    }
}
