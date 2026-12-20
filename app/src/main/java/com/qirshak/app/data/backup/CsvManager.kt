// /app/src/main/java/com/example/data/backup/CsvManager.kt
package com.qirshak.app.data.backup

import android.content.Context
import com.qirshak.app.R
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CsvImportPreview(
    val validRows: List<TransactionEntity>,
    val duplicateCount: Int,
    val errors: List<String>,
)

object CsvManager {

    const val HEADER_AR = "التاريخ,الوقت,النوع,المبلغ,العملة,الفئة,الحساب,التاجر,ملاحظة,المصدر,عدد الأصناف"
    private const val LEGACY_HEADER = "id,date,type,amount,currency,category,account,merchant,note,source,needsReview"
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun defaultExportFileName(date: LocalDate = LocalDate.now()): String =
        "qirshak-${date.format(dateFormatter)}.csv"

    fun exportToCsv(
        output: OutputStream,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        accounts: Map<Long, AccountEntity>,
        context: Context? = null,
        itemCounts: Map<Long, Int> = emptyMap(),
    ) {
        val locCtx = context?.let { LocaleController.localizedContext(it) }
        val zoneId = ZoneId.systemDefault()
        // UTF-8 BOM so Microsoft Excel opens Arabic text cleanly
        output.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        val writer = output.bufferedWriter(Charsets.UTF_8)
        writer.appendLine(HEADER_AR)
        for (tx in transactions) {
            val zoned = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId)
            val dateStr = zoned.toLocalDate().format(dateFormatter)
            val timeStr = zoned.toLocalTime().format(timeFormatter)
            val typeLabel = when (tx.type) {
                TransactionType.EXPENSE -> locCtx?.getString(R.string.csv_type_expense) ?: "مصروف"
                TransactionType.INCOME -> locCtx?.getString(R.string.csv_type_income) ?: "دخل"
            }
            val amountMajor = String.format(Locale.US, "%.2f", tx.amount / 100.0)
            val cat = categories[tx.categoryId]
            val acc = accounts[tx.accountId]
            val catName = if (locCtx != null) LocaleController.localizedCategoryName(cat, locCtx) else (cat?.name ?: "أخرى")
            val accName = if (locCtx != null) LocaleController.localizedAccountName(acc, locCtx) else (acc?.name ?: "نقدي")
            val sourceLabel = if (locCtx != null) {
                LocaleController.localizedSourceLabel(tx.source, locCtx)
            } else {
                fallbackArabicSourceLabel(tx.source)
            }
            val itemCountStr = (itemCounts[tx.id] ?: 0).coerceAtLeast(0).toString()

            val row = listOf(
                dateStr,
                timeStr,
                escapeCsv(typeLabel),
                amountMajor,
                tx.currency,
                escapeCsv(catName),
                escapeCsv(accName),
                escapeCsv(tx.merchant),
                escapeCsv(tx.note),
                escapeCsv(sourceLabel),
                itemCountStr,
            ).joinToString(",")
            writer.appendLine(row)
        }
        writer.flush()
    }

    /** صفوف جدول (من Excel مثلاً) → نص CSV، عشان تدخل نفس مسار المعاينة. */
    fun rowsToCsv(rows: List<List<String>>): String =
        rows.joinToString("\n") { row -> row.joinToString(",") { escapeCsv(it) } }

    fun previewImport(
        input: InputStream,
        existingTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        context: Context? = null,
    ): CsvImportPreview {
        val locCtx = context?.let { LocaleController.localizedContext(it) }
        val text = input.bufferedReader(Charsets.UTF_8).readText().removePrefix("\uFEFF")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            val msg = locCtx?.getString(R.string.csv_err_empty) ?: "الملف فاضي أو مفيهوش صفوف بيانات."
            return CsvImportPreview(emptyList(), 0, listOf(msg))
        }

        val headerCols = parseCsvLine(lines.first()).map { it.trim() }
        // ملف عمود واحد = سطر لكل رسالة. ممكن يكون فيه سطر واحد بس (رسالة واحدة)،
        // وده مش ملف فاضي: بيتقرا كرسالة، ولو مش حركة بيتخطى من غير ما يتحسب خطأ.
        val singleLineMessageFile = lines.size == 1 && headerCols.size == 1
        if (lines.size == 1 && !singleLineMessageFile) {
            val msg = locCtx?.getString(R.string.csv_err_empty) ?: "الملف فاضي أو مفيهوش صفوف بيانات."
            return CsvImportPreview(emptyList(), 0, listOf(msg))
        }
        val isLegacyFormat = headerCols.firstOrNull()?.equals("id", ignoreCase = true) == true ||
            lines.first().trim().equals(LEGACY_HEADER, ignoreCase = true)

        val catMap = buildMap<String, CategoryEntity> {
            categories.forEach { cat ->
                put(cat.name.trim().lowercase(), cat)
                if (locCtx != null) {
                    put(LocaleController.localizedCategoryName(cat, locCtx).trim().lowercase(), cat)
                }
            }
        }
        val accMap = buildMap<String, AccountEntity> {
            accounts.forEach { acc ->
                put(acc.name.trim().lowercase(), acc)
                if (locCtx != null) {
                    put(LocaleController.localizedAccountName(acc, locCtx).trim().lowercase(), acc)
                }
            }
        }
        val sourceMap = buildSourceLookupMap(locCtx)
        val existingFingerprints = existingTransactions.map { fingerprint(it) }.toHashSet()

        val valid = mutableListOf<TransactionEntity>()
        val errors = mutableListOf<String>()
        var duplicates = 0

        // ملف رسايل: عمود واحد فيه نص الرسالة كامل (زي رسايل خصم البنك). بنقراه بالكود اللي
        // بيقرا رسايل البنك نفسه، والسطور اللي مش حركة (إعلان، OTP) بتتخطى بدل ما تتحسب أخطاء.
        val messageMode = headerCols.size == 1
        val dataLines = if (messageMode && parseMessageLine(lines.first()) != null) lines else lines.drop(1)

        dataLines.forEachIndexed { idx, line ->
            val rowNum = idx + 2
            val cols = if (messageMode) listOf(line) else parseCsvLine(line)
            if (cols.size == 1) {
                val parsed = parseMessageLine(cols[0])
                if (parsed != null) {
                    val candidate = TransactionEntity(
                        amount = parsed.amountMinor,
                        currency = parsed.currency,
                        type = parsed.type,
                        categoryId = if (parsed.type == TransactionType.INCOME) 19L else 16L,
                        merchant = parsed.merchant,
                        note = cols[0].trim(),
                        timestamp = parsed.timestampMillis,
                        source = TransactionSource.SMS,
                        needsReview = parsed.needsReview,
                        accountId = 1L,
                    )
                    val fp = fingerprint(candidate)
                    if (existingFingerprints.contains(fp)) {
                        duplicates++
                    } else {
                        existingFingerprints.add(fp)
                        valid.add(candidate)
                    }
                }
                // مش حركة: بيتخطى من غير ما يتحسب خطأ
                return@forEachIndexed
            }
            if (cols.size < 8) {
                errors.add(locCtx?.getString(R.string.csv_err_cols, rowNum) ?: "سطر $rowNum: عدد الأعمدة غير كافٍ.")
                return@forEachIndexed
            }

            val dateStr: String
            val timeStr: String?
            val typeStrRaw: String
            val amtStr: String
            val currency: String
            val catName: String
            val accName: String
            val merchant: String
            val note: String
            val sourceStrRaw: String
            val needsReview: Boolean

            if (isLegacyFormat) {
                dateStr = cols[1].trim()
                timeStr = null
                typeStrRaw = cols[2].trim()
                amtStr = cols[3].trim()
                currency = cols[4].trim().ifEmpty { "EGP" }.uppercase(Locale.US)
                catName = cols[5].trim().lowercase()
                accName = cols[6].trim().lowercase()
                merchant = cols[7].trim()
                note = cols.getOrNull(8)?.trim().orEmpty()
                sourceStrRaw = cols.getOrNull(9)?.trim().orEmpty()
                needsReview = cols.getOrNull(10)?.trim()?.toBooleanStrictOrNull() ?: false
            } else {
                dateStr = cols[0].trim()
                timeStr = cols[1].trim().ifEmpty { null }
                typeStrRaw = cols[2].trim()
                amtStr = cols[3].trim()
                currency = cols[4].trim().ifEmpty { "EGP" }.uppercase(Locale.US)
                catName = cols[5].trim().lowercase()
                accName = cols[6].trim().lowercase()
                merchant = cols[7].trim()
                note = cols.getOrNull(8)?.trim().orEmpty()
                sourceStrRaw = cols.getOrNull(9)?.trim().orEmpty()
                needsReview = false
            }

            val localTime = timeStr?.let {
                runCatching { LocalTime.parse(it, timeFormatter) }.getOrNull()
                    ?: runCatching { LocalTime.parse(it) }.getOrNull()
            } ?: LocalTime.of(12, 0)

            val timestamp = runCatching {
                LocalDate.parse(dateStr, dateFormatter)
                    .atTime(localTime)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
            if (timestamp == null) {
                errors.add(locCtx?.getString(R.string.csv_err_date, rowNum, dateStr) ?: "سطر $rowNum: تنسيق التاريخ غير صالح ($dateStr).")
                return@forEachIndexed
            }

            val amountMinor = NumberFormatter.parseAmountToMinor(amtStr)
            if (amountMinor == null || amountMinor <= 0L) {
                errors.add(locCtx?.getString(R.string.csv_err_amount, rowNum, amtStr) ?: "سطر $rowNum: المبلغ غير صالح ($amtStr).")
                return@forEachIndexed
            }

            val type = parseTransactionType(typeStrRaw)
            val source = sourceMap[sourceStrRaw.lowercase()]
                ?: runCatching { TransactionSource.valueOf(sourceStrRaw.uppercase(Locale.US)) }.getOrNull()
                ?: TransactionSource.MANUAL
            val categoryId = catMap[catName]?.id ?: if (type == TransactionType.INCOME) 19L else 16L
            val accountId = accMap[accName]?.id ?: 1L

            val candidate = TransactionEntity(
                amount = amountMinor,
                currency = currency,
                type = type,
                categoryId = categoryId,
                merchant = merchant,
                note = note,
                timestamp = timestamp,
                source = source,
                needsReview = needsReview,
                accountId = accountId,
            )

            val fp = fingerprint(candidate)
            if (existingFingerprints.contains(fp)) {
                duplicates++
            } else {
                existingFingerprints.add(fp)
                valid.add(candidate)
            }
        }

        return CsvImportPreview(valid, duplicates, errors)
    }

    private fun parseTransactionType(raw: String): TransactionType {
        val norm = raw.trim().lowercase()
        return when {
            norm == "income" || norm == "دخل" -> TransactionType.INCOME
            norm == "expense" || norm == "مصروف" -> TransactionType.EXPENSE
            else -> runCatching { TransactionType.valueOf(raw.trim().uppercase(Locale.US)) }
                .getOrDefault(TransactionType.EXPENSE)
        }
    }

    private fun fallbackArabicSourceLabel(source: TransactionSource): String = when (source) {
        TransactionSource.MANUAL -> "يدوي"
        TransactionSource.SMS -> "رسالة"
        TransactionSource.NOTIFICATION -> "إشعار"
        TransactionSource.VOICE -> "صوت"
        TransactionSource.RECEIPT -> "فاتورة"
        TransactionSource.SUBSCRIPTION -> "اشتراك ثابت"
    }

    private fun buildSourceLookupMap(locCtx: Context?): Map<String, TransactionSource> = buildMap {
        TransactionSource.entries.forEach { src ->
            put(src.name.lowercase(Locale.US), src)
            put(fallbackArabicSourceLabel(src).lowercase(), src)
            if (locCtx != null) {
                put(LocaleController.localizedSourceLabel(src, locCtx).trim().lowercase(), src)
            }
        }
        put("manual", TransactionSource.MANUAL)
        put("sms", TransactionSource.SMS)
        put("notification", TransactionSource.NOTIFICATION)
        put("voice", TransactionSource.VOICE)
        put("receipt", TransactionSource.RECEIPT)
    }

    private fun fingerprint(tx: TransactionEntity): String {
        val day = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return "$day|${tx.type}|${tx.amount}|${tx.currency}|${tx.merchant.trim().lowercase()}"
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        out.add(current.toString())
        return out
    }

    private data class MessageTransaction(
        val amountMinor: Long,
        val currency: String,
        val type: TransactionType,
        val merchant: String,
        val timestampMillis: Long,
        val needsReview: Boolean,
    )

    private val smsParser = com.qirshak.app.domain.parser.SmsTransactionParser()

    /**
     * نص رسالة واحدة → حركة، أو null لو مش حركة.
     *
     * التاريخ في رسايل البنك بييجي «يوم 03-12 الساعة 13:00» من غير سنة، فبنسنّته على السنة
     * الحالية، ولو طلع في المستقبل بيبقى من السنة اللي فاتت.
     */
    private fun parseMessageLine(raw: String): MessageTransaction? {
        val text = raw.trim()
        if (text.length < 8) return null
        val outcome = runCatching { smsParser.parse(text) }.getOrNull()
        val parsed = outcome as? com.qirshak.app.domain.parser.SmsParseOutcome.Parsed ?: return null
        return MessageTransaction(
            amountMinor = parsed.amountMinor,
            currency = parsed.currency,
            type = parsed.type,
            merchant = parsed.merchant,
            timestampMillis = messageTimestamp(text),
            needsReview = parsed.needsReview,
        )
    }

    private fun messageTimestamp(text: String): Long {
        val normalized = com.qirshak.app.core.util.NumberFormatter.normalizeToLatinDigits(text)
        val dayMonth = Regex("""(\d{1,2})\s*[-/]\s*(\d{1,2})""").find(normalized)
        val time = Regex("""(\d{1,2}):(\d{2})""").find(normalized)
        if (dayMonth == null) return System.currentTimeMillis()
        val first = dayMonth.groupValues[1].toIntOrNull() ?: return System.currentTimeMillis()
        val second = dayMonth.groupValues[2].toIntOrNull() ?: return System.currentTimeMillis()
        // رسايل البنك المصري بتكتب اليوم-الشهر (03-12 = ٣ ديسمبر). لو الرقم الأول أكبر من ١٢
        // يبقى أكيد يوم، ولو التاني أكبر من ١٢ يبقى أكيد شهر. لو الاتنين ≤ ١٢ بنمشي على
        // عُرف البنوك هنا: الأول يوم.
        val day: Int
        val month: Int
        when {
            first > 12 -> { day = first; month = second }
            second > 12 -> { day = second; month = first }
            else -> { day = first; month = second }
        }
        if (month !in 1..12 || day !in 1..31) return System.currentTimeMillis()
        val hour = time?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val minute = time?.groupValues?.get(2)?.toIntOrNull() ?: 0
        val zone = ZoneId.systemDefault()
        val now = java.time.LocalDate.now(zone)
        var date = runCatching { java.time.LocalDate.of(now.year, month, day) }.getOrNull() ?: return System.currentTimeMillis()
        if (date.isAfter(now.plusDays(1))) {
            date = runCatching { java.time.LocalDate.of(now.year - 1, month, day) }.getOrNull() ?: date
        }
        return date.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).atZone(zone).toInstant().toEpochMilli()
    }

}
