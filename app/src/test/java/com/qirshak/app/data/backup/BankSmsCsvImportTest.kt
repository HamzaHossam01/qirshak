package com.qirshak.app.data.backup

import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * ملف تصدير رسايل البنك: عمود واحد فيه نص الرسالة كامل لكل سطر.
 * لازم يتقرا كرسايل بنك، والسطور اللي مش خصم تتخطى من غير ما تتحسب أخطاء.
 */
class BankSmsCsvImportTest {

    private fun import(file: String) = CsvManager.previewImport(
        input = ByteArrayInputStream(file.toByteArray(Charsets.UTF_8)),
        existingTransactions = emptyList(),
        categories = emptyList(),
        accounts = emptyList(),
        context = null,
    )

    private fun fixture(): String =
        javaClass.classLoader!!.getResourceAsStream("bank_sms_export.csv")!!
            .bufferedReader(Charsets.UTF_8).readText()

    @Test
    fun `single column bank messages become expense rows`() {
        val preview = import(fixture())

        assertEquals("عدد العمليات الصالحة", 4, preview.validRows.size)
        assertEquals("الأخطاء", 0, preview.errors.size)
        assertEquals("المكرر", 0, preview.duplicateCount)

        assertEquals(listOf(9_720L, 206_530L, 79_525L, 48_300L), preview.validRows.map { it.amount })
        assertTrue(preview.validRows.all { it.type == TransactionType.EXPENSE })
        assertTrue(preview.validRows.all { it.source == TransactionSource.SMS })
        assertTrue(preview.validRows.all { it.currency == "EGP" })
    }

    /** نفس قاعدة الاستيراد: السنة الحالية، وإلا اللي فاتت لو التاريخ لسه في المستقبل. */
    private fun expectedDate(month: Int, day: Int): LocalDate {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val sameYear = LocalDate.of(today.year, month, day)
        return if (sameYear.isAfter(today.plusDays(1))) sameYear.minusYears(1) else sameYear
    }

    @Test
    fun `merchant and date time are read from the message text`() {
        val rows = import(fixture()).validRows
        assertEquals("ELTAYEBY", rows[0].merchant)
        assertEquals("NORTHERN REGION", rows[1].merchant)
        assertEquals("EL BARKA", rows[2].merchant)

        val zone = ZoneId.systemDefault()
        val first = Instant.ofEpochMilli(rows[0].timestamp).atZone(zone)
        // الرسالة بتذكر اليوم والشهر بس. القاعدة: أحدث تاريخ مش في المستقبل،
        // فلو 3 ديسمبر لسه ما جاش في السنة الحالية يبقى من السنة اللي فاتت.
        assertEquals(expectedDate(12, 3), first.toLocalDate())
        assertEquals(13, first.hour)
        assertEquals(0, first.minute)

        val second = Instant.ofEpochMilli(rows[1].timestamp).atZone(zone)
        assertEquals(expectedDate(12, 4), second.toLocalDate())
        assertEquals(15, second.hour)
        assertEquals(16, second.minute)
    }

    @Test
    fun `non debit lines are skipped instead of counted as errors`() {
        val promo = import("عرض خاص: كاش باك يصل إلى 10% عند الشراء من متاجرنا.\n")
        assertEquals(0, promo.validRows.size)
        assertEquals(0, promo.errors.size)

        val otp = import("كود التحقق 123456 لا تشاركيه مع أي حد.\n")
        assertEquals(0, otp.validRows.size)
        assertEquals(0, otp.errors.size)

        val balance = import("رصيدك الحالي 10201.72 جم.\n")
        assertEquals(0, balance.validRows.size)
        assertEquals(0, balance.errors.size)
    }

    @Test
    fun `reimporting the same file counts every row as duplicate`() {
        val first = import(fixture())
        val again = CsvManager.previewImport(
            input = ByteArrayInputStream(fixture().toByteArray(Charsets.UTF_8)),
            existingTransactions = first.validRows,
            categories = emptyList(),
            accounts = emptyList(),
            context = null,
        )
        assertEquals(0, again.validRows.size)
        assertEquals(4, again.duplicateCount)
    }

    @Test
    fun `normal multi column csv still imports`() {
        val csv = "id,date,type,amount,currency,category,account,merchant,note,source,needsReview\n" +
            "1,2026-12-01,expense,50,EGP,other,main,Shop,,MANUAL,false\n"
        val preview = import(csv)
        assertEquals(1, preview.validRows.size)
        assertEquals(5_000L, preview.validRows[0].amount)
        assertEquals(0, preview.errors.size)
    }

    @Test
    fun `excel sheet of messages converts to csv and imports`() {
        val rows = fixture().lines().filter { it.isNotBlank() }.map { listOf(it) }
        val csv = CsvManager.rowsToCsv(rows)
        val preview = import(csv)
        assertEquals(4, preview.validRows.size)
        assertEquals(0, preview.errors.size)
    }
}
