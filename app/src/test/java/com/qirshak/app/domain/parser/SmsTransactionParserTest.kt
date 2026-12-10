package com.qirshak.app.domain.parser

import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsTransactionParserTest {

    private val parser = SmsTransactionParser()

    @Test
    fun `01 CIB English purchase with card and balance`() {
        val msg = "Your credit card ending 4821 was debited for EGP 1,250.50 at CARREFOUR MAADI on 04/12. Avail Bal: EGP 14,000.00"
        val res = parser.parse(msg, "CIB") as SmsParseOutcome.Parsed
        assertEquals(125050L, res.amountMinor)
        assertEquals("EGP", res.currency)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals("4821", res.cardLast4)
        assertEquals(1400000L, res.balanceMinor)
        assertTrue(res.merchant.contains("CARREFOUR", ignoreCase = true))
        assertTrue(!res.needsReview)
    }

    @Test
    fun `02 NBE Arabic purchase with Arabic-Indic digits`() {
        val msg = "تم خصم مبلغ ٣٥٠٫٧٥ جنيه من بطاقة رقم ١٢٣٤ لدى صيدلية العزبي الرصيد المتاح ٥٠٠٠ جنيه"
        val res = parser.parse(msg, "NBE") as SmsParseOutcome.Parsed
        assertEquals(35075L, res.amountMinor)
        assertEquals("EGP", res.currency)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals("1234", res.cardLast4)
        assertEquals(500000L, res.balanceMinor)
    }

    @Test
    fun `03 Banque Misr ATM withdrawal`() {
        val msg = "تم سحب نقدي مبلغ 2000 EGP من ماكينة ATM بتاريخ 04/12. الرصيد المتاح 8500 EGP"
        val res = parser.parse(msg, "BanqueMisr") as SmsParseOutcome.Parsed
        assertEquals(200000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(850000L, res.balanceMinor)
    }

    @Test
    fun `04 QNB English ATM withdrawal`() {
        val msg = "Cash withdrawal of EGP 1500.00 from ATM Zamalek using card xx9912. Balance: EGP 6200.00"
        val res = parser.parse(msg, "QNB") as SmsParseOutcome.Parsed
        assertEquals(150000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals("9912", res.cardLast4)
    }

    @Test
    fun `05 InstaPay incoming transfer`() {
        val msg = "تم استلام تحويل وارد بمبلغ 4500.00 جنيه عبر InstaPay من Ahmed Ali"
        val res = parser.parse(msg, "InstaPay") as SmsParseOutcome.Parsed
        assertEquals(450000L, res.amountMinor)
        assertEquals(TransactionType.INCOME, res.type)
    }

    @Test
    fun `06 InstaPay outgoing transfer`() {
        val msg = "تم تحويل مبلغ 750 ج.م إلى Mohamed Hassan عبر انستاباي"
        val res = parser.parse(msg, "InstaPay") as SmsParseOutcome.Parsed
        assertEquals(75000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
    }

    @Test
    fun `07 Vodafone Cash payment`() {
        val msg = "تم دفع مبلغ 120.50 جنيه لـ Fawry بنجاح. رصيد محفظتك الحالي 380 جنيه"
        val res = parser.parse(msg, "VodafoneCash") as SmsParseOutcome.Parsed
        assertEquals(12050L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(38000L, res.balanceMinor)
    }

    @Test
    fun `08 HSBC USD purchase`() {
        val msg = "Purchase of USD 19.99 at NETFLIX.COM on card **3310. Available balance USD 800.00"
        val res = parser.parse(msg, "HSBC") as SmsParseOutcome.Parsed
        assertEquals(1999L, res.amountMinor)
        assertEquals("USD", res.currency)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals("3310", res.cardLast4)
    }

    @Test
    fun `09 Salary deposit Arabic`() {
        val msg = "تم إيداع راتب بمبلغ ١٥٠٠٠ جنيه في حسابك لدى البنك الأهلي"
        val res = parser.parse(msg, "NBE") as SmsParseOutcome.Parsed
        assertEquals(1500000L, res.amountMinor)
        assertEquals(TransactionType.INCOME, res.type)
    }

    @Test
    fun `10 AlexBank comma decimal format`() {
        val msg = "عملية شراء بمبلغ 245,50 جنيه لدى Spinneys من بطاقة 7788"
        val res = parser.parse(msg, "AlexBank") as SmsParseOutcome.Parsed
        assertEquals(24550L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals("7788", res.cardLast4)
    }

    @Test
    fun `11 ValU installment purchase`() {
        val msg = "تم خصم 890.00 EGP قسط شهري لدى ValU"
        val res = parser.parse(msg, "ValU") as SmsParseOutcome.Parsed
        assertEquals(89000L, res.amountMinor)
        assertEquals(TransactionType.EXPENSE, res.type)
    }

    @Test
    fun `12 English credited refund`() {
        val msg = "Your account was credited with SAR 250.00 refund from Amazon"
        val res = parser.parse(msg, "AAIB") as SmsParseOutcome.Parsed
        assertEquals(25000L, res.amountMinor)
        assertEquals("SAR", res.currency)
        assertEquals(TransactionType.INCOME, res.type)
    }

    @Test
    fun `13 OTP English must be ignored`() {
        val msg = "Your OTP verification code is 492811 for EGP 500.00 purchase. Do not share with anyone."
        val res = parser.parse(msg, "CIB")
        assertTrue(res is SmsParseOutcome.Ignored)
        assertEquals(IgnoreReason.OTP, (res as SmsParseOutcome.Ignored).reason)
    }

    @Test
    fun `14 OTP Arabic must be ignored`() {
        val msg = "رمز التحقق الخاص بك هو ٨٨٢١٤٣ لعملية بمبلغ ٣٠٠ جنيه. لا تشارك الكود مع أي شخص."
        val res = parser.parse(msg, "NBE")
        assertTrue(res is SmsParseOutcome.Ignored)
        assertEquals(IgnoreReason.OTP, (res as SmsParseOutcome.Ignored).reason)
    }

    @Test
    fun `15 Promotional message without transaction is ignored`() {
        val msg = "عرض خاص من البنك! احصل على كاش باك يصل إلى ١٠٪ عند الشراء ببطاقتك الائتمانية"
        val res = parser.parse(msg, "CIB")
        assertTrue(res is SmsParseOutcome.Ignored)
    }

    @Test
    fun `16 Low confidence message triggers needsReview flag`() {
        val msg = "تم خصم 90"
        val res = parser.parse(msg, "") as SmsParseOutcome.Parsed
        assertEquals(9000L, res.amountMinor)
        assertTrue(res.confidence < 0.7f)
        assertTrue(res.needsReview)
    }

    @Test
    fun `17 Identical smsHash within same minute prevents duplicates`() {
        val ts = 1_700_000_000_000L
        val body = "تم خصم 100 EGP لدى Uber"
        val r1 = parser.parse(body, "CIB", ts) as SmsParseOutcome.Parsed
        val r2 = parser.parse(body, "CIB", ts + 5_000L) as SmsParseOutcome.Parsed
        assertNotNull(r1.smsHash)
        assertEquals(r1.smsHash, r2.smsHash)
    }

    @Test
    fun `18 Etisalat Cash wallet notification payment`() {
        val notif = "اتصالات كاش: تم دفع مبلغ 175.00 جنيه إلى فوري بنجاح. الرصيد المتاح 420.50 جنيه"
        val res = parser.parse(notif, "EtisalatCash") as SmsParseOutcome.Parsed
        assertEquals(17500L, res.amountMinor)
        assertEquals("EGP", res.currency)
        assertEquals(TransactionType.EXPENSE, res.type)
        assertEquals(42050L, res.balanceMinor)
    }

    @Test
    fun `19 Orange Cash wallet notification incoming transfer`() {
        val notif = "أورنج كاش: تم استلام مبلغ 1200 جنيه من 00000000000. رصيدك الحالي 2500 جنيه"
        val res = parser.parse(notif, "OrangeCash") as SmsParseOutcome.Parsed
        assertEquals(120000L, res.amountMinor)
        assertEquals(TransactionType.INCOME, res.type)
        assertEquals(250000L, res.balanceMinor)
    }

    @Test
    fun `20 Banque Misr app notification English purchase`() {
        val notif = "BM Online: Card xx5509 purchase of EGP 640.00 at Talabat Egypt. Avail Bal: EGP 9,100.00"
        val res = parser.parse(notif, "BanqueMisr") as SmsParseOutcome.Parsed
        assertEquals(64000L, res.amountMinor)
        assertEquals("5509", res.cardLast4)
        assertEquals(910000L, res.balanceMinor)
        assertTrue(res.merchant.contains("Talabat", ignoreCase = true))
    }

    @Test
    fun `21 Non-financial app maintenance notification is ignored`() {
        val notif = "تحديث التطبيق: صيانة مجدولة لخدمات الإنترنت البنكي غدًا الساعة ٢ صباحًا"
        val res = parser.parse(notif, "CIB")
        assertTrue(res is SmsParseOutcome.Ignored)
    }
}
