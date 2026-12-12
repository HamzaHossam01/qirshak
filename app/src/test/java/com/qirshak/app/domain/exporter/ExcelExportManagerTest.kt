package com.qirshak.app.domain.exporter

import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.importer.SpreadsheetReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.ZoneId

class ExcelExportManagerTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val categories = mapOf(
        3L to CategoryEntity(id = 3L, name = "مواصلات", icon = "car", colorHex = "#FF0000"),
        4L to CategoryEntity(id = 4L, name = "دخل إضافي", icon = "cash", colorHex = "#00FF00", type = TransactionType.INCOME),
    )

    private val transactions = listOf(
        TransactionEntity(
            id = 1,
            amount = 2550,
            type = TransactionType.EXPENSE,
            categoryId = 3L,
            merchant = "أوبر",
            note = "مشوار الشغل",
            timestamp = at(2026, 12, 1, 9, 30),
        ),
        TransactionEntity(
            id = 2,
            amount = 805100,
            type = TransactionType.INCOME,
            categoryId = 4L,
            merchant = "الراتب",
            note = "بداية الشهر",
            timestamp = at(2026, 12, 1, 8, 0),
        ),
    )

    @Test
    fun exportedWorkbookHasImportCompatibleHeader() {
        val out = ByteArrayOutputStream()
        ExcelExportManager.exportToXlsx(out, transactions, categories, context = null)
        val sheet = SpreadsheetReader.read(out.toByteArray(), "qirshak.xlsx")
        assertTrue(sheet.isExcel)
        assertEquals(ExcelExportManager.HEADER, sheet.rows.first())
        assertEquals(3, sheet.rows.size)
    }

    @Test
    fun exportedRowsKeepArabicTextAndAmountsInTheRightColumn() {
        val out = ByteArrayOutputStream()
        ExcelExportManager.exportToXlsx(out, transactions, categories, context = null)
        val rows = SpreadsheetReader.read(out.toByteArray(), "qirshak.xlsx").rows

        // Sorted by time: the salary (08:00) comes first.
        val incomeRow = rows[1]
        assertEquals("2026-12-01", incomeRow[1])
        assertEquals("08:00", incomeRow[2])
        assertEquals("8051", incomeRow[3])
        assertEquals("", incomeRow[4])
        assertEquals("الراتب", incomeRow[8])
        assertEquals("بداية الشهر", incomeRow[10])

        val expenseRow = rows[2]
        assertEquals("", expenseRow[3])
        assertEquals(0, "25.5".toBigDecimal().compareTo(expenseRow[4].toBigDecimal()))
        assertEquals("مواصلات", expenseRow[7])
        assertEquals("أوبر", expenseRow[8])
    }

    @Test
    fun xmlSpecialCharactersAreEscaped() {
        val tricky = listOf(
            TransactionEntity(
                id = 9,
                amount = 100,
                type = TransactionType.EXPENSE,
                categoryId = 3L,
                merchant = "Ali & Sons <store>",
                note = "خصم \"10%\"",
                timestamp = at(2026, 12, 2, 10, 0),
            )
        )
        val out = ByteArrayOutputStream()
        ExcelExportManager.exportToXlsx(out, tricky, categories, context = null)
        val rows = SpreadsheetReader.read(out.toByteArray(), "qirshak.xlsx").rows
        assertEquals("Ali & Sons <store>", rows[1][8])
        assertEquals("خصم \"10%\"", rows[1][10])
    }
}
