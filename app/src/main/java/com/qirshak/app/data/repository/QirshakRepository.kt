package com.qirshak.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.qirshak.app.R
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NotificationHelper
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.CreditCardBillEntity
import com.qirshak.app.data.local.entity.CategoryRuleEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.data.local.entity.ChallengeEntity
import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import com.qirshak.app.data.local.entity.EllemmaPersonEntity
import com.qirshak.app.data.local.entity.EllemmaSessionEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.EnvelopeEntity
import com.qirshak.app.data.local.entity.EnvelopeEntryEntity
import com.qirshak.app.data.local.entity.ItemPriceEntity
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaMemberEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.PricePointEntity
import com.qirshak.app.data.local.entity.PriceWatchEntity
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.local.entity.SmsPatternEntity
import com.qirshak.app.data.local.entity.SubscriptionChargeEntity
import com.qirshak.app.data.local.entity.SubscriptionEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionItemEntity
import com.qirshak.app.domain.receipt.TransactionItemInput
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.domain.subscription.SubscriptionCadence
import com.qirshak.app.domain.subscription.SubscriptionDetector
import com.qirshak.app.domain.subscription.SubscriptionStatus
import com.qirshak.app.domain.challenge.ChallengeDayStatus
import com.qirshak.app.domain.challenge.ChallengeEvaluator
import com.qirshak.app.domain.challenge.ChallengeMode
import com.qirshak.app.domain.challenge.ChallengeSpec
import com.qirshak.app.domain.challenge.ChallengeStatus
import com.qirshak.app.domain.challenge.ChallengeType
import com.qirshak.app.domain.challenge.PortfolioEvaluationResult
import com.qirshak.app.domain.debt.DebtCalculator
import com.qirshak.app.domain.debt.DebtDirection
import com.qirshak.app.domain.debt.DebtStatus
import com.qirshak.app.domain.jameya.JameyaCalculator
import com.qirshak.app.domain.jameya.JameyaRoundInput
import com.qirshak.app.domain.jameya.JameyaStatus
import com.qirshak.app.domain.notification.BankAppWhitelist
import com.qirshak.app.domain.notification.NotificationWhitelistFilter
import com.qirshak.app.domain.parser.IgnoreReason
import com.qirshak.app.domain.notification.NotificationRepeatDetector
import com.qirshak.app.domain.parser.SmartCategorizer
import com.qirshak.app.domain.bill.BillDetector
import com.qirshak.app.domain.bill.BillSmsPolicy
import com.qirshak.app.domain.bill.Confidence
import com.qirshak.app.domain.bill.SmsIn
import com.qirshak.app.domain.parser.SmsParseOutcome
import com.qirshak.app.domain.parser.SmsTransactionParser
import com.qirshak.app.domain.pricewatch.PriceInflationCalculator
import com.qirshak.app.domain.pricewatch.PriceWatchMatcher
import com.qirshak.app.worker.WorkScheduler
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed class SmsSaveResult {
    data class Saved(val txId: Long, val tx: TransactionEntity, val categoryName: String) : SmsSaveResult()
    data object Duplicate : SmsSaveResult()
    data class Ignored(val reason: IgnoreReason) : SmsSaveResult()
}

class QirshakRepository(
    private val context: Context,
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
    val categorizer: SmartCategorizer,
    val smsParser: SmsTransactionParser,
) {
    private val txDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val accountDao = db.accountDao()
    private val creditCardBillDao = db.creditCardBillDao()
    private val budgetDao = db.budgetDao()
    private val installmentDao = db.installmentDao()
    private val ruleDao = db.merchantRuleDao()
    private val categoryRuleDao = db.categoryRuleDao()
    private val smsPatternDao = db.smsPatternDao()
    private val goldDao = db.goldDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val jameyaDao = db.jameyaDao()
    private val priceWatchDao = db.priceWatchDao()
    private val debtDao = db.debtDao()
    private val challengeDao = db.challengeDao()
    private val subscriptionDao = db.subscriptionDao()
    private val ellemmaDao = db.ellemmaDao()
    private val itemPriceDao = db.itemPriceDao()
    private val envelopeDao = db.envelopeDao()
    private val transactionItemDao = db.transactionItemDao()

    val transactionsFlow: Flow<List<TransactionEntity>> = txDao.observeAll()
    val needsReviewFlow: Flow<List<TransactionEntity>> = txDao.observeNeedsReview()
    val needsReviewCountFlow: Flow<Int> = txDao.observeNeedsReviewCount()
    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val accountsFlow: Flow<List<AccountEntity>> = accountDao.observeAll()
    val budgetsFlow: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val installmentsFlow: Flow<List<InstallmentEntity>> = installmentDao.observeAll()
    val allInstallmentPaymentsFlow: Flow<List<InstallmentPaymentEntity>> = installmentDao.observeAllPayments()
    val merchantRulesFlow: Flow<List<MerchantRuleEntity>> = ruleDao.observeAll()
    val categoryRulesFlow: Flow<List<CategoryRuleEntity>> = categoryRuleDao.observeAll()
    val smsPatternsFlow: Flow<List<SmsPatternEntity>> = smsPatternDao.observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()
    val jameyasFlow: Flow<List<JameyaEntity>> = jameyaDao.observeAll()
    val allJameyaMembersFlow: Flow<List<JameyaMemberEntity>> = jameyaDao.observeAllMembers()
    val allJameyaRoundsFlow: Flow<List<JameyaRoundEntity>> = jameyaDao.observeAllRounds()
    val priceWatchesFlow: Flow<List<PriceWatchEntity>> = priceWatchDao.observeAllWatches()
    val allPricePointsFlow: Flow<List<PricePointEntity>> = priceWatchDao.observeAllPoints()
    val debtsFlow: Flow<List<DebtEntity>> = debtDao.observeAllDebts()
    val allDebtPaymentsFlow: Flow<List<DebtPaymentEntity>> = debtDao.observeAllPayments()
    val challengesFlow: Flow<List<ChallengeEntity>> = challengeDao.observeAllChallenges()
    val allChallengeDaysFlow: Flow<List<ChallengeDayEntity>> = challengeDao.observeAllDays()
    val achievementsFlow: Flow<List<AchievementEntity>> = challengeDao.observeAllAchievements()
    val subscriptionsFlow: Flow<List<SubscriptionEntity>> = subscriptionDao.observeAllSubscriptions()
    val ellemmaSessionsFlow: Flow<List<EllemmaSessionEntity>> = ellemmaDao.observeSessions()
    val allEllemmaPeopleFlow: Flow<List<EllemmaPersonEntity>> = ellemmaDao.observeAllPeople()
    val itemPricesFlow: Flow<List<ItemPriceEntity>> = itemPriceDao.observeAll()
    val envelopesFlow: Flow<List<EnvelopeEntity>> = envelopeDao.observeEnvelopes()
    val envelopeEntriesFlow: Flow<List<EnvelopeEntryEntity>> = envelopeDao.observeEntries()

    suspend fun saveEllemmaSession(
        id: Long,
        title: String,
        totalMinor: Long,
        note: String,
        people: List<EllemmaPersonEntity>,
    ): Long {
        val now = System.currentTimeMillis()
        val existing = if (id > 0L) ellemmaDao.getSession(id) else null
        val session = EllemmaSessionEntity(
            id = id,
            title = title,
            totalMinor = totalMinor,
            note = note,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        return ellemmaDao.saveWithPeople(session, people)
    }

    suspend fun deleteEllemmaSession(id: Long) = ellemmaDao.deleteSession(id)

    suspend fun addItemPrice(entry: ItemPriceEntity): Long = itemPriceDao.insert(entry)

    suspend fun createEnvelope(name: String, note: String): Long =
        envelopeDao.insertEnvelope(EnvelopeEntity(name = name, note = note))

    suspend fun addEnvelopeEntry(envelopeId: Long, amountMinor: Long, note: String): Long =
        envelopeDao.insertEntry(
            EnvelopeEntryEntity(
                envelopeId = envelopeId,
                amountMinor = amountMinor,
                note = note,
            ),
        )

    suspend fun deleteEnvelope(id: Long) = envelopeDao.deleteEnvelope(id)

    suspend fun deleteEnvelopeEntry(id: Long) = envelopeDao.deleteEntry(id)

    suspend fun deleteItemPrice(id: Long) = itemPriceDao.delete(id)

    suspend fun getTransactionById(id: Long): TransactionEntity? = txDao.getById(id)
    suspend fun getAllTransactionsSnapshot(): List<TransactionEntity> = txDao.getAllSnapshot()

    /**
     * Writes a confirmed recurring expense into the ledger on its date. If the person already
     * entered that charge himself, nothing is added a second time: he is told instead.
     */
    suspend fun autoLogDueSubscriptions(todayEpochDay: Long = LocalDate.now().toEpochDay()): Int {
        var added = 0
        val zone = java.time.ZoneId.systemDefault()
        for (sub in subscriptionDao.getConfirmedSubscriptionsSnapshot()) {
            if (sub.nextExpectedDate > todayEpochDay) continue
            val chargedOn = sub.nextExpectedDate
            val atNine = LocalDate.ofEpochDay(chargedOn).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
            val minTs = atNine - CROSS_SOURCE_WINDOW_MS
            val maxTs = atNine + CROSS_SOURCE_WINDOW_MS
            val alreadyThere = txDao.existsCrossSourceDuplicate(
                amount = sub.amount,
                type = TransactionType.EXPENSE.name,
                minTs = minTs,
                maxTs = maxTs,
                source = TransactionSource.SUBSCRIPTION.name,
            )
            if (alreadyThere) {
                NotificationHelper.showSubscriptionAlreadyLoggedNotification(
                    context = context,
                    displayName = sub.displayName,
                    amountMinor = sub.amount,
                    currency = sub.currency,
                )
            } else {
                val categoryId = sub.categoryId ?: categorizer.suggestCategory(sub.displayName, TransactionType.EXPENSE)
                val txId = saveTransaction(
                    TransactionEntity(
                        amount = sub.amount,
                        currency = sub.currency,
                        type = TransactionType.EXPENSE,
                        categoryId = categoryId,
                        merchant = sub.displayName,
                        note = context.getString(R.string.repo_subscription_auto_note),
                        timestamp = atNine,
                        source = TransactionSource.SUBSCRIPTION,
                        confidence = 1f,
                        accountId = accountDao.getAllSnapshot().firstOrNull()?.id ?: 1L,
                    ),
                )
                subscriptionDao.insertCharge(
                    SubscriptionChargeEntity(
                        subscriptionId = sub.id,
                        transactionId = txId,
                        amount = sub.amount,
                        date = chargedOn,
                    ),
                )
                added++
            }
            subscriptionDao.updateSubscription(
                sub.copy(lastChargeDate = chargedOn, nextExpectedDate = nextChargeDay(sub.cadence, chargedOn)),
            )
        }
        return added
    }

    private fun nextChargeDay(cadence: String, fromEpochDay: Long): Long {
        val date = LocalDate.ofEpochDay(fromEpochDay)
        val next = when (cadence.uppercase()) {
            "WEEKLY" -> date.plusWeeks(1)
            "QUARTERLY" -> date.plusMonths(3)
            "YEARLY" -> date.plusYears(1)
            else -> date.plusMonths(1)
        }
        return next.toEpochDay()
    }

    private companion object {
        /** Eighteen hours either side: a purchase and its message or screenshot land together. */
        const val CROSS_SOURCE_WINDOW_MS = 18L * 60 * 60 * 1000

        /** A notification repeated within this window is the same notification, not a new one. */
        const val NOTIFICATION_REPEAT_WINDOW_MS = 15L * 60 * 1000
    }

    suspend fun saveTransaction(tx: TransactionEntity): Long {
        val id = txDao.insert(tx)
        val saved = tx.copy(id = id)
        autoRecordPricePoints(listOf(saved))
        if (tx.type == TransactionType.EXPENSE) {
            checkBudgetsAndNotify(saved)
            matchAndRecordSubscriptionCharge(saved)
        }
        evaluateAllChallenges(notifyUser = true)
        return id
    }

    suspend fun saveTransactionsBatch(txs: List<TransactionEntity>): Int {
        if (txs.isEmpty()) return 0
        val withIds = db.withTransaction {
            val ids = txDao.insertAllReturningIds(txs)
            val mapped = txs.zip(ids).map { (tx, id) -> tx.copy(id = id) }
            val firstExpense = mapped.firstOrNull { it.type == TransactionType.EXPENSE }
            if (firstExpense != null) {
                checkBudgetsAndNotify(firstExpense)
            }
            mapped.filter { it.type == TransactionType.EXPENSE }.forEach { matchAndRecordSubscriptionCharge(it) }
            mapped
        }
        autoRecordPricePoints(withIds)
        evaluateAllChallenges(notifyUser = true)
        return txs.size
    }

    /** Replaces every stored line for a transaction, keeping the typed order. */
    suspend fun replaceTransactionItems(transactionId: Long, items: List<TransactionItemInput>) {
        if (transactionId <= 0L) return
        db.withTransaction {
            transactionItemDao.deleteForTransaction(transactionId)
            if (items.isNotEmpty()) {
                transactionItemDao.insertAll(
                    items.mapIndexed { index, item ->
                        TransactionItemEntity(
                            transactionId = transactionId,
                            name = item.name,
                            quantity = item.quantity,
                            lineTotalMinor = item.lineTotalMinor,
                            unitHint = item.unitHint,
                            position = index,
                        )
                    },
                )
            }
        }
    }

    suspend fun getTransactionItems(transactionId: Long): List<TransactionItemEntity> =
        transactionItemDao.getForTransaction(transactionId)

    fun observeTransactionItems(transactionId: Long): Flow<List<TransactionItemEntity>> =
        transactionItemDao.observeForTransaction(transactionId)

    suspend fun updateTransaction(tx: TransactionEntity) {
        txDao.update(tx)
        autoRecordPricePoints(listOf(tx))
        if (tx.type == TransactionType.EXPENSE) {
            matchAndRecordSubscriptionCharge(tx)
        }
        evaluateAllChallenges(notifyUser = true)
    }

    suspend fun deleteTransactionById(id: Long) {
        val tx = txDao.getById(id) ?: return
        deleteTransaction(tx)
    }

    /**
     * بترجّع حركة اتمسحت بالغلط بنفس رقمها وكل بياناتها (زرار «تراجع» في الرسالة).
     * نفس الرقم معناه إنها بتاخد مكانها الأصلي في القايمة والملخصات، مش حركة جديدة.
     */
    suspend fun restoreTransaction(tx: TransactionEntity) {
        txDao.insert(tx)
        evaluateAllChallenges(notifyUser = false)
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        txDao.delete(tx)
        subscriptionDao.deleteChargeByTransactionId(tx.id)
        syncJameyaRoundsWithTransactions()
        evaluateAllChallenges(notifyUser = false)
    }

    suspend fun approveReviewedTransaction(tx: TransactionEntity) {
        txDao.update(tx.copy(needsReview = false))
    }

    suspend fun applyCategoryToMerchant(merchant: String, categoryId: Long, applyToAll: Boolean): Boolean {
        if (applyToAll && merchant.isNotBlank()) {
            txDao.updateCategoryForMerchant(merchant, categoryId)
        }
        return categorizer.recordMerchantEdit(merchant, categoryId, applyToAll)
    }

    fun observeCreditCardBills() = creditCardBillDao.observeAll()

    suspend fun getCreditCardBillsSnapshot(): List<CreditCardBillEntity> = creditCardBillDao.getAllSnapshot()

    suspend fun setCreditCardBillStatus(bill: CreditCardBillEntity, status: String) {
        creditCardBillDao.update(bill.copy(status = status))
    }

    suspend fun setCreditCardBillReminderDays(bill: CreditCardBillEntity, days: Int) {
        creditCardBillDao.update(bill.copy(reminderDaysBefore = days.coerceIn(0, 30)))
    }

    /**
     * Runs the bill detector over one bank message and stores the obligation it found.
     * Returns the stored bill, or null when the message is not a credit-card statement.
     */
    suspend fun ingestCreditCardBill(
        rawBody: String,
        sender: String?,
        timestampMillis: Long = System.currentTimeMillis(),
    ): CreditCardBillEntity? {
        val receivedAt = java.time.Instant.ofEpochMilli(timestampMillis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
        val result = try {
            BillDetector.classify(SmsIn(rawBody, sender, receivedAt))
        } catch (e: Exception) {
            // نص الرسالة مش متوقع: مفيش فاتورة نستخرجها، وبنرجّع null بدل ما نكسر الاستيراد.
            return null
        }
        if (result.confidence == Confidence.NOT_A_BILL) return null
        if (creditCardBillDao.countByRawBody(rawBody) > 0) return null

        val bankName = result.bank?.let { bankDisplayName(it) } ?: "بطاقة ائتمان"
        val status = if (result.confidence == Confidence.NEEDS_CONFIRMATION) {
            CreditCardBillEntity.STATUS_NEEDS_CONFIRMATION
        } else {
            CreditCardBillEntity.STATUS_OPEN
        }
        val entity = CreditCardBillEntity(
            bankName = bankName,
            bankId = result.bank?.name,
            totalDueMinor = result.totalDue?.let { Math.round(it.amount * 100.0) },
            minimumDueMinor = result.minimumDue?.let { Math.round(it.amount * 100.0) },
            currency = if (result.totalDue?.currency == "unknown") "EGP" else "EGP",
            dueDateEpochDay = result.dueDate?.toEpochDay(),
            dueDateAmbiguous = result.dueDateAmbiguous,
            yearInferred = result.yearInferred,
            cardLast4 = result.cardLast4,
            confidence = result.confidence.name,
            score = result.score,
            rawBody = rawBody,
            sender = sender,
            receivedAt = timestampMillis,
            status = status,
            reminderDaysBefore = CreditCardBillEntity.DEFAULT_REMINDER_DAYS,
        )
        val id = creditCardBillDao.insert(entity)
        return entity.copy(id = id)
    }

    private fun bankDisplayName(id: com.qirshak.app.domain.bill.BankId): String = when (id) {
        com.qirshak.app.domain.bill.BankId.NBE -> "البنك الأهلي المصري"
        com.qirshak.app.domain.bill.BankId.CIB -> "CIB"
        com.qirshak.app.domain.bill.BankId.BANQUE_MISR -> "بنك مصر"
        com.qirshak.app.domain.bill.BankId.QNB_ALAHALI -> "QNB الأهلي"
        com.qirshak.app.domain.bill.BankId.HSBC_EG -> "HSBC مصر"
        com.qirshak.app.domain.bill.BankId.ALEXBANK -> "بنك الإسكندرية"
        com.qirshak.app.domain.bill.BankId.BANQUE_DU_CAIRE -> "بنك القاهرة"
        com.qirshak.app.domain.bill.BankId.AAIB -> "AAIB"
        com.qirshak.app.domain.bill.BankId.ADIB_EG -> "ADIB مصر"
        com.qirshak.app.domain.bill.BankId.EBANK -> "EBank"
        com.qirshak.app.domain.bill.BankId.UNITED_BANK -> "المصرف المتحد"
        com.qirshak.app.domain.bill.BankId.MASHREQ_EG -> "Mashreq مصر"
        com.qirshak.app.domain.bill.BankId.NBK_EG -> "NBK مصر"
        com.qirshak.app.domain.bill.BankId.FABMISR -> "FABMISR"
        com.qirshak.app.domain.bill.BankId.OTHER -> "بطاقة ائتمان"
    }

    suspend fun parseAndSaveNotification(
        rawBody: String,
        packageName: String,
        timestampMillis: Long = System.currentTimeMillis(),
        notifyUser: Boolean = true,
    ): SmsSaveResult {
        val enabledPackages = prefsRepo.getSnapshot().whitelistedNotificationPackages
        if (!NotificationWhitelistFilter.shouldProcess(packageName, enabledPackages)) {
            return SmsSaveResult.Ignored(IgnoreReason.PROMO_OR_NO_TRANSACTION)
        }
        val appLabel = BankAppWhitelist.labelForPackage(packageName)
        return parseAndSaveSms(
            rawBody = rawBody,
            sender = appLabel,
            timestampMillis = timestampMillis,
            notifyUser = notifyUser,
            source = TransactionSource.NOTIFICATION,
        )
    }

    suspend fun parseAndSaveSms(
        rawBody: String,
        sender: String,
        timestampMillis: Long = System.currentTimeMillis(),
        notifyUser: Boolean = true,
        source: TransactionSource = TransactionSource.SMS,
        bankName: String? = null,
    ): SmsSaveResult {
        // A credit-card statement is a commitment to pay, never an expense: detect it before the
        // transaction parser so the same SMS cannot be logged twice.
        ingestCreditCardBill(rawBody, sender, timestampMillis)?.let {
            return SmsSaveResult.Ignored(IgnoreReason.BILL_DETECTED)
        }
        val customPatterns = smsPatternDao.getEnabledSnapshot()
        when (val outcome = smsParser.parse(rawBody, sender, timestampMillis, customPatterns)) {
            is SmsParseOutcome.Ignored -> return SmsSaveResult.Ignored(outcome.reason)
            is SmsParseOutcome.Parsed -> {
                if (txDao.existsBySmsHash(outcome.smsHash)) {
                    return SmsSaveResult.Duplicate
                }
                val accounts = accountDao.getAllSnapshot()
                val matchedAccount = outcome.cardLast4?.let { last4 ->
                    accounts.firstOrNull { it.last4 == last4 }
                } ?: bankName?.let { bank ->
                    accounts.firstOrNull { it.name.contains(bank, ignoreCase = true) }
                } ?: accounts.firstOrNull { it.id == 2L || it.name.contains("بنك") } ?: accounts.firstOrNull()

                // The same notification, posted again minutes later (an update, a re-post when the
                // bank app wakes up), is the same purchase: it is not filed twice and no second
                // notification goes back to the person. A second purchase at the same shop for the
                // same price is not that: the reference or the text tells the two apart.
                if (source == TransactionSource.NOTIFICATION) {
                    val incoming = NotificationRepeatDetector.Notification(
                        accountId = matchedAccount?.id ?: 1L,
                        amountMinor = outcome.amountMinor,
                        type = outcome.type.name,
                        merchant = outcome.merchant,
                        rawText = rawBody.take(500),
                    )
                    val alreadyFiled = txDao.notificationCandidates(
                        amount = outcome.amountMinor,
                        type = outcome.type.name,
                        minTs = timestampMillis - NOTIFICATION_REPEAT_WINDOW_MS,
                        maxTs = timestampMillis + NOTIFICATION_REPEAT_WINDOW_MS,
                        source = source.name,
                    ).any { filed ->
                        NotificationRepeatDetector.isSameNotification(
                            filed = NotificationRepeatDetector.Notification(
                                accountId = filed.accountId,
                                amountMinor = filed.amount,
                                type = filed.type.name,
                                merchant = filed.merchant,
                                rawText = filed.rawText,
                            ),
                            incoming = incoming,
                        )
                    }
                    if (alreadyFiled) return SmsSaveResult.Duplicate
                }
                // The same purchase can arrive twice from two places: once by bank message and
                // once from a screenshot or a photo. Same amount, same type, within eighteen
                // hours, from another source is the same purchase, so it is not counted twice.
                val crossSource = txDao.existsCrossSourceDuplicate(
                    amount = outcome.amountMinor,
                    type = outcome.type.name,
                    minTs = timestampMillis - CROSS_SOURCE_WINDOW_MS,
                    maxTs = timestampMillis + CROSS_SOURCE_WINDOW_MS,
                    source = source.name,
                )
                if (crossSource) {
                    if (notifyUser) {
                        NotificationHelper.showDuplicateSkippedNotification(
                            context = context,
                            amountMinor = outcome.amountMinor,
                            currency = outcome.currency,
                        )
                    }
                    return SmsSaveResult.Duplicate
                }
                val categoryId = categorizer.suggestCategory(outcome.merchant, outcome.type)

                val locCtx = LocaleController.localizedContext(context)
                val entity = TransactionEntity(
                    amount = outcome.amountMinor,
                    currency = outcome.currency,
                    type = outcome.type,
                    categoryId = categoryId,
                    merchant = outcome.merchant,
                    note = buildString {
                        if (outcome.sender.isNotBlank()) append(outcome.sender) else if (!bankName.isNullOrBlank()) append(bankName)
                        if (outcome.cardLast4 != null) {
                            if (isNotEmpty()) append(" • ")
                            append(locCtx.getString(R.string.repo_card_suffix, outcome.cardLast4))
                        }
                    },
                    timestamp = timestampMillis,
                    source = source,
                    rawText = rawBody.take(500),
                    smsHash = outcome.smsHash,
                    confidence = outcome.confidence,
                    needsReview = outcome.needsReview,
                    accountId = matchedAccount?.id ?: 1L,
                )
                val id = saveTransaction(entity)
                val category = categoryDao.getById(categoryId)
                val categoryName = LocaleController.localizedCategoryName(category, locCtx)
                if (notifyUser) {
                    val prefs = prefsRepo.getSnapshot()
                    val budgetInfo = computeBudgetBannerForNotification(
                        categoryId = categoryId,
                        fiscalStartDay = prefs.fiscalMonthStartDay,
                        rates = prefs.ratesMap(),
                        useArabicDigits = prefs.useArabicDigits,
                    )
                    NotificationHelper.showTransactionLoggedNotification(
                        context = context,
                        txId = id,
                        amountMinor = entity.amount,
                        currency = entity.currency,
                        merchant = entity.merchant,
                        categoryName = categoryName,
                        categoryIconKey = category?.icon ?: "payments",
                        categoryColorHex = category?.colorHex ?: "#2FDB6E",
                        budgetSummaryText = budgetInfo?.first,
                        budgetPercentUsed = budgetInfo?.second,
                        useArabicDigits = prefs.useArabicDigits,
                    )
                }
                return SmsSaveResult.Saved(id, entity.copy(id = id), categoryName)
            }
        }
    }

    private suspend fun computeBudgetBannerForNotification(
        categoryId: Long,
        fiscalStartDay: Int,
        rates: Map<String, Double>,
        useArabicDigits: Boolean,
    ): Pair<String, Int>? {
        val budgets = budgetDao.getAllSnapshot()
        if (budgets.isEmpty()) return null
        val targetBudget = budgets.firstOrNull { it.categoryId == null }
            ?: budgets.firstOrNull { it.categoryId == categoryId }
            ?: return null
        val limitEgp = CurrencyConverter.toEgpMinor(targetBudget.monthlyLimit, targetBudget.currency, rates)
        if (limitEgp <= 0L) return null

        val period = FiscalDateUtils.currentFiscalPeriod(fiscalStartDay)
        val monthExpenses = txDao.getBetweenSnapshot(period.startMillis, period.endMillis)
            .filter { it.type == TransactionType.EXPENSE }
        val spentEgp = monthExpenses
            .filter { targetBudget.categoryId == null || it.categoryId == targetBudget.categoryId }
            .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
        val locCtx = LocaleController.localizedContext(context)
        val isAr = LocaleController.isArabicActive(locCtx)
        val pct = ((spentEgp * 100.0) / limitEgp).toInt().coerceAtLeast(0)
        val monthName = FiscalDateUtils.periodMonthName(period, isAr)
        val spentStr = com.qirshak.app.core.util.NumberFormatter.formatNotificationAmount(spentEgp, "EGP", useArabicDigits, isAr)
        val limitStr = com.qirshak.app.core.util.NumberFormatter.formatNotificationAmount(limitEgp, "EGP", useArabicDigits, isAr)
        val pctStr = com.qirshak.app.core.util.NumberFormatter.formatPercent(pct.toDouble(), useArabicDigits, isAr)
        val label = locCtx.getString(R.string.notif_budget_banner, monthName, spentStr, limitStr, pctStr)
        return label to pct
    }

    private suspend fun checkBudgetsAndNotify(tx: TransactionEntity) {
        val prefs = prefsRepo.getSnapshot()
        val budgets = budgetDao.getAllSnapshot()
        if (budgets.isEmpty()) return
        val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay)
        val monthTxs = txDao.getBetweenSnapshot(period.startMillis, period.endMillis)
            .filter { it.type == TransactionType.EXPENSE }
        val rates = prefs.ratesMap()
        val categories = categoryDao.getAllSnapshot().associateBy { it.id }

        for (budget in budgets) {
            if (budget.monthlyLimit <= 0L) continue
            if (budget.categoryId != null && budget.categoryId != tx.categoryId) continue

            val spentEgp = monthTxs
                .filter { budget.categoryId == null || it.categoryId == budget.categoryId }
                .sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
            val limitEgp = CurrencyConverter.toEgpMinor(budget.monthlyLimit, budget.currency, rates)
            if (limitEgp <= 0L) continue

            val pct = ((spentEgp * 100.0) / limitEgp).toInt()
            if (pct >= 80) {
                val threshold = if (pct >= 100) 100 else 80
                if (prefsRepo.markBudgetAlertSentIfNew(budget.id, period.startMillis, threshold)) {
                    val locCtx = LocaleController.localizedContext(context)
                    val catName = budget.categoryId?.let { LocaleController.localizedCategoryName(categories[it], locCtx) }
                        ?: locCtx.getString(R.string.total_budget_label)
                    NotificationHelper.showBudgetAlertNotification(
                        context = context,
                        budgetId = budget.id,
                        categoryName = catName,
                        spentEgpMinor = spentEgp,
                        limitEgpMinor = limitEgp,
                        percentUsed = pct,
                        useArabicDigits = prefs.useArabicDigits,
                    )
                }
            }
        }
    }

    suspend fun saveBudget(budget: BudgetEntity): Long = budgetDao.insert(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.delete(budget)

    suspend fun addInstallment(installment: InstallmentEntity): Long {
        return db.withTransaction {
            val id = installmentDao.insertInstallment(installment)
            val startLocal = Instant.ofEpochMilli(installment.startDate)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val payments = (0 until installment.monthsCount).map { idx ->
                val targetMonth = startLocal.plusMonths(idx.toLong())
                val clampedDay = installment.dayOfMonth.coerceIn(1, targetMonth.lengthOfMonth())
                val dueMillis = targetMonth.withDayOfMonth(clampedDay)
                    .atTime(9, 0)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                InstallmentPaymentEntity(
                    installmentId = id,
                    dueDate = dueMillis,
                    paidDate = if (idx < installment.paidCount) dueMillis else null,
                )
            }
            installmentDao.insertPayments(payments)
            id
        }
    }

    suspend fun markInstallmentPaid(installment: InstallmentEntity) {
        if (installment.paidCount >= installment.monthsCount) return
        db.withTransaction {
            val locCtx = LocaleController.localizedContext(context)
            val now = System.currentTimeMillis()
            val txId = txDao.insert(
                TransactionEntity(
                    amount = installment.monthlyAmount,
                    currency = "EGP",
                    type = TransactionType.EXPENSE,
                    categoryId = installment.categoryId,
                    merchant = locCtx.getString(R.string.repo_inst_prefix, installment.title),
                    note = locCtx.getString(R.string.repo_inst_note, installment.paidCount + 1, installment.monthsCount),
                    timestamp = now,
                    source = TransactionSource.MANUAL,
                    accountId = 2L,
                )
            )
            val payments = installmentDao.getPaymentsSnapshot(installment.id)
            val nextUnpaid = payments.firstOrNull { it.paidDate == null }
            if (nextUnpaid != null) {
                installmentDao.updatePayment(nextUnpaid.copy(paidDate = now, transactionId = txId))
            }
            installmentDao.updateInstallment(
                installment.copy(paidCount = (installment.paidCount + 1).coerceAtMost(installment.monthsCount))
            )
        }
    }

    suspend fun deleteInstallment(installment: InstallmentEntity) {
        db.withTransaction {
            installmentDao.deletePaymentsForInstallment(installment.id)
            installmentDao.deleteInstallment(installment)
        }
    }

    fun observeInstallmentPayments(installmentId: Long): Flow<List<InstallmentPaymentEntity>> =
        installmentDao.observePayments(installmentId)

    suspend fun saveRule(rule: MerchantRuleEntity): Long = ruleDao.insert(rule)
    suspend fun updateRule(rule: MerchantRuleEntity) = ruleDao.update(rule)
    suspend fun deleteRule(rule: MerchantRuleEntity) = ruleDao.delete(rule)
    suspend fun getRulesSnapshot(): List<MerchantRuleEntity> = ruleDao.getAllSnapshot()

    fun searchCategoryRules(query: String): Flow<List<CategoryRuleEntity>> = categoryRuleDao.search(query)
    suspend fun getCategoryRulesSnapshot(): List<CategoryRuleEntity> = categoryRuleDao.getAllSnapshot()
    suspend fun saveCategoryRule(rule: CategoryRuleEntity): Long = categoryRuleDao.insert(rule)
    suspend fun updateCategoryRule(rule: CategoryRuleEntity) = categoryRuleDao.update(rule)
    suspend fun deleteCategoryRule(rule: CategoryRuleEntity) = categoryRuleDao.delete(rule)
    suspend fun deleteCategoryRuleById(id: Long) = categoryRuleDao.deleteById(id)

    suspend fun teachCategoryRule(
        pattern: String,
        categoryId: Long,
    ): CategoryRuleEntity {
        val clean = pattern.trim()
        val existing = categoryRuleDao.findByExactPattern(clean)
        val rule = if (existing != null) {
            val updated = existing.copy(
                categoryId = categoryId,
                hitCount = existing.hitCount + 1,
            )
            categoryRuleDao.update(updated)
            updated
        } else {
            val newRule = CategoryRuleEntity(
                pattern = clean,
                matchType = "CONTAINS",
                categoryId = categoryId,
                createdAt = System.currentTimeMillis(),
                hitCount = 1,
            )
            val id = categoryRuleDao.insert(newRule)
            newRule.copy(id = id)
        }
        if (clean.isNotBlank()) {
            txDao.updateCategoryForMerchant(clean, categoryId)
        }
        // Keep merchantRuleDao in sync for existing callers
        teachMerchantRule(clean, categoryId)
        return rule
    }

    suspend fun teachMerchantRule(
        merchant: String,
        categoryId: Long,
        isRegex: Boolean = false,
    ): MerchantRuleEntity {
        val clean = merchant.trim()
        val existing = ruleDao.findByExactPattern(clean)
        val rule = if (existing != null) {
            val updated = existing.copy(
                categoryId = categoryId,
                source = com.qirshak.app.data.local.entity.RuleSource.USER,
                hits = existing.hits + 1,
                isRegex = isRegex,
            )
            ruleDao.update(updated)
            updated
        } else {
            val newRule = MerchantRuleEntity(
                pattern = clean,
                categoryId = categoryId,
                source = com.qirshak.app.data.local.entity.RuleSource.USER,
                hits = 1,
                isRegex = isRegex,
            )
            val id = ruleDao.insert(newRule)
            newRule.copy(id = id)
        }
        if (clean.isNotBlank()) {
            txDao.updateCategoryForMerchant(clean, categoryId)
        }
        return rule
    }

    suspend fun saveAccount(account: AccountEntity): Long = accountDao.insert(account)
    suspend fun deleteAccount(account: AccountEntity) = accountDao.delete(account)

    suspend fun saveSmsPattern(pattern: SmsPatternEntity): Long = smsPatternDao.insert(pattern)
    suspend fun updateSmsPattern(pattern: SmsPatternEntity) = smsPatternDao.update(pattern)
    suspend fun deleteSmsPattern(pattern: SmsPatternEntity) = smsPatternDao.delete(pattern)

    suspend fun getSavingsGoalsSnapshot(): List<SavingsGoalEntity> = savingsGoalDao.getAllSnapshot()

    suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Long {
        return db.withTransaction {
            val existing = savingsGoalDao.getAllSnapshot()
            val shouldBePrimary = goal.isPrimary || existing.isEmpty()
            if (shouldBePrimary) {
                savingsGoalDao.clearPrimaryFlags()
            }
            savingsGoalDao.insert(goal.copy(isPrimary = shouldBePrimary))
        }
    }

    suspend fun setPrimarySavingsGoal(goalId: Long) {
        savingsGoalDao.setPrimaryGoal(goalId)
    }

    suspend fun contributeToSavingsGoal(goal: SavingsGoalEntity, addedMinor: Long) {
        if (addedMinor <= 0L) return
        savingsGoalDao.update(
            goal.copy(savedAmountMinor = (goal.savedAmountMinor + addedMinor).coerceAtLeast(0L)),
        )
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = savingsGoalDao.delete(goal)

    data class JameyaMemberInput(
        val name: String,
        val phone: String? = null,
        val turnIndex: Int,
    )

    fun observeJameyaMembers(jameyaId: Long): Flow<List<JameyaMemberEntity>> =
        jameyaDao.observeMembers(jameyaId)

    fun observeJameyaRounds(jameyaId: Long): Flow<List<JameyaRoundEntity>> =
        jameyaDao.observeRounds(jameyaId)

    suspend fun createJameya(
        name: String,
        monthlyAmountMinor: Long,
        currency: String,
        startDateEpochDay: Long,
        payoutDayOfMonth: Int,
        myTurnIndex: Int,
        reminderDaysBefore: Int,
        note: String,
        members: List<JameyaMemberInput>,
    ): Long {
        val sortedMembers = members.sortedBy { it.turnIndex }
        val count = sortedMembers.size.coerceAtLeast(1)
        val safeTurn = myTurnIndex.coerceIn(1, count)
        val jameyaId = db.withTransaction {
            val id = jameyaDao.insertJameya(
                JameyaEntity(
                    name = name.trim(),
                    monthlyAmount = monthlyAmountMinor,
                    currency = currency,
                    membersCount = count,
                    startDate = startDateEpochDay,
                    payoutDayOfMonth = payoutDayOfMonth.coerceIn(1, 31),
                    myTurnIndex = safeTurn,
                    reminderDaysBefore = reminderDaysBefore.coerceIn(0, 15),
                    status = JameyaStatus.ACTIVE.name,
                    note = note.trim(),
                ),
            )
            val locCtx = LocaleController.localizedContext(context)
            val memberEntities = sortedMembers.mapIndexed { idx, m ->
                JameyaMemberEntity(
                    jameyaId = id,
                    name = m.name.trim().ifBlank { locCtx.getString(R.string.repo_jameya_member_default, idx + 1) },
                    phone = m.phone?.trim()?.ifBlank { null },
                    turnIndex = idx + 1,
                )
            }
            val insertedIds = jameyaDao.insertMembers(memberEntities)
            val roundsPlan = JameyaCalculator.generateRounds(
                membersCount = count,
                startDateEpochDay = startDateEpochDay,
                payoutDayOfMonth = payoutDayOfMonth,
                memberIdsOrderedByTurn = insertedIds,
            )
            jameyaDao.insertRounds(
                roundsPlan.map { plan ->
                    JameyaRoundEntity(
                        jameyaId = id,
                        roundNumber = plan.roundNumber,
                        dueDate = plan.dueDateEpochDay,
                        recipientMemberId = plan.recipientMemberId,
                    )
                },
            )
            id
        }
        val firstDue = jameyaDao.getRoundsSnapshot(jameyaId).firstOrNull { !it.paidByMe }?.dueDate
        runCatching {
            WorkScheduler.scheduleJameyaReminder(
                context = context,
                jameyaId = jameyaId,
                nextRoundDueEpochDay = firstDue,
                reminderDaysBefore = reminderDaysBefore.coerceIn(0, 15),
                isActive = true,
            )
        }
        return jameyaId
    }

    suspend fun updateJameyaMembers(
        jameyaId: Long,
        newMembers: List<JameyaMemberInput>,
        newMyTurnIndex: Int,
    ): Result<Unit> {
        val locCtx = LocaleController.localizedContext(context)
        val jameya = jameyaDao.getById(jameyaId)
            ?: return Result.failure(IllegalArgumentException(locCtx.getString(R.string.repo_jameya_not_found)))
        val existingRounds = jameyaDao.getRoundsSnapshot(jameyaId)
        val roundInputs = existingRounds.map {
            JameyaRoundInput(it.roundNumber, it.dueDate, it.paidByMe, it.payoutReceived)
        }
        if (!JameyaCalculator.canEditMembers(roundInputs)) {
            return Result.failure(IllegalStateException(locCtx.getString(R.string.repo_jameya_edit_blocked)))
        }
        val sortedMembers = newMembers.sortedBy { it.turnIndex }
        if (sortedMembers.isEmpty()) {
            return Result.failure(IllegalArgumentException(locCtx.getString(R.string.repo_jameya_min_member)))
        }
        val count = sortedMembers.size
        val safeTurn = newMyTurnIndex.coerceIn(1, count)
        db.withTransaction {
            jameyaDao.deleteRoundsForJameya(jameyaId)
            jameyaDao.deleteMembersForJameya(jameyaId)
            val memberEntities = sortedMembers.mapIndexed { idx, m ->
                JameyaMemberEntity(
                    jameyaId = jameyaId,
                    name = m.name.trim().ifBlank { locCtx.getString(R.string.repo_jameya_member_default, idx + 1) },
                    phone = m.phone?.trim()?.ifBlank { null },
                    turnIndex = idx + 1,
                )
            }
            val insertedIds = jameyaDao.insertMembers(memberEntities)
            val updatedJameya = jameya.copy(
                membersCount = count,
                myTurnIndex = safeTurn,
            )
            jameyaDao.updateJameya(updatedJameya)
            val plan = JameyaCalculator.generateRounds(
                membersCount = count,
                startDateEpochDay = updatedJameya.startDate,
                payoutDayOfMonth = updatedJameya.payoutDayOfMonth,
                memberIdsOrderedByTurn = insertedIds,
            )
            jameyaDao.insertRounds(
                plan.map {
                    JameyaRoundEntity(
                        jameyaId = jameyaId,
                        roundNumber = it.roundNumber,
                        dueDate = it.dueDateEpochDay,
                        recipientMemberId = it.recipientMemberId,
                    )
                },
            )
        }
        val nextDue = jameyaDao.getRoundsSnapshot(jameyaId).firstOrNull { !it.paidByMe }?.dueDate
        runCatching {
            WorkScheduler.scheduleJameyaReminder(
                context = context,
                jameyaId = jameyaId,
                nextRoundDueEpochDay = nextDue,
                reminderDaysBefore = jameya.reminderDaysBefore,
                isActive = jameya.status == JameyaStatus.ACTIVE.name,
            )
        }
        return Result.success(Unit)
    }

    suspend fun getOrCreateJameyaCategory(type: TransactionType): CategoryEntity {
        val locCtx = LocaleController.localizedContext(context)
        val allCats = categoryDao.getAllSnapshot()
        val existing = allCats.firstOrNull {
            (it.name.trim() == "جمعية" || it.name.trim().equals("Jameya", ignoreCase = true)) &&
                it.type == type
        }
        if (existing != null) return existing
        val newCat = CategoryEntity(
            name = locCtx.getString(R.string.repo_jameya_cat_name),
            icon = if (type == TransactionType.EXPENSE) "calendar_month" else "savings",
            colorHex = if (type == TransactionType.EXPENSE) "#14A650" else "#059669",
            isDefault = false,
            type = type,
        )
        val id = categoryDao.insert(newCat)
        return newCat.copy(id = id)
    }

    suspend fun payJameyaRound(jameya: JameyaEntity, round: JameyaRoundEntity) {
        if (round.paidByMe) return
        val locCtx = LocaleController.localizedContext(context)
        val todayEpoch = LocalDate.now().toEpochDay()
        val nowMillis = System.currentTimeMillis()
        db.withTransaction {
            val cat = getOrCreateJameyaCategory(TransactionType.EXPENSE)
            val txId = txDao.insert(
                TransactionEntity(
                    amount = jameya.monthlyAmount,
                    currency = jameya.currency,
                    type = TransactionType.EXPENSE,
                    categoryId = cat.id,
                    merchant = locCtx.getString(R.string.repo_jameya_pay_merchant, jameya.name),
                    note = locCtx.getString(R.string.repo_jameya_pay_note, jameya.name, round.roundNumber),
                    timestamp = nowMillis,
                    source = TransactionSource.MANUAL,
                    accountId = 1L,
                ),
            )
            jameyaDao.updateRound(
                round.copy(
                    paidByMe = true,
                    paidDate = todayEpoch,
                    payTransactionId = txId,
                ),
            )
            val allRounds = jameyaDao.getRoundsSnapshot(jameya.id)
            val allPaid = allRounds.all { it.paidByMe }
            val myRoundDone = allRounds.firstOrNull { it.roundNumber == jameya.myTurnIndex }?.payoutReceived == true
            if (allPaid && myRoundDone) {
                jameyaDao.updateJameya(jameya.copy(status = JameyaStatus.CLOSED.name))
            }
        }
        val nextDue = jameyaDao.getRoundsSnapshot(jameya.id).firstOrNull { !it.paidByMe }?.dueDate
        runCatching {
            WorkScheduler.scheduleJameyaReminder(
                context = context,
                jameyaId = jameya.id,
                nextRoundDueEpochDay = nextDue,
                reminderDaysBefore = jameya.reminderDaysBefore,
                isActive = nextDue != null,
            )
        }
    }

    suspend fun receiveJameyaPayout(jameya: JameyaEntity, round: JameyaRoundEntity) {
        if (round.payoutReceived) return
        val locCtx = LocaleController.localizedContext(context)
        val todayEpoch = LocalDate.now().toEpochDay()
        val nowMillis = System.currentTimeMillis()
        val payoutAmount = JameyaCalculator.calculatePayoutAmount(jameya.monthlyAmount, jameya.membersCount)
        db.withTransaction {
            val cat = getOrCreateJameyaCategory(TransactionType.INCOME)
            val txId = txDao.insert(
                TransactionEntity(
                    amount = payoutAmount,
                    currency = jameya.currency,
                    type = TransactionType.INCOME,
                    categoryId = cat.id,
                    merchant = locCtx.getString(R.string.repo_jameya_payout_merchant, jameya.name),
                    note = locCtx.getString(R.string.repo_jameya_payout_note, jameya.name, round.roundNumber),
                    timestamp = nowMillis,
                    source = TransactionSource.MANUAL,
                    accountId = 1L,
                ),
            )
            jameyaDao.updateRound(
                round.copy(
                    payoutReceived = true,
                    payoutDate = todayEpoch,
                    payoutTransactionId = txId,
                ),
            )
            val allRounds = jameyaDao.getRoundsSnapshot(jameya.id)
            if (allRounds.all { it.paidByMe }) {
                jameyaDao.updateJameya(jameya.copy(status = JameyaStatus.CLOSED.name))
            }
        }
    }

    suspend fun closeOrReopenJameya(jameya: JameyaEntity, close: Boolean) {
        val newStatus = if (close) JameyaStatus.CLOSED.name else JameyaStatus.ACTIVE.name
        jameyaDao.updateJameya(jameya.copy(status = newStatus))
        val nextDue = if (close) null else jameyaDao.getRoundsSnapshot(jameya.id).firstOrNull { !it.paidByMe }?.dueDate
        runCatching {
            WorkScheduler.scheduleJameyaReminder(
                context = context,
                jameyaId = jameya.id,
                nextRoundDueEpochDay = nextDue,
                reminderDaysBefore = jameya.reminderDaysBefore,
                isActive = !close && nextDue != null,
            )
        }
    }

    suspend fun deleteJameya(jameya: JameyaEntity) {
        jameyaDao.deleteJameya(jameya)
        runCatching { WorkScheduler.cancelJameyaReminder(context, jameya.id) }
    }

    /**
     * Reverts any round's paid/payout status if its linked transaction was deleted from Expenses screen.
     */
    suspend fun syncJameyaRoundsWithTransactions() {
        val allRounds = jameyaDao.getAllRoundsSnapshot()
        if (allRounds.isEmpty()) return
        val touchedJameyaIds = mutableSetOf<Long>()
        for (round in allRounds) {
            var updated = round
            var changed = false
            val payTxId = round.payTransactionId
            if (round.paidByMe && payTxId != null && txDao.getById(payTxId) == null) {
                updated = updated.copy(paidByMe = false, paidDate = null, payTransactionId = null)
                changed = true
            }
            val payoutTxId = round.payoutTransactionId
            if (round.payoutReceived && payoutTxId != null && txDao.getById(payoutTxId) == null) {
                updated = updated.copy(payoutReceived = false, payoutDate = null, payoutTransactionId = null)
                changed = true
            }
            if (changed) {
                jameyaDao.updateRound(updated)
                touchedJameyaIds.add(round.jameyaId)
            }
        }
        for (jId in touchedJameyaIds) {
            val j = jameyaDao.getById(jId) ?: continue
            if (j.status == JameyaStatus.CLOSED.name) {
                jameyaDao.updateJameya(j.copy(status = JameyaStatus.ACTIVE.name))
            }
        }
    }

    // --- Price Watch (Band 3) ---

    fun observePricePoints(watchId: Long): Flow<List<PricePointEntity>> =
        priceWatchDao.observePointsForWatch(watchId)

    suspend fun createPriceWatch(
        name: String,
        keywords: String,
        unitLabel: String,
        categoryId: Long?,
    ): Long {
        val locCtx = LocaleController.localizedContext(context)
        val cleanName = name.trim()
        val cleanKeywords = keywords.trim().ifBlank { cleanName }
        return priceWatchDao.insertWatch(
            PriceWatchEntity(
                name = cleanName,
                keywords = cleanKeywords,
                unitLabel = unitLabel.trim().ifBlank { locCtx.getString(R.string.repo_watch_unit_default) },
                categoryId = categoryId,
            ),
        )
    }

    suspend fun deletePriceWatch(watch: PriceWatchEntity) {
        priceWatchDao.deleteWatch(watch)
    }

    suspend fun addManualPricePoint(
        watchId: Long,
        totalAmountMinor: Long,
        quantity: Double,
        dateMillis: Long,
        note: String,
    ): Long {
        val unitPrice = PriceInflationCalculator.calculateUnitPrice(totalAmountMinor, quantity)
        return priceWatchDao.insertPoint(
            PricePointEntity(
                watchId = watchId,
                pricePerUnit = unitPrice,
                quantity = quantity.coerceAtLeast(0.01),
                totalAmount = totalAmountMinor,
                date = dateMillis,
                transactionId = null,
                note = note.trim(),
            ),
        )
    }

    suspend fun deletePricePoint(point: PricePointEntity) {
        priceWatchDao.deletePoint(point)
    }

    suspend fun previewHistoricalPriceMatches(watch: PriceWatchEntity): List<TransactionEntity> {
        val txs = txDao.getAllSnapshot()
        val points = priceWatchDao.getPointsForWatchSnapshot(watch.id)
        return PriceWatchMatcher.findHistoricalMatches(watch, txs, points)
    }

    suspend fun applyHistoricalPriceMatches(
        watch: PriceWatchEntity,
        selectedTransactions: List<TransactionEntity>,
    ): Int {
        if (selectedTransactions.isEmpty()) return 0
        val rates = prefsRepo.getSnapshot().ratesMap()
        var added = 0
        val toInsert = mutableListOf<PricePointEntity>()
        for (tx in selectedTransactions) {
            if (tx.id <= 0L) continue
            if (priceWatchDao.existsForWatchAndTransaction(watch.id, tx.id)) continue
            val egpAmount = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
            toInsert.add(
                PricePointEntity(
                    watchId = watch.id,
                    pricePerUnit = egpAmount,
                    quantity = 1.0,
                    totalAmount = egpAmount,
                    date = tx.timestamp,
                    transactionId = tx.id,
                    note = tx.merchant,
                ),
            )
            added++
        }
        if (toInsert.isNotEmpty()) {
            priceWatchDao.insertPoints(toInsert)
        }
        return added
    }

    private suspend fun autoRecordPricePoints(txs: List<TransactionEntity>) {
        if (txs.isEmpty()) return
        val watches = priceWatchDao.getAllWatchesSnapshot()
        if (watches.isEmpty()) return
        val existingPoints = priceWatchDao.getAllPointsSnapshot()
        val rates = prefsRepo.getSnapshot().ratesMap()
        val newPoints = mutableListOf<PricePointEntity>()
        for (tx in txs) {
            if (tx.id <= 0L) continue
            val matching = PriceWatchMatcher.findMatchingWatches(watches, tx, existingPoints + newPoints)
            for (watch in matching) {
                val egpAmount = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
                newPoints.add(
                    PricePointEntity(
                        watchId = watch.id,
                        pricePerUnit = egpAmount,
                        quantity = 1.0,
                        totalAmount = egpAmount,
                        date = tx.timestamp,
                        transactionId = tx.id,
                        note = tx.merchant,
                    ),
                )
            }
        }
        if (newPoints.isNotEmpty()) {
            priceWatchDao.insertPoints(newPoints)
        }
    }

    // --- Debts Ledger (Band 4) ---

    fun observeDebtPayments(debtId: Long): Flow<List<DebtPaymentEntity>> =
        debtDao.observePaymentsForDebt(debtId)

    suspend fun createDebt(
        personName: String,
        phone: String?,
        direction: DebtDirection,
        amountMinor: Long,
        currency: String,
        dueDateEpochDay: Long?,
        note: String,
    ): Long {
        return debtDao.insertDebt(
            DebtEntity(
                personName = personName.trim(),
                phone = phone?.trim()?.ifBlank { null },
                direction = direction.name,
                amount = amountMinor.coerceAtLeast(0L),
                currency = currency.ifBlank { "EGP" },
                dueDate = dueDateEpochDay,
                note = note.trim(),
                status = DebtStatus.OPEN.name,
            ),
        )
    }

    suspend fun updateDebt(debt: DebtEntity) {
        debtDao.updateDebt(debt)
    }

    suspend fun toggleDebtSettled(debt: DebtEntity, settle: Boolean) {
        val nextStatus = if (settle) DebtStatus.SETTLED.name else DebtStatus.OPEN.name
        debtDao.updateDebt(debt.copy(status = nextStatus))
    }

    suspend fun deleteDebt(debt: DebtEntity) {
        debtDao.deleteDebt(debt)
    }

    suspend fun recordDebtPayment(
        debt: DebtEntity,
        amountMinor: Long,
        dateMillis: Long,
        note: String,
        alsoLogTransaction: Boolean,
    ): Long {
        val cleanAmount = amountMinor.coerceAtLeast(1L)
        return db.withTransaction {
            val txId: Long? = if (alsoLogTransaction) {
                val direction = DebtCalculator.parseDirection(debt.direction)
                val txType = if (direction == DebtDirection.THEY_OWE_ME) {
                    TransactionType.INCOME
                } else {
                    TransactionType.EXPENSE
                }
                val accountId = accountDao.getAllSnapshot().firstOrNull()?.id ?: 1L
                val defaultCatId = if (txType == TransactionType.INCOME) {
                    categoryDao.getAllSnapshot().firstOrNull { it.type == TransactionType.INCOME }?.id ?: 12L
                } else {
                    categoryDao.getAllSnapshot().firstOrNull { it.type == TransactionType.EXPENSE }?.id ?: 13L
                }
                val locCtx = LocaleController.localizedContext(context)
                val prefix = if (direction == DebtDirection.THEY_OWE_ME) {
                    locCtx.getString(R.string.repo_debt_pay_received, debt.personName)
                } else {
                    locCtx.getString(R.string.repo_debt_pay_sent, debt.personName)
                }
                txDao.insert(
                    TransactionEntity(
                        amount = cleanAmount,
                        currency = debt.currency,
                        type = txType,
                        categoryId = defaultCatId,
                        merchant = prefix,
                        note = note.trim().ifBlank { debt.note },
                        timestamp = dateMillis,
                        source = TransactionSource.MANUAL,
                        needsReview = false,
                        accountId = accountId,
                    ),
                )
            } else {
                null
            }

            val paymentId = debtDao.insertPayment(
                DebtPaymentEntity(
                    debtId = debt.id,
                    amount = cleanAmount,
                    date = dateMillis,
                    note = note.trim(),
                    transactionId = txId,
                ),
            )

            val allPayments = debtDao.getPaymentsForDebtSnapshot(debt.id)
            val totalPaid = allPayments.sumOf { it.amount }
            if (totalPaid >= debt.amount && debt.status != DebtStatus.SETTLED.name) {
                debtDao.updateDebt(debt.copy(status = DebtStatus.SETTLED.name))
            }
            paymentId
        }
    }

    suspend fun deleteDebtPayment(payment: DebtPaymentEntity) {
        db.withTransaction {
            debtDao.deletePayment(payment)
            val debt = debtDao.getDebtById(payment.debtId) ?: return@withTransaction
            val remainingPayments = debtDao.getPaymentsForDebtSnapshot(debt.id)
            val totalPaid = remainingPayments.sumOf { it.amount }
            if (totalPaid < debt.amount && debt.status == DebtStatus.SETTLED.name) {
                debtDao.updateDebt(debt.copy(status = DebtStatus.OPEN.name))
            }
        }
    }

    // --- No-Spend Challenges & Achievements (Band 6) ---

    suspend fun createChallenge(
        title: String,
        type: ChallengeType,
        mode: ChallengeMode,
        blockedCategoryIds: Set<Long>,
        startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    ): Long {
        val cleanIds = if (mode == ChallengeMode.BLOCK_ALL) emptySet() else blockedCategoryIds
        val endDateEpochDay = ChallengeEvaluator.endDateForType(startDateEpochDay, type)
        val locCtx = LocaleController.localizedContext(context)
        val defaultTitle = when (type) {
            ChallengeType.DAY -> locCtx.getString(R.string.repo_challenge_default_day)
            ChallengeType.WEEK -> locCtx.getString(R.string.repo_challenge_default_week)
        }
        val challengeId = db.withTransaction {
            val id = challengeDao.insertChallenge(
                ChallengeEntity(
                    type = type.name,
                    title = title.trim().ifBlank { defaultTitle },
                    startDate = startDateEpochDay,
                    endDate = endDateEpochDay,
                    categoryFilter = ChallengeEvaluator.encodeCategoryFilter(cleanIds),
                    mode = mode.name,
                    status = ChallengeStatus.ACTIVE.name,
                ),
            )
            val initialDays = (startDateEpochDay..endDateEpochDay).map { day ->
                ChallengeDayEntity(
                    challengeId = id,
                    date = day,
                    status = ChallengeDayStatus.PENDING.name,
                    spentAmount = 0L,
                )
            }
            challengeDao.insertDays(initialDays)
            id
        }
        evaluateAllChallenges(notifyUser = false)
        return challengeId
    }

    suspend fun deleteChallenge(challenge: ChallengeEntity) {
        challengeDao.deleteChallenge(challenge)
    }

    suspend fun evaluateAllChallenges(
        notifyUser: Boolean,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PortfolioEvaluationResult {
        val challenges = challengeDao.getAllChallengesSnapshot()
        if (challenges.isEmpty()) {
            return PortfolioEvaluationResult(
                challengeResults = emptyMap(),
                currentStreak = 0,
                bestStreak = 0,
                totalCleanDays = 0,
                newlyUnlockedAchievements = emptyList(),
            )
        }

        val prefs = prefsRepo.getSnapshot()
        val rates = prefs.ratesMap()
        val transactions = txDao.getAllSnapshot()
        val existingAchievements = challengeDao.getAllAchievementsSnapshot()
        val unlockedKeys = existingAchievements.map { it.key }.toSet()
        val previousDaysByChallenge = challengeDao.getAllDaysSnapshot().groupBy { it.challengeId }

        val specs = challenges.map { entity ->
            ChallengeSpec(
                id = entity.id,
                type = ChallengeEvaluator.parseType(entity.type),
                startDateEpochDay = entity.startDate,
                endDateEpochDay = entity.endDate,
                mode = ChallengeEvaluator.parseMode(entity.mode),
                blockedCategoryIds = ChallengeEvaluator.parseCategoryFilter(entity.categoryFilter),
                currentStatus = ChallengeEvaluator.parseStatus(entity.status),
            )
        }

        val portfolio = ChallengeEvaluator.evaluatePortfolio(
            specs = specs,
            transactions = transactions,
            alreadyUnlockedKeys = unlockedKeys,
            todayEpochDay = todayEpochDay,
            zoneId = zoneId,
            rates = rates,
        )

        var newlyBrokenChallenge = false
        var newlyFinalizedCleanDay = false
        val yesterdayEpochDay = todayEpochDay - 1L
        val nowMillis = System.currentTimeMillis()

        db.withTransaction {
            for (entity in challenges) {
                val res = portfolio.challengeResults[entity.id] ?: continue
                val wasActive = entity.status == ChallengeStatus.ACTIVE.name
                val prevDaysMap = previousDaysByChallenge[entity.id]
                    .orEmpty()
                    .associateBy { it.date }

                val dayEntities = res.days.map { eval ->
                    ChallengeDayEntity(
                        id = prevDaysMap[eval.dateEpochDay]?.id ?: 0L,
                        challengeId = entity.id,
                        date = eval.dateEpochDay,
                        status = eval.status.name,
                        spentAmount = eval.spentAmountMinor,
                    )
                }
                challengeDao.insertDays(dayEntities)

                if (wasActive && res.nextStatus == ChallengeStatus.FAILED) {
                    newlyBrokenChallenge = true
                }
                if (wasActive && res.nextStatus != ChallengeStatus.FAILED) {
                    val prevYesterdayStatus = prevDaysMap[yesterdayEpochDay]?.status
                    val newYesterdayStatus = res.days.firstOrNull { it.dateEpochDay == yesterdayEpochDay }?.status
                    if (newYesterdayStatus == ChallengeDayStatus.CLEAN &&
                        prevYesterdayStatus != ChallengeDayStatus.CLEAN.name
                    ) {
                        newlyFinalizedCleanDay = true
                    }
                }

                if (entity.status != res.nextStatus.name) {
                    challengeDao.updateChallenge(entity.copy(status = res.nextStatus.name))
                }
            }

            if (portfolio.newlyUnlockedAchievements.isNotEmpty()) {
                challengeDao.insertAchievementsIgnore(
                    portfolio.newlyUnlockedAchievements.map { key ->
                        AchievementEntity(key = key.key, unlockedAt = nowMillis)
                    },
                )
            }
        }

        if (notifyUser) {
            if (newlyBrokenChallenge) {
                NotificationHelper.showChallengeBrokenNotification(context)
            } else if (newlyFinalizedCleanDay && portfolio.currentStreak >= 1) {
                NotificationHelper.showChallengeStreakNotification(
                    context = context,
                    streakDays = portfolio.currentStreak,
                    useArabicDigits = prefs.useArabicDigits,
                    isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
                )
            }
        }

        return portfolio
    }

    // --- Silent Bill Subscriptions (Band 1) ---

    suspend fun getSubscriptionsSnapshot(): List<SubscriptionEntity> =
        subscriptionDao.getAllSubscriptionsSnapshot()

    suspend fun scanAndSuggestSubscriptions(zoneId: ZoneId = ZoneId.systemDefault()): Int {
        val txs = txDao.getAllSnapshot()
        val rates = prefsRepo.getSnapshot().ratesMap()
        val detected = SubscriptionDetector.detect(txs, zoneId = zoneId, rates = rates)
        var added = 0
        for (d in detected) {
            val existing = subscriptionDao.findByMerchantKey(d.merchantKey)
            if (existing == null) {
                val subId = subscriptionDao.insertSubscription(
                    SubscriptionEntity(
                        merchantKey = d.merchantKey,
                        displayName = d.displayName,
                        amount = d.amountMinor,
                        cadence = d.cadence.name,
                        lastChargeDate = d.lastChargeDateEpochDay,
                        nextExpectedDate = d.nextExpectedDateEpochDay,
                        confidence = d.confidence,
                        status = SubscriptionStatus.SUGGESTED.name,
                    )
                )
                val charges = d.transactionIds.mapNotNull { txId ->
                    val tx = txs.firstOrNull { it.id == txId } ?: return@mapNotNull null
                    val txDay = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate().toEpochDay()
                    val egp = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)
                    SubscriptionChargeEntity(
                        subscriptionId = subId,
                        transactionId = tx.id,
                        amount = egp,
                        date = txDay,
                    )
                }
                subscriptionDao.insertCharges(charges)
                added++
            }
        }
        return added
    }

    suspend fun confirmSubscription(sub: SubscriptionEntity) {
        subscriptionDao.updateSubscription(sub.copy(status = SubscriptionStatus.CONFIRMED.name))
    }

    suspend fun dismissSubscription(sub: SubscriptionEntity) {
        subscriptionDao.updateSubscription(sub.copy(status = SubscriptionStatus.DISMISSED.name))
    }

    suspend fun deleteSubscription(sub: SubscriptionEntity) {
        subscriptionDao.deleteSubscription(sub)
    }

    private suspend fun matchAndRecordSubscriptionCharge(tx: TransactionEntity, zoneId: ZoneId = ZoneId.systemDefault()) {
        val confirmed = subscriptionDao.getConfirmedSubscriptionsSnapshot()
        if (confirmed.isEmpty()) return
        val rates = prefsRepo.getSnapshot().ratesMap()
        val txKey = SubscriptionDetector.normalizeMerchant(tx.merchant)
        val txDay = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate().toEpochDay()
        val txAmountEgp = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, rates)

        for (sub in confirmed) {
            if (sub.merchantKey == txKey) {
                val diff = kotlin.math.abs(txAmountEgp - sub.amount)
                val isClose = diff <= 500L || (sub.amount > 0 && diff.toDouble() / sub.amount.toDouble() <= 0.20)
                if (isClose) {
                    subscriptionDao.insertCharge(
                        SubscriptionChargeEntity(
                            subscriptionId = sub.id,
                            transactionId = tx.id,
                            amount = txAmountEgp,
                            date = txDay,
                        )
                    )
                    val cadence = SubscriptionCadence.fromString(sub.cadence)
                    val nextDate = txDay + cadence.nominalDays.toLong()
                    subscriptionDao.updateSubscription(
                        sub.copy(
                            lastChargeDate = txDay,
                            nextExpectedDate = nextDate,
                            amount = txAmountEgp,
                        )
                    )
                    break
                }
            }
        }
    }

    suspend fun deleteAllUserData() {
        db.withTransaction {
            txDao.deleteAll()
            budgetDao.deleteAll()
            installmentDao.deleteAllPayments()
            installmentDao.deleteAllInstallments()
            ruleDao.deleteAll()
            goldDao.deleteAllHoldings()
            goldDao.clearPriceCache()
            savingsGoalDao.deleteAll()
            jameyaDao.deleteAllRounds()
            jameyaDao.deleteAllMembers()
            jameyaDao.deleteAllJameyas()
            priceWatchDao.deleteAllPoints()
            priceWatchDao.deleteAllWatches()
            debtDao.deleteAllPayments()
            debtDao.deleteAllDebts()
            challengeDao.deleteAllDays()
            challengeDao.deleteAllChallenges()
            challengeDao.deleteAllAchievements()
            subscriptionDao.deleteAllCharges()
            subscriptionDao.deleteAllSubscriptions()
        }
        prefsRepo.clearAll()
    }
}
