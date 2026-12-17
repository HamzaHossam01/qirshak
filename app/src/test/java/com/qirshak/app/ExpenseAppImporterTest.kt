package com.qirshak.app

import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.importer.ExpenseAppImporter
import com.qirshak.app.domain.importer.SheetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * الاستيراد من ملف المستخدم نفسه: أعمدة زيادة، عمود فئة ناقص، تواريخ بصيغ مختلفة، مبالغ فيها
 * فواصل وعملة، صفوف فاضية، وصف إجمالي. كل صف مش مفهوم لازم يتخطى بسباب مفهوم، ومفيش صف
 * يتسجل بمبلغ غلط.
 */
class ExpenseAppImporterTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "طعام", icon = "restaurant", colorHex = "#FF0000"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "bus", colorHex = "#00FF00"),
        CategoryEntity(id = 16, name = "أخرى", icon = "more", colorHex = "#0000FF"),
        CategoryEntity(id = 3, name = "دخل", icon = "payments", colorHex = "#00FFFF", type = TransactionType.INCOME),
    )

    private fun sheet(vararg rows: List<String>) = SheetData("Sheet1", rows.toList(), isExcel = true)

    @Test
    fun `a user-made sheet with extra and missing columns imports what it can and explains the rest`() {
        val data = sheet(
            listOf("التاريخ", "المبلغ", "الوصف", "الفئة", "ملاحظات إضافية"),
            listOf("2026-12-01", "1,234.50 ج.م", "سوبر ماركت", "طعام", "أي كلام"),
            listOf("5/12/2026", "30", "مشوار", "", ""),
            listOf("", "", "", "", ""),
            listOf("2026-12-06", "مش رقم", "حاجة", "طعام", ""),
            listOf("الإجمالي", "1,264.50", "", "", ""),
        )
        val outcome = ExpenseAppImporter().import(
            sheet = data,
            categories = categories,
            defaultCurrency = "EGP",
            isArabic = true,
        )

        assertEquals("الصفين المفهومين بس اللي يدخلوا", 2, outcome.rows.size)
        assertEquals(123450L, outcome.rows[0].amountMinor)
        assertEquals("سوبر ماركت", outcome.rows[0].merchant)
        assertEquals(3000L, outcome.rows[1].amountMinor)
        assertTrue("الصفوف اللي اتخطت لازم تكون معاها سبب", outcome.skipped.isNotEmpty())
        assertTrue(
            "سبب تخطي المبلغ غير المقروء لازم يبان",
            outcome.skipped.any { it.reason.contains("مش رقم") || it.reason.contains("مبلغ") || it.reason.contains("amount") },
        )
        assertTrue(
            "صف الإجمالي مايتسجلش كحركة",
            outcome.skipped.any { it.reason.contains("إجمالي") || it.reason.contains("Summary") },
        )
    }

    @Test
    fun `column order does not matter and a missing category falls back to the default`() {
        val data = sheet(
            listOf("Description", "Amount", "Date"),
            listOf("بنزين", "250", "2026-11-30"),
        )
        val outcome = ExpenseAppImporter().import(data, categories, defaultCurrency = "EGP", isArabic = false)
        assertEquals(1, outcome.rows.size)
        assertEquals(25000L, outcome.rows[0].amountMinor)
        assertEquals(ExpenseAppImporter.DEFAULT_CATEGORY_ID, outcome.rows[0].suggestedCategoryId)
    }

    @Test
    fun `a file with no header is refused with one clear line`() {
        val data = sheet(
            listOf("كلام", "مش", "جدول"),
            listOf("1", "2", "3"),
        )
        val outcome = ExpenseAppImporter().import(data, categories, isArabic = true)
        assertTrue(outcome.rows.isEmpty())
        assertEquals(1, outcome.skipped.size)
        assertTrue(outcome.skipped.first().reason.contains("عناوين"))
    }

    @Test
    fun `a transaction already in the ledger is marked duplicate not imported twice`() {
        val data = sheet(
            listOf("التاريخ", "المبلغ", "الوصف"),
            listOf("2026-12-01", "125.50", "سوبر ماركت"),
        )
        val first = ExpenseAppImporter().import(data, categories, isArabic = true)
        assertEquals(1, first.newCount)
        val existing = first.rows.map {
            TransactionEntity(
                amount = it.amountMinor,
                categoryId = it.suggestedCategoryId,
                merchant = it.merchant,
                timestamp = it.timestamp,
            )
        }
        val second = ExpenseAppImporter().import(
            data,
            categories,
            existingTransactions = existing,
            isArabic = true,
        )
        assertEquals(1, second.duplicateCount)
        assertEquals(0, second.newCount)
    }

    @Test
    fun `two date formats in one file are both read`() {
        val data = sheet(
            listOf("التاريخ", "المبلغ", "الوصف"),
            listOf("2026-12-01", "10", "أول"),
            listOf("1/12/2026", "20", "تاني"),
        )
        val outcome = ExpenseAppImporter().import(data, categories, isArabic = true)
        assertEquals(2, outcome.rows.size)
        assertTrue(outcome.rows.all { it.amountMinor in setOf(1000L, 2000L) })
    }
}
