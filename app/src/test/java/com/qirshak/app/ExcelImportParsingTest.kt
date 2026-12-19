package com.qirshak.app

import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.domain.importer.ExpenseAppImporter
import com.qirshak.app.domain.importer.SpreadsheetReadException
import com.qirshak.app.domain.importer.SpreadsheetReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * استيراد ملف إكسل حقيقي بأعمدة مختلفة: الملف بيتولّد بنفس صيغة Excel (OOXML) وبيدخل
 * نفس المسار اللي شاشة الاستيراد بتستخدمه: SpreadsheetReader ثم ExpenseAppImporter.
 *
 * الاختبار ده نقي (من غير أندرويد) عشان يبقى سريع وثابت، وبيغطي الحالات اللي بتختلف فيها
 * ملفات الناس: عناوين عربي، تواريخ إكسل الرقمية، وملف من غير امتداد في اسمه.
 */
class ExcelImportParsingTest {

    private val categories = listOf(
        CategoryEntity(id = 1, name = "أكل", icon = "restaurant", colorHex = "#FF0000"),
        CategoryEntity(id = 2, name = "مواصلات", icon = "bus", colorHex = "#00FF00"),
        CategoryEntity(id = 16, name = "أخرى", icon = "more", colorHex = "#0000FF"),
    )

    private fun import(bytes: ByteArray, name: String) = ExpenseAppImporter().import(
        sheet = SpreadsheetReader.read(bytes, name),
        categories = categories,
        defaultCurrency = "EGP",
        includeOpeningBalance = false,
        isArabic = true,
    )

    private fun dateOf(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    @Test
    fun `a phone export with arabic headers imports every row`() {
        val outcome = import(XlsxBuilder.expenseExport(), "مصاريفي.xlsx")

        assertEquals("تلات حركات", 3, outcome.rows.size)
        assertEquals("مفيش صف اتخطى", 0, outcome.skipped.size)
        assertEquals(12_550L, outcome.rows[0].amountMinor)
        assertEquals(LocalDate.of(2026, 12, 1), dateOf(outcome.rows[0].timestamp))
        assertEquals("سوبر ماركت", outcome.rows[0].merchant)
        assertEquals(120_000L, outcome.rows[2].amountMinor)
        assertEquals("الفئة من الملف", 1L, outcome.rows[0].suggestedCategoryId)
    }

    @Test
    fun `excel serial dates with a date style are read as real dates`() {
        val serial = LocalDate.of(2026, 12, 1).toEpochDay() -
            LocalDate.of(1899, 12, 30).toEpochDay()
        val outcome = import(XlsxBuilder.serialDateExport(serial), "serial.xlsx")

        assertEquals(2, outcome.rows.size)
        assertEquals(LocalDate.of(2026, 12, 1), dateOf(outcome.rows[0].timestamp))
        assertEquals(LocalDate.of(2026, 12, 2), dateOf(outcome.rows[1].timestamp))
    }

    @Test
    fun `a workbook whose name has no extension still reads as a workbook`() {
        val sheet = SpreadsheetReader.read(XlsxBuilder.expenseExport(), "تقرير المصاريف")

        assertTrue("الملف اتعرف من محتواه", sheet.isExcel)
        assertEquals(4, sheet.rows.size)
        assertEquals("التاريخ", sheet.rows[0][0])
    }

    @Test
    fun `an old xls file is refused with a message a person can read`() {
        val ole = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte(),
        ) + ByteArray(512)

        val error = runCatching { SpreadsheetReader.read(ole, "تقرير.xls") }.exceptionOrNull()

        assertTrue("المتوقع رسالة واضحة", error is SpreadsheetReadException)
        assertTrue(
            "الرسالة بتقول يحوّل الملف: ${error?.message}",
            error?.message?.contains("xls") == true,
        )
    }
}

/** Excel workbook builder: the same OOXML shape a phone export arrives in. */
private object XlsxBuilder {

    fun expenseExport(): ByteArray = build(
        header = listOf("التاريخ", "المبلغ", "الفئة", "ملاحظة"),
        rows = listOf(
            listOf("2026-12-01", "125.50", "أكل", "سوبر ماركت"),
            listOf("2026-12-02", "30", "مواصلات", "مشوار"),
            listOf("2026-12-03", "1200", "أخرى", "كهربا"),
        ),
    )

    /** Dates stored the way Excel itself stores them: a serial number with a date style. */
    fun serialDateExport(serial: Long): ByteArray = build(
        header = listOf("Date", "Amount", "Category", "Note"),
        rows = listOf(
            listOf("SERIAL:$serial", "40", "Food", "first"),
            listOf("SERIAL:${serial + 1}", "55", "Food", "second"),
        ),
        withDateStyle = true,
    )

    private fun build(
        header: List<String>,
        rows: List<List<String>>,
        withDateStyle: Boolean = false,
    ): ByteArray {
        val sheet = StringBuilder()
        sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sheet.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sheet.append("<sheetData>")
        (listOf(header) + rows).forEachIndexed { rowIndex, row ->
            val r = rowIndex + 1
            sheet.append("""<row r="$r">""")
            row.forEachIndexed { columnIndex, value ->
                val ref = "${'A' + columnIndex}$r"
                if (value.startsWith("SERIAL:")) {
                    sheet.append("""<c r="$ref" s="1"><v>${value.removePrefix("SERIAL:")}</v></c>""")
                } else {
                    sheet.append("""<c r="$ref" t="inlineStr"><is><t>${escape(value)}</t></is></c>""")
                }
            }
            sheet.append("</row>")
        }
        sheet.append("</sheetData></worksheet>")

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                    """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
                    """<sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            )
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                    """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" """ +
                    """Target="worksheets/sheet1.xml"/></Relationships>""",
            )
            if (withDateStyle) {
                put(
                    "xl/styles.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
                        """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
                        """<numFmts count="1"><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/></numFmts>""" +
                        """<cellXfs count="2"><xf numFmtId="0"/><xf numFmtId="164" applyNumberFormat="1"/></cellXfs>""" +
                        """</styleSheet>""",
                )
            }
            put("xl/worksheets/sheet1.xml", sheet.toString())
        }
        return out.toByteArray()
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
