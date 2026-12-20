package com.qirshak.app.domain.exporter

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Minimal .xlsx writer (no third-party dependency).
 *
 * Writes a single sheet with inline strings so Excel, Google Sheets and the
 * Qirshak importer can all open it. Kept deliberately small: the app only needs
 * a flat table of text and number cells.
 */
object XlsxWriter {

    /** A cell value: either text or a number. */
    sealed interface Cell {
        data class Text(val value: String) : Cell
        data class Number(val value: Double) : Cell
        data object Empty : Cell
    }

    fun write(
        output: OutputStream,
        sheetName: String = "Qirshak",
        rows: List<List<Cell>>,
        boldHeader: Boolean = true,
    ) {
        val zip = ZipOutputStream(output)
        zip.putNextEntry(ZipEntry("[Content_Types].xml"))
        zip.write(
            """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Default Extension="xml" ContentType="application/xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
            <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
            </Types>
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("_rels/.rels"))
        zip.write(
            """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("xl/workbook.xml"))
        zip.write(
            """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <sheets><sheet name="${escape(sheetName.take(31))}" sheetId="1" r:id="rId1"/></sheets>
            </workbook>
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
        zip.write(
            """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
            </Relationships>
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("xl/styles.xml"))
        zip.write(
            """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
            <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
            <fills count="1"><fill><patternFill patternType="none"/></fill></fills>
            <borders count="1"><border/></borders>
            <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
            <cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs>
            </styleSheet>
            """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
        val xml = StringBuilder()
        xml.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        xml.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rowIndex, cells ->
            val rowNumber = rowIndex + 1
            xml.append("""<row r="$rowNumber">""")
            cells.forEachIndexed { colIndex, cell ->
                val ref = columnName(colIndex) + rowNumber
                val style = if (boldHeader && rowIndex == 0) """ s="1"""" else ""
                when (cell) {
                    is Cell.Text -> if (cell.value.isNotEmpty()) {
                        xml.append("""<c r="$ref"$style t="inlineStr"><is><t xml:space="preserve">""")
                        xml.append(escape(cell.value))
                        xml.append("</t></is></c>")
                    }
                    is Cell.Number -> {
                        xml.append("""<c r="$ref"$style><v>""")
                        xml.append(formatNumber(cell.value))
                        xml.append("</v></c>")
                    }
                    Cell.Empty -> Unit
                }
            }
            xml.append("</row>")
        }
        xml.append("</sheetData></worksheet>")
        zip.write(xml.toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        zip.finish()
        zip.flush()
    }

    /**
     * أقصر شكل دقيق للرقم: 125.5 تتكتب 125.5 مش 125.50، عشان الملف اللي بنكتبه
     * لما يترجع للقراءة يرجع بنفس القيمة اللي اتكتبت (والقيمة الرقمية نفسها في Excel).
     */
    private fun formatNumber(value: Double): String =
        java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    internal fun columnName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    internal fun escape(value: String): String {
        val sb = StringBuilder(value.length + 16)
        for (ch in value) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code < 0x20 && ch != '\t' && ch != '\n') Unit else sb.append(ch)
            }
        }
        return sb.toString()
    }
}
