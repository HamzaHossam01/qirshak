package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The amount has to come from the message itself. A number on its own is never a transaction:
 * a system notification ("3 apps updated"), a version, a download percentage and a transaction
 * reference all used to be read as money and posted back as an expense.
 */
class SmsAmountSafetyTest {

    private val parser = SmsTransactionParser()

    @Test
    fun `a count with no money cue is not a transaction`() {
        val bodies = listOf(
            "تم تثبيت ٣ تطبيقات جديدة",
            "3 updates available",
            "تحديث التطبيق 2.4.1 متاح الآن",
            "تم تنزيل 45% من التحديث",
            "شاحنك متصل 85%",
        )
        bodies.forEach { body ->
            val result = parser.parse(body, "Android System", 1_700_000_000_000L)
            assertTrue("must be ignored: $body", result is SmsParseOutcome.Ignored)
        }
    }

    @Test
    fun `a transaction reference number is never the amount`() {
        val noAmount = parser.parse("تم خصم من حسابك. رقم العملية 123456789", "CIB", 1_700_000_000_000L)
        assertTrue(noAmount is SmsParseOutcome.Ignored)

        val withAmount = parser.parse(
            "تم خصم مبلغ 250 جنيه من حسابك، رقم العملية 998877",
            "CIB",
            1_700_000_000_000L,
        ) as SmsParseOutcome.Parsed
        assertEquals(25000L, withAmount.amountMinor)
    }

    @Test
    fun `the amount is read with its currency, whatever the separators`() {
        val cases = listOf(
            Triple("تم خصم ١٬٢٥٠٫٥٠ جنيه من حسابك", 125050L, "EGP"),
            Triple("Your card was debited EGP 1,250.50 at CARREFOUR", 125050L, "EGP"),
            Triple("Purchase of USD 19.99 at NETFLIX.COM on card **3310", 1999L, "USD"),
            Triple("تم سحب 2000 EGP من ماكينة ATM", 200000L, "EGP"),
            Triple("تم دفع مبلغ 120.50 جنيه لـ Fawry بنجاح", 12050L, "EGP"),
            Triple("Cash withdrawal of EGP 1500.00 from ATM Zamalek", 150000L, "EGP"),
        )
        cases.forEach { (body, expectedMinor, currency) ->
            val parsed = parser.parse(body, "CIB", 1_700_000_000_000L)
            assertTrue("must parse: $body", parsed is SmsParseOutcome.Parsed)
            val tx = parsed as SmsParseOutcome.Parsed
            assertEquals("amount for: $body", expectedMinor, tx.amountMinor)
            assertEquals("currency for: $body", currency, tx.currency)
            assertEquals("direction for: $body", TransactionType.EXPENSE, tx.type)
        }
    }

    @Test
    fun `a balance alone is not an expense`() {
        val result = parser.parse("رصيدك الحالي ٥٠٠٠ جنيه", "CIB", 1_700_000_000_000L)
        assertTrue(result is SmsParseOutcome.Ignored)
    }

    @Test
    fun `an amount with a debit verb and no currency is still read`() {
        val parsed = parser.parse("تم خصم 90", "", 1_700_000_000_000L) as SmsParseOutcome.Parsed
        assertEquals(9000L, parsed.amountMinor)
    }
}
