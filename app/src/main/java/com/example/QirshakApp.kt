package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.core.util.NotificationHelper
import com.example.data.local.QirshakDatabase
import com.example.di.qirshakModule
import com.example.worker.WorkScheduler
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
        NotificationHelper.createChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            QirshakDatabase.seedDefaults(database)
            WorkScheduler.rescheduleAllJameyaReminders(this@QirshakApp, database)
        }
        WorkScheduler.scheduleDefaultJobs(this)
    }
}
