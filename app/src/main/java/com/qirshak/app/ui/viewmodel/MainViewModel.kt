package com.qirshak.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qirshak.app.R
import com.qirshak.app.core.util.AppIconManager
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.backup.BackupManager
import com.qirshak.app.data.backup.BackupSource
import com.qirshak.app.data.backup.DriveApi
import com.qirshak.app.data.backup.DriveBackupPlan
import com.qirshak.app.data.backup.GoogleDriveAuth
import com.qirshak.app.data.backup.OkHttpDriveApi
import com.qirshak.app.data.backup.BackupPayload
import com.qirshak.app.data.backup.BackupPreviewResult
import com.qirshak.app.data.backup.BackupSummary
import com.qirshak.app.data.backup.CsvImportPreview
import com.qirshak.app.data.backup.CsvManager
import com.qirshak.app.data.backup.RestoreMode
import com.qirshak.app.data.backup.RestoreResult
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.data.local.entity.ChallengeEntity
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import com.qirshak.app.domain.duplicate.ChargeRecord
import com.qirshak.app.domain.duplicate.DuplicateChargeDetector
import com.qirshak.app.domain.duplicate.DuplicatePair
import com.qirshak.app.data.local.entity.EllemmaPersonEntity
import com.qirshak.app.data.local.entity.EllemmaSessionEntity
import com.qirshak.app.data.local.entity.ExchangeRateCacheEntity
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import com.qirshak.app.data.local.entity.ItemPriceEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaMemberEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionItemEntity
import com.qirshak.app.domain.receipt.TransactionItemInput
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.AppIconChoice
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.data.repository.ExchangeRateRepository
import com.qirshak.app.data.repository.ExchangeRateSyncResult
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.data.repository.SmsSaveResult
import com.qirshak.app.core.util.PdfExtractResult
import com.qirshak.app.core.util.PdfExtractor
import com.qirshak.app.domain.challenge.ChallengeMode
import com.qirshak.app.domain.challenge.ChallengeType
import com.qirshak.app.domain.dailyrule.DailyRuleCalculator
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import com.qirshak.app.domain.burnrate.BurnRateCalculator
import com.qirshak.app.domain.burnrate.BurnRateResult
import com.qirshak.app.domain.burnrate.BurnRateStatus
import com.qirshak.app.domain.smallchange.SmallChangeCalculator
import com.qirshak.app.domain.smallchange.SmallChangeResult
import com.qirshak.app.domain.installment.InstallmentMonthCalculator
import com.qirshak.app.domain.installment.InstallmentMonthResult
import com.qirshak.app.domain.installment.InstallmentMonthItem
import com.qirshak.app.domain.installment.InstallmentItemStatus
import com.qirshak.app.domain.currency.CurrencyMath
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.domain.goal.GoalDelayCalculator
import com.qirshak.app.domain.goal.GoalExpenseDelayResult
import com.qirshak.app.domain.subscription.SubscriptionDetector
import com.qirshak.app.domain.subscription.SubscriptionStatus
import com.qirshak.app.domain.subscription.SubscriptionTotals
import kotlinx.coroutines.flow.map
import com.qirshak.app.domain.forecast.ForecastCalculator
import com.qirshak.app.domain.forecast.ForecastResult
import com.qirshak.app.domain.importer.ImportBytes
import com.qirshak.app.domain.importer.ExpenseAppImporter
import com.qirshak.app.domain.importer.ImportOutcome
import com.qirshak.app.domain.importer.SpreadsheetReader
import com.qirshak.app.domain.importer.SpreadsheetReadException
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.pricewatch.PriceInflationCalculator
import com.qirshak.app.domain.pricewatch.TopInflatedWatchPreview
import com.qirshak.app.domain.summary.WeeklySummaryGenerator
import com.qirshak.app.domain.summary.WeeklySummaryResult
import java.time.DayOfWeek
import java.time.LocalDate
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.domain.parser.ParsedStatementRow
import com.qirshak.app.domain.parser.ReceiptOcrParser
import com.qirshak.app.domain.parser.ReceiptParseResult
import com.qirshak.app.domain.parser.StatementParseResult
import com.qirshak.app.domain.parser.StatementParser
import com.qirshak.app.domain.parser.VoiceExpenseParser
import com.qirshak.app.domain.parser.VoiceParseResult
import com.qirshak.app.widget.QirshakWidgetUpdater
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BudgetProgressUi(
    val budget: BudgetEntity,
    val categoryName: String,
    val spentEgpMinor: Long,
    val limitEgpMinor: Long,
    val effectiveLimitEgpMinor: Long,
    val rolloverBonusEgpMinor: Long,
    val ratio: Float,
    val remainingPerDayEgpMinor: Long,
)

data class DashboardSummaryUi(
    val monthExpensesEgpMinor: Long = 0L,
    val monthIncomeEgpMinor: Long = 0L,
    val todayExpensesEgpMinor: Long = 0L,
    val monthlyInstallmentsEgpMinor: Long = 0L,
    val fiscalHeader: String = "",
    val recentTransactions: List<TransactionEntity> = emptyList(),
)

data class ApplyRulePrompt(
    val merchant: String,
    val newCategoryId: Long,
    val categoryName: String,
)

data class StatementImportUiState(
    val isParsing: Boolean = false,
    val isSaving: Boolean = false,
    val sourceName: String = "",
    val parseResult: StatementParseResult? = null,
    val currentRows: List<ParsedStatementRow> = emptyList(),
    val errorMessage: String? = null,
    val successSavedCount: Int? = null,
    val importSummary: ImportSummaryUi? = null,
)

/** What the import found in a file from another app, shown above the preview. */
data class ImportSummaryUi(
    val sheetName: String,
    val headerRow: Int,
    val currency: String,
    val dateOrder: String,
    val mappedColumns: List<Pair<String, String>>,
    val newCount: Int,
    val duplicateCount: Int,
    val totalRows: Int,
    val skippedCount: Int,
    val skippedGroups: List<Pair<String, Int>>,
    val openingBalanceMinor: Long?,
    val fileClosingBalanceMinor: Long?,
    val computedClosingMinor: Long?,
    val balanceMatches: Boolean?,
)

/** One backup file sitting in the user's Drive folder. */
data class DriveBackupItemUi(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val createdAtMillis: Long,
)

data class DriveBackupsUiState(
    val isLoading: Boolean = false,
    val items: List<DriveBackupItemUi> = emptyList(),
    val signedInEmail: String? = null,
    val error: String? = null,
    val isPreparing: Boolean = false,
    val safetyCopyPath: String? = null,
    /** آخر مرة اترفعت فيها نسخة على درايف (0 = لسه). */
    val lastUploadAtMillis: Long = 0L,
    /** فيه كلمة سر محفوظة على الجهاز ده؟ */
    val passwordSet: Boolean = false,
    /** النسخة اللي اتاختارت مقفولة بكلمة سر، ومستنيين المستخدم يكتبها. */
    val passwordRequiredFor: String? = null,
)

/** نسخة لقاها قرشك على درايف، ومستنية قرار المستخدم: يرجّعها ولا يسيبها. */
data class DriveRestoreOffer(
    val fileId: String,
    val fileName: String,
    val createdAtMillis: Long,
    /** الملف مقفول بكلمة سر، فلازم نسأل عنها قبل ما نرجّعه. */
    val needsPassword: Boolean = false,
)

data class BackupPreviewUiState(
    val uri: Uri,
    val summary: BackupSummary,
    val payload: BackupPayload,
)

private data class DailyRuleCommitmentsSnapshot(
    val installments: List<InstallmentEntity>,
    val installmentPayments: List<InstallmentPaymentEntity>,
    val jameyas: List<JameyaEntity>,
    val jameyaRounds: List<JameyaRoundEntity>,
)

private data class LocaleAwareRatesContext(
    val prefs: UserPreferences,
    val ratesDecimal: Map<String, java.math.BigDecimal>,
    val ratesDouble: Map<String, Double>,
    val localeTick: Int,
)

class MainViewModel(
    private val appContext: Context,
    private val repository: QirshakRepository,
    private val prefsRepo: PreferencesRepository,
    private val backupManager: BackupManager,
    val voiceParser: VoiceExpenseParser,
    val receiptParser: ReceiptOcrParser,
    val statementParser: StatementParser,
    private val expenseAppImporter: ExpenseAppImporter = ExpenseAppImporter(),
    private val exchangeRateRepository: ExchangeRateRepository? = null,
) : ViewModel() {

    private val _localeTick = MutableStateFlow(0)

    fun refreshLocale() {
        _localeTick.value++
    }

    private fun locCtx(): Context = LocaleController.localizedContext(appContext)
    private fun isAr(): Boolean = LocaleController.isArabicActive(locCtx())

    val isPreferencesLoaded: StateFlow<Boolean> = prefsRepo.preferencesFlow
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val creditCardBills: StateFlow<List<com.qirshak.app.data.local.entity.CreditCardBillEntity>> =
        repository.observeCreditCardBills()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exchangeRates: StateFlow<List<ExchangeRateCacheEntity>> =
        (exchangeRateRepository?.cachedRatesFlow ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fxBigDecimalRates: StateFlow<Map<String, java.math.BigDecimal>> =
        (exchangeRateRepository?.ratesToEgpFlow ?: kotlinx.coroutines.flow.flowOf(CurrencyMath.DEFAULT_RATES_TO_EGP))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurrencyMath.DEFAULT_RATES_TO_EGP)

    private val _isFxSyncing = MutableStateFlow(false)
    val isFxSyncing: StateFlow<Boolean> = _isFxSyncing.asStateFlow()

    private val _fxErrorMessage = MutableStateFlow<String?>(null)
    val fxErrorMessage: StateFlow<String?> = _fxErrorMessage.asStateFlow()

    private val localeRatesFlow: Flow<LocaleAwareRatesContext> = combine(
        preferences,
        fxBigDecimalRates,
        _localeTick,
    ) { prefs, bdMap, tick ->
        val mergedBd = LinkedHashMap<String, java.math.BigDecimal>(bdMap)
        prefs.ratesMap().forEach { (code, dbl) ->
            if (code !in mergedBd && dbl > 0.0 && dbl.isFinite()) {
                mergedBd[code] = java.math.BigDecimal.valueOf(dbl)
            }
        }
        mergedBd["EGP"] = java.math.BigDecimal.ONE
        val mergedDouble = mergedBd.mapValues { it.value.toDouble() }
        LocaleAwareRatesContext(
            prefs = prefs,
            ratesDecimal = mergedBd,
            ratesDouble = mergedDouble,
            localeTick = tick,
        )
    }

    val mergedFxRates: StateFlow<Map<String, java.math.BigDecimal>> = localeRatesFlow
        .map { it.ratesDecimal }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurrencyMath.DEFAULT_RATES_TO_EGP)

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val needsReviewTransactions: StateFlow<List<TransactionEntity>> = repository.needsReviewFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val needsReviewCount: StateFlow<Int> = repository.needsReviewCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categories: StateFlow<List<CategoryEntity>> = repository.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = repository.accountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installments: StateFlow<List<InstallmentEntity>> = repository.installmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInstallmentPayments: StateFlow<List<InstallmentPaymentEntity>> = repository.allInstallmentPaymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val merchantRules: StateFlow<List<MerchantRuleEntity>> = repository.merchantRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryRules: StateFlow<List<CategoryRuleEntity>> = repository.categoryRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smsPatterns: StateFlow<List<SmsPatternEntity>> = repository.smsPatternsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trackedSavingsGoal: StateFlow<SavingsGoalEntity?> = savingsGoals.map { goals ->
        GoalDelayCalculator.pickTrackedGoal(goals)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val jameyas: StateFlow<List<JameyaEntity>> = repository.jameyasFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allJameyaMembers: StateFlow<List<JameyaMemberEntity>> = repository.allJameyaMembersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allJameyaRounds: StateFlow<List<JameyaRoundEntity>> = repository.allJameyaRoundsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val dismissedDuplicateIds = MutableStateFlow<Set<Long>>(emptySet())

    /** Charges that look logged twice. Never removed automatically: the user decides. */
    val duplicateSuspects: StateFlow<List<DuplicatePair>> = combine(
        repository.transactionsFlow,
        dismissedDuplicateIds,
    ) { txs, dismissed ->
        DuplicateChargeDetector.findDuplicates(
            txs.map {
                ChargeRecord(
                    id = it.id,
                    amountMinor = it.amount,
                    label = if (it.merchant.isBlank()) it.note else it.merchant,
                    timestamp = it.timestamp,
                    isExpense = it.type == TransactionType.EXPENSE,
                )
            },
        ).filterNot { dismissed.contains(it.firstId) || dismissed.contains(it.secondId) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun keepBothDuplicates(pair: DuplicatePair) {
        dismissedDuplicateIds.value = dismissedDuplicateIds.value + pair.firstId + pair.secondId
    }

    fun deleteDuplicateCharge(pair: DuplicatePair) {
        viewModelScope.launch {
            dismissedDuplicateIds.value = dismissedDuplicateIds.value + pair.firstId + pair.secondId
            runCatching { repository.deleteTransactionById(pair.secondId) }
                .onSuccess { _statusMessage.value = locCtx().getString(R.string.dup_deleted) }
                .onFailure { err -> _statusMessage.value = err.message }
        }
    }

    val ellemmaSessions: StateFlow<List<EllemmaSessionEntity>> = repository.ellemmaSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allEllemmaPeople: StateFlow<List<EllemmaPersonEntity>> = repository.allEllemmaPeopleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val itemPrices: StateFlow<List<ItemPriceEntity>> = repository.itemPricesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val envelopes: StateFlow<List<EnvelopeEntity>> = repository.envelopesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val envelopeEntries: StateFlow<List<EnvelopeEntryEntity>> = repository.envelopeEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val priceWatches: StateFlow<List<PriceWatchEntity>> = repository.priceWatchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPricePoints: StateFlow<List<PricePointEntity>> = repository.allPricePointsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtEntity>> = repository.debtsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDebtPayments: StateFlow<List<DebtPaymentEntity>> = repository.allDebtPaymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challenges: StateFlow<List<ChallengeEntity>> = repository.challengesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChallengeDays: StateFlow<List<ChallengeDayEntity>> = repository.allChallengeDaysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = repository.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repository.subscriptionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptionTotals: StateFlow<SubscriptionTotals> = subscriptions.map { list ->
        SubscriptionDetector.calculateTotals(list.filter { it.status == SubscriptionStatus.CONFIRMED.name })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SubscriptionTotals(0L, 0L, 0))

    val topInflatedWatchPreview: StateFlow<TopInflatedWatchPreview?> = combine(
        priceWatches,
        allPricePoints,
        preferences,
        _localeTick,
    ) { watches, points, prefs, _ ->
        PriceInflationCalculator.topInflatedWatch(watches, points, prefs.useArabicDigits, isArabic = isAr())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dashboardSummary: StateFlow<DashboardSummaryUi> = combine(
        transactions,
        installments,
        localeRatesFlow,
    ) { txs, insts, ctx ->
        val prefs = ctx.prefs
        val loc = locCtx()
        val isArabic = LocaleController.isArabicActive(loc)
        val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
        val rates = ctx.ratesDecimal
        val monthTxs = txs.filter { it.timestamp in period.startMillis..period.endMillis }
        val monthExpenses = monthTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, rates) }
        val monthIncome = monthTxs
            .filter { it.type == TransactionType.INCOME }
            .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, rates) }

        val todayStart = FiscalDateUtils.startOfTodayMillis()
        val todayEnd = FiscalDateUtils.endOfTodayMillis()
        val todayExpenses = txs
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in todayStart..todayEnd }
            .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, rates) }

        val monthlyInstallments = insts
            .filter { it.paidCount < it.monthsCount }
            .sumOf { it.monthlyAmount }

        DashboardSummaryUi(
            monthExpensesEgpMinor = monthExpenses,
            monthIncomeEgpMinor = monthIncome,
            todayExpensesEgpMinor = todayExpenses,
            monthlyInstallmentsEgpMinor = monthlyInstallments,
            fiscalHeader = FiscalDateUtils.formatFiscalHeader(period, prefs.useArabicDigits, isArabic),
            recentTransactions = txs.take(8),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummaryUi())

    val budgetProgressList: StateFlow<List<BudgetProgressUi>> = combine(
        budgets,
        transactions,
        categories,
        localeRatesFlow,
    ) { budgetList, txs, cats, ctx ->
        val prefs = ctx.prefs
        val loc = locCtx()
        val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
        val prevPeriod = FiscalDateUtils.previousFiscalPeriod(prefs.fiscalMonthStartDay)
        val rates = ctx.ratesDecimal
        val catMap = cats.associateBy { it.id }

        val currExpenses = txs.filter {
            it.type == TransactionType.EXPENSE && it.timestamp in period.startMillis..period.endMillis
        }
        val prevExpenses = txs.filter {
            it.type == TransactionType.EXPENSE && it.timestamp in prevPeriod.startMillis..prevPeriod.endMillis
        }

        budgetList.map { b ->
            val catName = b.categoryId?.let { LocaleController.localizedCategoryName(catMap[it], loc) }
                ?: loc.getString(R.string.total_budget_label)
            val limitEgp = CurrencyConverter.toEgpMinorDecimal(b.monthlyLimit, b.currency, rates)
            val spentCurr = currExpenses
                .filter { b.categoryId == null || it.categoryId == b.categoryId }
                .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, rates) }
            val rolloverBonus = if (b.rolloverEnabled) {
                val spentPrev = prevExpenses
                    .filter { b.categoryId == null || it.categoryId == b.categoryId }
                    .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, rates) }
                (limitEgp - spentPrev).coerceAtLeast(0L)
            } else {
                0L
            }
            val effectiveLimit = (limitEgp + rolloverBonus).coerceAtLeast(1L)
            val ratio = (spentCurr.toFloat() / effectiveLimit.toFloat()).coerceAtLeast(0f)
            val remaining = (effectiveLimit - spentCurr).coerceAtLeast(0L)
            val perDay = remaining / period.daysRemaining.coerceAtLeast(1)

            BudgetProgressUi(
                budget = b,
                categoryName = catName,
                spentEgpMinor = spentCurr,
                limitEgpMinor = limitEgp,
                effectiveLimitEgpMinor = effectiveLimit,
                rolloverBonusEgpMinor = rolloverBonus,
                ratio = ratio,
                remainingPerDayEgpMinor = perDay,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val forecastState: StateFlow<ForecastResult> = combine(
        transactions,
        budgets,
        localeRatesFlow,
    ) { txs, budgetList, ctx ->
        val prefs = ctx.prefs
        val rates = ctx.ratesDouble
        val ratesBd = ctx.ratesDecimal
        val overallBudget = budgetList.firstOrNull { it.categoryId == null }
        val budgetLimitMinor = when {
            overallBudget != null -> CurrencyConverter.toEgpMinorDecimal(overallBudget.monthlyLimit, overallBudget.currency, ratesBd)
            budgetList.isNotEmpty() -> budgetList.sumOf { CurrencyConverter.toEgpMinorDecimal(it.monthlyLimit, it.currency, ratesBd) }
            else -> null
        }
        ForecastCalculator.calculate(
            transactions = txs,
            fiscalStartDay = prefs.fiscalMonthStartDay,
            budgetLimitMinor = budgetLimitMinor,
            rates = rates,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ForecastResult.InsufficientData(0))

    val burnRateState: StateFlow<BurnRateResult> = combine(
        transactions,
        budgets,
        localeRatesFlow,
    ) { txs, budgetList, ctx ->
        val prefs = ctx.prefs
        val isArabic = isAr()
        val rates = ctx.ratesDecimal
        val overallBudget = budgetList.firstOrNull { it.categoryId == null }
        val budgetLimitMinor = when {
            overallBudget != null -> CurrencyConverter.toEgpMinorDecimal(overallBudget.monthlyLimit, overallBudget.currency, rates)
            budgetList.isNotEmpty() -> budgetList.sumOf { CurrencyConverter.toEgpMinorDecimal(it.monthlyLimit, it.currency, rates) }
            else -> 0L
        }
        val today = LocalDate.now()
        val period = FiscalDateUtils.currentFiscalPeriod(
            startDay = prefs.fiscalMonthStartDay,
            referenceDate = today,
        )
        val periodExpenses = txs.filter { tx ->
            tx.type == TransactionType.EXPENSE && tx.timestamp in period.startMillis..period.endMillis
        }
        val totalSpendMinor = periodExpenses.sumOf { tx ->
            CurrencyConverter.toEgpMinorDecimal(tx.amount, tx.currency, rates)
        }
        val dailyMap = HashMap<LocalDate, Long>()
        for (tx in periodExpenses) {
            val d = java.time.Instant.ofEpochMilli(tx.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val amt = CurrencyConverter.toEgpMinorDecimal(tx.amount, tx.currency, rates)
            dailyMap[d] = (dailyMap[d] ?: 0L) + amt
        }
        BurnRateCalculator.calculate(
            budgetMinor = budgetLimitMinor,
            spendMinor = totalSpendMinor,
            periodStartDate = period.startDate,
            periodEndDate = period.endDate,
            today = today,
            dailyExpenses = dailyMap,
            isArabic = isArabic,
            useArabicDigits = prefs.useArabicDigits,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BurnRateResult(status = BurnRateStatus.INSUFFICIENT_DAYS, summarySentence = ""),
    )

    val smallChangeState: StateFlow<SmallChangeResult> = combine(
        transactions,
        localeRatesFlow,
    ) { txs, ctx ->
        val prefs = ctx.prefs
        val isArabic = isAr()
        val rates = ctx.ratesDouble
        val today = LocalDate.now()
        val period = FiscalDateUtils.currentFiscalPeriod(
            startDay = prefs.fiscalMonthStartDay,
            referenceDate = today,
        )
        val prevPeriodStart = period.startDate.minusMonths(1)
        val prevPeriodEnd = period.startDate.minusDays(1)
        val prevStartMillis = prevPeriodStart.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val prevEndMillis = prevPeriodEnd.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1L
        val prevTxs = txs.filter { it.timestamp in prevStartMillis..prevEndMillis }

        SmallChangeCalculator.calculate(
            transactions = txs,
            thresholdMinor = prefs.smallChangeThresholdMinor,
            periodStartDate = period.startDate,
            periodEndDate = period.endDate,
            today = today,
            rates = rates,
            previousPeriodTransactions = prevTxs,
            isArabic = isArabic,
            useArabicDigits = prefs.useArabicDigits,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SmallChangeResult(2500L, 0, 0L, 0L, 0.0, 0L, 0.0, emptyList(), null, null, ""))

    val installmentMonthState: StateFlow<InstallmentMonthResult> = combine(
        installments,
        allInstallmentPayments,
    ) { instList, payList ->
        InstallmentMonthCalculator.calculate(
            installments = instList,
            payments = payList,
            targetMonth = java.time.YearMonth.now(),
            today = LocalDate.now(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InstallmentMonthResult(java.time.YearMonth.now(), 0L, 0L, 0L, 0L, 0L, 0, emptyList()))

    val weeklySummaryState: StateFlow<WeeklySummaryResult> = combine(
        transactions,
        categories,
        localeRatesFlow,
    ) { txs, cats, ctx ->
        val prefs = ctx.prefs
        val loc = locCtx()
        val isArabic = LocaleController.isArabicActive(loc)
        val localizedCats = cats.map { cat ->
            cat.copy(name = LocaleController.localizedCategoryName(cat, loc))
        }
        WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = localizedCats,
            weekStartDay = DayOfWeek.of(prefs.weekStartDay.coerceIn(1, 7)),
            referenceDate = LocalDate.now(),
            rates = ctx.ratesDouble,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isArabic,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        WeeklySummaryGenerator.generate(emptyList(), emptyList(), isArabic = isAr()),
    )

    private val dailyRuleCommitmentsFlow = combine(
        installments,
        allInstallmentPayments,
        jameyas,
        allJameyaRounds,
    ) { insts, instPays, jameyaList, roundList ->
        DailyRuleCommitmentsSnapshot(insts, instPays, jameyaList, roundList)
    }

    /** Re-emits at local midnight so the daily allowance recalculates without a restart. */
    private val midnightTickFlow: Flow<Unit> = flow {
        while (true) {
            val now = java.time.ZonedDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val waitMs = java.time.Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
            kotlinx.coroutines.delay(waitMs)
            emit(Unit)
        }
    }

    val dailyRuleState: StateFlow<DailyRuleResult> = combine(
        budgets,
        transactions,
        dailyRuleCommitmentsFlow,
        localeRatesFlow,
        midnightTickFlow,
    ) { budgetList, txs, commitments, ctx, _ ->
        val prefs = ctx.prefs
        DailyRuleCalculator.calculate(
            budgets = budgetList,
            transactions = txs,
            installments = commitments.installments,
            installmentPayments = commitments.installmentPayments,
            jameyas = commitments.jameyas,
            jameyaRounds = commitments.jameyaRounds,
            fiscalStartDay = prefs.fiscalMonthStartDay,
            referenceDate = LocalDate.now(),
            rates = ctx.ratesDouble,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isAr(),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DailyRuleCalculator.calculate(
            budgets = emptyList(),
            transactions = emptyList(),
            installments = emptyList(),
            installmentPayments = emptyList(),
            jameyas = emptyList(),
            jameyaRounds = emptyList(),
            fiscalStartDay = 1,
            isArabic = isAr(),
        ),
    )

    private val _applyRulePrompt = MutableStateFlow<ApplyRulePrompt?>(null)
    val applyRulePrompt: StateFlow<ApplyRulePrompt?> = _applyRulePrompt.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    /**
     * آخر حركة اتمسحت، عشان شاشة الرسالة تعرض «تراجع» وتقدر ترجّعها. الحركة بتتفضّى
     * أول ما المستخدم يتراجع أو الرسالة تختفي، فمفيش حاجة قديمة بتفضل معلّقة.
     */
    private val _pendingDeleteUndo = MutableStateFlow<TransactionEntity?>(null)
    val pendingDeleteUndo: StateFlow<TransactionEntity?> = _pendingDeleteUndo.asStateFlow()

    private val _csvPreview = MutableStateFlow<CsvImportPreview?>(null)
    val csvPreview: StateFlow<CsvImportPreview?> = _csvPreview.asStateFlow()

    private val _driveBackups = MutableStateFlow(DriveBackupsUiState())
    val driveBackups: StateFlow<DriveBackupsUiState> = _driveBackups.asStateFlow()

    /** نسخة موجودة على درايف على جهاز فاضي: بنسأل قبل أي استرجاع، ومش بنرجّع لوحدنا أبدًا. */
    private val _driveRestoreOffer = MutableStateFlow<DriveRestoreOffer?>(null)
    val driveRestoreOffer: StateFlow<DriveRestoreOffer?> = _driveRestoreOffer.asStateFlow()
    private var driveRestoreOfferChecked = false

    private val _backupPreview = MutableStateFlow<BackupPreviewUiState?>(null)
    val backupPreview: StateFlow<BackupPreviewUiState?> = _backupPreview.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError.asStateFlow()

    private val _statementImportState = MutableStateFlow(StatementImportUiState())
    val statementImportState: StateFlow<StatementImportUiState> = _statementImportState.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _jameyaLoading = MutableStateFlow(false)
    val jameyaLoading: StateFlow<Boolean> = _jameyaLoading.asStateFlow()

    private val _jameyaError = MutableStateFlow<String?>(null)
    val jameyaError: StateFlow<String?> = _jameyaError.asStateFlow()

    private val _weeklySummaryLoading = MutableStateFlow(false)
    val weeklySummaryLoading: StateFlow<Boolean> = _weeklySummaryLoading.asStateFlow()

    private val _weeklySummaryError = MutableStateFlow<String?>(null)
    val weeklySummaryError: StateFlow<String?> = _weeklySummaryError.asStateFlow()

    private val _priceWatchLoading = MutableStateFlow(false)
    val priceWatchLoading: StateFlow<Boolean> = _priceWatchLoading.asStateFlow()

    private val _priceWatchError = MutableStateFlow<String?>(null)
    val priceWatchError: StateFlow<String?> = _priceWatchError.asStateFlow()

    private val _debtsLoading = MutableStateFlow(false)
    val debtsLoading: StateFlow<Boolean> = _debtsLoading.asStateFlow()

    private val _debtsError = MutableStateFlow<String?>(null)
    val debtsError: StateFlow<String?> = _debtsError.asStateFlow()

    private val _dailyRuleLoading = MutableStateFlow(false)
    val dailyRuleLoading: StateFlow<Boolean> = _dailyRuleLoading.asStateFlow()

    private val _dailyRuleError = MutableStateFlow<String?>(null)
    val dailyRuleError: StateFlow<String?> = _dailyRuleError.asStateFlow()

    private val _challengesLoading = MutableStateFlow(false)
    val challengesLoading: StateFlow<Boolean> = _challengesLoading.asStateFlow()

    private val _challengesError = MutableStateFlow<String?>(null)
    val challengesError: StateFlow<String?> = _challengesError.asStateFlow()

    private val _subscriptionsLoading = MutableStateFlow(false)
    val subscriptionsLoading: StateFlow<Boolean> = _subscriptionsLoading.asStateFlow()

    private val _subscriptionsError = MutableStateFlow<String?>(null)
    val subscriptionsError: StateFlow<String?> = _subscriptionsError.asStateFlow()

    private val _goalExpenseImpact = MutableStateFlow<GoalExpenseDelayResult?>(null)
    val goalExpenseImpact: StateFlow<GoalExpenseDelayResult?> = _goalExpenseImpact.asStateFlow()

    init {
        viewModelScope.launch { prefsRepo.mergeVerifiedBankDefaults() }
        evaluateChallenges(notify = false)
        scanSubscriptions(silent = true)
        viewModelScope.launch {
            exchangeRateRepository?.refreshIfStale()
        }
    }

    fun refreshExchangeRates() {
        val fxRepo = exchangeRateRepository ?: return
        viewModelScope.launch {
            _isFxSyncing.value = true
            _fxErrorMessage.value = null
            when (val res = fxRepo.syncNow()) {
                is ExchangeRateSyncResult.Success -> {
                    _statusMessage.value = locCtx().getString(R.string.fx_sync_success, res.source)
                    refreshWidget()
                }
                is ExchangeRateSyncResult.OfflineFallback -> {
                    _fxErrorMessage.value = res.reason
                    _statusMessage.value = locCtx().getString(R.string.fx_sync_offline)
                }
            }
            _isFxSyncing.value = false
        }
    }

    fun clearFxError() {
        _fxErrorMessage.value = null
    }

    fun setOnboardingCompleted(completed: Boolean = true) {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(completed)
        }
    }

    fun setTutorialCompleted(completed: Boolean = true) {
        viewModelScope.launch {
            prefsRepo.setTutorialCompleted(completed)
        }
    }

    fun dismissGoalImpactSheet() {
        _goalExpenseImpact.value = null
    }

    fun retryDailyRule() {
        _dailyRuleError.value = null
        _dailyRuleLoading.value = false
    }

    fun clearBackupError() {
        _backupError.value = null
    }

    fun setNotificationDisclosureAccepted(accepted: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationDisclosureAccepted(accepted) }
    }

    fun toggleNotificationPackage(packageName: String, enabled: Boolean) {
        viewModelScope.launch { prefsRepo.toggleWhitelistedNotificationPackage(packageName, enabled) }
    }

    fun enableAllDefaultNotificationPackages(enableAll: Boolean) {
        viewModelScope.launch {
            val current = preferences.value
            val updated = if (enableAll) {
                BankAppWhitelist.defaultPackageSet() + current.customNotificationPackages
            } else {
                emptySet()
            }
            prefsRepo.setWhitelistedNotificationPackages(updated)
        }
    }

    fun addCustomNotificationPackage(packageName: String) {
        viewModelScope.launch {
            val added = prefsRepo.addCustomNotificationPackage(packageName)
            _statusMessage.value = locCtx().getString(
                if (added) R.string.vm_notif_pkg_added else R.string.vm_notif_pkg_rejected,
            )
        }
    }

    fun removeCustomNotificationPackage(packageName: String) {
        viewModelScope.launch {
            prefsRepo.removeCustomNotificationPackage(packageName)
            _statusMessage.value = locCtx().getString(R.string.vm_notif_pkg_removed)
        }
    }

    fun unlockApp() {
        _isAppUnlocked.value = true
    }

    fun lockApp() {
        _isAppUnlocked.value = false
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissApplyRulePrompt() {
        _applyRulePrompt.value = null
    }

    fun confirmApplyRuleToAll(applyToAll: Boolean) {
        val prompt = _applyRulePrompt.value ?: return
        _applyRulePrompt.value = null
        viewModelScope.launch {
            val learned = repository.applyCategoryToMerchant(prompt.merchant, prompt.newCategoryId, applyToAll)
            if (applyToAll) {
                _statusMessage.value = locCtx().getString(R.string.vm_rule_auto_saved, prompt.merchant)
            } else if (learned) {
                _statusMessage.value = locCtx().getString(R.string.vm_rule_learned, prompt.merchant)
            }
        }
    }

    suspend fun getTransactionById(id: Long): TransactionEntity? = repository.getTransactionById(id)

    suspend fun getTransactionItems(transactionId: Long): List<TransactionItemEntity> =
        repository.getTransactionItems(transactionId)

    fun saveTransaction(
        existingId: Long? = null,
        amountMinor: Long,
        currency: String,
        type: TransactionType,
        categoryId: Long,
        merchant: String,
        note: String,
        timestamp: Long,
        accountId: Long,
        source: TransactionSource = TransactionSource.MANUAL,
        rawText: String? = null,
        receiptImagePath: String? = null,
        items: List<TransactionItemInput>? = null,
        previousCategoryId: Long? = null,
    ) {
        viewModelScope.launch {
            val cleanMerchant = merchant.trim()
            val finalCatId = if (categoryId <= 0L) {
                repository.categorizer.suggestCategory(cleanMerchant, type)
            } else {
                categoryId
            }

            if (existingId != null && existingId > 0L) {
                val old = repository.getTransactionById(existingId)
                val updated = (old ?: TransactionEntity(
                    id = existingId,
                    amount = amountMinor,
                    currency = currency,
                    type = type,
                    categoryId = finalCatId,
                    accountId = accountId,
                )).copy(
                    amount = amountMinor,
                    currency = currency,
                    type = type,
                    categoryId = finalCatId,
                    merchant = cleanMerchant,
                    note = note.trim(),
                    timestamp = timestamp,
                    accountId = accountId,
                    needsReview = false,
                    receiptImagePath = receiptImagePath ?: old?.receiptImagePath,
                )
                repository.updateTransaction(updated)
                if (items != null) repository.replaceTransactionItems(existingId, items)

                val prevCat = previousCategoryId ?: old?.categoryId
                if (prevCat != null && prevCat != finalCatId && cleanMerchant.length >= 2) {
                    val catName = LocaleController.localizedCategoryName(
                        categories.value.firstOrNull { it.id == finalCatId },
                        locCtx(),
                    )
                    _applyRulePrompt.value = ApplyRulePrompt(cleanMerchant, finalCatId, catName)
                }
            } else {
                val newId = repository.saveTransaction(
                    TransactionEntity(
                        amount = amountMinor,
                        currency = currency,
                        type = type,
                        categoryId = finalCatId,
                        merchant = cleanMerchant,
                        note = note.trim(),
                        timestamp = timestamp,
                        source = source,
                        rawText = rawText,
                        confidence = 1.0f,
                        needsReview = false,
                        accountId = accountId,
                        receiptImagePath = receiptImagePath,
                    )
                )
                if (items != null && newId > 0L) repository.replaceTransactionItems(newId, items)
                if (type == TransactionType.EXPENSE && amountMinor > 0L) {
                    val tracked = GoalDelayCalculator.pickTrackedGoal(repository.getSavingsGoalsSnapshot())
                    if (tracked != null) {
                        val currentPrefs = preferences.value
                        val egpMinor = CurrencyConverter.toEgpMinorDecimal(amountMinor, currency, fxBigDecimalRates.value)
                        _goalExpenseImpact.value = GoalDelayCalculator.calculateExpenseDelay(
                            goal = tracked,
                            expenseMinor = egpMinor,
                            useArabicDigits = currentPrefs.useArabicDigits,
                            isPrivacyMasked = currentPrefs.isPrivacyMaskEnabled,
                            isArabic = isAr(),
                        )
                    }
                }
            }
            refreshWidget()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            refreshWidget()
            // الرسالة بقت هي نفسها زرار التراجع، مش رسالة حذف لوحدها.
            _pendingDeleteUndo.value = tx
        }
    }

    /** «تراجع»: الحركة بترجع بنفس رقمها وبياناتها. */
    fun undoDeleteTransaction() {
        val tx = _pendingDeleteUndo.value ?: return
        _pendingDeleteUndo.value = null
        viewModelScope.launch {
            repository.restoreTransaction(tx)
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_tx_restored)
        }
    }

    /** المستخدم ساب الرسالة تعدّي: الحذف بيتم زي ما هو. */
    fun dismissDeleteUndo() {
        _pendingDeleteUndo.value = null
    }

    fun approveReviewedTransaction(tx: TransactionEntity, newCategoryId: Long? = null) {
        viewModelScope.launch {
            val targetCat = newCategoryId ?: tx.categoryId
            val updated = tx.copy(categoryId = targetCat, needsReview = false)
            repository.approveReviewedTransaction(updated)
            if (newCategoryId != null && newCategoryId != tx.categoryId && tx.merchant.length >= 2) {
                val catName = LocaleController.localizedCategoryName(
                    categories.value.firstOrNull { it.id == targetCat },
                    locCtx(),
                )
                _applyRulePrompt.value = ApplyRulePrompt(tx.merchant, targetCat, catName)
            }
            refreshWidget()
        }
    }

    /**
     * Saves every transaction read out of one screenshot. Each block goes through the same
     * parser, duplicate check and categoriser as a pasted message, so a screenshot cannot create
     * a transaction twice.
     */
    fun importScreenshotBlocks(
        blocks: List<com.qirshak.app.domain.parser.ScreenshotBlock>,
        onDone: (saved: Int, duplicates: Int, ignored: Int) -> Unit,
    ) {
        viewModelScope.launch {
            var saved = 0
            var duplicates = 0
            var ignored = 0
            for (block in blocks) {
                val result = runCatching {
                    repository.parseAndSaveSms(
                        rawBody = block.text,
                        sender = block.bankName.orEmpty(),
                        timestampMillis = System.currentTimeMillis(),
                        notifyUser = false,
                        bankName = block.bankName,
                    )
                }.getOrNull()
                when (result) {
                    is SmsSaveResult.Saved -> saved++
                    SmsSaveResult.Duplicate -> duplicates++
                    is SmsSaveResult.Ignored -> ignored++
                    null -> ignored++
                }
            }
            refreshWidget()
            onDone(saved, duplicates, ignored)
        }
    }

    fun parseAndSaveSms(rawText: String, sender: String, onDone: (SmsSaveResult) -> Unit) {
        viewModelScope.launch {
            val loc = locCtx()
            val result = repository.parseAndSaveSms(rawText, sender, System.currentTimeMillis(), notifyUser = true)
            when (result) {
                is SmsSaveResult.Saved -> {
                    refreshWidget()
                    _statusMessage.value = loc.getString(R.string.vm_sms_saved, result.categoryName)
                }
                SmsSaveResult.Duplicate -> _statusMessage.value = loc.getString(R.string.vm_sms_duplicate)
                is SmsSaveResult.Ignored -> {
                    _statusMessage.value = when (result.reason) {
                        IgnoreReason.OTP -> loc.getString(R.string.vm_sms_ignored_otp)
                        IgnoreReason.PROMO_OR_NO_TRANSACTION -> loc.getString(R.string.vm_sms_ignored_promo)
                        IgnoreReason.NO_AMOUNT -> loc.getString(R.string.vm_sms_ignored_no_amount)
                        IgnoreReason.BILL_DETECTED -> loc.getString(R.string.vm_sms_ignored_bill)
                    }
                }
            }
            onDone(result)
        }
    }

    fun parseVoiceTranscript(transcript: String): VoiceParseResult =
        voiceParser.parse(transcript, categoryRules.value)

    fun parseReceiptText(rawText: String): ReceiptParseResult =
        receiptParser.parse(rawText, categoryRules.value)

    suspend fun suggestCategory(merchant: String, type: TransactionType): Long =
        repository.categorizer.suggestCategory(merchant, type)

    fun saveBudget(categoryId: Long?, monthlyLimitMinor: Long, rollover: Boolean, existingId: Long = 0L) {
        viewModelScope.launch {
            repository.saveBudget(
                BudgetEntity(
                    id = existingId,
                    categoryId = categoryId,
                    monthlyLimit = monthlyLimitMinor,
                    currency = "EGP",
                    rolloverEnabled = rollover,
                )
            )
            _statusMessage.value = locCtx().getString(R.string.vm_budget_saved)
            refreshWidget()
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            refreshWidget()
        }
    }

    fun addInstallment(
        title: String,
        monthlyAmountMinor: Long,
        monthsCount: Int,
        dayOfMonth: Int,
        remindDaysBefore: Int,
        startDate: Long = System.currentTimeMillis(),
    ) {
        viewModelScope.launch {
            repository.addInstallment(
                InstallmentEntity(
                    title = title.trim(),
                    totalAmount = monthlyAmountMinor * monthsCount,
                    monthlyAmount = monthlyAmountMinor,
                    startDate = startDate,
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    monthsCount = monthsCount.coerceAtLeast(1),
                    paidCount = 0,
                    categoryId = 13L,
                    remindDaysBefore = remindDaysBefore.coerceIn(0, 15),
                )
            )
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_installment_added)
        }
    }

    fun markInstallmentPaid(installment: InstallmentEntity) {
        viewModelScope.launch {
            repository.markInstallmentPaid(installment)
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_installment_paid)
        }
    }

    fun markInstallmentPaidById(installmentId: Long) {
        val target = installments.value.firstOrNull { it.id == installmentId } ?: return
        markInstallmentPaid(target)
    }

    fun deleteInstallment(installment: InstallmentEntity) {
        viewModelScope.launch {
            repository.deleteInstallment(installment)
            refreshWidget()
        }
    }

    fun saveSavingsGoal(
        title: String,
        targetMinor: Long,
        initialSavedMinor: Long,
        deadlineDays: Int?,
        monthlyContributionMinor: Long = 0L,
        isPrimary: Boolean = false,
    ) {
        viewModelScope.launch {
            val deadlineMillis = deadlineDays?.let { days ->
                java.time.LocalDate.now()
                    .plusDays(days.toLong())
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }
            repository.saveSavingsGoal(
                SavingsGoalEntity(
                    title = title,
                    targetAmountMinor = targetMinor,
                    savedAmountMinor = initialSavedMinor.coerceAtLeast(0L),
                    deadlineMillis = deadlineMillis,
                    monthlyContributionMinor = monthlyContributionMinor.coerceAtLeast(0L),
                    isPrimary = isPrimary,
                )
            )
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_goal_saved)
        }
    }

    fun setPrimarySavingsGoal(goalId: Long) {
        viewModelScope.launch {
            repository.setPrimarySavingsGoal(goalId)
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_goal_primary_set)
        }
    }

    fun contributeToSavingsGoal(goal: SavingsGoalEntity, addedMinor: Long) {
        viewModelScope.launch {
            repository.contributeToSavingsGoal(goal, addedMinor)
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_goal_contribution_added)
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
            refreshWidget()
        }
    }

    fun observeInstallmentPayments(installmentId: Long): Flow<List<InstallmentPaymentEntity>> =
        repository.observeInstallmentPayments(installmentId)

    fun observeJameyaMembers(jameyaId: Long): Flow<List<JameyaMemberEntity>> =
        repository.observeJameyaMembers(jameyaId)

    fun observeJameyaRounds(jameyaId: Long): Flow<List<JameyaRoundEntity>> =
        repository.observeJameyaRounds(jameyaId)

    fun syncJameyaWithTransactions() {
        viewModelScope.launch {
            _jameyaLoading.value = true
            _jameyaError.value = null
            runCatching {
                repository.syncJameyaRoundsWithTransactions()
            }.onFailure { err ->
                _jameyaError.value = err.localizedMessage ?: locCtx().getString(R.string.vm_jameya_sync_error)
            }
            _jameyaLoading.value = false
        }
    }

    fun clearJameyaError() {
        _jameyaError.value = null
    }

    fun createEnvelope(name: String, note: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.createEnvelope(name.trim(), note.trim()) }
                .onSuccess { _statusMessage.value = locCtx().getString(R.string.envelope_saved) }
                .onFailure { err -> _statusMessage.value = err.message }
        }
    }

    fun addEnvelopeEntry(envelopeId: Long, amountMinor: Long, isSpend: Boolean, note: String) {
        if (amountMinor <= 0L) return
        viewModelScope.launch {
            runCatching {
                repository.addEnvelopeEntry(
                    envelopeId = envelopeId,
                    amountMinor = com.qirshak.app.domain.envelope.EnvelopeCalculator
                        .signedAmount(amountMinor, isSpend),
                    note = note.trim(),
                )
            }.onSuccess { _statusMessage.value = locCtx().getString(R.string.envelope_saved) }
                .onFailure { err -> _statusMessage.value = err.message }
        }
    }

    fun deleteEnvelope(id: Long) {
        viewModelScope.launch { runCatching { repository.deleteEnvelope(id) } }
    }

    fun addItemPrice(
        name: String,
        unit: String,
        quantity: Double,
        totalMinor: Long,
        unitPriceMinor: Long,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addItemPrice(
                    ItemPriceEntity(
                        itemKey = com.qirshak.app.domain.unitprice.UnitPriceCalculator.itemKey(name),
                        displayName = name.trim(),
                        unit = unit,
                        quantity = quantity,
                        totalMinor = totalMinor,
                        unitPriceMinor = unitPriceMinor,
                    ),
                )
            }.onSuccess {
                _statusMessage.value = locCtx().getString(R.string.unit_price_saved)
            }.onFailure { err -> _statusMessage.value = err.message }
        }
    }

    fun deleteItemPrice(id: Long) {
        viewModelScope.launch { runCatching { repository.deleteItemPrice(id) } }
    }

    fun saveEllemma(
        id: Long,
        title: String,
        totalMinor: Long,
        note: String,
        people: List<EllemmaPersonEntity>,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveEllemmaSession(
                    id = id,
                    title = title,
                    totalMinor = totalMinor,
                    note = note,
                    people = people,
                )
            }.onSuccess {
                _statusMessage.value = locCtx().getString(R.string.ellemma_saved)
            }.onFailure { err ->
                _statusMessage.value = err.message
            }
        }
    }

    fun deleteEllemma(id: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteEllemmaSession(id) }
                .onSuccess { _statusMessage.value = locCtx().getString(R.string.ellemma_deleted) }
                .onFailure { err -> _statusMessage.value = err.message }
        }
    }

    fun createJameya(
        name: String,
        monthlyAmountMinor: Long,
        currency: String,
        startDateEpochDay: Long,
        payoutDayOfMonth: Int,
        myTurnIndex: Int,
        reminderDaysBefore: Int,
        note: String,
        members: List<QirshakRepository.JameyaMemberInput>,
    ) {
        viewModelScope.launch {
            _jameyaLoading.value = true
            _jameyaError.value = null
            val loc = locCtx()
            runCatching {
                repository.createJameya(
                    name = name,
                    monthlyAmountMinor = monthlyAmountMinor,
                    currency = currency,
                    startDateEpochDay = startDateEpochDay,
                    payoutDayOfMonth = payoutDayOfMonth,
                    myTurnIndex = myTurnIndex,
                    reminderDaysBefore = reminderDaysBefore,
                    note = note,
                    members = members,
                )
            }.onSuccess {
                refreshWidget()
                _statusMessage.value = loc.getString(R.string.vm_jameya_saved)
            }.onFailure { err ->
                _jameyaError.value = err.localizedMessage ?: loc.getString(R.string.vm_jameya_save_error)
            }
            _jameyaLoading.value = false
        }
    }

    fun updateJameyaMembers(
        jameyaId: Long,
        newMembers: List<QirshakRepository.JameyaMemberInput>,
        newMyTurnIndex: Int,
    ) {
        viewModelScope.launch {
            _jameyaLoading.value = true
            _jameyaError.value = null
            val loc = locCtx()
            val res = repository.updateJameyaMembers(jameyaId, newMembers, newMyTurnIndex)
            res.onSuccess {
                refreshWidget()
                _statusMessage.value = loc.getString(R.string.vm_jameya_members_updated)
            }.onFailure { err ->
                val msg = err.message ?: loc.getString(R.string.vm_jameya_members_error)
                _jameyaError.value = msg
                _statusMessage.value = msg
            }
            _jameyaLoading.value = false
        }
    }

    fun payJameyaRound(jameya: JameyaEntity, round: JameyaRoundEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.payJameyaRound(jameya, round)
            }.onSuccess {
                refreshWidget()
                _statusMessage.value = loc.getString(R.string.vm_jameya_paid)
            }.onFailure { err ->
                _jameyaError.value = err.localizedMessage ?: loc.getString(R.string.vm_jameya_pay_error)
            }
        }
    }

    fun receiveJameyaPayout(jameya: JameyaEntity, round: JameyaRoundEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.receiveJameyaPayout(jameya, round)
            }.onSuccess {
                refreshWidget()
                _statusMessage.value = loc.getString(R.string.vm_jameya_received)
            }.onFailure { err ->
                _jameyaError.value = err.localizedMessage ?: loc.getString(R.string.vm_jameya_receive_error)
            }
        }
    }

    fun toggleJameyaClosed(jameya: JameyaEntity, close: Boolean) {
        viewModelScope.launch {
            repository.closeOrReopenJameya(jameya, close)
            refreshWidget()
            _statusMessage.value = locCtx().getString(
                if (close) R.string.vm_jameya_closed else R.string.vm_jameya_reopened,
            )
        }
    }

    fun deleteJameya(jameya: JameyaEntity) {
        viewModelScope.launch {
            repository.deleteJameya(jameya)
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_jameya_deleted)
        }
    }

    // --- Price Watch (Band 3) ---

    fun observePricePoints(watchId: Long): Flow<List<PricePointEntity>> =
        repository.observePricePoints(watchId)

    fun clearPriceWatchError() {
        _priceWatchError.value = null
        _priceWatchLoading.value = false
    }

    fun createPriceWatch(name: String, keywords: String, unitLabel: String, categoryId: Long?) {
        viewModelScope.launch {
            _priceWatchLoading.value = true
            _priceWatchError.value = null
            val loc = locCtx()
            runCatching {
                repository.createPriceWatch(name, keywords, unitLabel, categoryId)
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_watch_added)
            }.onFailure { err ->
                _priceWatchError.value = err.localizedMessage ?: loc.getString(R.string.vm_watch_save_error)
            }
            _priceWatchLoading.value = false
        }
    }

    fun deletePriceWatch(watch: PriceWatchEntity) {
        viewModelScope.launch {
            repository.deletePriceWatch(watch)
            _statusMessage.value = locCtx().getString(R.string.vm_watch_deleted)
        }
    }

    fun addManualPricePoint(watchId: Long, totalMinor: Long, qty: Double, dateMillis: Long, note: String) {
        viewModelScope.launch {
            repository.addManualPricePoint(watchId, totalMinor, qty, dateMillis, note)
            _statusMessage.value = locCtx().getString(R.string.vm_watch_point_added)
        }
    }

    fun deletePricePoint(point: PricePointEntity) {
        viewModelScope.launch {
            repository.deletePricePoint(point)
            _statusMessage.value = locCtx().getString(R.string.vm_watch_point_deleted)
        }
    }

    suspend fun previewHistoricalPriceMatches(watch: PriceWatchEntity): List<TransactionEntity> =
        repository.previewHistoricalPriceMatches(watch)

    fun applyHistoricalPriceMatches(watch: PriceWatchEntity, selected: List<TransactionEntity>) {
        viewModelScope.launch {
            val count = repository.applyHistoricalPriceMatches(watch, selected)
            _statusMessage.value = locCtx().resources.getQuantityString(R.plurals.vm_watch_linked_txs, count, count)
        }
    }

    // --- Debts Ledger (Band 4) ---

    fun clearDebtsError() {
        _debtsError.value = null
        _debtsLoading.value = false
    }

    fun createDebt(
        personName: String,
        phone: String?,
        direction: DebtDirection,
        amountMinor: Long,
        currency: String,
        dueDateEpochDay: Long?,
        note: String,
    ) {
        viewModelScope.launch {
            _debtsLoading.value = true
            _debtsError.value = null
            val loc = locCtx()
            runCatching {
                repository.createDebt(
                    personName = personName,
                    phone = phone,
                    direction = direction,
                    amountMinor = amountMinor,
                    currency = currency,
                    dueDateEpochDay = dueDateEpochDay,
                    note = note,
                )
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_debt_saved)
            }.onFailure { err ->
                _debtsError.value = err.localizedMessage ?: loc.getString(R.string.vm_debt_save_error)
            }
            _debtsLoading.value = false
        }
    }

    fun recordDebtPayment(
        debt: DebtEntity,
        amountMinor: Long,
        dateMillis: Long,
        note: String,
        alsoLogTransaction: Boolean,
    ) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.recordDebtPayment(
                    debt = debt,
                    amountMinor = amountMinor,
                    dateMillis = dateMillis,
                    note = note,
                    alsoLogTransaction = alsoLogTransaction,
                )
            }.onSuccess {
                if (alsoLogTransaction) refreshWidget()
                _statusMessage.value = loc.getString(R.string.vm_debt_payment_saved)
            }.onFailure { err ->
                _debtsError.value = err.localizedMessage ?: loc.getString(R.string.vm_debt_payment_error)
            }
        }
    }

    fun deleteDebtPayment(payment: DebtPaymentEntity) {
        viewModelScope.launch {
            repository.deleteDebtPayment(payment)
            _statusMessage.value = locCtx().getString(R.string.vm_debt_payment_deleted)
        }
    }

    fun toggleDebtSettled(debt: DebtEntity, settle: Boolean) {
        viewModelScope.launch {
            repository.toggleDebtSettled(debt, settle)
            _statusMessage.value = locCtx().getString(
                if (settle) R.string.vm_debt_settled else R.string.vm_debt_reopened,
            )
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
            _statusMessage.value = locCtx().getString(R.string.vm_debt_deleted)
        }
    }

    // --- No-Spend Challenges & Achievements (Band 6) ---

    fun evaluateChallenges(notify: Boolean = false) {
        viewModelScope.launch {
            _challengesError.value = null
            runCatching {
                repository.evaluateAllChallenges(notifyUser = notify)
            }.onFailure { err ->
                _challengesError.value = err.localizedMessage ?: locCtx().getString(R.string.vm_challenges_error)
            }
        }
    }

    fun retryChallenges() {
        viewModelScope.launch {
            _challengesLoading.value = true
            _challengesError.value = null
            runCatching {
                repository.evaluateAllChallenges(notifyUser = false)
            }.onFailure { err ->
                _challengesError.value = err.localizedMessage ?: locCtx().getString(R.string.vm_challenges_error)
            }
            _challengesLoading.value = false
        }
    }

    fun createChallenge(
        title: String,
        type: ChallengeType,
        mode: ChallengeMode,
        blockedCategoryIds: Set<Long>,
    ) {
        viewModelScope.launch {
            _challengesLoading.value = true
            _challengesError.value = null
            val loc = locCtx()
            runCatching {
                repository.createChallenge(
                    title = title,
                    type = type,
                    mode = mode,
                    blockedCategoryIds = blockedCategoryIds,
                )
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_challenge_started)
            }.onFailure { err ->
                _challengesError.value = err.localizedMessage ?: loc.getString(R.string.vm_challenge_start_error)
            }
            _challengesLoading.value = false
        }
    }

    fun deleteChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.deleteChallenge(challenge)
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_challenge_deleted)
            }.onFailure { err ->
                _challengesError.value = err.localizedMessage ?: loc.getString(R.string.vm_challenge_delete_error)
            }
        }
    }

    // --- Silent Bill Subscriptions (Band 1) ---

    fun scanSubscriptions(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _subscriptionsLoading.value = true
            _subscriptionsError.value = null
            val loc = locCtx()
            runCatching {
                repository.scanAndSuggestSubscriptions()
            }.onSuccess { count ->
                if (!silent) {
                    _statusMessage.value = if (count > 0) {
                        loc.resources.getQuantityString(R.plurals.vm_subs_found, count, count)
                    } else {
                        loc.getString(R.string.vm_subs_none_found)
                    }
                }
            }.onFailure { err ->
                _subscriptionsError.value = err.localizedMessage ?: loc.getString(R.string.vm_subs_scan_error)
            }
            if (!silent) _subscriptionsLoading.value = false
        }
    }

    fun confirmSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.confirmSubscription(sub)
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_sub_confirmed)
            }.onFailure { err ->
                _subscriptionsError.value = err.localizedMessage ?: loc.getString(R.string.vm_sub_confirm_error)
            }
        }
    }

    fun dismissSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.dismissSubscription(sub)
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_sub_dismissed)
            }.onFailure { err ->
                _subscriptionsError.value = err.localizedMessage ?: loc.getString(R.string.vm_sub_dismiss_error)
            }
        }
    }

    fun deleteSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val loc = locCtx()
            runCatching {
                repository.deleteSubscription(sub)
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_sub_stopped)
            }.onFailure { err ->
                _subscriptionsError.value = err.localizedMessage ?: loc.getString(R.string.vm_sub_delete_error)
            }
        }
    }

    fun retrySubscriptions() {
        _subscriptionsError.value = null
        scanSubscriptions(silent = false)
    }

    fun setSmallChangeThreshold(minor: Long) {
        viewModelScope.launch {
            prefsRepo.setSmallChangeThresholdMinor(minor)
        }
    }

    fun saveRule(pattern: String, categoryId: Long, isRegex: Boolean = false) {
        viewModelScope.launch {
            repository.saveRule(
                MerchantRuleEntity(
                    pattern = pattern.trim(),
                    categoryId = categoryId,
                    isRegex = isRegex,
                )
            )
            _statusMessage.value = locCtx().getString(R.string.vm_rule_saved)
        }
    }

    fun deleteRule(rule: MerchantRuleEntity) {
        viewModelScope.launch { repository.deleteRule(rule) }
    }

    fun updateRule(rule: MerchantRuleEntity) {
        viewModelScope.launch {
            repository.updateRule(rule)
            _statusMessage.value = locCtx().getString(R.string.vm_rule_updated)
        }
    }

    fun teachMerchantRule(merchant: String, categoryId: Long, isRegex: Boolean = false) {
        viewModelScope.launch {
            repository.teachCategoryRule(merchant, categoryId)
            _statusMessage.value = locCtx().getString(R.string.vm_rule_saved_for, merchant)
        }
    }

    fun saveCategoryRule(pattern: String, categoryId: Long) {
        viewModelScope.launch {
            repository.saveCategoryRule(
                CategoryRuleEntity(
                    pattern = pattern.trim(),
                    matchType = "CONTAINS",
                    categoryId = categoryId,
                )
            )
            repository.saveRule(
                MerchantRuleEntity(
                    pattern = pattern.trim(),
                    categoryId = categoryId,
                )
            )
            _statusMessage.value = locCtx().getString(R.string.vm_rule_cat_saved)
        }
    }

    fun updateCategoryRule(rule: CategoryRuleEntity) {
        viewModelScope.launch {
            repository.updateCategoryRule(rule)
            _statusMessage.value = locCtx().getString(R.string.vm_rule_updated)
        }
    }

    fun deleteCategoryRule(rule: CategoryRuleEntity) {
        viewModelScope.launch {
            repository.deleteCategoryRule(rule)
            _statusMessage.value = locCtx().getString(R.string.vm_rule_deleted)
        }
    }

    fun teachCategoryRule(pattern: String, categoryId: Long) {
        viewModelScope.launch {
            repository.teachCategoryRule(pattern, categoryId)
            _statusMessage.value = locCtx().getString(R.string.vm_rule_saved_for, pattern)
        }
    }

    fun parseStatementText(content: String, sourceName: String? = null) {
        viewModelScope.launch {
            val loc = locCtx()
            val resolvedSource = sourceName ?: loc.getString(R.string.vm_stmt_pasted_source)
            _statementImportState.value = StatementImportUiState(isParsing = true, sourceName = resolvedSource)
            try {
                val next = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val existing = repository.getAllTransactionsSnapshot()
                    val categoryRules = repository.getCategoryRulesSnapshot()
                    val result = statementParser.parseStatement(
                        rawContent = content,
                        existingTransactions = existing,
                        categoryRules = categoryRules,
                    )
                    if (result.rows.isEmpty()) {
                        StatementImportUiState(
                            isParsing = false,
                            sourceName = resolvedSource,
                            errorMessage = result.errors.firstOrNull() ?: loc.getString(R.string.vm_stmt_none_found),
                        )
                    } else {
                        StatementImportUiState(
                            isParsing = false,
                            sourceName = resolvedSource,
                            parseResult = result,
                            currentRows = result.rows,
                        )
                    }
                }
                _statementImportState.value = next
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                _statementImportState.value = StatementImportUiState(
                    isParsing = false,
                    sourceName = resolvedSource,
                    errorMessage = loc.getString(R.string.vm_stmt_none_found),
                )
            }
        }
    }

    /**
     * قراءة ملف كشف حساب أو ملف إكسل من تطبيق تاني.
     *
     * كل الشغل التقيل — فتح الملف، فك ضغط الإكسل، تحليل الصفوف — بيحصل على IO، وأي خطأ
     * بيظهر كرسالة على شاشة الاستيراد. قبل كده كان بيحصل على الـmain thread ومن غير حارس،
     * فأي ملف غريب أو ذاكرة قليلة كانت بتقفل التطبيق وترجّع المستخدم للشاشة الرئيسية.
     */
    fun parseStatementFile(uri: Uri, sourceName: String) {
        viewModelScope.launch {
            val loc = locCtx()
            _statementImportState.value = StatementImportUiState(isParsing = true, sourceName = sourceName)
            try {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    readAndImportStatementFile(uri, sourceName, loc)
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                _statementImportState.value = StatementImportUiState(
                    isParsing = false,
                    sourceName = sourceName,
                    errorMessage = loc.getString(R.string.vm_stmt_file_read_error),
                )
            }
        }
    }

    /** نوع الملف بيتحدد من محتواه: ملف إكسل من غير امتداد لازم يتقرا كإكسل برضه. */
    private suspend fun readAndImportStatementFile(uri: Uri, sourceName: String, loc: Context) {
        val bytes = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                readAtMost(stream, MAX_IMPORT_BYTES)
            }
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = loc.getString(R.string.vm_stmt_file_read_error),
            )
            return
        }

        val lowerName = sourceName.lowercase()
        val zip = isZipArchive(bytes)
        val namedSpreadsheet = lowerName.endsWith(".xlsx") || lowerName.endsWith(".xlsm") ||
            lowerName.endsWith(".xls") || lowerName.endsWith(".csv")

        if (isOldExcelFile(bytes)) {
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = loc.getString(R.string.vm_stmt_old_excel),
            )
            return
        }

        if (zip || namedSpreadsheet) {
            if (parseSpreadsheetImport(bytes, sourceName)) return
            // ملف إكسل اتقرا ومفيهوش جدول مفهوم: مش هنكمّل على قارئ النصوص،
            // لأن بايتات الـzip هتطلع كلام غير مفهوم.
            if (zip || lowerName.endsWith(".xlsx") || lowerName.endsWith(".xlsm")) {
                if (_statementImportState.value.errorMessage == null) {
                    _statementImportState.value = StatementImportUiState(
                        isParsing = false,
                        sourceName = sourceName,
                        errorMessage = loc.getString(R.string.vm_stmt_none_found),
                    )
                }
                return
            }
        }

        val textContent: String? = when {
            isPdfFile(bytes) || lowerName.endsWith(".pdf") -> {
                when (val pdfRes = PdfExtractor.extractText(appContext, uri)) {
                    is PdfExtractResult.Success -> pdfRes.text
                    is PdfExtractResult.Error -> {
                        _statementImportState.value = StatementImportUiState(
                            isParsing = false,
                            sourceName = sourceName,
                            errorMessage = pdfRes.message,
                        )
                        return
                    }
                    PdfExtractResult.LibraryNotAvailable -> {
                        _statementImportState.value = StatementImportUiState(
                            isParsing = false,
                            sourceName = sourceName,
                            errorMessage = loc.getString(R.string.vm_stmt_no_pdf),
                        )
                        return
                    }
                }
            }
            isImageFile(bytes) -> {
                // صورة من نفس زرار الاستيراد: بتتقرا على الجهاز وبعدها نفس معاينة الحركات.
                val text = readImageForImport(bytes)
                if (text.isNullOrBlank()) {
                    _statementImportState.value = StatementImportUiState(
                        isParsing = false,
                        sourceName = sourceName,
                        errorMessage = loc.getString(R.string.vm_stmt_image_unreadable),
                    )
                    return
                }
                text
            }
            else -> {
                val streamResult = runCatching {
                    statementParser.readStreamWithEncoding(java.io.ByteArrayInputStream(bytes))
                }.getOrElse { Result.failure<String>(it) }
                if (streamResult.isFailure) {
                    _statementImportState.value = StatementImportUiState(
                        isParsing = false,
                        sourceName = sourceName,
                        errorMessage = streamResult.exceptionOrNull()?.localizedMessage
                            ?: loc.getString(R.string.vm_stmt_file_read_error),
                    )
                    return
                }
                streamResult.getOrNull()
            }
        }

        if (textContent.isNullOrBlank()) {
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = loc.getString(R.string.vm_stmt_file_empty),
            )
            return
        }

        val existing = repository.getAllTransactionsSnapshot()
        val categoryRules = repository.getCategoryRulesSnapshot()
        val result = statementParser.parseStatement(
            rawContent = textContent,
            existingTransactions = existing,
            categoryRules = categoryRules,
        )
        if (result.rows.isEmpty()) {
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = result.errors.firstOrNull() ?: loc.getString(R.string.vm_stmt_none_found),
            )
        } else {
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                parseResult = result,
                currentRows = result.rows,
            )
        }
    }

    /**
     * صورة (فاتورة أو لقطة رسالة بنك) بتتفك بحجم محدود قبل القراءة، وبتتحوّل نص بنفس
     * محرك القراءة المحلي. لو الصورة مش مقروءة بترجع null والشاشة بتقول للمستخدم.
     */
    private suspend fun readImageForImport(bytes: ByteArray): String? {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sample = ImportBytes.sampleSizeFor(bounds.outWidth, bounds.outHeight, MAX_IMAGE_SIDE)
        val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = runCatching {
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }.getOrNull() ?: return null
        return try {
            readImageText(decoded)
        } finally {
            runCatching { decoded.recycle() }
        }
    }

    private fun isImageFile(bytes: ByteArray): Boolean = ImportBytes.isImage(bytes)

    /** بيقرا الملف على أجزاء وبيرفض اللي أكبر من الحد، بدل ما يقرا بايتات من غير سقف. */
    private fun readAtMost(stream: java.io.InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw java.io.IOException("import file is larger than the limit")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun isZipArchive(bytes: ByteArray): Boolean = ImportBytes.isZip(bytes)

    private fun isOldExcelFile(bytes: ByteArray): Boolean = ImportBytes.isOldExcel(bytes)

    private fun isPdfFile(bytes: ByteArray): Boolean = ImportBytes.isPdf(bytes)

    private val MAX_IMPORT_BYTES: Int = 24 * 1024 * 1024

    /** أطول ضلع في الصورة اللي بتتحوّل نص: أكبر من كده مفيش فايدة وبيستهلك ذاكرة. */
    private val MAX_IMAGE_SIDE: Int = 2000

    fun toggleStatementRowSelection(rawIndex: Int) {
        val current = _statementImportState.value.currentRows
        val updated = current.map { row ->
            if (row.rawIndex == rawIndex) row.copy(isSelected = !row.isSelected) else row
        }
        _statementImportState.value = _statementImportState.value.copy(currentRows = updated)
    }

    fun selectAllStatementRows(selectAll: Boolean) {
        val current = _statementImportState.value.currentRows
        val updated = current.map { it.copy(isSelected = selectAll) }
        _statementImportState.value = _statementImportState.value.copy(currentRows = updated)
    }

    fun selectNewStatementRowsOnly() {
        val current = _statementImportState.value.currentRows
        val updated = current.map { it.copy(isSelected = !it.isDuplicate) }
        _statementImportState.value = _statementImportState.value.copy(currentRows = updated)
    }

    fun updateStatementRowCategory(rawIndex: Int, newCategoryId: Long) {
        val current = _statementImportState.value.currentRows
        val updated = current.map { row ->
            if (row.rawIndex == rawIndex) row.copy(suggestedCategoryId = newCategoryId) else row
        }
        _statementImportState.value = _statementImportState.value.copy(currentRows = updated)
    }

    fun saveSelectedStatementTransactions(accountId: Long, onDone: (savedCount: Int) -> Unit) {
        val state = _statementImportState.value
        val selected = state.currentRows.filter { it.isSelected }
        val loc = locCtx()
        if (selected.isEmpty()) {
            _statusMessage.value = loc.getString(R.string.vm_stmt_none_selected)
            return
        }

        viewModelScope.launch {
            _statementImportState.value = state.copy(isSaving = true)
            val sourceLabel = state.sourceName.ifBlank { loc.getString(R.string.vm_stmt_default_source) }
            try {
                val entities = selected.map { row ->
                    TransactionEntity(
                        amount = row.amountMinor,
                        currency = row.currency,
                        type = row.type,
                        categoryId = row.suggestedCategoryId,
                        merchant = row.merchant,
                        note = row.note.ifBlank { loc.getString(R.string.vm_stmt_imported_note, sourceLabel) },
                        timestamp = row.timestamp,
                        source = TransactionSource.MANUAL,
                        needsReview = row.isDuplicate,
                        accountId = accountId,
                    )
                }
                val count = repository.saveTransactionsBatch(entities)
                refreshWidget()
                _statementImportState.value = StatementImportUiState(successSavedCount = count)
                _statusMessage.value = loc.resources.getQuantityString(R.plurals.vm_stmt_imported_count, count, count)
                onDone(count)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                // الحفظ فشل: الشاشة بترجع لحالتها وبتقول للمستخدم، ومش بتقفل التطبيق.
                _statementImportState.value = state.copy(isSaving = false)
                _statusMessage.value = loc.getString(R.string.vm_stmt_file_read_error)
            }
        }
    }

    /**
     * Reads an .xlsx/.csv export, recognises its columns and fills the preview.
     * Returns false only when the workbook had no recognisable table, so a plain CSV
     * can still fall through to the bank-statement parser.
     */
    private suspend fun parseSpreadsheetImport(bytes: ByteArray, sourceName: String): Boolean {
        val loc = locCtx()
        val sheet = runCatching { SpreadsheetReader.read(bytes, sourceName) }
            .getOrElse { error ->
                val message = if (error is SpreadsheetReadException) {
                    error.localizedMessage
                } else {
                    loc.getString(R.string.vm_stmt_file_read_error)
                }
                _statementImportState.value = StatementImportUiState(
                    isParsing = false,
                    sourceName = sourceName,
                    errorMessage = message,
                )
                return true
            }
        val outcome = runCatching {
            expenseAppImporter.import(
                sheet = sheet,
                categories = categories.value,
                existingTransactions = repository.getAllTransactionsSnapshot(),
                defaultCurrency = accounts.value.firstOrNull()?.currency ?: "EGP",
                isArabic = LocaleController.isArabicConfiguration(loc.resources.configuration),
            )
        }.getOrElse { error ->
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = error.localizedMessage ?: loc.getString(R.string.vm_stmt_file_read_error),
            )
            return true
        }
        if (outcome.rows.isEmpty()) {
            // مفيش صف مفهوم: الرسالة بتقول السبب (مفيش عناوين، أو كل الصفوف اتخطت).
            _statementImportState.value = StatementImportUiState(
                isParsing = false,
                sourceName = sourceName,
                errorMessage = outcome.skipped.firstOrNull()?.reason
                    ?: loc.getString(R.string.vm_stmt_none_found),
            )
            return false
        }

        _statementImportState.value = StatementImportUiState(
            isParsing = false,
            sourceName = sourceName,
            parseResult = StatementParseResult(
                rows = outcome.rows,
                totalCount = outcome.totalCount,
                duplicateCount = outcome.duplicateCount,
                errors = emptyList(),
            ),
            currentRows = outcome.rows,
            importSummary = outcome.toSummaryUi(),
        )
        return true
    }

    private fun ImportOutcome.toSummaryUi(): ImportSummaryUi {
        val groups = skipped
            .groupingBy { it.reason }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
        return ImportSummaryUi(
            sheetName = sheetName,
            headerRow = headerRowNumber,
            currency = currency,
            dateOrder = locCtx().getString(when (dateOrder) { com.qirshak.app.domain.importer.DateOrder.DAY_FIRST -> R.string.import_date_order_day_first; com.qirshak.app.domain.importer.DateOrder.MONTH_FIRST -> R.string.import_date_order_month_first; com.qirshak.app.domain.importer.DateOrder.UNKNOWN -> R.string.import_date_order_unknown; }),
            mappedColumns = mappedColumns,
            newCount = newCount,
            duplicateCount = duplicateCount,
            totalRows = totalCount,
            skippedCount = skipped.size,
            skippedGroups = groups,
            openingBalanceMinor = openingBalance?.amountMinor,
            fileClosingBalanceMinor = fileClosingBalanceMinor,
            computedClosingMinor = computedClosingMinor,
            balanceMatches = balanceMatches,
        )
    }

    fun clearStatementImport() {
        _statementImportState.value = StatementImportUiState()
    }

    fun addAccount(name: String, last4: String?, currency: String = "EGP") {
        viewModelScope.launch {
            repository.saveAccount(
                AccountEntity(name = name.trim(), last4 = last4?.take(4)?.ifBlank { null }, currency = currency)
            )
        }
    }

    fun saveSmsPattern(senderId: String, regex: String, type: TransactionType) {
        viewModelScope.launch {
            repository.saveSmsPattern(
                SmsPatternEntity(
                    senderId = senderId.trim(),
                    regex = regex.trim(),
                    fieldsMapping = """{"amount":1,"type":"${type.name}"}""",
                    enabled = true,
                )
            )
        }
    }

    fun toggleSmsPattern(pattern: SmsPatternEntity) {
        viewModelScope.launch { repository.updateSmsPattern(pattern.copy(enabled = !pattern.enabled)) }
    }

    fun deleteSmsPattern(pattern: SmsPatternEntity) {
        viewModelScope.launch { repository.deleteSmsPattern(pattern) }
    }

    // Settings & Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            refreshWidget()
        }
    }

    fun setAppIcon(choice: AppIconChoice) {
        viewModelScope.launch {
            AppIconManager.applyIconChoice(appContext, choice)
            prefsRepo.setAppIcon(choice)
            val loc = locCtx()
            _statusMessage.value = loc.getString(
                R.string.vm_icon_changed,
                LocaleController.localizedAppIconTitle(choice, loc),
            )
        }
    }

    fun setUseArabicDigits(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setUseArabicDigits(enabled)
            refreshWidget()
        }
    }

    fun setSecondaryCurrency(enabled: Boolean, code: String) {
        viewModelScope.launch { prefsRepo.setSecondaryCurrency(enabled, code) }
    }

    fun setFiscalMonthStartDay(day: Int) {
        viewModelScope.launch {
            prefsRepo.setFiscalMonthStartDay(day)
            refreshWidget()
        }
    }

    fun setKeepReceiptImages(keep: Boolean) {
        viewModelScope.launch { prefsRepo.setKeepReceiptImages(keep) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val authenticators = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                val status = androidx.biometric.BiometricManager.from(appContext).canAuthenticate(authenticators)
                if (status != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                    _statusMessage.value = locCtx().getString(R.string.vm_biometric_unavailable)
                    return@launch
                }
            }
            prefsRepo.setBiometricLockEnabled(enabled)
        }
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFlagSecureEnabled(enabled) }
    }

    fun setPrivacyMaskEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setPrivacyMaskEnabled(enabled)
            refreshWidget()
        }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDailySummaryEnabled(enabled)
            WorkScheduler.setDailySummaryEnabled(appContext, enabled)
        }
    }

    fun setWeekStartDay(dayOfWeekValue: Int) {
        viewModelScope.launch {
            prefsRepo.setWeekStartDay(dayOfWeekValue)
            val snap = prefsRepo.getSnapshot()
            if (snap.weeklySummaryNotifEnabled) {
                WorkScheduler.setWeeklySummaryEnabled(appContext, true, snap.weekStartDay)
            }
        }
    }

    fun setWeeklySummaryNotifEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWeeklySummaryNotifEnabled(enabled)
            val snap = prefsRepo.getSnapshot()
            WorkScheduler.setWeeklySummaryEnabled(appContext, enabled, snap.weekStartDay)
        }
    }

    fun retryWeeklySummary() {
        _weeklySummaryError.value = null
        _weeklySummaryLoading.value = false
    }

    fun setSmsSenders(senders: List<String>) {
        viewModelScope.launch { prefsRepo.setSmsSenders(senders) }
    }

    fun setTesseractDataPath(path: String?) {
        viewModelScope.launch { prefsRepo.setTesseractDataPath(path) }
    }

    fun setAutoBackup(enabled: Boolean, treeUri: String?) {
        viewModelScope.launch {
            prefsRepo.setAutoBackup(enabled, treeUri)
            WorkScheduler.setAutoBackupEnabled(appContext, enabled && treeUri != null)
        }
    }

    // CSV & Backup Actions
    fun exportCsv(uri: Uri, startMillis: Long? = null, endMillis: Long? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            runCatching {
                val all = transactions.value
                val filtered = if (startMillis != null && endMillis != null) {
                    all.filter { it.timestamp in startMillis..endMillis }
                } else {
                    all
                }
                val cats = categories.value.associateBy { it.id }
                val accs = accounts.value.associateBy { it.id }
                appContext.contentResolver.openOutputStream(uri)?.use { os ->
                    CsvManager.exportToCsv(os, filtered, cats, accs, appContext)
                }
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_csv_export_ok)
            }.onFailure {
                _statusMessage.value = loc.getString(
                    R.string.vm_csv_export_err,
                    it.localizedMessage ?: loc.getString(R.string.unknown),
                )
            }
        }
    }

    /** Excel export whose columns match the importer, so the file can be imported back. */
    fun exportExcel(uri: Uri, startMillis: Long? = null, endMillis: Long? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            runCatching {
                val all = transactions.value
                val filtered = if (startMillis != null && endMillis != null) {
                    all.filter { it.timestamp in startMillis..endMillis }
                } else {
                    all
                }
                val cats = categories.value.associateBy { it.id }
                appContext.contentResolver.openOutputStream(uri)?.use { os ->
                    com.qirshak.app.domain.exporter.ExcelExportManager.exportToXlsx(os, filtered, cats, appContext)
                }
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_excel_export_ok)
            }.onFailure {
                _statusMessage.value = loc.getString(
                    R.string.vm_excel_export_err,
                    it.localizedMessage ?: loc.getString(R.string.unknown),
                )
            }
        }
    }

    /** Arabic PDF report for a period: totals, biggest categories, biggest payees. */
    fun exportPdfReport(uri: Uri, startMillis: Long, endMillis: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            runCatching {
                val cats = categories.value.associateBy { it.id }
                val filtered = transactions.value
                    .filter { it.timestamp in startMillis..endMillis }
                    .sortedBy { it.timestamp }
                val expenseOnly = filtered.filter { it.type == TransactionType.EXPENSE }
                val incomeMinor = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                val expenseMinor = expenseOnly.sumOf { it.amount }
                val byCategory = expenseOnly.groupBy { it.categoryId }
                    .map { (id, list) ->
                        val name = LocaleController.localizedCategoryName(cats[id], loc) ?: loc.getString(R.string.pdf_category_other)
                        name to list.sumOf { it.amount }
                    }
                    .sortedByDescending { it.second }
                    .take(8)
                val byPayee = expenseOnly
                    .filter { it.merchant.isNotBlank() }
                    .groupBy { it.merchant.trim() }
                    .map { (name, list) -> name to list.sumOf { it.amount } }
                    .sortedByDescending { it.second }
                    .take(5)
                val zone = java.time.ZoneId.systemDefault()
                val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", loc.resources.configuration.locales[0])
                val start = java.time.Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
                val end = java.time.Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()
                val currency = filtered.firstOrNull()?.currency ?: "EGP"
                val report = com.qirshak.app.domain.exporter.PdfReportManager.ReportData(
                    title = loc.getString(R.string.pdf_title),
                    periodLabel = loc.getString(R.string.pdf_period, start.format(fmt), end.format(fmt)),
                    currency = currency,
                    totalIncomeMinor = incomeMinor,
                    totalExpenseMinor = expenseMinor,
                    transactionCount = filtered.size,
                    topCategories = byCategory.map {
                        com.qirshak.app.domain.exporter.PdfReportManager.Line(
                            it.first,
                            com.qirshak.app.domain.exporter.PdfReportManager.money(it.second, currency),
                        )
                    },
                    topPayees = byPayee.map {
                        com.qirshak.app.domain.exporter.PdfReportManager.Line(
                            it.first,
                            com.qirshak.app.domain.exporter.PdfReportManager.money(it.second, currency),
                        )
                    },
                    footer = loc.getString(R.string.pdf_footer),
                )
                appContext.contentResolver.openOutputStream(uri)?.use { os ->
                    com.qirshak.app.domain.exporter.PdfReportManager.write(os, report, loc)
                }
            }.onSuccess {
                _statusMessage.value = loc.getString(R.string.vm_pdf_report_ok)
            }.onFailure {
                _statusMessage.value = loc.getString(
                    R.string.vm_pdf_report_err,
                    it.localizedMessage ?: loc.getString(R.string.unknown),
                )
            }
        }
    }

    fun previewCsvImport(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            val preview = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { ins ->
                    val bytes = ins.readBytes()
                    val isZip = bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
                        bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()
                    val isImage = bytes.size > 3 && (
                        (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) ||
                            (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte())
                        )
                    val stream = if (isZip) {
                        // ملف Excel: بنقراه كصفوف جدول وبعدها ندخله نفس مسار المعاينة.
                        val sheet = com.qirshak.app.domain.importer.SpreadsheetReader.read(
                            bytes,
                            uri.lastPathSegment ?: "import.xlsx",
                        )
                        java.io.ByteArrayInputStream(
                            CsvManager.rowsToCsv(sheet.rows).toByteArray(Charsets.UTF_8),
                        )
                    } else if (isImage) {
                        // صورة (سكرين شوت رسالة بنك أو فاتورة): بنقراها على الجهاز ونمشي على نفس المسار.
                        val decoded = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        val bitmap = decoded?.let { shrinkForOcr(it) }
                        val text = if (bitmap == null) {
                            ""
                        } else {
                            readImageText(bitmap)
                        }
                        if (bitmap != null && bitmap !== decoded) bitmap.recycle()
                        java.io.ByteArrayInputStream(text.toByteArray(Charsets.UTF_8))
                    } else {
                        java.io.ByteArrayInputStream(bytes)
                    }
                    stream.use {
                        CsvManager.previewImport(it, transactions.value, categories.value, accounts.value, appContext)
                    }
                }
            }.getOrNull()
            _csvPreview.value = preview ?: CsvImportPreview(
                emptyList(),
                0,
                listOf(loc.getString(R.string.vm_stmt_file_open_error)),
            )
        }
    }

    /**
     * قراءة صورة: كل سطر بيتقرا بالمحركين (PaddleOCR و Tesseract) وبناخد الأفضل،
     * وبعدها السطور اللي بتخص نفس الرسالة بتتجمع في نص واحد.
     */
    private suspend fun readImageText(bitmap: android.graphics.Bitmap): String =
        withContext(Dispatchers.IO) {
            val engine = com.qirshak.app.domain.ocr.OcrEngine(appContext)
            val tesseract = com.qirshak.app.data.ocr.TesseractArabicReader(appContext)
            try {
                if (!engine.isAvailable()) return@withContext ""
                val bands = engine.bands(bitmap)
                if (bands.isEmpty()) return@withContext ""
                val lines = bands.mapNotNull { band ->
                    val paddle = engine.readBand(bitmap, band)
                    val crop = android.graphics.Bitmap.createBitmap(
                        bitmap,
                        0,
                        band.top,
                        bitmap.width,
                        band.bottom - band.top,
                    )
                    val tessText = runCatching { tesseract.read(crop) }.getOrNull().orEmpty()
                    crop.recycle()
                    val chosen = pickLineText(paddle.first, paddle.second, tessText, engine)
                    if (chosen.isBlank()) {
                        null
                    } else {
                        com.qirshak.app.domain.ocr.OcrEngine.Line(
                            text = chosen,
                            confidence = paddle.second,
                            top = band.top,
                            bottom = band.bottom,
                            left = 0,
                            right = bitmap.width,
                        )
                    }
                }
                engine.blocks(lines).joinToString("\n")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                // أي فشل في القراءة (موديل ناقص، ذاكرة قليلة، صورة غريبة) بيرجع نص فاضي
                // والشاشة بتقول للمستخدم، بدل ما يقفل التطبيق.
                ""
            } finally {
                runCatching { engine.close() }
            }
        }

    /** اختيار نص السطر: الأطول فايدة، مع تفضيل Paddle لو ثقته عالية. */
    private fun pickLineText(
        paddle: String,
        paddleConfidence: Float,
        tesseract: String,
        engine: com.qirshak.app.domain.ocr.OcrEngine,
    ): String {
        val p = paddle.trim()
        val t = tesseract.trim()
        if (t.isEmpty()) return p
        if (p.isEmpty()) return t
        if (paddleConfidence >= 0.85f) return p
        return if (engine.usefulChars(t) > engine.usefulChars(p)) t else p
    }

    /** الصور الكبيرة بتتصغّر قبل القراءة: أسرع وبلا فرق في النتيجة. */
    private fun shrinkForOcr(source: android.graphics.Bitmap): android.graphics.Bitmap {
        val maxSide = 2000
        val longest = maxOf(source.width, source.height)
        if (longest <= maxSide) return source
        val ratio = maxSide.toFloat() / longest
        return android.graphics.Bitmap.createScaledBitmap(
            source,
            (source.width * ratio).toInt().coerceAtLeast(1),
            (source.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    fun clearCsvPreview() {
        _csvPreview.value = null
    }

    fun confirmCsvImport() {
        val preview = _csvPreview.value ?: return
        _csvPreview.value = null
        viewModelScope.launch {
            preview.validRows.forEach { repository.saveTransaction(it) }
            refreshWidget()
            _statusMessage.value = locCtx().resources.getQuantityString(
                R.plurals.vm_csv_import_ok,
                preview.validRows.size,
                preview.validRows.size,
                preview.duplicateCount,
            )
        }
    }

    fun exportBackup(uri: Uri, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            _isBackupBusy.value = true
            _backupError.value = null
            val res = runCatching {
                appContext.contentResolver.openOutputStream(uri)?.use { os ->
                    backupManager.exportBackup(os, password)
                } ?: error(loc.getString(R.string.vm_backup_open_export_err))
            }
            withContext(Dispatchers.Main) {
                _isBackupBusy.value = false
                res.onSuccess {
                    _statusMessage.value = loc.getString(R.string.vm_backup_export_ok)
                }.onFailure {
                    val msg = loc.getString(
                        R.string.vm_backup_export_err,
                        it.localizedMessage ?: loc.getString(R.string.unknown),
                    )
                    _backupError.value = msg
                    _statusMessage.value = msg
                }
            }
        }
    }

    private val driveApi: DriveApi by lazy { OkHttpDriveApi() }

    /** Lists the backup files in the user's Drive folder, newest first. */
    fun loadDriveBackups() {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            _driveBackups.value = _driveBackups.value.copy(isLoading = true, error = null)
            val email = GoogleDriveAuth.signedInEmail(appContext)
            val token = GoogleDriveAuth.accessToken(appContext)
            if (token == null) {
                withContext(Dispatchers.Main) {
                    _driveBackups.value = DriveBackupsUiState(
                        isLoading = false,
                        signedInEmail = email,
                        error = loc.getString(R.string.drive_restore_no_account),
                    )
                }
                return@launch
            }
            val folderId = prefsRepo.getSnapshot().driveBackupFolderId.ifBlank { null }
                ?: runCatching { driveApi.findFolder(token, DriveBackupPlan.FOLDER_NAME) }.getOrNull()
            val files = if (folderId == null) {
                emptyList()
            } else {
                runCatching { driveApi.listFiles(token, folderId) }.getOrDefault(emptyList())
            }
            val items = files
                .filter { it.name.endsWith(".qirshak") }
                .sortedByDescending { it.createdAtMillis }
                .map { DriveBackupItemUi(it.id, it.name, it.sizeBytes, it.createdAtMillis) }
            withContext(Dispatchers.Main) {
                _driveBackups.value = DriveBackupsUiState(
                    isLoading = false,
                    items = items,
                    signedInEmail = email,
                    lastUploadAtMillis = prefsRepo.getSnapshot().driveBackupLastAtMillis,
                    passwordSet = !prefsRepo.driveBackupPassword().isNullOrBlank(),
                    error = if (items.isEmpty()) {
                        loc.getString(R.string.drive_restore_no_backups)
                    } else {
                        null
                    },
                )
            }
        }
    }

    /**
     * Downloads one Drive backup, takes a safety copy of what is on the phone now,
     * then opens the same preview the local restore uses. Nothing is written over
     * the current data until the person confirms in that preview.
     */
    fun prepareDriveBackupRestore(
        fileId: String,
        password: String? = null,
        onReady: () -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            _driveBackups.value = _driveBackups.value.copy(
                isPreparing = true,
                error = null,
                passwordRequiredFor = null,
            )
            _isBackupBusy.value = true
            val token = GoogleDriveAuth.accessToken(appContext)
            if (token == null) {
                withContext(Dispatchers.Main) {
                    _isBackupBusy.value = false
                    _driveBackups.value = _driveBackups.value.copy(
                        isPreparing = false,
                        error = loc.getString(R.string.drive_restore_expired),
                    )
                }
                return@launch
            }
            val bytes = runCatching { driveApi.download(token, fileId) }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _isBackupBusy.value = false
                    _driveBackups.value = _driveBackups.value.copy(
                        isPreparing = false,
                        error = loc.getString(R.string.drive_restore_download_failed),
                    )
                }
                return@launch
            }

            // مقفولة بكلمة سر ومفيش كلمة مكتوبة؟ بنسأل عنها الأول، ومش بنلمس حاجة على الموبايل.
            if (com.qirshak.app.data.backup.DriveRestorePrompt.needsPassword(bytes, password)) {
                withContext(Dispatchers.Main) {
                    _isBackupBusy.value = false
                    _driveBackups.value = _driveBackups.value.copy(
                        isPreparing = false,
                        error = null,
                        passwordRequiredFor = fileId,
                    )
                }
                return@launch
            }

            // A copy of what is on the phone right now, before anything is replaced.
            val safetyDir = java.io.File(appContext.filesDir, "pre-restore").apply { mkdirs() }
            val safetyFile = java.io.File(
                safetyDir,
                "before-restore-" + java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date()) + ".qirshak",
            )
            val safetyOk = runCatching {
                java.io.FileOutputStream(safetyFile).use { out -> backupManager.exportBackup(out, null, useDeviceKey = true) }
                safetyFile.length() > 0L
            }.getOrDefault(false)
            if (safetyOk) {
                // These copies hold the whole database in the app's private storage, so only the
                // newest few are kept instead of letting them pile up for the life of the install.
                runCatching {
                    safetyDir.listFiles()
                        ?.sortedByDescending { it.lastModified() }
                        ?.drop(3)
                        ?.forEach { it.delete() }
                }
            }

            val cacheFile = java.io.File(appContext.cacheDir, "drive-restore-" + fileId + ".qirshak")
            val written = runCatching {
                java.io.FileOutputStream(cacheFile).use { out -> out.write(bytes) }
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                _isBackupBusy.value = false
                _driveBackups.value = _driveBackups.value.copy(
                    isPreparing = false,
                    safetyCopyPath = if (safetyOk) safetyFile.absolutePath else null,
                )
            }
            if (!written) {
                withContext(Dispatchers.Main) {
                    _driveBackups.value = _driveBackups.value.copy(error = loc.getString(R.string.drive_restore_prepare_failed))
                }
                return@launch
            }
            previewBackup(Uri.fromFile(cacheFile), password)
            withContext(Dispatchers.Main) { onReady() }
        }
    }

    /**
     * بعد تسجيل الدخول أو أول فتحة: بيدوّر على نسخة على درايف.
     *
     * موبايل جديد مفيهوش بيانات -> النسخة بترجع لوحدها، من غير سؤال (وبتاخد نسخة أمان الأول،
     * ولو الاسترجاع فشل مفيش حاجة بتتغير). فيه بيانات على الموبايل -> بيسأل، ومش بيستبدل حاجة.
     */
    fun checkDriveRestoreOffer(force: Boolean = false) {
        if (driveRestoreOfferChecked && !force) return
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = prefsRepo.getSnapshot()
            // من غير حساب مفيش درايف: منعلّمش إننا اتأكدنا، عشان أول ما يسجل دخول ندور تاني.
            if (prefs.driveBackupEmail.isBlank()) return@launch
            // اتسأل قبل كدا (وقبل أو رفض): مفيش سؤال تاني لوحده. الشاشة بتفتح لما هو يفتحها.
            if (prefs.driveRestoreOfferAnswered) return@launch
            driveRestoreOfferChecked = true
            val token = GoogleDriveAuth.accessToken(appContext) ?: return@launch
            val folderId = prefs.driveBackupFolderId.ifBlank { null }
                ?: runCatching { driveApi.findFolder(token, DriveBackupPlan.FOLDER_NAME) }.getOrNull()
                ?: return@launch
            val files = runCatching { driveApi.listFiles(token, folderId) }.getOrDefault(emptyList())
            val newest = files
                .filter { it.name.endsWith(".qirshak") }
                .maxByOrNull { it.createdAtMillis }
                ?: return@launch

            val bytes = runCatching { driveApi.download(token, newest.id) }.getOrNull()
                ?: return@launch
            val lockedWithPassword = BackupManager.isPasswordProtected(bytes)

            if (lockedWithPassword || !backupManager.localDataIsEmpty()) {
                // مقفولة بكلمة سر (فمحتاجة سؤال)، أو فيه بيانات هنا: بنسأل، مش بنلمسها.
                runCatching { prefsRepo.setDriveRestoreOfferAnswered(true) }
                _driveRestoreOffer.value = DriveRestoreOffer(
                    fileId = newest.id,
                    fileName = newest.name,
                    createdAtMillis = newest.createdAtMillis,
                    needsPassword = lockedWithPassword,
                )
                return@launch
            }

            // جهاز جديد ومفيش كلمة سر: مفتاح التطبيق بيفتح الملف، فالاسترجاع يمشي لوحده.
            val preview = backupManager.previewBackup(
                java.io.ByteArrayInputStream(bytes),
                null,
            )
            if (preview !is com.qirshak.app.data.backup.BackupPreviewResult.Success) return@launch
            val result = backupManager.restorePayload(
                preview.payload,
                com.qirshak.app.data.backup.RestoreMode.REPLACE,
            )
            withContext(Dispatchers.Main) {
                if (result is com.qirshak.app.data.backup.RestoreResult.Success) {
                    viewModelScope.launch {
                        prefsRepo.setOnboardingCompleted(true)
                        prefsRepo.setDriveRestoreOfferAnswered(true)
                    }
                    refreshWidget()
                    _statusMessage.value = locCtx().resources.getQuantityString(
                        R.plurals.vm_backup_restore_ok,
                        result.transactionsCount,
                        result.transactionsCount,
                    )
                }
            }
        }
    }

    /**
     * رفعة واحدة دلوقتي، بنفس المسار اللي الرفع اليومي بيستخدمه (ومعاها نسخة محلية على الموبايل).
     * اللي بيغيّر موبايل محتاج يتأكد إن فيه نسخة جديدة قبل ما يسيب القديم.
     */
    fun backupToDriveNow(onDone: (String) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            val prefs = prefsRepo.getSnapshot()
            backupManager.writeLocalCopy()
            val token = GoogleDriveAuth.accessToken(appContext)
            if (token == null) {
                withContext(Dispatchers.Main) {
                    onDone(loc.getString(R.string.drive_restore_no_account))
                }
                return@launch
            }
            val password = prefsRepo.driveBackupPassword()
            val coordinator = com.qirshak.app.data.backup.DriveBackupCoordinator(
                api = driveApi,
                source = com.qirshak.app.data.backup.driveBackupSource(backupManager, password),
            )
            val result = coordinator.run(
                accessToken = token,
                folderId = prefs.driveBackupFolderId.ifBlank { null },
                enabled = true,
                password = password,
            )
            if (result is com.qirshak.app.data.backup.DriveBackupResult.Success) {
                prefsRepo.setDriveBackupFolderId(result.folderId)
                prefsRepo.setDriveBackupLastAt(System.currentTimeMillis())
            }
            withContext(Dispatchers.Main) {
                _driveBackups.value = _driveBackups.value.copy(
                    lastUploadAtMillis = prefsRepo.getSnapshot().driveBackupLastAtMillis,
                )
                val message = loc.getString(
                    if (result is com.qirshak.app.data.backup.DriveBackupResult.Success) {
                        // الكلام بيوصف الوضع الحقيقي: بكلمة سر، ولا بمفتاح التطبيق.
                        com.qirshak.app.ui.DriveBackupWording.uploaded(!password.isNullOrBlank())
                    } else {
                        R.string.drive_backup_upload_failed
                    },
                )
                _statusMessage.value = message
                onDone(message)
            }
        }
    }

    /** المستخدم قال «سيبها»: العرض بيتشال ومفيش حاجة بتتغير. */
    fun dismissDriveRestoreOffer() {
        _driveRestoreOffer.value = null
        viewModelScope.launch { runCatching { prefsRepo.setDriveRestoreOfferAnswered(true) } }
    }

    /**
     * كلمة سر اختيارية للنسخة. null أو فاضي = شيلها (وترجع النسخة بمفتاح التطبيق).
     * بعد أي تغيير بنرفع نسخة جديدة على طول، عشان النسخة الموجودة تتقفل بالوضع الجديد.
     */
    fun setDriveBackupPassword(plain: String?, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val remove = plain.isNullOrBlank()
            val wanted = plain?.takeIf {
                it.length >= com.qirshak.app.data.backup.DriveBackupSecret.MIN_LENGTH
            }
            if (!remove && wanted == null) {
                withContext(Dispatchers.Main) { onDone(false) }
                return@launch
            }
            val sealed = if (remove) null
            else com.qirshak.app.data.backup.DriveBackupSecret.seal(wanted!!)
            if (!remove && sealed.isNullOrBlank()) {
                withContext(Dispatchers.Main) { onDone(false) }
                return@launch
            }
            prefsRepo.setDriveBackupSecret(sealed)
            prefsRepo.setDriveBackupEnabled(true)
            com.qirshak.app.worker.DriveBackupWorker.schedule(appContext)
            withContext(Dispatchers.Main) {
                _driveBackups.value = _driveBackups.value.copy(passwordSet = !remove)
                onDone(true)
            }
            // إعادة التشفير: نسخة جديدة على درايف (ونسخة محلية) بالوضع الجديد.
            backupToDriveNow()
        }
    }

    /** المستخدم قفل سؤال كلمة السر: بنشيل الطلب، ومفيش حاجة اتغيرت. */
    fun clearDrivePasswordPrompt() {
        _driveBackups.value = _driveBackups.value.copy(passwordRequiredFor = null)
    }

    fun clearDriveBackupsError() {
        _driveBackups.value = _driveBackups.value.copy(error = null)
    }

    fun previewBackup(uri: Uri, password: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            _isBackupBusy.value = true
            _backupError.value = null
            val result = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { ins ->
                    backupManager.previewBackup(ins, password)
                } ?: BackupPreviewResult.Failure(loc.getString(R.string.vm_stmt_file_open_error))
            }.getOrElse {
                BackupPreviewResult.Failure(
                    loc.getString(
                        R.string.vm_backup_preview_err,
                        it.localizedMessage ?: loc.getString(R.string.vm_backup_invalid_format),
                    ),
                )
            }

            withContext(Dispatchers.Main) {
                _isBackupBusy.value = false
                when (result) {
                    is BackupPreviewResult.Success -> {
                        _backupPreview.value = BackupPreviewUiState(
                            uri = uri,
                            summary = result.summary,
                            payload = result.payload,
                        )
                    }
                    is BackupPreviewResult.Failure -> {
                        _backupError.value = result.message
                        _statusMessage.value = result.message
                    }
                }
            }
        }
    }

    fun confirmRestoreBackup(mode: RestoreMode) {
        val state = _backupPreview.value ?: return
        _backupPreview.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            _isBackupBusy.value = true
            _backupError.value = null
            val result = backupManager.restorePayload(state.payload, mode)
            withContext(Dispatchers.Main) {
                _isBackupBusy.value = false
                when (result) {
                    is RestoreResult.Success -> {
                        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
                        refreshWidget()
                        _statusMessage.value = loc.resources.getQuantityString(
                            R.plurals.vm_backup_restore_ok,
                            result.transactionsCount,
                            result.transactionsCount,
                        )
                    }
                    is RestoreResult.Failure -> {
                        _backupError.value = result.message
                        _statusMessage.value = result.message
                    }
                }
            }
        }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun restoreBackup(uri: Uri, password: String?, mode: RestoreMode = RestoreMode.MERGE) {
        viewModelScope.launch(Dispatchers.IO) {
            val loc = locCtx()
            val result = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { ins ->
                    backupManager.restoreBackup(ins, password, mode)
                } ?: RestoreResult.Failure(loc.getString(R.string.vm_stmt_file_open_error))
            }.getOrElse {
                RestoreResult.Failure(
                    loc.getString(
                        R.string.vm_backup_preview_err,
                        it.localizedMessage ?: loc.getString(R.string.unknown),
                    ),
                )
            }

            withContext(Dispatchers.Main) {
                when (result) {
                    is RestoreResult.Success -> {
                        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
                        refreshWidget()
                        _statusMessage.value = loc.resources.getQuantityString(
                            R.plurals.vm_backup_restore_ok,
                            result.transactionsCount,
                            result.transactionsCount,
                        )
                    }
                    is RestoreResult.Failure -> _statusMessage.value = result.message
                }
            }
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllUserData()
            refreshWidget()
            _statusMessage.value = locCtx().getString(R.string.vm_all_data_deleted)
        }
    }

    private suspend fun refreshWidget() {
        // تحديث الويدجت مش شرط لنجاح العملية: لو علّق لأي سبب (ويدجت مش مسجل، أو نظام
        // مش بيرد)، العملية بتكمل بعد ٣ ثواني بدل ما تفضل معلقة.
        kotlinx.coroutines.withTimeoutOrNull(3_000L) {
            QirshakWidgetUpdater.updateAll(appContext)
        }
    }

    fun confirmCreditCardBill(bill: com.qirshak.app.data.local.entity.CreditCardBillEntity) {
        viewModelScope.launch { repository.setCreditCardBillStatus(bill, com.qirshak.app.data.local.entity.CreditCardBillEntity.STATUS_OPEN) }
    }

    fun rejectCreditCardBill(bill: com.qirshak.app.data.local.entity.CreditCardBillEntity) {
        viewModelScope.launch { repository.setCreditCardBillStatus(bill, com.qirshak.app.data.local.entity.CreditCardBillEntity.STATUS_DISMISSED) }
    }

    fun markCreditCardBillPaid(bill: com.qirshak.app.data.local.entity.CreditCardBillEntity) {
        viewModelScope.launch { repository.setCreditCardBillStatus(bill, com.qirshak.app.data.local.entity.CreditCardBillEntity.STATUS_PAID) }
    }

    fun setCreditCardBillReminderDays(bill: com.qirshak.app.data.local.entity.CreditCardBillEntity, days: Int) {
        viewModelScope.launch { repository.setCreditCardBillReminderDays(bill, days) }
    }
}