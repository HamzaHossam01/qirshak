package com.qirshak.app.domain.installment

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallmentCalendarPlannerTest {

    private val cairo: ZoneId = ZoneId.of("Africa/Cairo")

    private fun millisOf(date: String, zone: ZoneId = cairo): Long =
        LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `event starts at nine in the morning on the due date`() {
        val due = millisOf("2026-03-15")
        val begin = InstallmentCalendarPlanner.beginMillis(due, cairo)
        val local = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(begin), cairo)
        assertEquals(LocalDate.parse("2026-03-15"), local.toLocalDate())
        assertEquals(9, local.hour)
        assertEquals(0, local.minute)
    }

    @Test
    fun `event lasts thirty minutes`() {
        val due = millisOf("2026-03-15")
        val begin = InstallmentCalendarPlanner.beginMillis(due, cairo)
        val end = InstallmentCalendarPlanner.endMillis(due, cairo)
        assertEquals(30L * 60_000L, end - begin)
    }

    @Test
    fun `arabic draft carries title amount and position`() {
        val due = millisOf("2026-04-01")
        val draft = InstallmentCalendarPlanner.draft(
            title = "موبايل",
            amountLabel = "1,200 ج.م",
            installmentIndex = 3,
            monthsCount = 12,
            dueDateMillis = due,
            isArabic = true,
            zone = cairo,
        )
        assertTrue(draft.title.contains("موبايل"))
        assertTrue(draft.title.contains("1,200"))
        assertTrue(draft.description.contains("3"))
        assertTrue(draft.description.contains("12"))
        assertEquals(InstallmentCalendarPlanner.beginMillis(due, cairo), draft.beginMillis)
    }

    @Test
    fun `english draft when locale is not arabic`() {
        val due = millisOf("2026-04-01")
        val draft = InstallmentCalendarPlanner.draft(
            title = "Phone",
            amountLabel = "EGP 1,200",
            installmentIndex = 1,
            monthsCount = 6,
            dueDateMillis = due,
            isArabic = false,
            zone = cairo,
        )
        assertTrue(draft.title.startsWith("Installment"))
        assertTrue(draft.description.contains("1 of 6"))
    }

    @Test
    fun `index is clamped so a bad value never produces a broken event`() {
        val due = millisOf("2026-05-20")
        val draft = InstallmentCalendarPlanner.draft(
            title = "لابتوب",
            amountLabel = "900",
            installmentIndex = 0,
            monthsCount = 0,
            dueDateMillis = due,
            isArabic = true,
            zone = cairo,
        )
        assertTrue(draft.description.contains("1"))
    }

    @Test
    fun `utc due date keeps the same local day in a positive offset zone`() {
        val utcMidnight = LocalDate.parse("2026-06-10")
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val draft = InstallmentCalendarPlanner.draft(
            title = "عربية",
            amountLabel = "500",
            installmentIndex = 2,
            monthsCount = 24,
            dueDateMillis = utcMidnight,
            isArabic = true,
            zone = cairo,
        )
        val local = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(draft.beginMillis), cairo)
        assertEquals(LocalDate.parse("2026-06-10"), local.toLocalDate())
        assertEquals(9, local.hour)
    }

    @Test
    fun `first unpaid index skips the paid ones`() {
        assertEquals(2, InstallmentCalendarPlanner.firstUnpaidIndex(listOf(1L, 2L, null, null)))
        assertEquals(0, InstallmentCalendarPlanner.firstUnpaidIndex(listOf(null, null)))
        assertNull(InstallmentCalendarPlanner.firstUnpaidIndex(listOf(1L, 2L)))
        assertNull(InstallmentCalendarPlanner.firstUnpaidIndex(emptyList()))
    }
}
