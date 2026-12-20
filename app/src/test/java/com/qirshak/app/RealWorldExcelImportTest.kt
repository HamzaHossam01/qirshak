package com.qirshak.app

import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.domain.importer.ExpenseAppImporter
import com.qirshak.app.domain.importer.SpreadsheetReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ملف حقيقي من تطبيق مصاريف (Money Keeper): صفوف عنوان فوق الجدول، صف عناوين في السطر ١١،
 * ١٥ حركة كلها مصاريف، عمود دخل وعمود مصروف، عمود رصيد، وتاريخ نصي بصيغة شهر/يوم/سنة،
 * وصف تذييل فيه إيميل وتاريخ.
 *
 * العيّنة في `src/test/resources` بنفس الشكل بالحرف لكن بمبالغ وأسماء وهمية: الملف الأصلي
 * فيه بيانات المستخدم ومش بيتحفظ في ريبو عام.
 */
class RealWorldExcelImportTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "أكل", icon = "restaurant", colorHex = "#FF0000"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "bus", colorHex = "#00FF00"),
        CategoryEntity(id = 16, name = "أخرى", icon = "more", colorHex = "#0000FF"),
    )

    private fun sampleBytes(): ByteArray =
        javaClass.classLoader!!.getResourceAsStream("money_keeper_export.xlsx")!!.readBytes()

    @Test
    fun `the sheet is found even with the title block above the table`() {
        val sheet = SpreadsheetReader.read(sampleBytes(), "Transaction_Report.xlsx")
        assertEquals("cash wallet", sheet.sheetName)
        assertTrue("العناوين لازم تتقرأ من السطر ١١", sheet.rows[10].contains("Date"))
        assertTrue(sheet.rows[10].contains("Expense amount"))
    }

    @Test
    fun `all fifteen transactions import and the footer row is the only thing skipped`() {
        val sheet = SpreadsheetReader.read(sampleBytes(), "Transaction_Report.xlsx")
        val outcome = ExpenseAppImporter().import(
            sheet = sheet,
            categories = categories,
            defaultCurrency = "EGP",
            includeOpeningBalance = false,
            isArabic = true,
        )
        println(
            "REAL-FIXTURE rows=${sheet.rows.size} imported=${outcome.rows.size} " +
                "skipped=${outcome.skipped.size} header=${outcome.headerRowNumber} " +
                "currency=${outcome.currency} order=${outcome.dateOrder} " +
                "columns=${outcome.mappedColumns} reasons=${outcome.skipped.map { it.reason }}",
        )
        assertEquals("١٥ حركة في الملف", 15, outcome.rows.size)
        assertEquals("صف التذييل بس هو اللي يتخطى", 1, outcome.skipped.size)
        assertEquals("العناوين في السطر ١١", 11, outcome.headerRowNumber)
        assertEquals("العملة من الملف", "EGP", outcome.currency)
        assertTrue("كلها مصاريف", outcome.rows.all { it.amountMinor > 0 })
        assertEquals("مبلغ أول حركة", 72000L, outcome.rows.first().amountMinor)
        // الصف الأول في الملف مفيهوش «مستفيد»، فالتطبيق بيحط الوصف مكان اسم المتجر،
        // والملاحظة بتبقى مسار الفئة. التوقع القديم كان بيدوّر على الوصف جوه الملاحظة
        // وده مش اللي التطبيق بيعمله (والوصف مش ضايع: هو اسم المتجر).
        assertEquals("وصف أول حركة", "بند تجريبي ١", outcome.rows.first().merchant)
        assertTrue(
            "صف التذييل لازم يتخطى بسباب",
            outcome.skipped.first().reason.isNotBlank(),
        )
    }
}
