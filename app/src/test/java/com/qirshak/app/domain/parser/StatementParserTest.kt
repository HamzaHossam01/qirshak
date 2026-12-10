package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatementParserTest {

    private val categorizer = SmartCategorizer()
    private val smsParser = SmsTransactionParser()
    private val statementParser = StatementParser(categorizer, smsParser)

    @Test
    fun `parse CSV with Arabic headers and separate Debit Credit columns`() = runBlocking {
        val csv = """
            التاريخ,البيان,مدين,دائن,ملاحظات
            2025-05-10,سوبرماركت كارفور,350.50,,مشتريات بقالة
            2025-05-11,إيداع مرتب شهري,,15000.00,راتب شهر مايو
            2025-05-12,محطة شيل أوت,200.00,,بنزين 95
        """.trimIndent()

        val result = statementParser.parseStatement(csv)
        assertEquals(3, result.totalCount)
        assertEquals(0, result.duplicateCount)

        val row1 = result.rows[0]
        assertEquals(35050L, row1.amountMinor)
        assertEquals(TransactionType.EXPENSE, row1.type)
        assertEquals(2L, row1.suggestedCategoryId) // بقالة وسوبرماركت
        assertTrue(row1.merchant.contains("كارفور"))

        val row2 = result.rows[1]
        assertEquals(1500000L, row2.amountMinor)
        assertEquals(TransactionType.INCOME, row2.type)
        assertEquals(17L, row2.suggestedCategoryId) // مرتب
        assertTrue(row2.merchant.contains("مرتب"))

        val row3 = result.rows[2]
        assertEquals(20000L, row3.amountMinor)
        assertEquals(TransactionType.EXPENSE, row3.type)
        assertEquals(4L, row3.suggestedCategoryId) // بنزين
    }

    @Test
    fun `parse CSV with English headers and signed amounts`() = runBlocking {
        val csv = """
            Date,Description,Amount,Currency
            15/04/2025,TALABAT CAIRO,-180.00,EGP
            16/04/2025,REFUND TALABAT,+180.00,EGP
            17/04/2025,VODAFONE BILL,-250.00,EGP
        """.trimIndent()

        val result = statementParser.parseStatement(csv)
        assertEquals(3, result.totalCount)

        val r1 = result.rows[0]
        assertEquals(18000L, r1.amountMinor)
        assertEquals(TransactionType.EXPENSE, r1.type)
        assertEquals(1L, r1.suggestedCategoryId) // أكل ومطاعم

        val r2 = result.rows[1]
        assertEquals(18000L, r2.amountMinor)
        assertEquals(TransactionType.INCOME, r2.type)

        val r3 = result.rows[2]
        assertEquals(25000L, r3.amountMinor)
        assertEquals(TransactionType.EXPENSE, r3.type)
        assertEquals(6L, r3.suggestedCategoryId) // موبايل وإنترنت
    }

    @Test
    fun `parse Arabic-Indic numerals and Arabic decimal comma`() = runBlocking {
        val csv = """
            التاريخ,الوصف,المبلغ
            ٢٠٢٥-٠٦-٠١,صيدلية العزبي,٤٢٠٫٥٠
            ٢٠٢٥-٠٦-٠٢,كافيه ستاربكس,٩٥٫٠٠
        """.trimIndent()

        val result = statementParser.parseStatement(csv)
        assertEquals(2, result.totalCount)

        assertEquals(42050L, result.rows[0].amountMinor)
        assertEquals(8L, result.rows[0].suggestedCategoryId) // صحة وصيدلية

        assertEquals(9500L, result.rows[1].amountMinor)
        assertEquals(1L, result.rows[1].suggestedCategoryId) // أكل ومطاعم
    }

    @Test
    fun `parse tab-separated unstructured copy paste from online banking`() = runBlocking {
        val tsv = """
            01-05-2025	BIM Market	150.00	EGP
            02-05-2025	Total Gas Station	300.00	EGP
            03-05-2025	InstaPay Transfer	1200.00	EGP
        """.trimIndent()

        val result = statementParser.parseStatement(tsv)
        assertEquals(3, result.totalCount)
        assertEquals(15000L, result.rows[0].amountMinor)
        assertEquals(2L, result.rows[0].suggestedCategoryId) // بقالة

        assertEquals(30000L, result.rows[1].amountMinor)
        assertEquals(4L, result.rows[1].suggestedCategoryId) // بنزين

        assertEquals(120000L, result.rows[2].amountMinor)
        assertEquals(14L, result.rows[2].suggestedCategoryId) // تحويلات
    }

    @Test
    fun `parse multi-message SMS batch pasted at once`() = runBlocking {
        val batch = """
            تم خصم مبلغ 350 جنيه من بطاقتك لدى كارفور المعادي
            
            تم سحب 2000 جنيه من ماكينة ATM بنك مصر
            
            تم تحويل 500 جنيه عبر InstaPay إلى فودافون كاش
        """.trimIndent()

        val result = statementParser.parseStatement(batch)
        assertEquals(3, result.totalCount)

        assertEquals(35000L, result.rows[0].amountMinor)
        assertEquals(2L, result.rows[0].suggestedCategoryId)

        assertEquals(200000L, result.rows[1].amountMinor)
        assertEquals(15L, result.rows[1].suggestedCategoryId)

        assertEquals(50000L, result.rows[2].amountMinor)
        assertEquals(14L, result.rows[2].suggestedCategoryId)
    }

    @Test
    fun `duplicate detection flags matching existing transactions`() = runBlocking {
        val testDate = LocalDate.of(2025, 5, 10)
        val ts = testDate.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val existing = listOf(
            TransactionEntity(
                id = 100L,
                amount = 35000L,
                currency = "EGP",
                type = TransactionType.EXPENSE,
                categoryId = 2L,
                merchant = "كارفور المعادي",
                timestamp = ts,
                source = TransactionSource.MANUAL,
            )
        )

        val csv = """
            التاريخ,البيان,المبلغ
            2025-05-10,كارفور المعادي,350.00
            2025-05-10,أوبر مشوار,85.00
        """.trimIndent()

        val result = statementParser.parseStatement(csv, existingTransactions = existing)
        assertEquals(2, result.totalCount)
        assertEquals(1, result.duplicateCount)

        // Row 1 matches existing transaction -> marked as duplicate and unselected by default
        val r1 = result.rows[0]
        assertTrue(r1.isDuplicate)
        assertFalse(r1.isSelected)

        // Row 2 is new -> not duplicate, selected by default
        val r2 = result.rows[1]
        assertFalse(r2.isDuplicate)
        assertTrue(r2.isSelected)
        assertEquals(3L, r2.suggestedCategoryId) // مواصلات
    }

    @Test
    fun `learning rules override dictionary suggestions during statement import`() = runBlocking {
        val customRule = MerchantRuleEntity(
            id = 1L,
            pattern = "سوبر ماركت السعادة",
            categoryId = 10L, // ترفيه بدل بقالة للتجربة
            source = RuleSource.USER,
            hits = 5,
        )

        val csv = """
            التاريخ,البيان,المبلغ
            2025-05-10,سوبر ماركت السعادة,120.00
        """.trimIndent()

        val result = statementParser.parseStatement(csv, rulesOverride = listOf(customRule))
        assertEquals(1, result.totalCount)
        assertEquals(10L, result.rows[0].suggestedCategoryId)
    }

    @Test
    fun `parseFlexibleDate handles various international and Arabic date formats`() {
        val d1 = statementParser.parseFlexibleDate("2025-05-20")
        assertNotNull(d1)

        val d2 = statementParser.parseFlexibleDate("20/05/2025")
        assertNotNull(d2)

        val d3 = statementParser.parseFlexibleDate("20-05-2025 14:30")
        assertNotNull(d3)

        val d4 = statementParser.parseFlexibleDate("٢٠/٠٥/٢٠٢٥")
        assertNotNull(d4)

        val d5 = statementParser.parseFlexibleDate("15 مايو 2025")
        assertNotNull(d5)
    }
}
