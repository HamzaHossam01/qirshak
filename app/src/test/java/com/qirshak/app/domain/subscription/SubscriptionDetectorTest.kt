package com.qirshak.app.domain.subscription

import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SubscriptionDetectorTest {

    private val zoneId = ZoneId.of("UTC")
    private val refDate = LocalDate.of(2026, 6, 1)

    private fun createTx(
        id: Long,
        merchant: String,
        amount: Long,
        date: LocalDate,
        type: TransactionType = TransactionType.EXPENSE,
    ): TransactionEntity {
        val millis = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return TransactionEntity(
            id = id,
            amount = amount,
            currency = "EGP",
            type = type,
            categoryId = 1L,
            accountId = 1L,
            merchant = merchant,
            timestamp = millis,
            source = TransactionSource.MANUAL,
        )
    }

    @Test
    fun threeMonthlyTransactions_sameAmount_detectedAsMonthly() {
        val txs = listOf(
            createTx(1, "Netflix", 25000L, LocalDate.of(2026, 3, 1)),
            createTx(2, "Netflix", 25000L, LocalDate.of(2026, 4, 1)),
            createTx(3, "Netflix", 25000L, LocalDate.of(2026, 5, 1)),
        )

        val detected = SubscriptionDetector.detect(txs, zoneId = zoneId, referenceDate = refDate)

        assertEquals(1, detected.size)
        val sub = detected.first()
        assertEquals(SubscriptionCadence.MONTHLY, sub.cadence)
        assertEquals(25000L, sub.amountMinor)
        assertTrue(sub.confidence >= 0.7)
    }

    @Test
    fun differentAmounts_exceedingTwentyPercent_notDetected() {
        val txs = listOf(
            createTx(1, "Supermarket", 10000L, LocalDate.of(2026, 3, 1)),
            createTx(2, "Supermarket", 20000L, LocalDate.of(2026, 4, 1)), // 100% diff
            createTx(3, "Supermarket", 30000L, LocalDate.of(2026, 5, 1)),
        )

        val detected = SubscriptionDetector.detect(txs, zoneId = zoneId, referenceDate = refDate)

        assertTrue(detected.isEmpty())
    }

    @Test
    fun weeklyTransactions_detectedAsWeekly() {
        val txs = listOf(
            createTx(1, "Gym Weekly", 15000L, LocalDate.of(2026, 5, 1)),
            createTx(2, "Gym Weekly", 15000L, LocalDate.of(2026, 5, 8)),
            createTx(3, "Gym Weekly", 15000L, LocalDate.of(2026, 5, 15)),
            createTx(4, "Gym Weekly", 15000L, LocalDate.of(2026, 5, 22)),
        )

        val detected = SubscriptionDetector.detect(txs, zoneId = zoneId, referenceDate = refDate)

        assertEquals(1, detected.size)
        assertEquals(SubscriptionCadence.WEEKLY, detected.first().cadence)
    }

    @Test
    fun quarterlyTransactions_detectedAsQuarterly() {
        val txs = listOf(
            createTx(1, "Cloud Server", 90000L, LocalDate.of(2025, 9, 1)),
            createTx(2, "Cloud Server", 90000L, LocalDate.of(2025, 12, 1)),
            createTx(3, "Cloud Server", 90000L, LocalDate.of(2026, 3, 1)),
        )

        val detected = SubscriptionDetector.detect(txs, zoneId = zoneId, referenceDate = refDate)

        assertEquals(1, detected.size)
        assertEquals(SubscriptionCadence.QUARTERLY, detected.first().cadence)
    }

    @Test
    fun merchantNormalization_stripsNumbersAndSymbols() {
        val raw1 = "Netflix #12345"
        val raw2 = "NETFLIX *9876"
        val norm1 = SubscriptionDetector.normalizeMerchant(raw1)
        val norm2 = SubscriptionDetector.normalizeMerchant(raw2)

        assertEquals(norm1, norm2)
        assertEquals("netflix", norm1)
    }

    @Test
    fun irregularInterval_appliesConfidencePenalty() {
        val regularTxs = listOf(
            createTx(1, "Service A", 10000L, LocalDate.of(2026, 2, 1)),
            createTx(2, "Service A", 10000L, LocalDate.of(2026, 3, 3)),
            createTx(3, "Service A", 10000L, LocalDate.of(2026, 4, 2)),
            createTx(4, "Service A", 10000L, LocalDate.of(2026, 5, 2)),
        )

        val irregularTxs = listOf(
            createTx(1, "Service B", 10000L, LocalDate.of(2026, 1, 15)),
            createTx(2, "Service B", 10000L, LocalDate.of(2026, 2, 12)), // 28 days
            createTx(3, "Service B", 10000L, LocalDate.of(2026, 3, 18)), // 34 days
            createTx(4, "Service B", 10000L, LocalDate.of(2026, 4, 18)), // 31 days
        )

        val regularDetected = SubscriptionDetector.detect(regularTxs, zoneId = zoneId, referenceDate = refDate)
        val irregularDetected = SubscriptionDetector.detect(irregularTxs, zoneId = zoneId, referenceDate = refDate)

        assertEquals(1, regularDetected.size)
        assertEquals(1, irregularDetected.size)
        assertTrue(regularDetected.first().confidence > irregularDetected.first().confidence)
    }

    @Test
    fun excludedKeywords_areIgnored() {
        val atmTxs = listOf(
            createTx(1, "سحب ATM بنك مصر", 50000L, LocalDate.of(2026, 3, 1)),
            createTx(2, "سحب ATM بنك مصر", 50000L, LocalDate.of(2026, 4, 1)),
            createTx(3, "سحب ATM بنك مصر", 50000L, LocalDate.of(2026, 5, 1)),
        )

        val salaryTxs = listOf(
            createTx(1, "راتب شهري", 2000000L, LocalDate.of(2026, 3, 1), type = TransactionType.INCOME),
            createTx(2, "راتب شهري", 2000000L, LocalDate.of(2026, 4, 1), type = TransactionType.INCOME),
        )

        val detectedAtm = SubscriptionDetector.detect(atmTxs, zoneId = zoneId, referenceDate = refDate)
        val detectedSalary = SubscriptionDetector.detect(salaryTxs, zoneId = zoneId, referenceDate = refDate)

        assertTrue(detectedAtm.isEmpty())
        assertTrue(detectedSalary.isEmpty())
    }
}
