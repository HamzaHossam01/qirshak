package com.qirshak.app.worker

import android.content.Context
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.repository.ExchangeRateRepository
import com.qirshak.app.data.repository.ExchangeRateSyncResult
import com.qirshak.app.data.repository.GoldRepository
import com.qirshak.app.data.repository.GoldSyncResult
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.currency.CurrencyMath
import com.qirshak.app.domain.jameya.JameyaCalculator
import com.qirshak.app.domain.jameya.JameyaStatus
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.widget.QirshakWidgetUpdater
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.concurrent.TimeUnit

class GoldPriceSyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val goldRepository: GoldRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return when (goldRepository.syncGoldAndRates()) {
            is GoldSyncResult.Success -> {
                QirshakWidgetUpdater.updateAll(applicationContext)
                Result.success()
            }
            is GoldSyncResult.OfflineFallback -> Result.retry()
        }
    }
}

class ExchangeRateSyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val exchangeRateRepository: ExchangeRateRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return when (exchangeRateRepository.syncNow()) {
            is ExchangeRateSyncResult.Success -> {
                QirshakWidgetUpdater.updateAll(applicationContext)
                Result.success()
            }
            is ExchangeRateSyncResult.OfflineFallback -> Result.retry()
        }
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        QirshakWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

private suspend fun buildMergedFxRates(
    db: QirshakDatabase,
    prefs: com.qirshak.app.data.preferences.UserPreferences,
): Map<String, BigDecimal> {
    val cached = db.exchangeRateDao().getAllSnapshot()
    val out = LinkedHashMap<String, BigDecimal>(CurrencyMath.DEFAULT_RATES_TO_EGP)
    prefs.ratesMap().forEach { (code, dbl) ->
        if (dbl > 0.0 && dbl.isFinite()) {
            out[code.uppercase(Locale.US)] = BigDecimal.valueOf(dbl)
        }
    }
    cached.forEach { entity ->
        val bd = entity.rateToEgp.toBigDecimalOrNull()
        if (bd != null && bd > BigDecimal.ZERO) {
            out[entity.code.uppercase(Locale.US)] = bd
        }
    }
    out["EGP"] = BigDecimal.ONE
    return out
}

class DailyRuleRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        QirshakWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

class ChallengeEvaluationWorker(
    appContext: Context,
    params: WorkerParameters,
    private val repository: QirshakRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        repository.evaluateAllChallenges(notifyUser = true)
        return Result.success()
    }
}

class SubscriptionReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val todayEpoch = LocalDate.now().toEpochDay()
        // A confirmed recurring expense is written into the ledger on its date. If it is already
        // there, it is flagged instead of being added twice. The repository is looked up inside
        // the work, so the worker keeps the constructor WorkManager has stored for it since 1.0.1
        // and can always be rebuilt from its saved work spec.
        runCatching {
            org.koin.core.context.GlobalContext.get()
                .get<com.qirshak.app.data.repository.QirshakRepository>()
                .autoLogDueSubscriptions(todayEpoch)
        }
        val confirmed = db.subscriptionDao().getConfirmedSubscriptionsSnapshot()
        val prefs = prefsRepo.getSnapshot()
        for (sub in confirmed) {
            val notifyDay = sub.nextExpectedDate - sub.remindDaysBefore.toLong()
            if (todayEpoch == notifyDay) {
                NotificationHelper.showSubscriptionReminder(
                    context = applicationContext,
                    subscriptionId = sub.id,
                    displayName = sub.displayName,
                    amountMinor = sub.amount,
                    currency = sub.currency,
                    useArabicDigits = prefs.useArabicDigits,
                    isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                )
            }
        }
        return Result.success()
    }
}

class InstallmentReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = prefsRepo.getSnapshot()
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now()
        val installments = db.installmentDao().getAllSnapshot()
        for (inst in installments) {
            if (inst.paidCount >= inst.monthsCount) continue
            val snoozeUntil = prefs.snoozedInstallmentsUntil[inst.id] ?: 0L
            if (nowMillis < snoozeUntil) continue
            if (snoozeUntil > 0L) {
                prefsRepo.clearInstallmentSnooze(inst.id)
            }

            val payments = db.installmentDao().getPaymentsSnapshot(inst.id)
            val nextUnpaid = payments.firstOrNull { it.paidDate == null } ?: continue
            val dueDate = Instant.ofEpochMilli(nextUnpaid.dueDate)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val daysUntil = ChronoUnit.DAYS.between(today, dueDate).toInt()
            val shouldNotify = daysUntil == 1 || daysUntil == 0 || (snoozeUntil > 0L && daysUntil == -1)
            if (shouldNotify) {
                NotificationHelper.showInstallmentReminder(
                    context = applicationContext,
                    installmentId = inst.id,
                    title = inst.title,
                    amountMinor = inst.monthlyAmount,
                    paidCount = inst.paidCount,
                    monthsCount = inst.monthsCount,
                    daysUntilDue = daysUntil,
                    useArabicDigits = prefs.useArabicDigits,
                )
            }
        }
        return Result.success()
    }
}

class CreditCardBillReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = prefsRepo.getSnapshot()
        val today = LocalDate.now()
        for (bill in db.creditCardBillDao().getOpenSnapshot()) {
            val dueEpochDay = bill.dueDateEpochDay ?: continue
            val daysUntil = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(dueEpochDay)).toInt()
            // Notify on the user's reminder day, on the due day, and once if it is already overdue.
            val shouldNotify = daysUntil == bill.reminderDaysBefore || daysUntil == 0 || daysUntil == -1
            if (!shouldNotify) continue
            NotificationHelper.showCreditCardBillReminder(
                context = applicationContext,
                billId = bill.id,
                bankName = bill.bankName,
                amountMinor = bill.totalDueMinor ?: bill.minimumDueMinor,
                currency = bill.currency,
                daysUntilDue = daysUntil,
                useArabicDigits = prefs.useArabicDigits,
            )
        }
        return Result.success()
    }
}

class JameyaReminderWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val jameyaId = inputData.getLong(KEY_JAMEYA_ID, -1L)
        if (jameyaId <= 0L) return Result.success()
        val jameya = db.jameyaDao().getById(jameyaId) ?: return Result.success()
        if (jameya.status != JameyaStatus.ACTIVE.name) return Result.success()

        val rounds = db.jameyaDao().getRoundsSnapshot(jameyaId)
        val nextUnpaid = rounds.firstOrNull { !it.paidByMe } ?: return Result.success()
        val todayEpoch = LocalDate.now().toEpochDay()
        val daysUntil = (nextUnpaid.dueDate - todayEpoch).toInt()
        if (daysUntil <= jameya.reminderDaysBefore) {
            val prefs = prefsRepo.getSnapshot()
            NotificationHelper.showJameyaReminder(
                context = applicationContext,
                jameyaId = jameya.id,
                jameyaName = jameya.name,
                amountMinor = jameya.monthlyAmount,
                currency = jameya.currency,
                daysUntilDue = daysUntil,
                useArabicDigits = prefs.useArabicDigits,
                isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_JAMEYA_ID = "jameya_id"
    }
}

class DailySummaryWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = prefsRepo.getSnapshot()
        if (!prefs.dailySummaryEnabled) return Result.success()
        val start = FiscalDateUtils.startOfTodayMillis()
        val end = FiscalDateUtils.endOfTodayMillis()
        val txs = db.transactionDao().getBetweenSnapshot(start, end)
            .filter { it.type == TransactionType.EXPENSE }
        val ratesDecimal = buildMergedFxRates(db, prefs)
        val totalEgp = txs.sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, ratesDecimal) }
        NotificationHelper.showDailySummaryNotification(
            context = applicationContext,
            todaySpendMinor = totalEgp,
            useArabicDigits = prefs.useArabicDigits,
        )
        return Result.success()
    }
}

class WeeklySummaryWorker(
    appContext: Context,
    params: WorkerParameters,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = prefsRepo.getSnapshot()
        if (!prefs.weeklySummaryNotifEnabled) return Result.success()
        val weekStartDay = DayOfWeek.of(prefs.weekStartDay.coerceIn(1, 7))
        val txs = db.transactionDao().getAllSnapshot()
        val cats = db.categoryDao().getAllSnapshot()
        val locCtx = LocaleController.localizedContext(applicationContext)
        val isAr = LocaleController.isArabicActive(locCtx)
        val mergedRates = buildMergedFxRates(db, prefs).mapValues { it.value.toDouble() }
        val summary = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = cats,
            weekStartDay = weekStartDay,
            referenceDate = LocalDate.now().minusDays(1),
            rates = mergedRates,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isAr,
        )
        NotificationHelper.showWeeklySummaryNotification(
            context = applicationContext,
            totalExpenseMinor = summary.totalExpenseMinor,
            headline = summary.headline,
            useArabicDigits = prefs.useArabicDigits,
            isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
        )
        return Result.success()
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
    private val backupManager: BackupManager,
    private val prefsRepo: PreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = prefsRepo.getSnapshot()
        val treeUriStr = prefs.autoBackupTreeUri
        if (!prefs.autoBackupEnabled || treeUriStr.isNullOrBlank()) return Result.success()
        val treeUri = runCatching { treeUriStr.toUri() }.getOrNull() ?: return Result.success()
        return try {
            val dir = DocumentFile.fromTreeUri(applicationContext, treeUri)
            if (dir == null || !dir.canWrite()) {
                prefsRepo.recordAutoBackupError("folder_unwritable")
                return Result.failure()
            }
            val fileName = BackupManager.generateBackupFileName()
            val existing = dir.findFile(fileName)
            val target = existing ?: dir.createFile("application/octet-stream", fileName)
            if (target == null) {
                prefsRepo.recordAutoBackupError("create_failed")
                return Result.failure()
            }
            val os = applicationContext.contentResolver.openOutputStream(target.uri)
            if (os == null) {
                prefsRepo.recordAutoBackupError("stream_open_failed")
                return Result.failure()
            }
            os.use { stream ->
                backupManager.exportBackup(stream, password = null, useDeviceKey = true)
            }
            // Any older copy that is a plain zip (no encryption header) is deleted right away:
            // the app must never leave an unencrypted backup of the database behind.
            runCatching {
                dir.listFiles().toList()
                    .filter { it.name.orEmpty().endsWith(".qirshak", ignoreCase = true) && it.uri != target.uri }
                    .forEach { old ->
                        val head = applicationContext.contentResolver.openInputStream(old.uri)?.use { input ->
                            val buffer = ByteArray(4)
                            if (input.read(buffer) == 4) buffer else null
                        }
                        if (head != null && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
                            old.delete()
                        }
                    }
            }
            val toPrune = BackupManager.selectFilesToPruneKeepLatest(
                items = dir.listFiles().toList(),
                keepCount = BackupManager.AUTO_BACKUP_KEEP_COUNT,
                nameOf = { it.name.orEmpty() },
                timestampOf = { it.lastModified() },
            )
            toPrune.forEach { old -> runCatching { old.delete() } }
            prefsRepo.recordAutoBackupSuccess()
            Result.success()
        } catch (se: SecurityException) {
            prefsRepo.recordAutoBackupError(se.localizedMessage ?: "permission_revoked")
            Result.failure()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

object WorkScheduler {
    private const val WORK_GOLD_SYNC = "qirshak_gold_sync_6h"
    private const val WORK_FX_SYNC = "qirshak_fx_sync_24h"
    private const val WORK_INSTALLMENTS = "qirshak_installments_9am"
    private const val WORK_DAILY_SUMMARY = "qirshak_daily_summary"
    private const val WORK_WEEKLY_SUMMARY = "qirshak_weekly_summary"
    private const val WORK_AUTO_BACKUP = "qirshak_auto_backup_weekly"
    private const val WORK_WIDGET_REFRESH = "qirshak_widget_refresh_1h"
    private const val WORK_DAILY_RULE_MIDNIGHT = "qirshak_daily_rule_0005"
    private const val WORK_CHALLENGE_EVAL = "qirshak_challenge_eval_0010"
    private const val WORK_SUBSCRIPTION_REMINDER = "qirshak_subscription_reminder_9am"
    private const val WORK_CARD_BILL_REMINDER = "qirshak_card_bill_reminder_10am"

    fun jameyaWorkName(jameyaId: Long): String = "qirshak_jameya_reminder_$jameyaId"

    fun scheduleDefaultJobs(context: Context) {
        val wm = WorkManager.getInstance(context)

        val goldConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val goldRequest = PeriodicWorkRequestBuilder<GoldPriceSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(goldConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_GOLD_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            goldRequest,
        )

        val fxRequest = PeriodicWorkRequestBuilder<ExchangeRateSyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(goldConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_FX_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            fxRequest,
        )

        scheduleInstallmentNineAm(wm)
        scheduleSubscriptionNineAm(wm)
        scheduleCardBillReminderTenAm(wm)
        scheduleDailyRuleMidnightRefresh(wm)
        scheduleChallengeEvalMidnight(wm)

        val widgetConstraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
        val widgetRequest = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(1, TimeUnit.HOURS)
            .setConstraints(widgetConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_WIDGET_REFRESH,
            ExistingPeriodicWorkPolicy.KEEP,
            widgetRequest,
        )
    }

    private fun scheduleDailyRuleMidnightRefresh(wm: WorkManager) {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(0, 5))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<DailyRuleRefreshWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_DAILY_RULE_MIDNIGHT,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    private fun scheduleChallengeEvalMidnight(wm: WorkManager) {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(0, 10))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<ChallengeEvaluationWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_CHALLENGE_EVAL,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    private fun scheduleSubscriptionNineAm(wm: WorkManager) {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(9, 0))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_SUBSCRIPTION_REMINDER,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    private fun scheduleCardBillReminderTenAm(wm: WorkManager) {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(10, 0))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<CreditCardBillReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_CARD_BILL_REMINDER,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    fun scheduleJameyaReminder(
        context: Context,
        jameyaId: Long,
        nextRoundDueEpochDay: Long?,
        reminderDaysBefore: Int,
        isActive: Boolean,
    ) {
        val wm = WorkManager.getInstance(context)
        val workName = jameyaWorkName(jameyaId)
        if (!isActive || nextRoundDueEpochDay == null) {
            wm.cancelUniqueWork(workName)
            return
        }
        val reminderEpochDay = JameyaCalculator.calculateReminderDateEpochDay(
            dueDateEpochDay = nextRoundDueEpochDay,
            reminderDaysBefore = reminderDaysBefore,
        )
        val now = LocalDateTime.now()
        val reminderDateTime = LocalDate.ofEpochDay(reminderEpochDay).atTime(LocalTime.of(10, 0))
        val delayMinutes = if (reminderDateTime.isAfter(now)) {
            Duration.between(now, reminderDateTime).toMinutes().coerceAtLeast(1)
        } else {
            val todayTenAm = LocalDate.now().atTime(LocalTime.of(10, 0))
            if (LocalDate.now().toEpochDay() <= nextRoundDueEpochDay && todayTenAm.isAfter(now)) {
                Duration.between(now, todayTenAm).toMinutes().coerceAtLeast(1)
            } else {
                1L
            }
        }
        val data = Data.Builder()
            .putLong(JameyaReminderWorker.KEY_JAMEYA_ID, jameyaId)
            .build()
        val req = OneTimeWorkRequestBuilder<JameyaReminderWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(data)
            .build()
        wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, req)
    }

    fun cancelJameyaReminder(context: Context, jameyaId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(jameyaWorkName(jameyaId))
    }

    suspend fun rescheduleAllJameyaReminders(context: Context, db: QirshakDatabase) {
        val dao = db.jameyaDao()
        val jameyas = dao.getAllSnapshot()
        for (j in jameyas) {
            val rounds = dao.getRoundsSnapshot(j.id)
            val nextRound = rounds.firstOrNull { !it.paidByMe }
            scheduleJameyaReminder(
                context = context,
                jameyaId = j.id,
                nextRoundDueEpochDay = nextRound?.dueDate,
                reminderDaysBefore = j.reminderDaysBefore,
                isActive = j.status == JameyaStatus.ACTIVE.name,
            )
        }
    }

    private fun scheduleInstallmentNineAm(wm: WorkManager) {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(9, 0))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val installmentRequest = PeriodicWorkRequestBuilder<InstallmentReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_INSTALLMENTS,
            ExistingPeriodicWorkPolicy.UPDATE,
            installmentRequest,
        )
    }

    fun setDailySummaryEnabled(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_DAILY_SUMMARY)
            return
        }
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(21, 0))
        if (!target.isAfter(now)) target = target.plusDays(1)
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<DailySummaryWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_DAILY_SUMMARY,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    fun setWeeklySummaryEnabled(context: Context, enabled: Boolean, weekStartDayValue: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_WEEKLY_SUMMARY)
            return
        }
        val targetDow = DayOfWeek.of(weekStartDayValue.coerceIn(1, 7))
        val now = LocalDateTime.now()
        var target = now.with(TemporalAdjusters.nextOrSame(targetDow)).with(LocalTime.of(9, 0))
        if (!target.isAfter(now)) {
            target = now.plusDays(1).with(TemporalAdjusters.nextOrSame(targetDow)).with(LocalTime.of(9, 0))
        }
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)
        val req = PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_WEEKLY_SUMMARY,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_AUTO_BACKUP)
            return
        }
        val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build()
        wm.enqueueUniquePeriodicWork(
            WORK_AUTO_BACKUP,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }
}
