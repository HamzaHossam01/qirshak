package com.qirshak.app.domain.exporter

import android.content.Context
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exports the ledger as an .xlsx whose columns match what the importer reads
 * (No / Date / Time / Income amount / Expense amount / Balance / Parent Category /
 * Category / Payee / Event / Description), so an exported file can be imported
 * back into Qirshak without any manual fixing.
 */
object ExcelExportManager {

    val HEADER: List<String> = listOf(
        "No",
        "Date",
        "Time",
        "Income amount",
        "Expense amount",
        "Balance",
        "Parent Category",
        "Category",
        "Payee",
        "Event",
        "Description",
    )

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun defaultExportFileName(date: LocalDate = LocalDate.now()): String =
        "qirshak-${date.format(dateFormatter)}.xlsx"

    fun exportToXlsx(
        output: OutputStream,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        context: Context? = null,
    ) {
        val locCtx = context?.let { LocaleController.localizedContext(it) }
        val zoneId = ZoneId.systemDefault()
        val ordered = transactions.sortedBy { it.timestamp }

        val rows = ArrayList<List<XlsxWriter.Cell>>(ordered.size + 1)
        rows.add(HEADER.map { XlsxWriter.Cell.Text(it) })

        var runningMinor = 0L
        ordered.forEachIndexed { index, tx ->
            val zoned = Instant.ofEpochMilli(tx.timestamp).atZone(zoneId)
            val isIncome = tx.type == TransactionType.INCOME
            runningMinor += if (isIncome) tx.amount else -tx.amount
            val amountMajor = tx.amount / 100.0
            val cat = categories[tx.categoryId]
            val catName = if (locCtx != null) {
                LocaleController.localizedCategoryName(cat, locCtx)
            } else {
                cat?.name ?: ""
            }

            rows.add(
                listOf(
                    XlsxWriter.Cell.Number((index + 1).toDouble()),
                    XlsxWriter.Cell.Text(zoned.toLocalDate().format(dateFormatter)),
                    XlsxWriter.Cell.Text(zoned.toLocalTime().format(timeFormatter)),
                    if (isIncome) XlsxWriter.Cell.Number(amountMajor) else XlsxWriter.Cell.Empty,
                    if (isIncome) XlsxWriter.Cell.Empty else XlsxWriter.Cell.Number(amountMajor),
                    XlsxWriter.Cell.Number(runningMinor / 100.0),
                    XlsxWriter.Cell.Empty,
                    XlsxWriter.Cell.Text(catName),
                    XlsxWriter.Cell.Text(tx.merchant),
                    XlsxWriter.Cell.Empty,
                    XlsxWriter.Cell.Text(tx.note),
                )
            )
        }

        XlsxWriter.write(output, "Qirshak", rows)
    }
}
