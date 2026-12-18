package com.qirshak.app

import android.app.Application
import androidx.work.Configuration
import com.qirshak.app.di.qirshakModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class QirshakApp : Application(), Configuration.Provider {

    /** قرشك عربي أولًا: بنلفّ الـContext بالعربي (أو باختيار المستخدم) قبل أي شاشة. */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(
            com.qirshak.app.core.util.LocaleController.localizedBaseContext(newBase),
        )
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    /**
     * Nothing here opens the database, resolves Koin's data layer or runs any IO. A start that
     * dies before the first screen is worse than a slow one: the work that used to run here lives
     * in [com.qirshak.app.core.util.StartupTasks] and runs after the first frame, each step
     * guarded, and the database is opened by the screen that needs it.
     */
    override fun onCreate() {
        super.onCreate()
        com.qirshak.app.core.util.CrashGuard.install(this)
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@QirshakApp)
                workManagerFactory()
                modules(qirshakModule)
            }
        }
        // نفس الاختيار بنطبّقه على AppCompat كمان، عشان أي شاشة أو Activity تتبني تاخد اللغة الصح.
        runCatching {
            com.qirshak.app.core.util.LocaleController.applySelection(
                com.qirshak.app.core.util.LocaleController.currentSelection(this),
            )
        }
    }
}
