package com.qirshak.app.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotTransactionsSplitterTest {

    private val threeMessages = """
        9:41
        CIB
        تم خصم 600.00 ج.م من بطاقتك المنتهية 1234
        لدى PETROL STATION بتاريخ 13/12/2026
        الرصيد المتاح 4,500.00 ج.م

        NBE
        شراء بمبلغ 250 جنيه من كارت ينتهي 5678
        لدى CARREFOUR

        Vodafone Cash
        تم تحويل 100 جنيه إلى 0101234567
    """.trimIndent()

    @Test
    fun splitsThreeMessagesAndNamesEachBank() {
        val blocks = ScreenshotTransactionsSplitter.split(threeMessages)
        assertEquals(3, blocks.size)
        assertEquals("CIB", blocks[0].bankName)
        assertEquals("البنك الأهلي المصري", blocks[1].bankName)
        assertEquals("Vodafone Cash", blocks[2].bankName)
        assertTrue(blocks[0].text.contains("600"))
        assertTrue(blocks[1].text.contains("250"))
        assertTrue(blocks[2].text.contains("100"))
    }

    @Test
    fun everySplitMessageIsStillAParseableTransaction() {
        val parser = SmsTransactionParser()
        val blocks = ScreenshotTransactionsSplitter.split(threeMessages)
        val parsed = blocks.map { parser.parse(it.text, it.bankName.orEmpty()) }
        assertTrue(parsed.all { it is SmsParseOutcome.Parsed })
        assertEquals(60000L, (parsed[0] as SmsParseOutcome.Parsed).amountMinor)
        assertEquals(25000L, (parsed[1] as SmsParseOutcome.Parsed).amountMinor)
    }

    @Test
    fun statusBarNoiseNeverBecomesAMessage() {
        val blocks = ScreenshotTransactionsSplitter.split(threeMessages)
        assertTrue(blocks.none { it.text.trim() == "9:41" })
    }

    @Test
    fun aRepeatedPreviewBubbleIsOnlyKeptOnce() {
        val text = """
            CIB
            تم خصم 120.00 ج.م من بطاقة 9999 لدى COFFEE
            CIB
            تم خصم 120.00 ج.م من بطاقة 9999 لدى COFFEE
        """.trimIndent()
        assertEquals(1, ScreenshotTransactionsSplitter.split(text).size)
    }

    @Test
    fun anOtpMessageStaysABlockAndTheParserIgnoresIt() {
        val text = """
            CIB
            رمز التحقق 123456 لا تشارك الرمز مع أي شخص
        """.trimIndent()
        val blocks = ScreenshotTransactionsSplitter.split(text)
        assertEquals(1, blocks.size)
        assertEquals(
            SmsParseOutcome.Ignored(IgnoreReason.OTP),
            SmsTransactionParser().parse(blocks[0].text, blocks[0].bankName.orEmpty()),
        )
    }

    @Test
    fun aMessageThatOpensWithAGreetingIsNotLost() {
        val text = """
            Dear customer,
            Your card was debited EGP 600.00 at PETROL STATION on 13/12
        """.trimIndent()
        val blocks = ScreenshotTransactionsSplitter.split(text)
        assertEquals(1, blocks.size)
        val parsed = SmsTransactionParser().parse(blocks[0].text, "")
        assertTrue(parsed is SmsParseOutcome.Parsed)
        assertEquals(60000L, (parsed as SmsParseOutcome.Parsed).amountMinor)
    }

    @Test
    fun fourMessagesInOneImageAllSurvive() {
        val text = """
            CIB
            تم خصم 100.00 ج.م من بطاقة 1111 لدى SHELL
            CIB
            تم خصم 200.00 ج.م من بطاقة 1111 لدى CARREFOUR
            NBE
            شراء بمبلغ 300 جنيه من كارت 2222 لدى AMAZON
            InstaPay
            تم تحويل 400 جنيه إلى 01000000000
        """.trimIndent()
        val blocks = ScreenshotTransactionsSplitter.split(text)
        assertEquals(4, blocks.size)
        val amounts = blocks.map { (SmsTransactionParser().parse(it.text, it.bankName.orEmpty()) as SmsParseOutcome.Parsed).amountMinor }
        assertEquals(listOf(10000L, 20000L, 30000L, 40000L), amounts)
    }

    @Test
    fun unreadableTextProducesNoBlocks() {
        assertTrue(ScreenshotTransactionsSplitter.split("   \n \n ").isEmpty())
        assertTrue(ScreenshotTransactionsSplitter.split("").isEmpty())
    }

    @Test
    fun aBlurryImageProducesNothingToSave() {
        val garbage = "12 #@! ~ ~~ CIB ... 4,5"
        val blocks = ScreenshotTransactionsSplitter.split(garbage)
        val parser = SmsTransactionParser()
        assertTrue(blocks.none { parser.parse(it.text, it.bankName.orEmpty()) is SmsParseOutcome.Parsed })
    }

    @Test
    fun aMessageFromAnUnknownBankStillParses() {
        val text = "تم خصم 75.50 ج.م من بطاقة 3333 لدى PHARMACY"
        val blocks = ScreenshotTransactionsSplitter.split(text)
        assertEquals(1, blocks.size)
        assertEquals(null, blocks[0].bankName)
        val parsed = SmsTransactionParser().parse(blocks[0].text, "")
        assertEquals(7550L, (parsed as SmsParseOutcome.Parsed).amountMinor)
    }

    @Test
    fun aPromotionalMessageIsNotATransaction() {
        val text = "CIB: عرض خاص كاش باك يصل إلى 20% عند الشراء من متاجرنا"
        val blocks = ScreenshotTransactionsSplitter.split(text)
        val outcome = SmsTransactionParser().parse(blocks.first().text, blocks.first().bankName.orEmpty())
        assertTrue(outcome is SmsParseOutcome.Ignored)
    }

    @Test
    fun recognisesBanksFromSenders() {
        assertEquals("CIB", BankDirectory.fromSender("CIB"))
        assertEquals("InstaPay", BankDirectory.fromSender("InstaPay"))
        assertEquals("بنك مصر", BankDirectory.fromText("بنك مصر: تم خصم 50 جنيه"))
        assertEquals(null, BankDirectory.fromSender("UNLISTED_BANK_SENDER"))
    }
}
