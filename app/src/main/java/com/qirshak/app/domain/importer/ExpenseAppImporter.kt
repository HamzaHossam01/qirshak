package com.qirshak.app.domain.importer

import com.qirshak.app.core.util.DateNormalizer
import com.qirshak.app.core.util.NumberNormalizer
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.categorizer.RuleEngine
import com.qirshak.app.domain.parser.ParsedStatementRow
import com.qirshak.app.domain.parser.SmartCategorizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

/** One row the importer refused to import, with the reason a person can read. */
data class SkippedRow(
    val rowNumber: Int,
    val reason: String,
    val preview: String = "",
)

/** The starting balance written in the file, kept so the imported total lines up. */
data class OpeningBalanceInfo(
    val amountMinor: Long,
    val currency: String,
    val dateMillis: Long,
    val label: String,
)

enum class DateOrder(val labelAr: String) {
    DAY_FIRST("يوم/شهر/سنة"),
    MONTH_FIRST("شهر/يوم/سنة"),
    UNKNOWN("غير محدد"),
}

/**
 * Everything the preview screen needs: the rows, what was left out and why,
 * and the arithmetic check against the file's own balance column.
 */
data class ImportOutcome(
    val rows: List<ParsedStatementRow>,
    val skipped: List<SkippedRow>,
    val headerRowNumber: Int,
    val headerLabels: List<String>,
    val mappedColumns: List<Pair<String, String>>,
    val currency: String,
    val sheetName: String,
    val fileRowCount: Int,
    val dateOrder: DateOrder,
    val openingBalance: OpeningBalanceInfo?,
    val fileClosingBalanceMinor: Long?,
    val computedClosingMinor: Long?,
    val balanceMatches: Boolean?,
) {
    val totalCount: Int get() = rows.size
    val duplicateCount: Int get() = rows.count { it.isDuplicate }
    val newCount: Int get() = rows.count { !it.isDuplicate }
}

/**
 * Imports an expense tracker's export — .xlsx or .csv — into قرشك rows.
 *
 * Nothing here assumes one app's layout: the header row is found by keyword, columns
 * are matched by what they mean (date, amount, debit/credit, category, description,
 * balance), and any order is accepted. Rows that cannot be read are skipped with a
 * reason instead of failing the whole file.
 */
class ExpenseAppImporter(
    private val smartCategorizer: SmartCategorizer = SmartCategorizer(),
) {

    companion object {
        const val DEFAULT_CATEGORY_ID = 16L // أخرى
        const val OPENING_BALANCE_CATEGORY_ID = 19L // دخل إضافي
        private const val HEADER_SCAN_ROWS = 60
    }

    fun import(
        sheet: SheetData,
        categories: List<CategoryEntity>,
        existingTransactions: List<TransactionEntity> = emptyList(),
        defaultCurrency: String = "EGP",
        includeOpeningBalance: Boolean = true,
        isArabic: Boolean = true,
    ): ImportOutcome {
        fun text(ar: String, en: String): String = if (isArabic) ar else en
        val rows = sheet.rows
        val header = findHeaderRow(rows)
            ?: return ImportOutcome(
                rows = emptyList(),
                skipped = listOf(
                    SkippedRow(0, text("مش لاقي صف عناوين مفهوم (تاريخ، مبلغ، فئة، وصف). اتأكد إن الملف فيه جدول حركات.", "No transaction header found. Check that the file has columns for dates and amounts.")),
                ),
                headerRowNumber = 0,
                headerLabels = emptyList(),
                mappedColumns = emptyList(),
                currency = defaultCurrency,
                sheetName = sheet.sheetName,
                fileRowCount = rows.size,
                dateOrder = DateOrder.UNKNOWN,
                openingBalance = null,
                fileClosingBalanceMinor = null,
                computedClosingMinor = null,
                balanceMatches = null,
            )

        val currency = detectCurrency(rows, header.rowIndex, header.map, defaultCurrency)
        val order = inferDateOrder(rows, header.rowIndex, header.map.date)
        val opening = if (includeOpeningBalance) findOpeningBalance(rows, header.rowIndex, currency, order) else null
        val fileClosing = findLabeledAmount(rows, header.rowIndex, CLOSING_LABELS)

        val categoryIndex = buildCategoryIndex(categories)
        val existing = existingTransactions.map { fingerprint(it.timestamp, it.amount, it.merchant) }.toMutableSet()

        val parsed = mutableListOf<ParsedStatementRow>()
        val skipped = mutableListOf<SkippedRow>()
        var sumIncome = 0L
        var sumExpense = 0L
        var lastBalance: Long? = null

        for (index in (header.rowIndex + 1) until rows.size) {
            val row = rows[index]
            val rowNumber = index + 1
            if (row.all { it.isBlank() }) continue
            val rowPreview = row.joinToString(" ").trim()

            if (looksLikeSummaryOrFooter(row, header.map)) {
                skipped.add(SkippedRow(rowNumber, text("صف إجمالي أو تذييل، مش حركة", "Summary or footer, not a transaction"), rowPreview.take(60)))
                continue
            }

            val dateCell = cell(row, header.map.date)
            val timeCell = cell(row, header.map.time)
            val amount = readAmount(row, header.map)
            if (amount == null) {
                skipped.add(
                    SkippedRow(
                        rowNumber,
                        if (dateCell.isBlank()) text("مفيش تاريخ ولا مبلغ", "Date and amount missing") else text("مفيش مبلغ مقروء", "Could not read the amount"),
                        rowPreview.take(60),
                    ),
                )
                continue
            }
            val timestamp = parseDateCell(dateCell, order, timeCell)
            if (timestamp == null) {
                skipped.add(SkippedRow(rowNumber, text("التاريخ مش مقروء: \"${dateCell.take(24)}\"", "Could not read the date: \"${dateCell.take(24)}\""), rowPreview.take(60)))
                continue
            }

            val balanceCell = cell(row, header.map.balance)
            NumberNormalizer.parseAmount(balanceCell)?.let { lastBalance = it.amountMinor }

            val payee = cell(row, header.map.payee)
            val description = cell(row, header.map.description)
            val categoryLabel = cleanLabel(cell(row, header.map.category))
            val parentLabel = cleanLabel(cell(row, header.map.parentCategory))
            val merchant = pickMerchant(payee, description, categoryLabel, parentLabel, amount.isExpense)
            val note = buildNote(description, payee, parentLabel, categoryLabel, merchant)
            val categoryId = resolveCategory(
                categoryLabel = categoryLabel,
                parentLabel = parentLabel,
                searchText = "$merchant $description",
                type = if (amount.isExpense) TransactionType.EXPENSE else TransactionType.INCOME,
                categoryIndex = categoryIndex,
            )

            if (amount.isExpense) sumExpense += amount.amountMinor else sumIncome += amount.amountMinor

            val isDuplicate = !existing.add(fingerprint(timestamp, amount.amountMinor, merchant))
            parsed.add(
                ParsedStatementRow(
                    rawIndex = rowNumber,
                    timestamp = timestamp,
                    amountMinor = amount.amountMinor,
                    currency = currency,
                    type = if (amount.isExpense) TransactionType.EXPENSE else TransactionType.INCOME,
                    merchant = merchant,
                    note = note,
                    suggestedCategoryId = categoryId,
                    isDuplicate = isDuplicate,
                    isSelected = !isDuplicate,
                ),
            )
        }

        val computedClosing = opening?.let { it.amountMinor + sumIncome - sumExpense }
        val balanceMatches = when {
            fileClosing != null && computedClosing != null -> fileClosing == computedClosing
            lastBalance != null && computedClosing != null -> lastBalance == computedClosing
            else -> null
        }

        val withOpening = if (opening != null) {
            listOf(openingRow(opening, currency, categoryIndex)) + parsed
        } else {
            parsed
        }

        return ImportOutcome(
            rows = withOpening,
            skipped = skipped,
            headerRowNumber = header.rowIndex + 1,
            headerLabels = header.map.labels(rows[header.rowIndex]),
            mappedColumns = header.map.describe(rows[header.rowIndex], isArabic),
            currency = currency,
            sheetName = sheet.sheetName,
            fileRowCount = rows.size,
            dateOrder = order,
            openingBalance = opening,
            fileClosingBalanceMinor = fileClosing ?: lastBalance,
            computedClosingMinor = computedClosing,
            balanceMatches = balanceMatches,
        )
    }

    // ------------------------------------------------------------ header

    private data class HeaderMatch(val rowIndex: Int, val map: ColumnMap)

    private fun findHeaderRow(rows: List<List<String>>): HeaderMatch? {
        var best: HeaderMatch? = null
        var bestScore = 0
        val limit = minOf(rows.size, HEADER_SCAN_ROWS)
        for (index in 0 until limit) {
            val cells = rows[index]
            if (cells.count { it.isNotBlank() } < 2) continue
            val map = mapColumns(cells)
            val score = map.score()
            if (score > bestScore) {
                bestScore = score
                best = HeaderMatch(index, map)
            }
        }
        return if (bestScore >= 3) best else null
    }

    private fun mapColumns(cells: List<String>): ColumnMap {
        val map = ColumnMap()
        val keys = cells.map { normaliseHeader(it) }
        // Pass one: the headers that mean one thing only. Pass two: the looser ones
        // ("event", "notes"), so a real "Description" column is never stolen by them.
        keys.forEachIndexed { index, key ->
            if (key.isBlank()) return@forEachIndexed
            if (isSerialHeader(key)) {
                map.assign(ColumnRole.SERIAL, index)
                return@forEachIndexed
            }
            val role = roleOf(key, strongOnly = true) ?: return@forEachIndexed
            map.assign(role, index)
        }
        keys.forEachIndexed { index, key ->
            if (key.isBlank() || map.isAssigned(index)) return@forEachIndexed
            val role = roleOf(key, strongOnly = false) ?: return@forEachIndexed
            map.assign(role, index)
        }
        return map
    }

    private fun isSerialHeader(key: String): Boolean =
        key in setOf("no", "no.", "#", "n", "id", "index", "serial", "رقم", "م", "مسلسل", "الرقم")

    private fun roleOf(key: String, strongOnly: Boolean): ColumnRole? {
        // Longest, most specific matches first: "parent category" before "category",
        // "expense amount" before "amount".
        return when {
            matches(key, PARENT_CATEGORY_LABELS) -> ColumnRole.PARENT_CATEGORY
            matches(key, SUB_CATEGORY_LABELS) -> ColumnRole.CATEGORY
            matches(key, INCOME_LABELS) -> ColumnRole.INCOME
            matches(key, EXPENSE_LABELS) -> ColumnRole.EXPENSE
            matches(key, DEBIT_LABELS) -> ColumnRole.DEBIT
            matches(key, CREDIT_LABELS) -> ColumnRole.CREDIT
            matches(key, BALANCE_LABELS) -> ColumnRole.BALANCE
            matches(key, CURRENCY_LABELS) -> ColumnRole.CURRENCY
            matches(key, PAYEE_LABELS) -> ColumnRole.PAYEE
            matches(key, DATE_LABELS) -> ColumnRole.DATE
            matches(key, TIME_LABELS) -> ColumnRole.TIME
            !strongOnly && matches(key, WEAK_DESCRIPTION_LABELS) -> ColumnRole.DESCRIPTION
            matches(key, DESCRIPTION_LABELS) -> ColumnRole.DESCRIPTION
            !strongOnly && matches(key, AMOUNT_LABELS) -> ColumnRole.AMOUNT
            else -> null
        }
    }

    /**
     * Header matching that does not trip over two-letter labels: "cr" must be its own
     * word, otherwise it matches "des-cr-iption" and the description column is read as
     * a credit column.
     */
    private fun matches(key: String, labels: List<String>): Boolean {
        val tokens = headerTokens(key)
        return labels.any { label ->
            if (label.length <= 3) {
                tokens.contains(label)
            } else {
                key == label || key.contains(label) || tokens.contains(label)
            }
        }
    }

    private fun headerTokens(key: String): List<String> =
        key.split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotBlank() }

    private fun normaliseHeader(raw: String): String = cleanLabel(raw).lowercase(Locale.ROOT)

    // ------------------------------------------------------------ rows

    private data class RowAmount(val amountMinor: Long, val isExpense: Boolean)

    private fun readAmount(row: List<String>, map: ColumnMap): RowAmount? {
        val income = NumberNormalizer.parseAmount(cell(row, map.income))
        val expense = NumberNormalizer.parseAmount(cell(row, map.expense))
        if (income != null && income.amountMinor > 0L && !income.isNegative) {
            return RowAmount(income.amountMinor, isExpense = false)
        }
        if (expense != null && expense.amountMinor > 0L) {
            return RowAmount(expense.amountMinor, isExpense = true)
        }
        val debit = NumberNormalizer.parseAmount(cell(row, map.debit))
        val credit = NumberNormalizer.parseAmount(cell(row, map.credit))
        if (debit != null && debit.amountMinor > 0L) return RowAmount(debit.amountMinor, isExpense = true)
        if (credit != null && credit.amountMinor > 0L) return RowAmount(credit.amountMinor, isExpense = false)

        val single = NumberNormalizer.parseAmount(cell(row, map.amount))
        if (single != null && single.amountMinor > 0L) {
            return RowAmount(single.amountMinor, isExpense = !isIncomeText(row.joinToString(" ")))
        }
        // No mapped amount column at all: look for a plausible number that is not
        // the date, the balance or a running serial.
        if (map.amount < 0 && map.income < 0 && map.expense < 0 && map.debit < 0 && map.credit < 0) {
            for ((index, raw) in row.withIndex()) {
                if (index == map.date || index == map.time || index == map.balance || index == map.serial) continue
                val candidate = NumberNormalizer.parseAmount(raw) ?: continue
                if (candidate.amountMinor in 1..100_000_000_00L) {
                    return RowAmount(candidate.amountMinor, isExpense = !isIncomeText(row.joinToString(" ")))
                }
            }
        }
        return null
    }

    private fun pickMerchant(
        payee: String,
        description: String,
        categoryLabel: String,
        parentLabel: String,
        isExpense: Boolean,
    ): String {
        val cleanPayee = payee.trim()
        val cleanDescription = description.trim()
        return when {
            cleanPayee.isNotBlank() -> cleanPayee
            cleanDescription.isNotBlank() -> cleanDescription
            categoryLabel.isNotBlank() -> categoryLabel
            parentLabel.isNotBlank() -> parentLabel
            else -> if (isExpense) "مصروف مستورد" else "دخل مستورد"
        }
    }

    private fun buildNote(
        description: String,
        payee: String,
        parentLabel: String,
        categoryLabel: String,
        merchant: String,
    ): String {
        val parts = mutableListOf<String>()
        if (description.isNotBlank() && description.trim() != merchant) parts.add(description.trim())
        if (payee.isNotBlank() && payee.trim() != merchant) parts.add(payee.trim())
        val categoryPath = listOf(parentLabel, categoryLabel).filter { it.isNotBlank() }.joinToString(" ← ")
        if (categoryPath.isNotBlank()) parts.add(categoryPath)
        return parts.joinToString(" · ")
    }

    private fun openingRow(
        opening: OpeningBalanceInfo,
        currency: String,
        categoryIndex: Map<String, Long>,
    ): ParsedStatementRow = ParsedStatementRow(
        rawIndex = 0,
        timestamp = opening.dateMillis,
        amountMinor = opening.amountMinor,
        currency = currency,
        type = TransactionType.INCOME,
        merchant = opening.label,
        note = "رصيد بداية من الملف المستورد",
        suggestedCategoryId = categoryIndex[normaliseKey("رصيد افتتاحي")]
            ?: categoryIndex[normaliseKey("دخل إضافي")]
            ?: OPENING_BALANCE_CATEGORY_ID,
        isDuplicate = false,
        isSelected = opening.amountMinor > 0,
    )

    private fun resolveCategory(
        categoryLabel: String,
        parentLabel: String,
        searchText: String,
        type: TransactionType,
        categoryIndex: Map<String, Long>,
    ): Long {
        if (categoryLabel.isNotBlank()) {
            categoryIndex[normaliseKey(categoryLabel)]?.let { return it }
        }
        if (parentLabel.isNotBlank()) {
            categoryIndex[normaliseKey(parentLabel)]?.let { return it }
        }
        if (searchText.isNotBlank()) {
            val suggested = smartCategorizer.suggestFromDictionary(searchText, type)
            // قاموس التصنيف بيرجّع أرقام الفئات الافتراضية بتاعة التطبيق. لو الفئة دي
            // مش موجودة في قايمة الفئات اللي جاية من قاعدة البيانات، منرجّعش رقم
            // مش موجود — بنرجع الفئة الافتراضية بدل ما نكتب حركة على فئة وهمية.
            if (suggested > 0L && categoryIndex.containsValue(suggested)) return suggested
        }
        return DEFAULT_CATEGORY_ID
    }

    private fun buildCategoryIndex(categories: List<CategoryEntity>): Map<String, Long> {
        val index = LinkedHashMap<String, Long>()
        for (category in categories) {
            index[normaliseKey(category.name)] = category.id
        }
        return index
    }

    // ------------------------------------------------------------ balance

    private fun findOpeningBalance(
        rows: List<List<String>>,
        headerIndex: Int,
        currency: String,
        order: DateOrder,
    ): OpeningBalanceInfo? {
        val amount = findLabeledAmount(rows, headerIndex, OPENING_LABELS) ?: return null
        val dateMillis = findReportStartDate(rows, headerIndex, order)
            ?: rows.take(headerIndex + 1)
                .flatMap { it }
                .firstNotNullOfOrNull { DateNormalizer.parseDate(it) }
            ?: System.currentTimeMillis()
        return OpeningBalanceInfo(
            amountMinor = amount,
            currency = currency,
            dateMillis = dateMillis,
            label = "رصيد افتتاحي",
        )
    }

    /** A labelled amount ("Opening balance 8051") from the metadata block above the table. */
    private fun findLabeledAmount(rows: List<List<String>>, headerIndex: Int, labels: List<String>): Long? {
        val limit = if (headerIndex > 0) headerIndex else rows.size
        for (index in 0 until limit) {
            val row = rows[index]
            for ((cellIndex, raw) in row.withIndex()) {
                val key = cleanLabel(raw).lowercase(Locale.ROOT)
                if (key.isBlank() || labels.none { key.contains(it) }) continue
                // The amount can sit in the same cell ("Opening balance: 8,051") or in
                // the next non-empty cell to the right.
                extractNumber(raw)?.let { return it }
                for (next in (cellIndex + 1) until row.size) {
                    extractNumber(row[next])?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractNumber(raw: String): Long? {
        val parsed = NumberNormalizer.parseAmount(raw) ?: return null
        return if (parsed.amountMinor > 0L) parsed.amountMinor else null
    }

    private fun findReportStartDate(rows: List<List<String>>, headerIndex: Int, order: DateOrder): Long? {
        val limit = if (headerIndex > 0) headerIndex else rows.size
        for (index in 0 until limit) {
            for (raw in rows[index]) {
                val key = cleanLabel(raw).lowercase(Locale.ROOT)
                if (key.contains("from") || key.contains("من") || key.contains("period") || key.contains("فترة")) {
                    Regex("""(\d{1,4}[/\-.]\d{1,2}[/\-.]\d{2,4})""").findAll(raw).forEach { match ->
                        parseDateCell(match.value, order, "")?.let { return it }
                    }
                }
            }
        }
        return null
    }

    private fun detectCurrency(rows: List<List<String>>, headerIndex: Int, map: ColumnMap, fallback: String): String {
        val limit = if (headerIndex > 0) headerIndex else rows.size
        for (index in 0 until limit) {
            for (raw in rows[index]) {
                val key = cleanLabel(raw).lowercase(Locale.ROOT)
                if (key.contains("currency") || key.contains("عملة") || key.contains("devise") || key.contains("ccy")) {
                    currencyCode(raw)?.let { return it }
                }
            }
        }
        if (map.currency >= 0) {
            for (index in (headerIndex + 1) until minOf(rows.size, headerIndex + 40)) {
                currencyCode(cell(rows[index], map.currency))?.let { return it }
            }
        }
        return fallback
    }

    private fun currencyCode(raw: String): String? {
        val upper = raw.uppercase(Locale.ROOT)
        val known = listOf("EGP", "USD", "EUR", "SAR", "AED", "GBP", "KWD", "QAR", "JOD", "VND", "TRY", "OMR", "BHD")
        known.firstOrNull { upper.contains(it) }?.let { return it }
        return Regex("""\b([A-Z]{3})\b""").find(upper)?.groupValues?.getOrNull(1)
    }

    private fun looksLikeSummaryOrFooter(row: List<String>, map: ColumnMap): Boolean {
        val text = row.joinToString(" ").lowercase(Locale.ROOT)
        val hasDate = cell(row, map.date).isNotBlank()
        val hasAmount = cell(row, map.amount).isNotBlank() ||
            cell(row, map.expense).isNotBlank() || cell(row, map.income).isNotBlank() ||
            cell(row, map.debit).isNotBlank() || cell(row, map.credit).isNotBlank()
        if (hasDate && hasAmount) return false
        val footerWords = listOf("total", "sum", "closing", "opening", "balance carried", "الإجمالي", "اجمالي", "المجموع")
        return footerWords.any { text.contains(it) } || (text.contains("@") && !hasAmount)
    }

    // ------------------------------------------------------------ dates

    private fun inferDateOrder(rows: List<List<String>>, headerIndex: Int, dateColumn: Int): DateOrder {
        if (dateColumn < 0) return DateOrder.UNKNOWN
        var dayFirstEvidence = false
        var monthFirstEvidence = false
        var samples = 0
        for (index in (headerIndex + 1) until rows.size) {
            val raw = NumberNormalizer.toLatinDigits(cell(rows[index], dateColumn)).trim()
            val match = Regex("""^(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{2,4})""").find(raw) ?: continue
            val first = match.groupValues[1].toIntOrNull() ?: continue
            val second = match.groupValues[2].toIntOrNull() ?: continue
            samples++
            if (first > 12 && second <= 12) dayFirstEvidence = true
            if (second > 12 && first <= 12) monthFirstEvidence = true
            if (samples >= 400) break
        }
        return when {
            dayFirstEvidence && !monthFirstEvidence -> DateOrder.DAY_FIRST
            monthFirstEvidence && !dayFirstEvidence -> DateOrder.MONTH_FIRST
            // Ambiguous files: Egypt writes the day first.
            else -> DateOrder.DAY_FIRST
        }
    }

    private fun parseDateCell(rawDate: String, order: DateOrder, rawTime: String): Long? {
        val dateText = NumberNormalizer.toLatinDigits(rawDate.trim()).replace("\u00A0", " ").trim()
        if (dateText.isBlank()) return null
        val time = parseTime(rawTime) ?: parseTimeFrom(dateText)

        // 4-digit year first: yyyy-MM-dd and friends are unambiguous.
        Regex("""^(\d{4})[/\-.](\d{1,2})[/\-.](\d{1,2})""").find(dateText)?.let { match ->
            buildDate(
                match.groupValues[1].toInt(),
                match.groupValues[2].toInt(),
                match.groupValues[3].toInt(),
                time,
            )?.let { return it }
        }
        Regex("""^(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{2,4})""").find(dateText)?.let { match ->
            val first = match.groupValues[1].toInt()
            val second = match.groupValues[2].toInt()
            val year = normaliseYear(match.groupValues[3].toInt())
            val (day, month) = when {
                first > 12 && second <= 12 -> first to second
                second > 12 && first <= 12 -> second to first
                order == DateOrder.MONTH_FIRST -> second to first
                else -> first to second
            }
            buildDate(year, month, day, time)?.let { return it }
        }
        // Month names, Arabic or English.
        DateNormalizer.parseDate(dateText)?.let { millis ->
            val date = java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
            return atTime(date, time)
        }
        return null
    }

    private fun normaliseYear(year: Int): Int = if (year < 100) 2000 + year else year

    private fun buildDate(year: Int, month: Int, day: Int, time: LocalTime?): Long? {
        if (month !in 1..12 || day !in 1..31 || year !in 1980..2100) return null
        val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        return atTime(date, time)
    }

    private fun atTime(date: LocalDate, time: LocalTime?): Long {
        val resolved = time ?: LocalTime.of(12, 0)
        return LocalDateTime.of(date, resolved).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun parseTime(raw: String): LocalTime? {
        val text = NumberNormalizer.toLatinDigits(raw.trim()).lowercase(Locale.ROOT)
        if (text.isBlank()) return null
        val match = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?\s*(am|pm|ص|م)?""").find(text) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val second = match.groupValues[3].toIntOrNull() ?: 0
        val suffix = match.groupValues[4]
        if (suffix == "pm" || suffix == "م") {
            if (hour in 1..11) hour += 12
        } else if ((suffix == "am" || suffix == "ص") && hour == 12) {
            hour = 0
        }
        if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
        return LocalTime.of(hour, minute, second)
    }

    private fun parseTimeFrom(dateText: String): LocalTime? {
        val match = Regex("""\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}[ T]+(\d{1,2}:\d{2}(?::\d{2})?)""").find(dateText)
            ?: return null
        return parseTime(match.groupValues[1])
    }

    // ------------------------------------------------------------ helpers

    private fun cell(row: List<String>, index: Int): String =
        if (index >= 0 && index < row.size) row[index].trim() else ""

    private fun isIncomeText(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return INCOME_WORDS.any { lower.contains(it) }
    }

    private fun fingerprint(timestamp: Long, amountMinor: Long, merchant: String): String {
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return "$date|$amountMinor|${RuleEngine.normalizeArabic(merchant)}"
    }

    /** Category names arrive with emoji, marks and extra spaces; keep the Arabic letters. */
    fun cleanLabel(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutEmoji = raw
            .replace(Regex("""[\p{So}\p{Sk}\p{Cf}\uFE0F\u200D\u20E3]"""), " ")
            .replace(Regex("""[\u064B-\u0652\u0670\u0640]"""), "")
        return withoutEmoji.replace(Regex("""\s+"""), " ").trim()
    }

    private fun normaliseKey(raw: String): String =
        cleanLabel(raw).lowercase(Locale.ROOT).replace(Regex("""\s+"""), "")

    // ------------------------------------------------------------ vocabulary

    private enum class ColumnRole {
        DATE, TIME, INCOME, EXPENSE, DEBIT, CREDIT, AMOUNT, BALANCE,
        PARENT_CATEGORY, CATEGORY, PAYEE, DESCRIPTION, CURRENCY, SERIAL,
    }

    private class ColumnMap {
        var date = -1
        var time = -1
        var income = -1
        var expense = -1
        var debit = -1
        var credit = -1
        var amount = -1
        var balance = -1
        var parentCategory = -1
        var category = -1
        var payee = -1
        var description = -1
        var currency = -1
        var serial = -1

        fun assign(role: ColumnRole, index: Int) {
            when (role) {
                ColumnRole.DATE -> if (date < 0) date = index
                ColumnRole.TIME -> if (time < 0) time = index
                ColumnRole.INCOME -> if (income < 0) income = index
                ColumnRole.EXPENSE -> if (expense < 0) expense = index
                ColumnRole.DEBIT -> if (debit < 0) debit = index
                ColumnRole.CREDIT -> if (credit < 0) credit = index
                ColumnRole.AMOUNT -> if (amount < 0) amount = index
                ColumnRole.BALANCE -> if (balance < 0) balance = index
                ColumnRole.PARENT_CATEGORY -> if (parentCategory < 0) parentCategory = index
                ColumnRole.CATEGORY -> if (category < 0) category = index
                ColumnRole.PAYEE -> if (payee < 0) payee = index
                ColumnRole.DESCRIPTION -> if (description < 0) description = index
                ColumnRole.CURRENCY -> if (currency < 0) currency = index
                ColumnRole.SERIAL -> if (serial < 0) serial = index
            }
        }

        fun isAssigned(index: Int): Boolean =
            index == date || index == time || index == income || index == expense ||
                index == debit || index == credit || index == amount || index == balance ||
                index == parentCategory || index == category || index == payee ||
                index == description || index == currency || index == serial

        fun score(): Int {
            var score = 0
            if (date >= 0) score += 2
            if (time >= 0) score += 1
            if (amount >= 0 || income >= 0 || expense >= 0 || debit >= 0 || credit >= 0) score += 2
            if (category >= 0 || parentCategory >= 0) score += 1
            if (description >= 0 || payee >= 0) score += 1
            if (balance >= 0) score += 1
            return score
        }

        fun labels(header: List<String>): List<String> = header.map { it.trim() }

        fun describe(header: List<String>, isArabic: Boolean): List<Pair<String, String>> {
            fun text(ar: String, en: String): String = if (isArabic) ar else en
            fun label(index: Int): String = if (index in header.indices) header[index].trim() else ""
            val out = mutableListOf<Pair<String, String>>()
            if (date >= 0) out.add(text("التاريخ", "Date") to label(date))
            if (time >= 0) out.add(text("الوقت", "Time") to label(time))
            if (income >= 0) out.add(text("دخل", "Income") to label(income))
            if (expense >= 0) out.add(text("مصروف", "Expense") to label(expense))
            if (debit >= 0) out.add(text("مدين", "Debit") to label(debit))
            if (credit >= 0) out.add(text("دائن", "Credit") to label(credit))
            if (amount >= 0) out.add(text("المبلغ", "Amount") to label(amount))
            if (parentCategory >= 0) out.add(text("الفئة الرئيسية", "Parent category") to label(parentCategory))
            if (category >= 0) out.add(text("الفئة", "Category") to label(category))
            if (payee >= 0) out.add(text("المستفيد/التاجر", "Payee/merchant") to label(payee))
            if (description >= 0) out.add(text("الوصف", "Description") to label(description))
            if (balance >= 0) out.add(text("الرصيد (للمراجعة فقط)", "Balance (review only)") to label(balance))
            if (currency >= 0) out.add(text("العملة", "Currency") to label(currency))
            return out
        }
    }

    private val DATE_LABELS = listOf("تاريخ", "التاريخ", "date", "jour", "fecha", "posting", "trans date", "transaction date", "value date", "التاريخ والوقت", "datetime")
    private val TIME_LABELS = listOf("وقت", "الوقت", "time", "heure", "ora", "ساعة")
    private val INCOME_LABELS = listOf("income", "credit amount", "deposit", "دخل", "وارد", "إيداع", "ايداع", "دائن", "ايراد", "إيراد")
    private val EXPENSE_LABELS = listOf("expense", "debit amount", "withdrawal", "مصروف", "منصرف", "سحب", "خصم", "مدين")
    private val DEBIT_LABELS = listOf("debit", "dr", "مدين")
    private val CREDIT_LABELS = listOf("credit", "cr", "دائن")
    private val AMOUNT_LABELS = listOf("amount", "montant", "value", "sum", "total", "مبلغ", "المبلغ", "قيمة", "القيمة", "المجموع")
    private val BALANCE_LABELS = listOf("balance", "solde", "running", "رصيد", "الرصيد", "المتبقي")
    private val PARENT_CATEGORY_LABELS = listOf("parent category", "parent", "category group", "main category", "الفئة الرئيسية", "الفئة الأم", "المجموعة", "مجموعة الفئة")
    private val SUB_CATEGORY_LABELS = listOf("category", "subcategory", "sub category", "type", "فئة", "الفئة", "تصنيف", "التصنيف", "نوع", "النوع", "بند", "البند")
    private val PAYEE_LABELS = listOf("payee", "merchant", "vendor", "beneficiary", "party", "المستفيد", "التاجر", "الجهة", "جهة", "لصالح")
    private val DESCRIPTION_LABELS = listOf("description", "details", "memo", "remarks", "narrative", "particular", "البيان", "بيان", "الوصف", "وصف", "التفاصيل", "تفاصيل")
    private val WEAK_DESCRIPTION_LABELS = listOf("event", "note", "notes", "detail", "ملاحظات", "ملاحظة", "الحدث", "حدث")
    private val CURRENCY_LABELS = listOf("currency", "ccy", "devise", "عملة", "العملة")
    private val OPENING_LABELS = listOf("opening balance", "opening", "balance b/f", "brought forward", "رصيد افتتاحي", "الرصيد الافتتاحي", "رصيد بداية", "رصيد سابق", "بداية المدة")
    private val CLOSING_LABELS = listOf("closing balance", "closing", "balance c/f", "carried forward", "رصيد ختامي", "الرصيد الختامي", "رصيد النهاية", "نهاية المدة")
    private val INCOME_WORDS = listOf("دخل", "وارد", "إيداع", "ايداع", "راتب", "مرتب", "دائن", "income", "credit", "deposit", "salary", "refund", "received")
}
