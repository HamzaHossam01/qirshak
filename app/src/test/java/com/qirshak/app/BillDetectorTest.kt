package com.qirshak.app

import com.qirshak.app.domain.bill.BankId
import com.qirshak.app.domain.bill.BillDetector
import com.qirshak.app.domain.bill.BillResult
import com.qirshak.app.domain.bill.Confidence
import com.qirshak.app.domain.bill.SmsIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BillDetectorTest {

    private val day = LocalDate.of(2026, 12, 11)

    private fun check(body: String, sender: String? = null): BillResult =
        BillDetector.classify(SmsIn(body, sender, day))

    // 1 — Banque Misr, published statement text
    @Test
    fun banqueMisrEnglishStatementIsCertain() {
        val r = check(
            "Dear customer, your card ****4321 statement is issued with total EGP 8500 , " +
                "minimum due is EGP 425.00 , due before 26/09/2025 For more info, " +
                "https://bnkmsr.com/online or call 12345",
            "BANQUEMISR",
        )
        assertEquals(Confidence.CERTAIN, r.confidence)
        assertEquals(8500.0, r.totalDue?.amount!!, 0.001)
        assertEquals(425.0, r.minimumDue?.amount!!, 0.001)
        assertEquals(LocalDate.of(2025, 9, 26), r.dueDate)
        assertEquals(BankId.BANQUE_MISR, r.bank)
        assertEquals("4321", r.cardLast4)
    }

    // 2 — Arabic statement without a year
    @Test
    fun arabicStatementWithoutYearIsLikelyAndYearInferred() {
        val r = check("تم إصدار كشف الحساب لبطاقة ائتمان 5407 بقيمة 1113.66 جم الحد الأدنى للسداد 55.66 جم قبل 08-27")
        assertEquals(Confidence.LIKELY, r.confidence)
        assertEquals(1113.66, r.totalDue?.amount!!, 0.001)
        assertEquals(55.66, r.minimumDue?.amount!!, 0.001)
        assertEquals(LocalDate.of(2027, 8, 27), r.dueDate)
        assertTrue(r.yearInferred)
    }

    // 3 — English bill with real abbreviations
    @Test
    fun englishBillWithAbbreviations() {
        val r = check(
            "Dear Client، Please note that ur MC TITANIUM bill for Sep is EGP 23,317.58 " +
                "Ur min. payment is EGP 3,813.17 and your due date is 30/09/2023",
        )
        assertEquals(Confidence.LIKELY, r.confidence)
        assertEquals(23317.58, r.totalDue?.amount!!, 0.001)
        assertEquals(3813.17, r.minimumDue?.amount!!, 0.001)
        assertEquals(LocalDate.of(2023, 9, 30), r.dueDate)
    }

    // 4, 5, 8 — purchase alerts
    @Test
    fun purchaseAlertsAreExcluded() {
        assertEquals(
            "PURCHASE",
            check("Your credit card ending with#8016 was charged for EGP 118.00 at SAOOD MARKET on 24/11/25 at 18:27").excludedBy,
        )
        assertEquals(
            "PURCHASE",
            check("Your Credit Card ****1234 had a Successful transaction of EGP 250 @CARREFOUR MAADI, your available bal.EGP 9100.50. For lost/stolen card call 19700.").excludedBy,
        )
        assertEquals(
            "PURCHASE",
            check("تم خصم 150.00EGP من بطاقة الخصم المباشر رقم 1234 By Mobile payment عند Talabat يوم 12/10 الساعه 18:30 المتاح 5000.00").excludedBy,
        )
    }

    // 6, 7, 9 — OTP, payment confirmation, statement password
    @Test
    fun otpPasswordAndPaymentConfirmationsAreExcluded() {
        assertEquals(
            "OTP",
            check("عميلنا العزيز، برجاء عدم الافصاح عن الكود OTP: 12345 الصالح لمره واحدة لإتمام معاملة الدفع بمبلغ EGP 5.20 من ONLINE SHOP بطاقة رقم xxxx-xxxx-xxxx-1234").excludedBy,
        )
        assertEquals(
            "PASSWORD",
            check("كلمة المرور الخاصة بكشف حساب البطاقة الائتمانية: Ab12#xq").excludedBy,
        )
        assertEquals(
            "PAYMENT_OK",
            check("شكرا لاستخدامكم بطاقة بنك مصر الائتمانية ****4321 تم ايداع 5000 EGP فى BM-Online يوم 21/03/2025 متاح الان EGP 29150.50").excludedBy,
        )
    }

    // 10 — phishing
    @Test
    fun phishingIsExcludedAndFlagged() {
        val r = check("عزيزي العميل تم ايقاف بطاقتك الائتمانية بسبب عدم تحديث بياناتك، حدث بياناتك من http://bit.ly/xxxx")
        assertEquals("PHISHING", r.excludedBy)
        assertTrue(r.securityFlag)
    }

    // 11 — bank that does not send bills
    @Test
    fun bankThatDoesNotSendBillsNeedsConfirmation() {
        val r = check("HSBC: your credit card statement total due EGP 5,000 due 25/12", "HSBC")
        assertEquals(Confidence.NEEDS_CONFIRMATION, r.confidence)
        assertEquals(BankId.HSBC_EG, r.bank)
    }

    // 12 — Arabic-Indic digits
    @Test
    fun arabicIndicDigitsAreNormalized() {
        val r = check("المبلغ المستحق ٢٥٠٠ جنيه قبل ٢٥/١٢/٢٠٢٦")
        assertEquals(2500.0, r.totalDue?.amount!!, 0.001)
        assertEquals(LocalDate.of(2026, 12, 25), r.dueDate)
    }

    // 13 — two amounts with no anchors
    @Test
    fun twoAmountsWithoutAnchorsNeedConfirmation() {
        assertEquals(Confidence.NEEDS_CONFIRMATION, check("بطاقتك الائتمانية 4500 و 500 قبل 25/12").confidence)
    }

    // 14 — Franco / Arabizi
    @Test
    fun francoArabicIsUnderstood() {
        val r = check("el mosta7ak 3ala el beta2a el e2tesadya 3500 EGP, el 7d el adna 175 EGP, el sdad 25/12")
        assertEquals(Confidence.LIKELY, r.confidence)
        assertEquals(3500.0, r.totalDue?.amount!!, 0.001)
        assertEquals(175.0, r.minimumDue?.amount!!, 0.001)
    }

    // 15 — minimum due only (EBank pattern)
    @Test
    fun minimumDueOnlyIsEnoughForABill() {
        val r = check("عزيزي العميل، الحد الأدنى للسداد 425 جنيه قبل 26/09/2026 لبطاقتك الائتمانية")
        assertEquals(Confidence.LIKELY, r.confidence)
        assertNull(r.totalDue)
        assertEquals(425.0, r.minimumDue?.amount!!, 0.001)
    }

    // 16 — short message, card digits are not an amount
    @Test
    fun cardDigitsAreNotAnAmount() {
        val r = check("CIB CC 4521 due 1,250 EGP by 25/12", "CIB")
        assertEquals(Confidence.LIKELY, r.confidence)
        assertEquals(1250.0, r.totalDue?.amount!!, 0.001)
        assertEquals("4521", r.cardLast4)
    }

    // 17 — anchored total and minimum
    @Test
    fun anchoredTotalAndMinimumAreSeparated() {
        val r = check("بطاقتك الائتمانية: إجمالي 4500، الحد الأدنى 500، قبل 25/12")
        assertEquals(4500.0, r.totalDue?.amount!!, 0.001)
        assertEquals(500.0, r.minimumDue?.amount!!, 0.001)
    }

    // 18 — mixed English and Arabic
    @Test
    fun mixedEnglishAndArabic() {
        val r = check("Your card ****4321 statement: total EGP 8500، الحد الأدنى 425، due 26/09/2025")
        assertEquals(8500.0, r.totalDue?.amount!!, 0.001)
        assertEquals(425.0, r.minimumDue?.amount!!, 0.001)
        assertEquals(LocalDate.of(2025, 9, 26), r.dueDate)
    }

    // --- extra exclusion coverage beyond the 18 vectors ---

    @Test
    fun declinedTransactionsAreExcluded() {
        assertEquals("DECLINED", check("تم رفض عملية شراء بمبلغ EGP 200 على بطاقتك الائتمانية").excludedBy)
        assertEquals("DECLINED", check("Your transaction of EGP 300 was declined, insufficient funds").excludedBy)
    }

    @Test
    fun transfersAreExcluded() {
        assertEquals("TRANSFER", check("تم تحويل مبلغ 1500 جنيه من بطاقتك الائتمانية").excludedBy)
        assertEquals("TRANSFER", check("InstaPay: transfer of EGP 250 received").excludedBy)
    }

    @Test
    fun balanceAlertsAreExcludedUnlessTheyMentionAStatement() {
        assertEquals("BALANCE", check("الرصيد المتاح 12,000 جنيه في بطاقتك الائتمانية").excludedBy)
        val statement = check("كشف الحساب صدر، الرصيد المتاح 12,000 جنيه والحد الأدنى 500 قبل 25/12")
        assertNull(statement.excludedBy)
    }

    @Test
    fun marketingInstallmentOffersAreExcluded() {
        assertEquals("MARKETING", check("عرض خاص: قسّط مشترياتك على 12 شهر بدون فوايد على بطاقتك الائتمانية").excludedBy)
    }

    @Test
    fun loanInstallmentIsNotACreditCardBill() {
        // A loan installment is not a credit-card bill: it is excluded, not queued for confirmation.
        val r = check("المبلغ المستحق لسداد قسط التمويل الشهري 1,200 جنيه قبل 25/12")
        assertEquals("MARKETING", r.excludedBy)
    }

    @Test
    fun amountAndDateWithoutBillWordsNeedsConfirmation() {
        assertEquals(Confidence.NEEDS_CONFIRMATION, check("عليك 2500 جنيه قبل 25/12").confidence)
    }

    @Test
    fun relativeDueDateIsResolved() {
        val r = check("بطاقتك الائتمانية: إجمالي 4500، الحد الأدنى 500، السداد خلال 5 أيام")
        assertEquals(day.plusDays(5), r.dueDate)
    }
}
