package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.remote.GoldPriceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class VoiceReceiptGoldParserTest {

    private val voiceParser = VoiceExpenseParser()
    private val receiptParser = ReceiptOcrParser()
    private val categorizer = SmartCategorizer()

    @Test
    fun `voice parses numeric Arabic-Indic coffee expense`() {
        val res = voiceParser.parse("دفعت ٥٠ جنيه قهوة")
        assertEquals(5000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(1L, res.suggestedCategoryId) // أكل ومطاعم
        assertTrue(res.merchantOrDescription.contains("قهوة"))
    }

    @Test
    fun `voice parses spoken Arabic hundred and fifty fuel`() {
        val res = voiceParser.parse("صرفت مية وخمسين على بنزين")
        assertEquals(15000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(4L, res.suggestedCategoryId) // بنزين
    }

    @Test
    fun `voice parses salary income`() {
        val res = voiceParser.parse("استلمت مرتب ١٢٠٠٠")
        assertEquals(1200000L, res.amountMinor)
        assertEquals(TransactionType.INCOME, res.type)
        assertEquals(17L, res.suggestedCategoryId) // مرتب
    }

    @Test
    fun `voice parses thousands and half with yesterday`() {
        val ref = LocalDate.of(2026, 12, 5)
        val res = voiceParser.parse("دفعت ألفين ونص إيجار إمبارح", referenceDate = ref)
        assertEquals(250000L, res.amountMinor)
        assertEquals(7L, res.suggestedCategoryId) // إيجار
        val parsedDate = java.time.Instant.ofEpochMilli(res.timestampMillis)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(ref.minusDays(1), parsedDate)
    }

    @Test
    fun `receipt parser extracts merchant, total, and date`() {
        val ocr = """
            CARREFOUR EGYPT
            TAX INVOICE
            Date: 04/12/2026
            Milk 45.00
            Bread 20.50
            SUBTOTAL 65.50
            TOTAL 74.67
        """.trimIndent()
        val res = receiptParser.parse(ocr)
        assertEquals(7467L, res.amountMinor)
        assertEquals("CARREFOUR EGYPT", res.merchant)
        assertEquals(2L, res.suggestedCategoryId) // بقالة وسوبرماركت
        assertTrue(res.dateMillis != null)
    }

    @Test
    fun `gold price calculator computes 24k, 21k, 18k and pound with premium`() {
        val base24 = GoldPriceCalculator.calculate24kEgp(ounceUsd = 2650.0, usdToEgp = 50.0)
        // (2650 / 31.1035) * 50 = 4259.97
        assertEquals(4259.97, base24, 0.2)
        val p21With5Pct = GoldPriceCalculator.calculateKaratEgp(base24, 21, premiumPercent = 5.0)
        assertEquals(base24 * (21.0 / 24.0) * 1.05, p21With5Pct, 0.2)
        val pound = GoldPriceCalculator.calculateGoldPoundEgp(p21With5Pct)
        assertEquals(p21With5Pct * 8.0, pound, 0.2)
    }

    @Test
    fun `smart categorizer maps Egyptian brands locally`() {
        assertEquals(1L, categorizer.suggestFromDictionary("Talabat Order", TransactionType.EXPENSE))
        assertEquals(3L, categorizer.suggestFromDictionary("Uber Trip", TransactionType.EXPENSE))
        assertEquals(8L, categorizer.suggestFromDictionary("صيدلية العزبي", TransactionType.EXPENSE))
        assertEquals(6L, categorizer.suggestFromDictionary("Vodafone Bill", TransactionType.EXPENSE))
    }

    @Test
    fun `receipt parser ignores dot dates, parses thousand separators, and applies RuleEngine`() {
        val ocr = """
            HYPER ONE
            Tax Reg: 1234567890
            Date: 04.12.2026 14:30
            Coffee Beans 250.00
            Grand Total 1,250.00 EGP
        """.trimIndent()
        val rules = listOf(
            com.qirshak.app.data.local.entity.CategoryRuleEntity(
                id = 1L,
                pattern = "hyper one",
                matchType = "CONTAINS",
                categoryId = 2L,
            ),
        )
        val res = receiptParser.parse(ocr, rules)
        assertEquals(125_000L, res.amountMinor)
        assertEquals("HYPER ONE", res.merchant)
        assertEquals(2L, res.suggestedCategoryId)
        assertTrue(res.dateMillis != null)
    }

    @Test
    fun `receipt parser handles blank text safely and extracts Arabic next-line total`() {
        val blankRes = receiptParser.parse("   \n  ")
        org.junit.Assert.assertNull(blankRes.amountMinor)
        assertEquals("فاتورة", blankRes.merchant)

        val arabicNextLine = """
            صيدلية سيف
            الإجمالي
            ٣٥٠٫٢٥ جنيه
        """.trimIndent()
        val res = receiptParser.parse(arabicNextLine)
        assertEquals(35_025L, res.amountMinor)
        assertEquals(8L, res.suggestedCategoryId)
    }
}
