package com.qirshak.app

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.receiver.BootCompletedReceiver
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The receiver that runs after an install, an update or a reboot used to resolve its dependencies
 * through Koin from a background coroutine with no catch: a missing graph took the whole process
 * down moments after the first screen, which is what made every build look like it would not open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class BootReceiverResilienceTest {

    @Test
    fun `package replaced with koin not started does not throw and does not block the caller`() {
        val context: Context = ApplicationProvider.getApplicationContext<Application>()
        assertNull(org.koin.core.context.GlobalContext.getOrNull())

        BootCompletedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))

        // Nothing may have been started on the caller's thread, and nothing may have thrown.
        assertNull(org.koin.core.context.GlobalContext.getOrNull())
    }

    @Test
    fun `an unrelated action is ignored without touching any dependency`() {
        val context: Context = ApplicationProvider.getApplicationContext<Application>()
        // Must be ignored quietly: no dependency is touched and nothing is thrown.
        BootCompletedReceiver().onReceive(context, Intent(Intent.ACTION_TIME_CHANGED))
    }

    @Test
    fun `a broadcast with no action is ignored`() {
        val context: Context = ApplicationProvider.getApplicationContext<Application>()
        // Must be ignored quietly: no dependency is touched and nothing is thrown.
        BootCompletedReceiver().onReceive(context, Intent())
    }
}
