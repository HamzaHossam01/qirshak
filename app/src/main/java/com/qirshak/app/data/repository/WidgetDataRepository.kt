package com.qirshak.app.data.repository

import android.content.Context
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.PreferencesRepository
import com.qirshak.app.data.preferences.ThemeMode
import com.qirshak.app.data.remote.GoldPriceCalculator
import com.qirshak.app.domain.currency.CurrencyMath
import com.qirshak.app.domain.dailyrule.DailyRuleCalculator
import com.qirshak.app.domain.dailyrule.DailyRuleResult
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

data class WidgetTxItem(
    val id: Long,
    val merchant: String,
    val categoryName: String,
    val amountMinor: Long,
    val currency: String,
    val isExpense: Boolean,
    val timestamp: Long,
)

data class WidgetInstallmentItem(
    val id: Long,
    val title: String,
    val monthlyAmountMinor: Long,
    val dueDateMillis: Long,
    val daysUntil: Int,
    val paidCount: Int,
    val monthsCount: Int,
)

data class WidgetDaySpend(
    val dayLabel: String,
    val spentEgpMinor: Long,
)

data class WidgetGoalItem(
    val id: Long,
    val title: String,
    val savedMinor: Long,
    val targetMinor: Long,
    val percent: Int,
)

data class WidgetSnapshot(
    val themeMode: ThemeMode,
    val useArabicDigits: Boolean,
    val isPrivacyMaskEnabled: Boolean = false,
    val monthSpentEgpMinor: Long,
    val monthBudgetLimitEgpMinor: Long,
    val monthBudgetPercent: Int,
    val fiscalMonthName: String,
    val todaySpentEgpMinor: Long,
    val todayBudgetAllowanceEgpMinor: Long,
    val todayBudgetRemainingEgpMinor: Long,
    val hasMonthlyBudget: Boolean,
    val recentTransactions: List<WidgetTxItem>,
    val nextInstallment: WidgetInstallmentItem?,
    val gold24Egp: Double,
    val gold21Egp: Double,
    val gold18Egp: Double,
    val goldPoundEgp: Double,
    val goldLastUpdated: Long,
    val weeklyTotalEgpMinor: Long,
    val weeklyDays: List<WidgetDaySpend>,
    val savingsGoals: List<WidgetGoalItem>,
    val dailyRule: DailyRuleResult,
)

/**
 * Single repository providing unified snapshots to all 8 home-screen widgets
 * without duplicating database queries across individual GlanceAppWidget classes.
 */
class WidgetDataRepository(
    private val db: QirshakDatabase,
    private val prefsRepo: PreferencesRepository,
    private val context: Context? = null,
) {
    suspend fun loadSnapshot(zoneId: ZoneId = ZoneId.systemDefault()): WidgetSnapshot {
        val locCtx = context?.let { LocaleController.localizedContext(it) }
        val isAr = locCtx?.let { LocaleController.isArabicActive(it) } ?: true
        val prefs = prefsRepo.getSnapshot()
        val cachedRates = db.exchangeRateDao().getAllSnapshot()
        val ratesDecimal = LinkedHashMap<String, BigDecimal>(CurrencyMath.DEFAULT_RATES_TO_EGP)
        prefs.ratesMap().forEach { (code, dbl) ->
            if (dbl > 0.0 && dbl.isFinite()) {
                ratesDecimal[code.uppercase(Locale.US)] = BigDecimal.valueOf(dbl)
            }
        }
        cachedRates.forEach { entity ->
            val bd = entity.rateToEgp.toBigDecimalOrNull()
            if (bd != null && bd > BigDecimal.ZERO) {
                ratesDecimal[entity.code.uppercase(Locale.US)] = bd
            }
        }
        ratesDecimal["EGP"] = BigDecimal.ONE
        val rates = ratesDecimal.mapValues { it.value.toDouble() }

        val nowDate = LocalDate.now(zoneId)
        val period = FiscalDateUtils.currentFiscalPeriod(prefs.fiscalMonthStartDay, nowDate, zoneId)
        val prevPeriod = FiscalDateUtils.previousFiscalPeriod(prefs.fiscalMonthStartDay, nowDate, zoneId)

        val allTxs = db.transactionDao().getAllSnapshot()
        val categories = db.categoryDao().getAllSnapshot().associateBy { it.id }
        val budgets = db.budgetDao().getAllSnapshot()
        val installments = db.installmentDao().getAllSnapshot()
        val allInstPayments = db.installmentDao().getAllPaymentsSnapshot()
        val jameyas = db.jameyaDao().getAllSnapshot()
        val jameyaRounds = db.jameyaDao().getAllRoundsSnapshot()
        val goldCache = db.goldDao().getPriceCacheSnapshot()
        val goals = db.savingsGoalDao().getAllSnapshot()

        val monthExpenses = allTxs.filter {
            it.type == TransactionType.EXPENSE && it.timestamp in period.startMillis..period.endMillis
        }
        val monthSpentEgp = monthExpenses.sumOf {
            CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, ratesDecimal)
        }

        val overallBudget = budgets.firstOrNull { it.categoryId == null }
            ?: budgets.firstOrNull()
        val budgetLimitEgp = if (overallBudget != null) {
            val baseLimit = CurrencyConverter.toEgpMinorDecimal(overallBudget.monthlyLimit, overallBudget.currency, ratesDecimal)
            val rollover = if (overallBudget.rolloverEnabled) {
                val prevSpent = allTxs.filter {
                    it.type == TransactionType.EXPENSE &&
                        it.timestamp in prevPeriod.startMillis..prevPeriod.endMillis &&
                        (overallBudget.categoryId == null || it.categoryId == overallBudget.categoryId)
                }.sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, ratesDecimal) }
                (baseLimit - prevSpent).coerceAtLeast(0L)
            } else 0L
            (baseLimit + rollover).coerceAtLeast(0L)
        } else 0L

        val monthBudgetPercent = if (budgetLimitEgp > 0L) {
            ((monthSpentEgp * 100.0) / budgetLimitEgp).toInt().coerceAtLeast(0)
        } else 0

        val todayStart = FiscalDateUtils.startOfTodayMillis(zoneId)
        val todayEnd = FiscalDateUtils.endOfTodayMillis(zoneId)
        val todaySpentEgp = allTxs
            .filter { it.type == TransactionType.EXPENSE && it.timestamp in todayStart..todayEnd }
            .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, ratesDecimal) }

        val remainingMonth = (budgetLimitEgp - monthSpentEgp).coerceAtLeast(0L)
        val dailyAllowance = if (budgetLimitEgp > 0L) {
            (remainingMonth + todaySpentEgp) / period.daysRemaining.coerceAtLeast(1)
        } else 0L
        val todayRemaining = (dailyAllowance - todaySpentEgp).coerceAtLeast(0L)

        val recent = allTxs.take(3).map { tx ->
            val cat = categories[tx.categoryId]
            val catName = if (locCtx != null) {
                LocaleController.localizedCategoryName(cat, locCtx)
            } else {
                cat?.name ?: if (isAr) "أخرى" else "Other"
            }
            WidgetTxItem(
                id = tx.id,
                merchant = tx.merchant.ifBlank { catName },
                categoryName = catName,
                amountMinor = tx.amount,
                currency = tx.currency,
                isExpense = tx.type == TransactionType.EXPENSE,
                timestamp = tx.timestamp,
            )
        }

        val nextInst = installments
            .filter { it.paidCount < it.monthsCount }
            .mapNotNull { inst ->
                val nextUnpaid = db.installmentDao().getPaymentsSnapshot(inst.id)
                    .firstOrNull { it.paidDate == null } ?: return@mapNotNull null
                val dueDate = Instant.ofEpochMilli(nextUnpaid.dueDate).atZone(zoneId).toLocalDate()
                val daysUntil = ChronoUnit.DAYS.between(nowDate, dueDate).toInt()
                WidgetInstallmentItem(
                    id = inst.id,
                    title = inst.title,
                    monthlyAmountMinor = inst.monthlyAmount,
                    dueDateMillis = nextUnpaid.dueDate,
                    daysUntil = daysUntil,
                    paidCount = inst.paidCount,
                    monthsCount = inst.monthsCount,
                )
            }
            .minByOrNull { it.dueDateMillis }

        val cached24 = goldCache.firstOrNull { it.karat == 24 }
        val base24 = prefs.manualGold24PriceEgp ?: cached24?.pricePerGramEgp ?: 0.0
        val premium = if (prefs.manualGold24PriceEgp != null) 0.0 else prefs.goldPremiumPercent
        val eff24 = GoldPriceCalculator.calculateKaratEgp(base24, 24, premium)
        val eff21 = GoldPriceCalculator.calculateKaratEgp(base24, 21, premium)
        val eff18 = GoldPriceCalculator.calculateKaratEgp(base24, 18, premium)
        val pound = GoldPriceCalculator.calculateGoldPoundEgp(eff21)

        val shortDayNames = if (isAr) {
            listOf("ن", "ث", "ر", "خ", "ج", "س", "ح")
        } else {
            listOf("M", "T", "W", "T", "F", "S", "S")
        }
        val weeklyDays = (6 downTo 0).map { offset ->
            val d = nowDate.minusDays(offset.toLong())
            val dStart = d.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dEnd = d.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
            val spent = allTxs
                .filter { it.type == TransactionType.EXPENSE && it.timestamp in dStart..dEnd }
                .sumOf { CurrencyConverter.toEgpMinorDecimal(it.amount, it.currency, ratesDecimal) }
            WidgetDaySpend(
                dayLabel = shortDayNames[(d.dayOfWeek.value - 1).coerceIn(0, 6)],
                spentEgpMinor = spent,
            )
        }
        val weeklyTotal = weeklyDays.sumOf { it.spentEgpMinor }

        val goalItems = goals.take(3).map { goal ->
            val target = goal.targetAmountMinor.coerceAtLeast(1L)
            val pct = ((goal.savedAmountMinor * 100.0) / target).toInt().coerceIn(0, 100)
            WidgetGoalItem(
                id = goal.id,
                title = goal.title,
                savedMinor = goal.savedAmountMinor,
                targetMinor = goal.targetAmountMinor,
                percent = pct,
            )
        }

        val dailyRuleResult = DailyRuleCalculator.calculate(
            budgets = budgets,
            transactions = allTxs,
            installments = installments,
            installmentPayments = allInstPayments,
            jameyas = jameyas,
            jameyaRounds = jameyaRounds,
            fiscalStartDay = prefs.fiscalMonthStartDay,
            referenceDate = nowDate,
            zoneId = zoneId,
            rates = rates,
            useArabicDigits = prefs.useArabicDigits,
            isArabic = isAr,
        )

        return WidgetSnapshot(
            themeMode = prefs.themeMode,
            useArabicDigits = prefs.useArabicDigits,
            isPrivacyMaskEnabled = prefs.isPrivacyMaskEnabled,
            monthSpentEgpMinor = monthSpentEgp,
            monthBudgetLimitEgpMinor = budgetLimitEgp,
            monthBudgetPercent = monthBudgetPercent,
            fiscalMonthName = FiscalDateUtils.periodMonthName(period, isAr),
            todaySpentEgpMinor = todaySpentEgp,
            todayBudgetAllowanceEgpMinor = dailyAllowance,
            todayBudgetRemainingEgpMinor = todayRemaining,
            hasMonthlyBudget = budgetLimitEgp > 0L,
            recentTransactions = recent,
            nextInstallment = nextInst,
            gold24Egp = eff24,
            gold21Egp = eff21,
            gold18Egp = eff18,
            goldPoundEgp = pound,
            goldLastUpdated = cached24?.fetchedAt ?: 0L,
            weeklyTotalEgpMinor = weeklyTotal,
            weeklyDays = weeklyDays,
            savingsGoals = goalItems,
            dailyRule = dailyRuleResult,
        )
    }
}
