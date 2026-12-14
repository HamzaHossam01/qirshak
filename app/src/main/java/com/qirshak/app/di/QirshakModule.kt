package com.qirshak.app.di

import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.remote.FawazExchangeRateSource
import com.qirshak.app.data.remote.FallbackGoldPriceSource
import com.qirshak.app.data.remote.GoldApiService
import com.qirshak.app.data.remote.HttpTextFetcher
import com.qirshak.app.data.remote.NetworkClientFactory
import com.qirshak.app.data.remote.OkHttpTextFetcher
import com.qirshak.app.data.remote.OpenErApiExchangeRateSource
import com.qirshak.app.data.remote.PrimaryGoldPriceSource
import com.qirshak.app.data.repository.ExchangeRateRepository
import com.qirshak.app.data.repository.GoldRepository
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.WidgetDataRepository
import com.qirshak.app.domain.parser.ReceiptOcrParser
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.parser.SmsTransactionParser
import com.qirshak.app.domain.parser.StatementParser
import com.qirshak.app.domain.parser.VoiceCommandParser
import com.qirshak.app.domain.parser.VoiceExpenseParser
import com.qirshak.app.ui.viewmodel.GoldViewModel
import com.qirshak.app.ui.viewmodel.MainViewModel
import com.qirshak.app.worker.AutoBackupWorker
import com.qirshak.app.worker.ChallengeEvaluationWorker
import com.qirshak.app.worker.DailyRuleRefreshWorker
import com.qirshak.app.worker.DailySummaryWorker
import com.qirshak.app.worker.ExchangeRateSyncWorker
import com.qirshak.app.worker.GoldPriceSyncWorker
import com.qirshak.app.worker.InstallmentReminderWorker
import com.qirshak.app.worker.JameyaReminderWorker
import com.qirshak.app.worker.SubscriptionReminderWorker
import com.qirshak.app.worker.WeeklySummaryWorker
import com.qirshak.app.worker.WidgetRefreshWorker
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val qirshakModule = module {
    single { QirshakDatabase.create(androidContext()) }
    single { get<QirshakDatabase>().transactionDao() }
    single { get<QirshakDatabase>().categoryDao() }
    single { get<QirshakDatabase>().accountDao() }
    single { get<QirshakDatabase>().budgetDao() }
    single { get<QirshakDatabase>().installmentDao() }
    single { get<QirshakDatabase>().merchantRuleDao() }
    single { get<QirshakDatabase>().goldDao() }
    single { get<QirshakDatabase>().smsPatternDao() }
    single { get<QirshakDatabase>().savingsGoalDao() }
    single { get<QirshakDatabase>().jameyaDao() }
    single { get<QirshakDatabase>().priceWatchDao() }
    single { get<QirshakDatabase>().debtDao() }
    single { get<QirshakDatabase>().challengeDao() }
    single { get<QirshakDatabase>().subscriptionDao() }
    single { get<QirshakDatabase>().exchangeRateDao() }

    single { PreferencesRepository(androidContext()) }

    single { SmartCategorizer(get()) }
    single { SmsTransactionParser() }
    single { StatementParser(get(), get()) }
    single { VoiceCommandParser(get()) }
    single { VoiceExpenseParser(get()) }
    single { ReceiptOcrParser(get()) }

    single<GoldApiService> { NetworkClientFactory.createGoldApiService() }
    single { PrimaryGoldPriceSource(get()) }
    single { FallbackGoldPriceSource(get()) }
    single {
        GoldRepository(
            goldDao = get(),
            prefsRepo = get(),
            primarySource = get<PrimaryGoldPriceSource>(),
            fallbackSource = get<FallbackGoldPriceSource>(),
            context = androidContext(),
        )
    }

    single<HttpTextFetcher> { OkHttpTextFetcher() }
    single { OpenErApiExchangeRateSource(get()) }
    single { FawazExchangeRateSource(get()) }
    single {
        ExchangeRateRepository(
            exchangeRateDao = get(),
            prefsRepo = get(),
            primarySource = get<OpenErApiExchangeRateSource>(),
            fallbackSource = get<FawazExchangeRateSource>(),
        )
    }

    single { QirshakRepository(androidContext(), get(), get(), get(), get()) }
    single { WidgetDataRepository(get(), get(), androidContext()) }
    single { BackupManager(get(), get(), androidContext()) }
    // MainViewModel takes an importer with a default argument, but a Koin definition still
    // has to exist for every constructor parameter, or resolving the ViewModel throws.
    single { com.qirshak.app.domain.importer.ExpenseAppImporter(get()) }

    viewModelOf(::MainViewModel)
    viewModelOf(::GoldViewModel)

    workerOf(::ExchangeRateSyncWorker)
    workerOf(::GoldPriceSyncWorker)
    workerOf(::InstallmentReminderWorker)
    workerOf(::DailySummaryWorker)
    workerOf(::AutoBackupWorker)
    workerOf(::WidgetRefreshWorker)
    workerOf(::JameyaReminderWorker)
    workerOf(::WeeklySummaryWorker)
    workerOf(::DailyRuleRefreshWorker)
    workerOf(::ChallengeEvaluationWorker)
    workerOf(::SubscriptionReminderWorker)
}
