package com.qirshak.app.domain.debt

import com.qirshak.app.data.local.entity.DebtEntity
import com.qirshak.app.data.local.entity.DebtPaymentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtCalculatorTest {

    @Test
    fun `partial and full payment summaries compute remaining and progress accurately`() {
        val debt = DebtEntity(
            id = 1L,
            personName = "أحمد",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 100_000L, // 1000 EGP
            currency = "EGP",
        )
        val partial = DebtCalculator.summarizeDebt(
            debt,
            listOf(
                DebtPaymentEntity(id = 1L, debtId = 1L, amount = 40_000L, date = 1000L),
            ),
        )
        assertEquals(40_000L, partial.paidMinor)
        assertEquals(60_000L, partial.remainingMinor)
        assertFalse(partial.isOverpaid)
        assertEquals(0.4f, partial.progressRatio, 0.001f)

        val full = DebtCalculator.summarizeDebt(
            debt.copy(status = DebtStatus.SETTLED.name),
            listOf(
                DebtPaymentEntity(id = 1L, debtId = 1L, amount = 40_000L, date = 1000L),
                DebtPaymentEntity(id = 2L, debtId = 1L, amount = 60_000L, date = 2000L),
            ),
        )
        assertEquals(100_000L, full.paidMinor)
        assertEquals(0L, full.remainingMinor)
        assertFalse(full.isOverpaid)
        assertEquals(1.0f, full.progressRatio, 0.001f)
    }

    @Test
    fun `overpayment sets warning flag and caps remaining at zero`() {
        val debt = DebtEntity(
            id = 2L,
            personName = "محمود",
            direction = DebtDirection.I_OWE_THEM.name,
            amount = 50_000L, // 500 EGP
        )
        val summary = DebtCalculator.summarizeDebt(
            debt,
            listOf(
                DebtPaymentEntity(id = 10L, debtId = 2L, amount = 65_000L, date = 1000L),
            ),
        )
        assertTrue(summary.isOverpaid)
        assertEquals(15_000L, summary.overpaidMinor)
        assertEquals(0L, summary.remainingMinor)
        assertEquals(1.0f, summary.progressRatio, 0.001f)
    }

    @Test
    fun `ledger summary converts currencies and excludes settled debts`() {
        val d1 = DebtEntity(
            id = 1L,
            personName = "كريم",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 100_000L, // 1000 EGP
            currency = "EGP",
            status = DebtStatus.OPEN.name,
        )
        val d2 = DebtEntity(
            id = 2L,
            personName = "سارة",
            direction = DebtDirection.I_OWE_THEM.name,
            amount = 1_000L, // 10 USD -> 500 EGP at rate 50.0
            currency = "USD",
            status = DebtStatus.OPEN.name,
        )
        val d3 = DebtEntity(
            id = 3L,
            personName = "خالص",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 90_000L,
            currency = "EGP",
            status = DebtStatus.SETTLED.name,
        )
        val payments = listOf(
            DebtPaymentEntity(id = 1L, debtId = 1L, amount = 25_000L, date = 1000L), // 750 EGP remaining
        )
        val totals = DebtCalculator.summarizeLedger(
            debts = listOf(d1, d2, d3),
            allPayments = payments,
            rates = mapOf("EGP" to 1.0, "USD" to 50.0),
        )
        assertEquals(75_000L, totals.theyOweMeOpenEgpMinor)
        assertEquals(50_000L, totals.iOweThemOpenEgpMinor)
        assertEquals(25_000L, totals.netBalanceEgpMinor)
        assertEquals(1, totals.theyOweMeOpenCount)
        assertEquals(1, totals.iOweThemOpenCount)
    }

    @Test
    fun `reminder templates format Egyptian message and WhatsApp URL encodes properly`() {
        val debt = DebtEntity(
            id = 5L,
            personName = "كريم",
            phone = "٠٠٠٠٠٠٠٠٠٠٠",
            direction = DebtDirection.THEY_OWE_ME.name,
            amount = 50_000L, // 500 EGP
            note = "عزومة الغدا",
        )
        val summary = DebtCalculator.summarizeDebt(
            debt,
            listOf(DebtPaymentEntity(id = 1L, debtId = 5L, amount = 20_000L, date = 1000L)),
        )
        val msg = DebtCalculator.buildReminderMessage(summary, useArabicDigits = false)
        assertTrue(msg.contains("كريم"))
        assertTrue(msg.contains("300"))
        assertTrue(msg.contains("عزومة الغدا"))

        val waUrl = DebtCalculator.buildWhatsAppUrl(debt.phone, msg)
        assertNotNull(waUrl)
        assertTrue(waUrl!!.startsWith("https://wa.me/200000000000?text="))
        assertFalse(waUrl.contains("+"))

        assertNull(DebtCalculator.buildWhatsAppUrl("123", msg))
    }
}
