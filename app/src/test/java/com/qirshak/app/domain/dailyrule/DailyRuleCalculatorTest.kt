package com.qirshak.app.domain.dailyrule

import com.qirshak.app.data.local.entity.BudgetEntity
import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.domain.jameya.JameyaStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DailyRuleCalculatorTest {

    private val zone = ZoneId.of("Africa/Cairo")

    @Test
    fun `no budget returns NO_BUDGET state with Arabic prompt`() {
        val result = DailyRuleCalculator.calculate(
            budgets = emptyList(),
            transactions = emptyList(),
            installments = emptyList(),
            installmentPayments = emptyList(),
            jameyas = emptyList(),
            jameyaRounds = emptyList(),
            fiscalStartDay = 1,
            referenceDate = LocalDate.of(2026, 4, 1),
            zoneId = zone,
            useArabicDigits = true,
        )
        assertEquals(DailyRuleStatus.NO_BUDGET, result.status)
        assertEquals("حدد ميزانية الشهر الأول", result.messageAr)
        assertEquals(0L, result.dailyAllowanceMinor)
    }

    @Test
    fun `30 day month divides remaining budget and floors to nearest pound`() {
        // April 2026 has 30 days. Start day = 1, ref = April 1 -> daysRemaining = 30.
        // Budget = 10,000 EGP (1,000,000 minor) -> 1,000,000 / 30 = 33,333 minor -> floored to 33,300 minor (333 EGP)
        val result = DailyRuleCalculator.calculate(
            budgets = listOf(BudgetEntity(id = 1L, categoryId = null, monthlyLimit = 1_000_000L)),
            transactions = emptyList(),
            installments = emptyList(),
            installmentPayments = emptyList(),
            jameyas = emptyList(),
            jameyaRounds = emptyList(),
            fiscalStartDay = 1,
            referenceDate = LocalDate.of(2026, 4, 1),
            zoneId = zone,
            useArabicDigits = false,
        )
        assertEquals(DailyRuleStatus.OK, result.status)
        assertEquals(30, result.daysRemaining)
        assertEquals(33_300L, result.dailyAllowanceMinor)
        assertEquals(33_300L, result.todayRemainingMinor)
    }

    @Test
    fun `last day of month gives full remaining budget for today and ignores next month commitments`() {
        val ref = LocalDate.of(2026, 4, 30) // last day of April
        val nextMonthDue = LocalDate.of(2026, 5, 2).atStartOfDay(zone).toInstant().toEpochMilli()

        val result = DailyRuleCalculator.calculate(
            budgets = listOf(BudgetEntity(id = 1L, categoryId = null, monthlyLimit = 300_000L)), // 3000 EGP
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    amount = 250_000L, // spent earlier in April
                    type = TransactionType.EXPENSE,
                    categoryId = 1L,
                    timestamp = LocalDate.of(2026, 4, 15).atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                ),
            ),
            installments = listOf(
                InstallmentEntity(1L, "قسط", 100_000L, 50_000L, 0L, 2, 2, 0, 13L),
            ),
            installmentPayments = listOf(
                InstallmentPaymentEntity(1L, 1L, dueDate = nextMonthDue, paidDate = null),
            ),
            jameyas = emptyList(),
            jameyaRounds = emptyList(),
            fiscalStartDay = 1,
            referenceDate = ref,
            zoneId = zone,
            useArabicDigits = false,
        )
        assertEquals(DailyRuleStatus.OK, result.status)
        assertEquals(1, result.daysRemaining)
        assertEquals(0L, result.upcomingCommitmentsMinor)
        assertEquals(50_000L, result.dailyAllowanceMinor) // 500 EGP
    }

    @Test
    fun `upcoming installments and active jameyas exceeding remaining budget sets DEPLETED`() {
        val ref = LocalDate.of(2026, 4, 20) // 11 days left in April
        val upcomingInstDue = LocalDate.of(2026, 4, 25).atStartOfDay(zone).toInstant().toEpochMilli()
        val upcomingJameyaEpoch = LocalDate.of(2026, 4, 28).toEpochDay()

        val result = DailyRuleCalculator.calculate(
            budgets = listOf(BudgetEntity(id = 1L, categoryId = null, monthlyLimit = 200_000L)), // 2000 EGP
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    amount = 100_000L, // 1000 EGP spent on Apr 10 -> 1000 EGP left
                    type = TransactionType.EXPENSE,
                    categoryId = 1L,
                    timestamp = LocalDate.of(2026, 4, 10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                ),
            ),
            installments = listOf(
                InstallmentEntity(1L, "موبايل", 70_000L, 70_000L, 0L, 25, 1, 0, 13L),
            ),
            installmentPayments = listOf(
                InstallmentPaymentEntity(1L, 1L, dueDate = upcomingInstDue, paidDate = null),
            ),
            jameyas = listOf(
                JameyaEntity(1L, "جمعية الشغل", 50_000L, "EGP", 5, LocalDate.of(2026, 1, 1).toEpochDay(), 28, 1, 2, JameyaStatus.ACTIVE.name),
                JameyaEntity(2L, "جمعية مقفولة", 50_000L, "EGP", 5, LocalDate.of(2026, 1, 1).toEpochDay(), 28, 1, 2, JameyaStatus.CLOSED.name),
            ),
            jameyaRounds = listOf(
                JameyaRoundEntity(1L, 1L, 4, dueDate = upcomingJameyaEpoch, paidByMe = false),
                JameyaRoundEntity(2L, 2L, 4, dueDate = upcomingJameyaEpoch, paidByMe = false), // closed jameya must be ignored
            ),
            fiscalStartDay = 1,
            referenceDate = ref,
            zoneId = zone,
            useArabicDigits = false,
        )
        // Remaining budget = 1000 EGP; upcoming commitments = 700 + 500 = 1200 EGP -> net -200 -> DEPLETED
        assertEquals(DailyRuleStatus.DEPLETED, result.status)
        assertEquals(70_000L, result.upcomingInstallmentsMinor)
        assertEquals(50_000L, result.upcomingJameyasMinor)
        assertEquals(120_000L, result.upcomingCommitmentsMinor)
        assertEquals(0L, result.dailyAllowanceMinor)
        assertTrue(result.messageAr.contains("الفلوس خلصت قبل آخر الشهر"))
    }

    @Test
    fun `overspending today keeps allowance stable and reports exact overspent amount`() {
        val ref = LocalDate.of(2026, 4, 1) // 30 days left
        val todayTs = ref.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()

        val result = DailyRuleCalculator.calculate(
            budgets = listOf(BudgetEntity(id = 1L, categoryId = null, monthlyLimit = 300_000L)), // 3000 EGP -> 100 EGP/day
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    amount = 15_000L, // 150 EGP spent today (> 100 EGP limit)
                    type = TransactionType.EXPENSE,
                    categoryId = 1L,
                    timestamp = todayTs,
                ),
            ),
            installments = emptyList(),
            installmentPayments = emptyList(),
            jameyas = emptyList(),
            jameyaRounds = emptyList(),
            fiscalStartDay = 1,
            referenceDate = ref,
            zoneId = zone,
            useArabicDigits = false,
        )
        assertEquals(DailyRuleStatus.OVERSPENT_TODAY, result.status)
        assertEquals(10_000L, result.dailyAllowanceMinor) // still 100 EGP
        assertEquals(15_000L, result.todaySpentMinor)
        assertEquals(0L, result.todayRemainingMinor)
        assertEquals(5_000L, result.todayOverspentByMinor) // overspent by 50 EGP
        assertTrue(result.messageAr.contains("50"))
    }
}
