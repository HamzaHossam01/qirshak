package com.qirshak.app.domain.summary

import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class WeeklySummaryGeneratorTest {

    private val zone = ZoneId.of("Africa/Cairo")
    private val categories = DefaultSeedData.defaultCategories

    private fun txAt(
        date: LocalDate,
        amountMinor: Long,
        categoryId: Long = 1L,
        merchant: String = "كازيون",
        type: TransactionType = TransactionType.EXPENSE,
        currency: String = "EGP",
    ): TransactionEntity = TransactionEntity(
        amount = amountMinor,
        currency = currency,
        type = type,
        categoryId = categoryId,
        merchant = merchant,
        timestamp = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        source = TransactionSource.MANUAL,
        accountId = 1L,
    )

    @Test
    fun `higher spend week produces HIGHER delta, top category, top merchant, and peak day`() {
        val ref = LocalDate.of(2026, 5, 13) // Wednesday -> week start Friday May 8
        val txs = listOf(
            // Previous week (May 1 - May 7): 1000 EGP
            txAt(LocalDate.of(2026, 5, 2), 100_000L, 1L, "مطعم"),
            // Current week (May 8 - May 14): 1500 EGP -> +50%
            txAt(LocalDate.of(2026, 5, 8), 80_000L, 1L, "كارفور"),
            txAt(LocalDate.of(2026, 5, 10), 40_000L, 1L, "كارفور"),
            txAt(LocalDate.of(2026, 5, 11), 30_000L, 3L, "أوبر"),
        )

        val result = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            rates = mapOf("EGP" to 1.0),
            useArabicDigits = false,
            zoneId = zone,
        )

        assertEquals(150_000L, result.totalExpenseMinor)
        assertEquals(100_000L, result.previousWeekExpenseMinor)
        assertEquals(SummaryDeltaDirection.HIGHER, result.deltaDirection)
        assertEquals(50, result.deltaPercent)
        assertEquals("أكل ومطاعم", result.topCategoryName)
        assertEquals("كارفور", result.topMerchantName)
        assertEquals(2, result.topMerchantCount)
        assertEquals("الجمعة", result.peakDayName)
        assertTrue(result.narrative.contains("50٪"))
        assertTrue(result.narrative.contains("كارفور"))
    }

    @Test
    fun `lower spend week produces LOWER delta`() {
        val ref = LocalDate.of(2026, 5, 13)
        val txs = listOf(
            txAt(LocalDate.of(2026, 5, 2), 200_000L, 1L, "سوبرماركت"),
            txAt(LocalDate.of(2026, 5, 9), 100_000L, 1L, "سوبرماركت"),
        )

        val result = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            useArabicDigits = true,
            zoneId = zone,
        )

        assertEquals(SummaryDeltaDirection.LOWER, result.deltaDirection)
        assertEquals(50, result.deltaPercent)
        assertTrue(result.comparisonText.contains("أقل"))
    }

    @Test
    fun `equal spend week produces EQUAL delta`() {
        val ref = LocalDate.of(2026, 5, 13)
        val txs = listOf(
            txAt(LocalDate.of(2026, 5, 2), 100_000L, 1L, "مترو"),
            txAt(LocalDate.of(2026, 5, 9), 102_000L, 1L, "مترو"),
        )

        val result = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            useArabicDigits = true,
            zoneId = zone,
        )

        assertEquals(SummaryDeltaDirection.EQUAL, result.deltaDirection)
    }

    @Test
    fun `zero previous week spend mentions no prior spend to compare`() {
        val ref = LocalDate.of(2026, 5, 13)
        val txs = listOf(
            txAt(LocalDate.of(2026, 5, 9), 75_000L, 1L, "صيدلية"),
        )

        val result = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            useArabicDigits = true,
            zoneId = zone,
        )

        assertNull(result.deltaPercent)
        assertEquals(SummaryDeltaDirection.NO_PREVIOUS_DATA, result.deltaDirection)
        assertTrue(result.comparisonText.contains("مفيش صرف الأسبوع اللي فات عشان نقارن"))
    }

    @Test
    fun `empty week returns zero spend message`() {
        val ref = LocalDate.of(2026, 5, 13)
        val result = WeeklySummaryGenerator.generate(
            transactions = emptyList(),
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            useArabicDigits = true,
            zoneId = zone,
        )

        assertTrue(result.isEmptyWeek)
        assertFalse(result.isIncomeOnly)
        assertEquals("الأسبوع ده ما صرفتش ولا مليم.", result.narrative)
    }

    @Test
    fun `income only week sets isIncomeOnly and formats income`() {
        val ref = LocalDate.of(2026, 5, 13)
        val txs = listOf(
            txAt(LocalDate.of(2026, 5, 10), 500_000L, 17L, "راتب", TransactionType.INCOME),
        )

        val result = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.FRIDAY,
            referenceDate = ref,
            useArabicDigits = true,
            zoneId = zone,
        )

        assertFalse(result.isEmptyWeek)
        assertTrue(result.isIncomeOnly)
        assertEquals(500_000L, result.totalIncomeMinor)
        assertEquals(0L, result.totalExpenseMinor)
        assertTrue(result.narrative.contains("دخل"))
    }

    @Test
    fun `template selection is deterministic across calls and converts foreign currency`() {
        val ref = LocalDate.of(2026, 5, 13)
        val txs = listOf(
            txAt(LocalDate.of(2026, 5, 2), 100_000L, 1L, "محل"),
            txAt(LocalDate.of(2026, 5, 9), 5_000L, 1L, "خدمة", currency = "USD"), // 50 USD * 50 = 2500 EGP
        )
        val rates = mapOf("EGP" to 1.0, "USD" to 50.0)

        val first = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.SATURDAY,
            referenceDate = ref,
            rates = rates,
            useArabicDigits = false,
            zoneId = zone,
        )
        val second = WeeklySummaryGenerator.generate(
            transactions = txs,
            categories = categories,
            weekStartDay = DayOfWeek.SATURDAY,
            referenceDate = ref,
            rates = rates,
            useArabicDigits = false,
            zoneId = zone,
        )

        assertEquals(250_000L, first.totalExpenseMinor)
        assertEquals(first.narrative, second.narrative)
        assertEquals(DayOfWeek.SATURDAY, first.weekStartDate.dayOfWeek)
    }
}
