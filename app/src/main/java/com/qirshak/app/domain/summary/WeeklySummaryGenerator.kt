package com.qirshak.app.domain.summary

import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SummaryDeltaDirection {
    HIGHER,
    LOWER,
    EQUAL,
    NO_PREVIOUS_DATA,
}

data class WeeklyCategoryBreakdown(
    val categoryId: Long,
    val categoryName: String,
    val colorHex: String,
    val amountMinor: Long,
    val percent: Int,
)

data class WeeklySummaryResult(
    val weekStartDate: LocalDate,
    val weekEndDate: LocalDate,
    val totalExpenseMinor: Long,
    val previousWeekExpenseMinor: Long,
    val totalIncomeMinor: Long,
    val averageDailyExpenseMinor: Long,
    val deltaPercent: Int?,
    val deltaDirection: SummaryDeltaDirection,
    val topCategoryName: String?,
    val topCategoryAmountMinor: Long,
    val topMerchantName: String?,
    val topMerchantAmountMinor: Long,
    val topMerchantCount: Int,
    val peakDayName: String?,
    val peakDayAmountMinor: Long,
    val categoryBreakdown: List<WeeklyCategoryBreakdown>,
    val headline: String,
    val narrative: String,
    val comparisonText: String,
    val shareText: String,
    val isEmptyWeek: Boolean,
    val isIncomeOnly: Boolean,
    /** Sentence about the category that rose the most versus last week, null when nothing rose. */
    val biggestIncreaseText: String? = null,
    val biggestIncreaseCategoryName: String? = null,
    val biggestIncreaseAmountMinor: Long = 0L,
)

/**
 * Pure Kotlin generator for «فلوسي راحت فين؟» (Weekly Egyptian colloquial summary).
 * Zero Android framework imports.
 */
object WeeklySummaryGenerator {

    private val arabicDays = mapOf(
        DayOfWeek.MONDAY to "الإثنين",
        DayOfWeek.TUESDAY to "الثلاثاء",
        DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة",
        DayOfWeek.SATURDAY to "السبت",
        DayOfWeek.SUNDAY to "الأحد",
    )

    private val englishDays = mapOf(
        DayOfWeek.MONDAY to "Monday",
        DayOfWeek.TUESDAY to "Tuesday",
        DayOfWeek.WEDNESDAY to "Wednesday",
        DayOfWeek.THURSDAY to "Thursday",
        DayOfWeek.FRIDAY to "Friday",
        DayOfWeek.SATURDAY to "Saturday",
        DayOfWeek.SUNDAY to "Sunday",
    )

    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )

    private val englishMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val higherSpendTemplates = listOf(
        "الأسبوع ده صرفت {amount} — أعلى {percent} من الأسبوع اللي فات. النصيب الأكبر كان لـ{category}، وأكتر مكان صرفت فيه {merchant}.",
        "المصروف شد شوية الأسبوع ده ووصل {amount}، بزيادة {percent} عن الأسبوع اللي قبله. {category} سحبت أكبر جزء ومعاها {merchant}.",
        "صرفت {amount} على مدار {days} أيام — زيادة {percent} مقارنة بالأسبوع اللي فات. الصدارة كانت لـ{category} خصوصًا عند {merchant}.",
        "فاتورة الأسبوع وصلت {amount}، أعلى {percent} من الأسبوع الماضي. أبرز بند كان {category}، وأكتر صرف كان في {merchant}.",
    )

    private val higherSpendTemplatesEn = listOf(
        "You spent {amount} this week — {percent} more than last week. {category} took the largest share, mostly at {merchant}.",
        "Spending picked up this week to {amount}, up {percent} from last week. Top category was {category} with {merchant}.",
        "You spent {amount} across {days} days — up {percent} vs last week, led by {category} especially at {merchant}.",
        "Your weekly spend reached {amount}, {percent} higher than last week. Biggest category was {category}, top merchant {merchant}.",
    )

    private val lowerSpendTemplates = listOf(
        "عاش! الأسبوع ده صرفت {amount} — أقل {percent} من الأسبوع اللي فات. أكثر بند كان {category} وأبرزهم {merchant}.",
        "توفير ممتاز الأسبوع ده: صرفت {amount} بس، يعني أقل {percent} عن الأسبوع اللي قبله. النصيب الأكبر راح لـ{category} ({merchant}).",
        "الأسبوع ده مسكت إيدك كويس وصرفت {amount} خلال {days} أيام — توفير {percent} عن الأسبوع الماضي. معظمهم في {category}.",
        "الرصيد في أمان: إجمالي صرفك {amount}، أقل بـ{percent} عن الأسبوع اللي فات. البند الأعلى كان {category} عند {merchant}.",
    )

    private val lowerSpendTemplatesEn = listOf(
        "Great job! You spent {amount} this week — {percent} less than last week. Top category was {category} and {merchant}.",
        "Solid savings this week: you spent {amount}, down {percent} from last week. Most went to {category} ({merchant}).",
        "You kept spending under control at {amount} over {days} days — {percent} saved vs last week, led by {category}.",
        "Looking good: total spend is {amount}, {percent} lower than last week. Top category was {category} at {merchant}.",
    )

    private val equalSpendTemplates = listOf(
        "الأسبوع ده صرفك ثابت تقريبًا عند {amount} زي الأسبوع اللي فات. أكتر بند كان {category}، وأكتر جهة {merchant}.",
        "إيقاع مصاريفك مستقر: {amount} الأسبوع ده، قريب جدًا من الأسبوع اللي فات. الصدارة لـ{category} و{merchant}.",
        "صرفت {amount} على مدار {days} أيام بنفس مستوى الأسبوع الماضي تقريبًا. البند الأبرز كان {category}.",
    )

    private val equalSpendTemplatesEn = listOf(
        "Your spending held steady at {amount} this week, matching last week. Top category was {category}, top merchant {merchant}.",
        "Consistent pace: {amount} this week, very close to last week, led by {category} and {merchant}.",
        "You spent {amount} over {days} days at roughly the same level as last week. Top category was {category}.",
    )

    private val noPreviousTemplates = listOf(
        "الأسبوع ده صرفت {amount} — {comparison}. أكثر بند كان {category} وأكتر مكان {merchant}.",
        "بداية المتابعة: صرفت {amount} خلال {days} أيام ({comparison}). النصيب الأكبر راح لـ{category} عند {merchant}.",
    )

    private val noPreviousTemplatesEn = listOf(
        "You spent {amount} this week — {comparison}. Top category was {category} and {merchant}.",
        "Fresh start: you spent {amount} over {days} days ({comparison}). Most went to {category} at {merchant}.",
    )

    fun dayOfWeekLabelAr(day: DayOfWeek): String = arabicDays[day] ?: "الجمعة"

    fun dayOfWeekLabel(day: DayOfWeek, isArabic: Boolean = true): String =
        if (isArabic) (arabicDays[day] ?: "الجمعة") else (englishDays[day] ?: "Friday")

    fun weekWindowForDate(
        referenceDate: LocalDate,
        weekStartDay: DayOfWeek,
    ): Pair<LocalDate, LocalDate> {
        val start = referenceDate.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val end = start.plusDays(6)
        return start to end
    }

    fun formatDateRangeAr(
        start: LocalDate,
        end: LocalDate,
        useArabicDigits: Boolean,
    ): String = formatDateRange(start, end, useArabicDigits, isArabic = true)

    fun formatDateRange(
        start: LocalDate,
        end: LocalDate,
        useArabicDigits: Boolean,
        isArabic: Boolean = true,
    ): String {
        val sDay = NumberFormatter.formatInt(start.dayOfMonth, useArabicDigits, isArabic)
        val eDay = NumberFormatter.formatInt(end.dayOfMonth, useArabicDigits, isArabic)
        val months = if (isArabic) arabicMonths else englishMonths
        val sMonth = months[start.monthValue - 1]
        val eMonth = months[end.monthValue - 1]
        return if (start.monthValue == end.monthValue) {
            "$sDay – $eDay $eMonth"
        } else {
            "$sDay $sMonth – $eDay $eMonth"
        }
    }

    fun generate(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        weekStartDay: DayOfWeek = DayOfWeek.FRIDAY,
        referenceDate: LocalDate = LocalDate.now(),
        rates: Map<String, Double> = emptyMap(),
        useArabicDigits: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        isArabic: Boolean = true,
    ): WeeklySummaryResult {
        val (weekStart, weekEnd) = weekWindowForDate(referenceDate, weekStartDay)
        val prevWeekStart = weekStart.minusDays(7)

        val currStartMillis = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val currEndMillis = weekEnd.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val prevStartMillis = prevWeekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevEndMillis = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val currTxs = transactions.filter { it.timestamp in currStartMillis..currEndMillis }
        val prevTxs = transactions.filter { it.timestamp in prevStartMillis..prevEndMillis }

        val currExpenses = currTxs.filter { it.type == TransactionType.EXPENSE }
        val currIncome = currTxs.filter { it.type == TransactionType.INCOME }
        val prevExpenses = prevTxs.filter { it.type == TransactionType.EXPENSE }

        val totalExpenseMinor = currExpenses.sumOf {
            CurrencyConverter.toEgpMinor(it.amount, it.currency, rates)
        }
        val prevExpenseMinor = prevExpenses.sumOf {
            CurrencyConverter.toEgpMinor(it.amount, it.currency, rates)
        }
        val totalIncomeMinor = currIncome.sumOf {
            CurrencyConverter.toEgpMinor(it.amount, it.currency, rates)
        }

        val elapsedDays = (ChronoUnit.DAYS.between(weekStart, referenceDate).toInt() + 1)
            .coerceIn(1, 7)
        val avgDaily = totalExpenseMinor / elapsedDays.toLong()

        val catMap = categories.associateBy { it.id }
        val rangeStr = formatDateRange(weekStart, weekEnd, useArabicDigits, isArabic)

        if (currExpenses.isEmpty() && currIncome.isEmpty()) {
            val emptyNarrative = if (isArabic) {
                "الأسبوع ده ما صرفتش ولا مليم."
            } else {
                "You didn’t spend a single penny this week."
            }
            val compText = if (prevExpenseMinor == 0L) {
                if (isArabic) "مفيش صرف الأسبوع اللي فات عشان نقارن" else "No spending last week to compare"
            } else {
                val hundredPct = NumberFormatter.formatPercent(100.0, useArabicDigits, isArabic)
                if (isArabic) "أقل $hundredPct عن الأسبوع اللي فات" else "$hundredPct less than last week"
            }
            val sharePrefix = if (isArabic) "ملخص قرشك الأسبوعي" else "Qirshak Weekly Summary"
            return WeeklySummaryResult(
                weekStartDate = weekStart,
                weekEndDate = weekEnd,
                totalExpenseMinor = 0L,
                previousWeekExpenseMinor = prevExpenseMinor,
                totalIncomeMinor = 0L,
                averageDailyExpenseMinor = 0L,
                deltaPercent = null,
                deltaDirection = if (prevExpenseMinor == 0L) SummaryDeltaDirection.NO_PREVIOUS_DATA else SummaryDeltaDirection.LOWER,
                topCategoryName = null,
                topCategoryAmountMinor = 0L,
                topMerchantName = null,
                topMerchantAmountMinor = 0L,
                topMerchantCount = 0,
                peakDayName = null,
                peakDayAmountMinor = 0L,
                categoryBreakdown = emptyList(),
                headline = if (isArabic) "الأسبوع ده هادي تمامًا" else "A completely quiet week",
                narrative = emptyNarrative,
                comparisonText = compText,
                shareText = "$sharePrefix ($rangeStr):\n$emptyNarrative",
                isEmptyWeek = true,
                isIncomeOnly = false,
            )
        }

        if (currExpenses.isEmpty() && currIncome.isNotEmpty()) {
            val incomeText = NumberFormatter.formatMinorAmount(totalIncomeMinor, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = isArabic)
            val zeroText = NumberFormatter.formatMinorAmount(0L, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = isArabic)
            val narrative = if (isArabic) {
                "الأسبوع ده جالك دخل $incomeText ومفيش مصاريف متسجلة."
            } else {
                "You received $incomeText in income this week with no expenses recorded."
            }
            val compText = if (prevExpenseMinor == 0L) {
                if (isArabic) "مفيش صرف الأسبوع اللي فات عشان نقارن" else "No spending last week to compare"
            } else {
                if (isArabic) "الأسبوع ده صرفت $zeroText" else "You spent $zeroText this week"
            }
            val sharePrefix = if (isArabic) "ملخص قرشك الأسبوعي" else "Qirshak Weekly Summary"
            return WeeklySummaryResult(
                weekStartDate = weekStart,
                weekEndDate = weekEnd,
                totalExpenseMinor = 0L,
                previousWeekExpenseMinor = prevExpenseMinor,
                totalIncomeMinor = totalIncomeMinor,
                averageDailyExpenseMinor = 0L,
                deltaPercent = null,
                deltaDirection = if (prevExpenseMinor == 0L) SummaryDeltaDirection.NO_PREVIOUS_DATA else SummaryDeltaDirection.LOWER,
                topCategoryName = null,
                topCategoryAmountMinor = 0L,
                topMerchantName = null,
                topMerchantAmountMinor = 0L,
                topMerchantCount = 0,
                peakDayName = null,
                peakDayAmountMinor = 0L,
                categoryBreakdown = emptyList(),
                headline = if (isArabic) "دخل بدون مصاريف الأسبوع ده" else "Income with no expenses this week",
                narrative = narrative,
                comparisonText = compText,
                shareText = "$sharePrefix ($rangeStr):\n$narrative",
                isEmptyWeek = false,
                isIncomeOnly = true,
            )
        }

        // Category breakdown
        val byCat = currExpenses.groupBy { it.categoryId }.mapValues { (_, list) ->
            list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
        }
        val otherCat = if (isArabic) "أخرى" else "Other"
        val breakdown = byCat.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val cat = catMap[catId]
                val pct = if (totalExpenseMinor > 0L) {
                    ((amount * 100.0) / totalExpenseMinor).roundToInt()
                } else 0
                WeeklyCategoryBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: otherCat,
                    colorHex = cat?.colorHex ?: "#14A650",
                    amountMinor = amount,
                    percent = pct,
                )
            }
        val topCategory = breakdown.firstOrNull()

        // Biggest category that went up compared with last week
        val prevByCat = prevExpenses.groupBy { it.categoryId }.mapValues { (_, list) ->
            list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
        }
        val biggestRiser = byCat.entries
            .map { (catId, amount) -> Triple(catId, amount, amount - (prevByCat[catId] ?: 0L)) }
            .filter { it.third > 0L }
            .maxByOrNull { it.third }
        val biggestRiserName = biggestRiser?.let { catMap[it.first]?.name ?: otherCat }
        val biggestRiserText = biggestRiser?.let { (_, _, diff) ->
            val diffStr = NumberFormatter.formatMinorAmount(
                diff,
                "EGP",
                useArabicDigits,
                includeSymbol = true,
                isArabicLocale = isArabic,
            )
            if (isArabic) {
                "أكبر بند زاد: $biggestRiserName (+$diffStr عن الأسبوع اللي فات)"
            } else {
                "Biggest increase: $biggestRiserName (+$diffStr vs last week)"
            }
        }

        // Top merchant
        val unnamedLabel = if (isArabic) "بدون اسم" else "Unnamed"
        val merchantGroups = currExpenses.groupBy {
            it.merchant.trim().ifBlank { unnamedLabel }
        }
        val topMerchantEntry = merchantGroups.entries
            .map { (merchant, list) ->
                Triple(
                    merchant,
                    list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) },
                    list.size,
                )
            }
            .maxByOrNull { it.second }

        // Peak weekday
        val dayGroups = currExpenses.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate().dayOfWeek
        }
        val peakDayEntry = dayGroups.entries
            .map { (dow, list) ->
                dow to list.sumOf { CurrencyConverter.toEgpMinor(it.amount, it.currency, rates) }
            }
            .maxByOrNull { it.second }

        // Delta vs previous week
        val (deltaPercent, direction, comparisonText) = if (prevExpenseMinor <= 0L) {
            Triple(
                null,
                SummaryDeltaDirection.NO_PREVIOUS_DATA,
                if (isArabic) "مفيش صرف الأسبوع اللي فات عشان نقارن" else "No spending last week to compare",
            )
        } else {
            val pct = (((totalExpenseMinor - prevExpenseMinor).toDouble() / prevExpenseMinor.toDouble()) * 100.0).roundToInt()
            when {
                pct > 3 -> {
                    val pctText = NumberFormatter.formatPercent(pct.toDouble(), useArabicDigits, isArabic)
                    Triple(
                        pct,
                        SummaryDeltaDirection.HIGHER,
                        if (isArabic) "أعلى بـ $pctText عن الأسبوع اللي فات" else "$pctText higher than last week",
                    )
                }
                pct < -3 -> {
                    val pctText = NumberFormatter.formatPercent(abs(pct).toDouble(), useArabicDigits, isArabic)
                    Triple(
                        abs(pct),
                        SummaryDeltaDirection.LOWER,
                        if (isArabic) "أقل بـ $pctText عن الأسبوع اللي فات" else "$pctText lower than last week",
                    )
                }
                else -> {
                    val pctText = NumberFormatter.formatPercent(abs(pct).toDouble(), useArabicDigits, isArabic)
                    Triple(
                        abs(pct),
                        SummaryDeltaDirection.EQUAL,
                        if (isArabic) "قريب من الأسبوع اللي فات ($pctText)" else "Close to last week ($pctText)",
                    )
                }
            }
        }

        val amountStr = NumberFormatter.formatMinorAmount(totalExpenseMinor, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = isArabic)
        val catStr = topCategory?.categoryName ?: if (isArabic) "مصروفات متنوعة" else "Misc. Expenses"
        val merchantStr = topMerchantEntry?.first ?: if (isArabic) "جهات متعددة" else "Various merchants"
        val pctStr = deltaPercent?.let { NumberFormatter.formatPercent(it.toDouble(), useArabicDigits, isArabic) } ?: ""
        val daysStr = NumberFormatter.formatInt(elapsedDays, useArabicDigits, isArabic)

        val templates = when (direction) {
            SummaryDeltaDirection.HIGHER -> if (isArabic) higherSpendTemplates else higherSpendTemplatesEn
            SummaryDeltaDirection.LOWER -> if (isArabic) lowerSpendTemplates else lowerSpendTemplatesEn
            SummaryDeltaDirection.EQUAL -> if (isArabic) equalSpendTemplates else equalSpendTemplatesEn
            SummaryDeltaDirection.NO_PREVIOUS_DATA -> if (isArabic) noPreviousTemplates else noPreviousTemplatesEn
        }
        // Deterministic template pick using hash of weekStart epochDay
        val idx = abs(weekStart.toEpochDay().hashCode()) % templates.size
        val narrative = templates[idx]
            .replace("{amount}", amountStr)
            .replace("{category}", catStr)
            .replace("{merchant}", merchantStr)
            .replace("{percent}", pctStr)
            .replace("{days}", daysStr)
            .replace("{comparison}", comparisonText)

        val headline = when (direction) {
            SummaryDeltaDirection.HIGHER -> if (isArabic) "صرف أعلى بـ $pctStr" else "Spending up $pctStr"
            SummaryDeltaDirection.LOWER -> if (isArabic) "وفرت $pctStr عن الأسبوع اللي فات" else "Saved $pctStr vs last week"
            SummaryDeltaDirection.EQUAL -> if (isArabic) "صرفك متوازن الأسبوع ده" else "Steady spending this week"
            SummaryDeltaDirection.NO_PREVIOUS_DATA -> if (isArabic) "ملخص الأسبوع الحالي" else "This week’s summary"
        }

        val shareSb = StringBuilder()
        if (isArabic) {
            shareSb.appendLine("فلوسي راحت فين؟ ($rangeStr)")
            shareSb.appendLine("إجمالي المصروفات: $amountStr")
            shareSb.appendLine(narrative)
            if (peakDayEntry != null) {
                val peakAmt = NumberFormatter.formatMinorAmount(peakDayEntry.second, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = true)
                shareSb.appendLine("أغلى يوم: ${dayOfWeekLabel(peakDayEntry.first, true)} ($peakAmt)")
            }
            shareSb.append("تم الإنشاء محليًا من تطبيق قرشك")
        } else {
            shareSb.appendLine("Where Did My Money Go? ($rangeStr)")
            shareSb.appendLine("Total expenses: $amountStr")
            shareSb.appendLine(narrative)
            if (peakDayEntry != null) {
                val peakAmt = NumberFormatter.formatMinorAmount(peakDayEntry.second, "EGP", useArabicDigits, includeSymbol = true, isArabicLocale = false)
                shareSb.appendLine("Highest spend day: ${dayOfWeekLabel(peakDayEntry.first, false)} ($peakAmt)")
            }
            shareSb.append("Generated locally in Qirshak")
        }

        return WeeklySummaryResult(
            weekStartDate = weekStart,
            weekEndDate = weekEnd,
            totalExpenseMinor = totalExpenseMinor,
            previousWeekExpenseMinor = prevExpenseMinor,
            totalIncomeMinor = totalIncomeMinor,
            averageDailyExpenseMinor = avgDaily,
            deltaPercent = deltaPercent,
            deltaDirection = direction,
            topCategoryName = topCategory?.categoryName,
            topCategoryAmountMinor = topCategory?.amountMinor ?: 0L,
            topMerchantName = topMerchantEntry?.first,
            topMerchantAmountMinor = topMerchantEntry?.second ?: 0L,
            topMerchantCount = topMerchantEntry?.third ?: 0,
            peakDayName = peakDayEntry?.let { dayOfWeekLabel(it.first, isArabic) },
            peakDayAmountMinor = peakDayEntry?.second ?: 0L,
            categoryBreakdown = breakdown,
            headline = headline,
            narrative = narrative,
            comparisonText = comparisonText,
            shareText = shareSb.toString(),
            isEmptyWeek = false,
            isIncomeOnly = false,
            biggestIncreaseText = biggestRiserText,
            biggestIncreaseCategoryName = biggestRiserName,
            biggestIncreaseAmountMinor = biggestRiser?.third ?: 0L,
        )
    }
}
