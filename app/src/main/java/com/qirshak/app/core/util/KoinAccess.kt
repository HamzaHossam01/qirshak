package com.qirshak.app.core.util

import android.content.Context
import com.qirshak.app.di.qirshakModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Components the system can start without the app's own startup having finished (broadcast
 * receivers, widgets, services) must never assume the Koin graph exists. This starts it when it
 * is missing and hands back null instead of throwing when a dependency cannot be resolved: a
 * background component that cannot do its job must not take the process down with it.
 */
object KoinAccess {

    @Synchronized
    fun ensureStarted(context: Context) {
        if (GlobalContext.getOrNull() != null) return
        runCatching {
            startKoin {
                androidContext(context.applicationContext)
                workManagerFactory()
                modules(qirshakModule)
            }
        }
    }

    inline fun <reified T : Any> getOrNull(context: Context): T? = runCatching {
        ensureStarted(context)
        GlobalContext.get().get<T>()
    }.getOrNull()
}
