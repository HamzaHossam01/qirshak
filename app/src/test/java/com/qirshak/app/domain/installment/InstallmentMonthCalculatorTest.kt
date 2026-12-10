package com.qirshak.app.domain.installment

import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class InstallmentMonthCalculatorTest {

    private val zoneId = ZoneId.of("UTC")

    private fun dateMillis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()

    private fun inst(
        id: Long,
        title: String,
        monthlyMinor: Long,
        startYear: Int,
        startMonth: Int,
        startDay: Int,
        dueDay: Int,
        monthsCount: Int,
        paidCount: Int = 0,
    ): InstallmentEntity = InstallmentEntity(
        id = id,
        title = title,
        totalAmount = monthlyMinor * monthsCount,
        monthlyAmount = monthlyMinor,
        startDate = dateMillis(startYear, startMonth, startDay),
        dayOfMonth = dueDay,
        monthsCount = monthsCount,
        paidCount = paidCount,
        categoryId = 13L,
    )

    @Test
    fun emptyInstallments_returnsAllZerosAndEmptyList() {
        val result = InstallmentMonthCalculator.calculate(
            installments = emptyList(),
            payments = emptyList(),
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 15),
            zoneId = zoneId,
        )

        assertEquals(0L, result.totalDueThisMonthMinor)
        assertEquals(0L, result.paidThisMonthMinor)
        assertEquals(0L, result.remainingThisMonthMinor)
        assertEquals(0L, result.overduePastMonthsMinor)
        assertEquals(0L, result.totalRemainingLifetimeBalanceMinor)
        assertEquals(0, result.activeInstallmentsCount)
        assertTrue(result.items.isEmpty())
    }

    @Test
    fun mixedStatuses_sortedOverdueThenUpcomingThenPaid_andTotalsMatch() {
        val instOverdue = inst(1L, "لابتوب", 100000L, 2026, 5, 5, dueDay = 5, monthsCount = 6, paidCount = 1)
        val instUpcoming = inst(2L, "موبايل", 50000L, 2026, 6, 20, dueDay = 20, monthsCount = 12, paidCount = 0)
        val instPaid = inst(3L, "شاشة", 30000L, 2026, 4, 10, dueDay = 10, monthsCount = 5, paidCount = 3)

        val payments = listOf(
            // May paid for laptop, June unpaid (overdue on June 15)
            InstallmentPaymentEntity(1L, 1L, dateMillis(2026, 5, 5), paidDate = dateMillis(2026, 5, 5)),
            InstallmentPaymentEntity(2L, 1L, dateMillis(2026, 6, 5), paidDate = null),
            // Phone June unpaid (upcoming on June 15)
            InstallmentPaymentEntity(3L, 2L, dateMillis(2026, 6, 20), paidDate = null),
            // Screen April, May, June all paid
            InstallmentPaymentEntity(4L, 3L, dateMillis(2026, 4, 10), paidDate = dateMillis(2026, 4, 10)),
            InstallmentPaymentEntity(5L, 3L, dateMillis(2026, 5, 10), paidDate = dateMillis(2026, 5, 10)),
            InstallmentPaymentEntity(6L, 3L, dateMillis(2026, 6, 10), paidDate = dateMillis(2026, 6, 10)),
        )

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(instPaid, instUpcoming, instOverdue),
            payments = payments,
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 15),
            zoneId = zoneId,
        )

        assertEquals(3, result.activeInstallmentsCount)
        assertEquals(180000L, result.totalDueThisMonthMinor)
        assertEquals(30000L, result.paidThisMonthMinor)
        assertEquals(150000L, result.remainingThisMonthMinor)
        assertEquals(0L, result.overduePastMonthsMinor)
        // Lifetime: laptop (5*100k) + phone (12*50k) + screen (2*30k) = 500k + 600k + 60k = 1,160,000
        assertEquals(1160000L, result.totalRemainingLifetimeBalanceMinor)

        assertEquals(3, result.items.size)
        assertEquals(InstallmentItemStatus.OVERDUE, result.items[0].status)
        assertEquals(1L, result.items[0].installmentId)
        assertEquals(InstallmentItemStatus.UPCOMING, result.items[1].status)
        assertEquals(2L, result.items[1].installmentId)
        assertEquals(InstallmentItemStatus.PAID, result.items[2].status)
        assertEquals(3L, result.items[2].installmentId)
    }

    @Test
    fun februaryDayClamping_clampsDay31To28InNonLeapYear() {
        val inst31 = inst(10L, "أثاث", 200000L, 2026, 1, 31, dueDay = 31, monthsCount = 6, paidCount = 1)
        val payments = listOf(
            InstallmentPaymentEntity(100L, 10L, dateMillis(2026, 1, 31), paidDate = dateMillis(2026, 1, 31)),
            InstallmentPaymentEntity(101L, 10L, dateMillis(2026, 2, 28), paidDate = null),
        )

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(inst31),
            payments = payments,
            targetMonth = YearMonth.of(2026, 2),
            today = LocalDate.of(2026, 2, 20),
            zoneId = zoneId,
        )

        assertEquals(1, result.items.size)
        assertEquals(28, result.items.first().dueDay)
        assertEquals(LocalDate.of(2026, 2, 28), result.items.first().dueDate)
        assertEquals(InstallmentItemStatus.UPCOMING, result.items.first().status)
    }

    @Test
    fun overdueFromPastMonths_accumulatesSeparatelyFromTargetMonthDue() {
        val instItem = inst(20L, "كاميرا", 40000L, 2026, 3, 10, dueDay = 10, monthsCount = 6, paidCount = 1)
        // March paid, April & May NOT paid, June upcoming on June 10 if today is June 2
        val payments = listOf(
            InstallmentPaymentEntity(201L, 20L, dateMillis(2026, 3, 10), paidDate = dateMillis(2026, 3, 10)),
            InstallmentPaymentEntity(202L, 20L, dateMillis(2026, 4, 10), paidDate = null),
            InstallmentPaymentEntity(203L, 20L, dateMillis(2026, 5, 10), paidDate = null),
            InstallmentPaymentEntity(204L, 20L, dateMillis(2026, 6, 10), paidDate = null),
        )

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(instItem),
            payments = payments,
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 2),
            zoneId = zoneId,
        )

        assertEquals(40000L, result.totalDueThisMonthMinor)
        assertEquals(80000L, result.overduePastMonthsMinor)
        assertEquals(InstallmentItemStatus.UPCOMING, result.items.first().status)
    }

    @Test
    fun futureInstallment_countsInLifetimeBalanceButExcludedFromCurrentMonthItems() {
        val futureInst = inst(30L, "سفر", 120000L, 2026, 8, 15, dueDay = 15, monthsCount = 4, paidCount = 0)

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(futureInst),
            payments = emptyList(),
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 10),
            zoneId = zoneId,
        )

        assertEquals(1, result.activeInstallmentsCount)
        assertEquals(480000L, result.totalRemainingLifetimeBalanceMinor)
        assertEquals(0L, result.totalDueThisMonthMinor)
        assertEquals(0L, result.overduePastMonthsMinor)
        assertTrue(result.items.isEmpty())
    }

    @Test
    fun fullyPaidInstallment_isExcludedCompletelyFromItemsAndOverdue() {
        val finishedInst = inst(40L, "غسالة", 75000L, 2025, 10, 5, dueDay = 5, monthsCount = 3, paidCount = 3)

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(finishedInst),
            payments = emptyList(),
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 10),
            zoneId = zoneId,
        )

        assertEquals(0, result.activeInstallmentsCount)
        assertEquals(0L, result.totalDueThisMonthMinor)
        assertEquals(0L, result.overduePastMonthsMinor)
        assertEquals(0L, result.totalRemainingLifetimeBalanceMinor)
        assertTrue(result.items.isEmpty())
    }

    @Test
    fun upcomingDueToday_isUpcomingNotOverdue() {
        val instToday = inst(50L, "تأمين", 60000L, 2026, 6, 15, dueDay = 15, monthsCount = 3, paidCount = 0)
        val payments = listOf(
            InstallmentPaymentEntity(501L, 50L, dateMillis(2026, 6, 15), paidDate = null),
        )

        val result = InstallmentMonthCalculator.calculate(
            installments = listOf(instToday),
            payments = payments,
            targetMonth = YearMonth.of(2026, 6),
            today = LocalDate.of(2026, 6, 15),
            zoneId = zoneId,
        )

        assertEquals(1, result.items.size)
        assertEquals(InstallmentItemStatus.UPCOMING, result.items.first().status)
    }
}
