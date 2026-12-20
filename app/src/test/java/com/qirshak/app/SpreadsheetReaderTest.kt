package com.qirshak.app

import com.qirshak.app.domain.exporter.XlsxWriter
import com.qirshak.app.domain.importer.SpreadsheetReadException
import com.qirshak.app.domain.importer.SpreadsheetReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * الملفات اللي المستخدم بيعملها بنفسه بتطلع من Excel أو Google Sheets، ودي بتكتب النصوص في
 * `xl/sharedStrings.xml` والتواريخ كأرقام ستايلها تاريخ. التيستات هنا بتغطي الشكلين: ملف
 * بنكتبه إحنا (inline strings) وملف بشكل Excel الحقيقي (shared strings + ستايل تاريخ).
 */
class SpreadsheetReaderTest {

    private fun xlsxWrittenByQirshak(): ByteArray {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(
            out,
            rows = listOf(
                listOf(XlsxWriter.Cell.Text("التاريخ"), XlsxWriter.Cell.Text("المبلغ"), XlsxWriter.Cell.Text("الوصف")),
                listOf(XlsxWriter.Cell.Text("2026-12-01"), XlsxWriter.Cell.Number(125.5), XlsxWriter.Cell.Text("سوبر ماركت")),
                listOf(XlsxWriter.Cell.Text("2026-12-02"), XlsxWriter.Cell.Number(30.0), XlsxWriter.Cell.Text("قهوة")),
            ),
        )
        return out.toByteArray()
    }

    /** ملف بشكل Excel الحقيقي: sharedStrings + خلية تاريخ برقم ستايل. */
    private fun excelStyleWorkbook(): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, body: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="xml" ContentType="application/xml"/></Types>""",
            )
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            )
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            )
            // سلسلة ٠..٣ = العناوين، وسلسلة ٤ = وصف
            put(
                "xl/sharedStrings.xml",
                """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="5" uniqueCount="5"><si><t>التاريخ</t></si><si><t>المبلغ</t></si><si><t>الوصف</t></si><si><t>الفئة</t></si><si><t>بقالة</t></si></sst>""",
            )
            put(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/></numFmts><cellXfs count="2"><xf numFmtId="0"/><xf numFmtId="164" applyNumberFormat="1"/></cellXfs></styleSheet>""",
            )
            // 46000 في تقويم Excel (بداية من 1899-12-30) = 2025-12-09 (الستايل ١ تاريخ)
            put(
                "xl/worksheets/sheet1.xml",
                """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
                <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c><c r="D1" t="s"><v>3</v></c></row>
                <row r="2"><c r="A2" s="1"><v>46000</v></c><c r="B2"><v>1234.5</v></c><c r="C2" t="s"><v>4</v></c><c r="D2" t="s"><v>4</v></c></row>
                <row r="4"><c r="A4" t="s"><v>0</v></c></row>
                </sheetData></worksheet>""",
            )
        }
        return out.toByteArray()
    }

    @Test
    fun `an xlsx written by qirshak reads back cell for cell`() {
        val sheet = SpreadsheetReader.read(xlsxWrittenByQirshak(), "qirshak_all.xlsx")
        assertTrue(sheet.isExcel)
        assertEquals(3, sheet.rows.size)
        assertEquals("التاريخ", sheet.rows[0][0])
        assertEquals("2026-12-01", sheet.rows[1][0])
        assertEquals("125.5", sheet.rows[1][1])
        assertEquals("سوبر ماركت", sheet.rows[1][2])
    }

    @Test
    fun `a workbook the way excel writes it resolves shared strings and date styles`() {
        val sheet = SpreadsheetReader.read(excelStyleWorkbook(), "statement.xlsx")
        assertTrue(sheet.isExcel)
        assertEquals(listOf("التاريخ", "المبلغ", "الوصف", "الفئة"), sheet.rows[0])
        // التاريخ كان رقم بستايل تاريخ، لازم يتحول لتاريخ مقروء.
        // التوقع القديم كان 2025-12-05 وده غلط في التيست نفسه: 46000 يوم من 1899-12-30
        // = 2025-12-09، و2025-12-05 هو 45996. الكود كان صح والتيست هو اللي كان مكتوب
        // بالغلط، فالتوقع اتصلح على الرقم الصح ومش اتوسّع.
        assertEquals("2025-12-09", sheet.rows[1][0])
        assertEquals("1234.5", sheet.rows[1][1])
        assertEquals("بقالة", sheet.rows[1][2])
    }

    @Test
    fun `a plain text file still reads as csv`() {
        val csv = "التاريخ,المبلغ,الوصف\n2026-12-01,125.50,سوبر ماركت\n".toByteArray()
        val sheet = SpreadsheetReader.read(csv, "bank.csv")
        assertTrue(!sheet.isExcel)
        assertEquals(2, sheet.rows.size)
        assertEquals("125.50", sheet.rows[1][1])
    }

    @Test
    fun `an old xls file is refused with a line a person can act on`() {
        val error = runCatching { SpreadsheetReader.read(ByteArray(64), "old.xls") }.exceptionOrNull()
        assertTrue(error is SpreadsheetReadException)
        assertTrue(error!!.message!!.contains("xlsx"))
    }

    @Test
    fun `a broken zip is refused instead of importing nonsense`() {
        val broken = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x01, 0x02)
        val error = runCatching { SpreadsheetReader.read(broken, "broken.xlsx") }.exceptionOrNull()
        assertTrue(error is SpreadsheetReadException)
    }

    @Test
    fun `an empty file is refused`() {
        val error = runCatching { SpreadsheetReader.read(ByteArray(0), "empty.xlsx") }.exceptionOrNull()
        assertTrue(error is SpreadsheetReadException)
    }
}
