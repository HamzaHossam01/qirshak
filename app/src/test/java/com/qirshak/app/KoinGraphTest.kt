package com.qirshak.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.repository.ExchangeRateRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.di.qirshakModule
import com.qirshak.app.domain.importer.ExpenseAppImporter
import com.qirshak.app.ui.viewmodel.GoldViewModel
import com.qirshak.app.ui.viewmodel.MainViewModel
import com.qirshak.app.data.repository.WidgetDataRepository
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Resolves the graph the app actually asks for. A constructor parameter with no definition does
 * not fail the build, it fails on the phone when the first screen resumes, which is exactly how
 * 45 died: MainViewModel takes an importer that had no Koin definition, and Koin threw
 * NoDefinitionFoundException on resume.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar")
class KoinGraphTest {

    private fun app() = koinApplication {
        androidContext(ApplicationProvider.getApplicationContext<Application>())
        modules(qirshakModule)
    }

    @Test
    fun `main view model resolves from the module`() {
        val koinApp = app()
        try {
            check(koinApp.koin.get<MainViewModel>() != null)
        } finally {
            koinApp.close()
        }
    }

    @Test
    fun `gold view model resolves from the module`() {
        val koinApp = app()
        try {
            check(koinApp.koin.get<GoldViewModel>() != null)
        } finally {
            koinApp.close()
        }
    }

    @Test
    fun `the helpers the view models depend on resolve`() {
        val koinApp = app()
        try {
            check(koinApp.koin.get<ExpenseAppImporter>() != null)
            check(koinApp.koin.get<BackupManager>() != null)
            check(koinApp.koin.get<WidgetDataRepository>() != null)
            check(koinApp.koin.get<ExchangeRateRepository>() != null)
            check(koinApp.koin.get<QirshakRepository>() != null)
            check(koinApp.koin.get<PreferencesRepository>() != null)
        } finally {
            koinApp.close()
        }
    }
}
