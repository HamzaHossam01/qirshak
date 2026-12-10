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
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class CsvImportPreview(
    val validRows: List<TransactionEntity>,
    val duplicateCount: Int,
    val errors: List<String>,
)

object CsvManager {

    private const val HEADER = "id,date,type,amount,currency,category,account,merchant,note,source,needsReview"
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun exportToCsv(
        output: OutputStream,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        accounts: Map<Long, AccountEntity>,
        context: Context? = null,
    ) {
        val locCtx = context?.let { LocaleController.localizedContext(it) }
        // UTF-8 BOM so Microsoft Excel opens Arabic text cleanly
        output.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        val writer = output.bufferedWriter(Charsets.UTF_8)
        writer.appendLine(HEADER)
        for (tx in transactions) {
            val dateStr = Instant.ofEpochMilli(tx.timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(dateFormatter)
            val amountMajor = String.format(java.util.Locale.US, "%.2f", tx.amount / 100.0)
            val cat = categories[tx.categoryId]
            val acc = accounts[tx.accountId]
            val catName = if (locCtx != null) LocaleController.localizedCategoryName(cat, locCtx) else (cat?.name ?: "أخرى")
            val accName = if (locCtx != null) LocaleController.localizedAccountName(acc, locCtx) else (acc?.name ?: "نقدي")
            val row = listOf(
                tx.id.toString(),
                dateStr,
                tx.type.name,
                amountMajor,
                tx.currency,
                escapeCsv(catName),
                escapeCsv(accName),
                escapeCsv(tx.merchant),
                escapeCsv(tx.note),
                tx.source.name,
                tx.needsReview.toString(),
            ).joinToString(",")
            writer.appendLine(row)
        }
        writer.flush()
    }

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
        if (lines.size <= 1) {
            val msg = locCtx?.getString(R.string.csv_err_empty) ?: "الملف فاضي أو مفيهوش صفوف بيانات."
            return CsvImportPreview(emptyList(), 0, listOf(msg))
        }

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
        val existingFingerprints = existingTransactions.map { fingerprint(it) }.toHashSet()

        val valid = mutableListOf<TransactionEntity>()
        val errors = mutableListOf<String>()
        var duplicates = 0

        lines.drop(1).forEachIndexed { idx, line ->
            val rowNum = idx + 2
            val cols = parseCsvLine(line)
            if (cols.size < 8) {
                errors.add(locCtx?.getString(R.string.csv_err_cols, rowNum) ?: "سطر $rowNum: عدد الأعمدة غير كافٍ.")
                return@forEachIndexed
            }
            val dateStr = cols[1].trim()
            val typeStr = cols[2].trim().uppercase()
            val amtStr = cols[3].trim()
            val currency = cols[4].trim().ifEmpty { "EGP" }.uppercase()
            val catName = cols[5].trim().lowercase()
            val accName = cols[6].trim().lowercase()
            val merchant = cols[7].trim()
            val note = cols.getOrNull(8)?.trim().orEmpty()
            val sourceStr = cols.getOrNull(9)?.trim()?.uppercase().orEmpty()
            val needsReview = cols.getOrNull(10)?.trim()?.toBooleanStrictOrNull() ?: false

            val timestamp = runCatching {
                LocalDate.parse(dateStr, dateFormatter)
                    .atTime(12, 0)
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

            val type = runCatching { TransactionType.valueOf(typeStr) }.getOrDefault(TransactionType.EXPENSE)
            val source = runCatching { TransactionSource.valueOf(sourceStr) }.getOrDefault(TransactionSource.MANUAL)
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

    private fun fingerprint(tx: TransactionEntity): String {
        val day = Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return "$day|${tx.type}|${tx.amount}|${tx.currency}|${tx.merchant.trim().lowercase()}"
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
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
}
