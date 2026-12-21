package com.qirshak.app.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rule that decides whether a bank notification is the same one already filed or a second,
 * real purchase. Two purchases at the same shop, for the same price, in the same quarter of an
 * hour must stay two; a notification the bank posted again must stay one.
 */
class NotificationRepeatDetectorTest {

    private fun filed(
        text: String,
        merchant: String = "Talabat",
        amountMinor: Long = 18_000L,
        accountId: Long = 1L,
        type: String = "EXPENSE",
    ) = NotificationRepeatDetector.Notification(accountId, amountMinor, type, merchant, text)

    @Test
    fun `two purchases with different references are two purchases`() {
        val first = filed("CIB - تم خصم 180 جنيه لدى Talabat، رقم العملية 445566778")
        val second = filed("CIB - تم خصم 180 جنيه لدى Talabat، رقم العملية 445566779")
        assertFalse(NotificationRepeatDetector.isSameNotification(first, second))
    }

    @Test
    fun `the same notification posted again is one transaction`() {
        val text = "CIB - تم خصم 180 جنيه لدى Talabat"
        assertTrue(NotificationRepeatDetector.isSameNotification(filed(text), filed(text)))
    }

    @Test
    fun `an update that only adds the balance is the same notification`() {
        val first = filed("CIB - تم خصم 180 جنيه لدى Talabat")
        val updated = filed("CIB - تم خصم 180 جنيه لدى Talabat. الرصيد المتاح 4820 جنيه")
        assertTrue(NotificationRepeatDetector.isSameNotification(first, updated))
        assertTrue(NotificationRepeatDetector.isSameNotification(updated, first))
    }

    @Test
    fun `two purchases minutes apart carry different times and stay two`() {
        val first = filed("CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:10")
        val second = filed("CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:25")
        assertFalse(NotificationRepeatDetector.isSameNotification(first, second))
    }

    @Test
    fun `the same reference with a new time is still one purchase`() {
        val first = filed("CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:10 رقم العملية 99887766")
        val reposted = filed("CIB - تم خصم 180 جنيه لدى Talabat الساعة 14:25 رقم العملية 99887766")
        assertTrue(NotificationRepeatDetector.isSameNotification(first, reposted))
    }

    @Test
    fun `a reference on one side only falls back to the text`() {
        val plain = filed("CIB - تم خصم 180 جنيه لدى Talabat")
        val withReference = filed("CIB - تم خصم 180 جنيه لدى Talabat، رقم العملية 445566778")
        assertTrue(NotificationRepeatDetector.isSameNotification(plain, withReference))
    }

    @Test
    fun `another branch of the same shop is another purchase`() {
        val branch = filed("CIB - تم خصم 180 جنيه لدى Talabat فرع سموحة", merchant = "Talabat فرع سموحة")
        val plain = filed("CIB - تم خصم 180 جنيه لدى Talabat")
        assertFalse(NotificationRepeatDetector.isSameNotification(plain, branch))
    }

    @Test
    fun `the same amount on two cards is two purchases`() {
        val first = filed("CIB - تم خصم 180 جنيه لدى Talabat", accountId = 1L)
        val second = filed("CIB - تم خصم 180 جنيه لدى Talabat", accountId = 3L)
        assertFalse(NotificationRepeatDetector.isSameNotification(first, second))
    }

    @Test
    fun `arabic digits and latin digits are the same text`() {
        val arabic = filed("CIB - تم خصم ١٨٠ جنيه لدى Talabat")
        val latin = filed("CIB - تم خصم 180 جنيه لدى Talabat")
        assertTrue(NotificationRepeatDetector.isSameNotification(arabic, latin))
    }

    @Test
    fun `a reference is read in the wording banks use`() {
        assertEquals(listOf("445566778"), NotificationRepeatDetector.references("تم خصم 180 جنيه رقم العملية 445566778"))
        assertEquals(listOf("5556667"), NotificationRepeatDetector.references("تم خصم 180 جنيه رقم العمليه 5556667"))
        assertEquals(listOf("4455667"), NotificationRepeatDetector.references("Purchase of EGP 180 Ref No. 4455667"))
        assertEquals(listOf("99887"), NotificationRepeatDetector.references("ref:99887"))
        assertEquals(listOf("a12345"), NotificationRepeatDetector.references("Txn #A12345"))
        assertEquals(listOf("777888999"), NotificationRepeatDetector.references("Reference number 777888999"))
    }

    @Test
    fun `a short number after a reference word is the amount, not a reference`() {
        assertTrue(NotificationRepeatDetector.references("تم خصم 180 جنيه رقم العملية 180").isEmpty())
        assertTrue(NotificationRepeatDetector.references("تم خصم 180 جنيه لدى Talabat").isEmpty())
    }

    @Test
    fun `the same reference written in two wordings is one reference`() {
        val arabic = filed("تم خصم 180 جنيه رقم العملية 445566778")
        val english = filed("Debited EGP 180 Reference No. 445566778")
        assertTrue(NotificationRepeatDetector.isSameNotification(arabic, english))
    }
}
