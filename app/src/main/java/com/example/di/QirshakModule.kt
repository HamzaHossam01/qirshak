package com.example.di

import com.example.data.backup.BackupManager
import com.example.data.local.QirshakDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.remote.FawazExchangeRateSource
import com.example.data.remote.FallbackGoldPriceSource
import com.example.data.remote.GoldApiService
import com.example.data.remote.HttpTextFetcher
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.OkHttpTextFetcher
import com.example.data.remote.OpenErApiExchangeRateSource
import com.example.data.remote.PrimaryGoldPriceSource
import com.example.data.repository.ExchangeRateRepository
import com.example.data.repository.GoldRepository
import com.example.data.repository.QirshakRepository
import com.example.data.repository.WidgetDataRepository
import com.example.domain.parser.ReceiptOcrParser
import com.example.domain.parser.SmartCategorizer
import com.example.domain.parser.SmsTransactionParser
import com.example.domain.parser.StatementParser
import com.example.domain.parser.VoiceCommandParser
import com.example.domain.parser.VoiceExpenseParser
import com.example.ui.viewmodel.GoldViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.worker.AutoBackupWorker
import com.example.worker.ChallengeEvaluationWorker
import com.example.worker.DailyRuleRefreshWorker
import com.example.worker.DailySummaryWorker
import com.example.worker.ExchangeRateSyncWorker
import com.example.worker.GoldPriceSyncWorker
import com.example.worker.InstallmentReminderWorker
import com.example.worker.JameyaReminderWorker
import com.example.worker.SubscriptionReminderWorker
import com.example.worker.WeeklySummaryWorker
import com.example.worker.WidgetRefreshWorker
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
