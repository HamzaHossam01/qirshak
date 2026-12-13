package com.qirshak.app

import android.app.Application
import androidx.work.Configuration
import com.qirshak.app.core.util.StartupLog

/**
 * Diagnostic build: the Application does the bare minimum and writes down every step. No Koin, no
 * database, no notification channels, no workers, no locale wrapper. If the process dies here,
 * the last line of the startup log says exactly where.
 */
class QirshakApp : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun attachBaseContext(newBase: android.content.Context) {
        StartupLog.line("attachBaseContext entered")
        super.attachBaseContext(newBase)
        StartupLog.line("attachBaseContext end")
    }

    override fun onCreate() {
        StartupLog.line("Application.onCreate start")
        super.onCreate()
        StartupLog.line("Application.onCreate end")
    }
}
