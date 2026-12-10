package com.qirshak.app.domain.installment

import com.qirshak.app.data.local.entity.InstallmentEntity
import com.qirshak.app.data.local.entity.InstallmentPaymentEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class InstallmentItemStatus(val labelAr: String) {
    PAID("مدفوع"),
    UPCOMING("قادم"),
    OVERDUE("متأخر"),
}

data class InstallmentMonthItem(
    val installmentId: Long,
    val title: String,
    val amountMinor: Long,
    val dueDay: Int,
    val dueDate: LocalDate,
    val status: InstallmentItemStatus,
    val monthsRemaining: Int,
    val totalMonths: Int,
    val paidCount: Int,
    val paymentId: Long? = null,
)

data class InstallmentMonthResult(
    val targetMonth: YearMonth,
    val totalDueThisMonthMinor: Long,
    val paidThisMonthMinor: Long,
    val remainingThisMonthMinor: Long,
    val overduePastMonthsMinor: Long,
    val totalRemainingLifetimeBalanceMinor: Long,
    val activeInstallmentsCount: Int,
    val items: List<InstallmentMonthItem> = emptyList(),
)

object InstallmentMonthCalculator {

    fun calculate(
        installments: List<InstallmentEntity>,
        payments: List<InstallmentPaymentEntity>,
        targetMonth: YearMonth = YearMonth.now(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): InstallmentMonthResult {
        var totalDueMinor = 0L
        var paidMinor = 0L
        var overduePastMinor = 0L
        var totalLifetimeRemainingMinor = 0L
        var activeCount = 0

        val items = mutableListOf<InstallmentMonthItem>()

        val paymentsByInstallment = payments.groupBy { it.installmentId }

        for (inst in installments) {
            val monthsLeft = (inst.monthsCount - inst.paidCount).coerceAtLeast(0)
            if (monthsLeft > 0) {
                activeCount++
                totalLifetimeRemainingMinor += (monthsLeft.toLong() * inst.monthlyAmount)
            }

            val startLocalDate = Instant.ofEpochMilli(inst.startDate).atZone(zoneId).toLocalDate()
            val startMonth = YearMonth.from(startLocalDate)
            val endMonth = startMonth.plusMonths((inst.monthsCount - 1).coerceAtLeast(0).toLong())

            // Check if active in this target month
            val isInRange = !targetMonth.isBefore(startMonth) && !targetMonth.isAfter(endMonth)
            if (!isInRange || inst.paidCount >= inst.monthsCount) {
                continue
            }

            val maxDaysInMonth = targetMonth.lengthOfMonth()
            val clampedDay = inst.dayOfMonth.coerceIn(1, maxDaysInMonth)
            val dueDate = targetMonth.atDay(clampedDay)

            // Check payment status for this month
            val instPayments = paymentsByInstallment[inst.id].orEmpty()
            val paymentForMonth = instPayments.firstOrNull { p ->
                val pDate = Instant.ofEpochMilli(p.dueDate).atZone(zoneId).toLocalDate()
                YearMonth.from(pDate) == targetMonth
            }

            val isPaid = paymentForMonth?.paidDate != null && paymentForMonth.paidDate > 0L
            val isOverdue = !isPaid && dueDate.isBefore(today)

            val status = when {
                isPaid -> InstallmentItemStatus.PAID
                isOverdue -> InstallmentItemStatus.OVERDUE
                else -> InstallmentItemStatus.UPCOMING
            }

            totalDueMinor += inst.monthlyAmount
            if (isPaid) {
                paidMinor += inst.monthlyAmount
            }

            items.add(
                InstallmentMonthItem(
                    installmentId = inst.id,
                    title = inst.title,
                    amountMinor = inst.monthlyAmount,
                    dueDay = clampedDay,
                    dueDate = dueDate,
                    status = status,
                    monthsRemaining = monthsLeft,
                    totalMonths = inst.monthsCount,
                    paidCount = inst.paidCount,
                    paymentId = paymentForMonth?.id,
                ),
            )
        }

        // Check overdue from past months before targetMonth
        for (inst in installments) {
            if (inst.paidCount >= inst.monthsCount) continue
            val startLocalDate = Instant.ofEpochMilli(inst.startDate).atZone(zoneId).toLocalDate()
            val startMonth = YearMonth.from(startLocalDate)
            val instPayments = paymentsByInstallment[inst.id].orEmpty()

            var m = startMonth
            while (m.isBefore(targetMonth)) {
                val endMonth = startMonth.plusMonths((inst.monthsCount - 1).coerceAtLeast(0).toLong())
                if (m.isAfter(endMonth)) break

                val pForM = instPayments.firstOrNull { p ->
                    val pDate = Instant.ofEpochMilli(p.dueDate).atZone(zoneId).toLocalDate()
                    YearMonth.from(pDate) == m
                }
                val paid = pForM?.paidDate != null && pForM.paidDate > 0L
                if (!paid) {
                    overduePastMinor += inst.monthlyAmount
                }
                m = m.plusMonths(1)
            }
        }

        val remainingThisMonth = (totalDueMinor - paidMinor).coerceAtLeast(0L)

        // Sort items: OVERDUE first, then UPCOMING by due date, then PAID
        val sortedItems = items.sortedWith(
            compareBy<InstallmentMonthItem> { item ->
                when (item.status) {
                    InstallmentItemStatus.OVERDUE -> 0
                    InstallmentItemStatus.UPCOMING -> 1
                    InstallmentItemStatus.PAID -> 2
                }
            }.thenBy { it.dueDate },
        )

        return InstallmentMonthResult(
            targetMonth = targetMonth,
            totalDueThisMonthMinor = totalDueMinor,
            paidThisMonthMinor = paidMinor,
            remainingThisMonthMinor = remainingThisMonth,
            overduePastMonthsMinor = overduePastMinor,
            totalRemainingLifetimeBalanceMinor = totalLifetimeRemainingMinor,
            activeInstallmentsCount = activeCount,
            items = sortedItems,
        )
    }
}
