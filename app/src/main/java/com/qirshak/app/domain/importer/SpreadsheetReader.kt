package com.qirshak.app.domain.importer

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * One sheet out of an imported file, already flattened to plain text cells.
 *
 * The importer works on cells, not on a specific app's layout, so an .xlsx from any
 * expense tracker and a .csv from a bank end up in the same shape here.
 */
data class SheetData(
    val sheetName: String,
    val rows: List<List<String>>,
    val isExcel: Boolean,
)

class SpreadsheetReadException(message: String) : Exception(message)

/**
 * Reads an .xlsx workbook or a delimited text file into rows of text cells.
 *
 * Excel files are read straight from the OOXML zip: no extra dependency, nothing
 * leaves the device, and it works on every Android version the app supports.
 */
object SpreadsheetReader {

    const val MAX_BYTES: Long = 12L * 1024 * 1024
    private const val MAX_ROWS = 20_000
    private const val MAX_COLS = 64

    fun read(bytes: ByteArray, fileName: String): SheetData {
        if (bytes.isEmpty()) throw SpreadsheetReadException("الملف فاضي.")
        if (bytes.size.toLong() > MAX_BYTES) {
            throw SpreadsheetReadException("الملف أكبر من ١٢ ميجابايت. اختار ملف أصغر أو حوّله لـ CSV.")
        }
        val name = fileName.lowercase()
        val isZip = bytes.size > 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()

        return when {
            isZip -> readXlsx(bytes)
            name.endsWith(".xls") ->
                throw SpreadsheetReadException(
                    "ده ملف Excel قديم (xls). افتحه من Excel أو Google Sheets واحفظه xlsx أو CSV وبعدها استورده.",
                )
            else -> SheetData(sheetName = fileName, rows = CsvRows.parse(decodeText(bytes)), isExcel = false)
        }
    }

    // ---------------------------------------------------------------- Excel

    private fun readXlsx(bytes: ByteArray): SheetData {
        val entries = unzip(bytes)
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { readSharedStrings(it) }.orEmpty()
        val dateStyles = entries["xl/styles.xml"]?.let { readDateStyles(it) } ?: emptySet()

        val sheetNames = entries["xl/workbook.xml"]?.let { readSheetNames(it) }.orEmpty()
        val rels = entries["xl/_rels/workbook.xml.rels"]?.let { readRels(it) }.orEmpty()

        val candidates = linkedMapOf<String, ByteArray>()
        for ((relId, target) in rels) {
            val path = normaliseSheetPath(target)
            val data = entries[path] ?: continue
            val label = sheetNames[relId] ?: path.substringAfterLast('/')
            candidates[label] = data
        }
        if (candidates.isEmpty()) {
            entries.filterKeys { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }
                .toSortedMap()
                .forEach { (path, data) -> candidates[path.substringAfterLast('/')] = data }
        }
        if (candidates.isEmpty()) {
            throw SpreadsheetReadException("الملف مفتوح لكن مفيش فيه أي ورقة عمل.")
        }

        var best: SheetData? = null
        var bestCount = 0
        for ((label, data) in candidates) {
            val rows = readSheetRows(data, sharedStrings, dateStyles)
            val nonEmpty = rows.count { row -> row.any { it.isNotBlank() } }
            if (nonEmpty == 0) continue
            if (nonEmpty > bestCount) {
                best = SheetData(label, rows, isExcel = true)
                bestCount = nonEmpty
            }
        }
        val found = best
        return found ?: throw SpreadsheetReadException("الورقة فاضية. مفيش أي بيانات في الملف.")
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        var total = 0L
        var entries = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries++
                if (entries > MAX_ZIP_ENTRIES) {
                    throw SpreadsheetReadException("الملف فيه أجزاء أكتر من المتوقع، فاترفض.")
                }
                if (!entry.isDirectory) {
                    val data = readBounded(zip, MAX_ZIP_ENTRY_BYTES)
                        ?: throw SpreadsheetReadException("جزء جوه الملف كبير أكتر من المسموح.")
                    total += data.size
                    if (total > MAX_ZIP_TOTAL_BYTES) {
                        throw SpreadsheetReadException("الملف كبير أكتر من المسموح بعد فك الضغط.")
                    }
                    out[entry.name] = data
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return out
    }

    private fun readBounded(input: java.io.InputStream, limit: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private const val MAX_ZIP_ENTRIES = 200
    private const val MAX_ZIP_ENTRY_BYTES = 8L * 1024 * 1024
    private const val MAX_ZIP_TOTAL_BYTES = 48L * 1024 * 1024

    private fun normaliseSheetPath(target: String): String {
        val clean = target.removePrefix("/")
        return if (clean.startsWith("xl/")) clean else "xl/$clean"
    }

    private fun readSheetNames(xml: ByteArray): Map<String, String> {
        val doc = parse(xml) ?: return emptyMap()
        val result = LinkedHashMap<String, String>()
        val sheets = doc.getElementsByTagName("sheet")
        for (i in 0 until sheets.length) {
            val element = sheets.item(i) as? Element ?: continue
            val name = element.getAttribute("name").orEmpty()
            var relId = element.getAttribute("r:id").orEmpty()
            if (relId.isBlank()) {
                // Some writers use a different namespace prefix for the relationship id.
                for (j in 0 until element.attributes.length) {
                    val attr = element.attributes.item(j)
                    if (attr.nodeName.endsWith(":id")) relId = attr.nodeValue.orEmpty()
                }
            }
            if (relId.isNotBlank()) result[relId] = name
        }
        return result
    }

    private fun readRels(xml: ByteArray): Map<String, String> {
        val doc = parse(xml) ?: return emptyMap()
        val result = LinkedHashMap<String, String>()
        val rels = doc.getElementsByTagName("Relationship")
        for (i in 0 until rels.length) {
            val element = rels.item(i) as? Element ?: continue
            val id = element.getAttribute("Id")
            val target = element.getAttribute("Target")
            if (id.isNotBlank() && target.isNotBlank()) result[id] = target
        }
        return result
    }

    private fun readSharedStrings(xml: ByteArray): List<String> {
        val doc = parse(xml) ?: return emptyList()
        val items = doc.getElementsByTagName("si")
        val out = ArrayList<String>(items.length)
        for (i in 0 until items.length) {
            val si = items.item(i) as? Element ?: continue
            out.add(collectText(si))
        }
        return out
    }

    /** All <t> runs inside one node, so rich text and plain strings read the same. */
    private fun collectText(node: Element): String {
        val ts = node.getElementsByTagName("t")
        if (ts.length == 0) return ""
        val sb = StringBuilder()
        for (i in 0 until ts.length) {
            sb.append(ts.item(i).textContent.orEmpty())
        }
        return sb.toString()
    }

    /** Style indexes whose number format is a date or a date-time. */
    private fun readDateStyles(xml: ByteArray): Set<Int> {
        val doc = parse(xml) ?: return emptySet()
        val customDateFormats = HashSet<Int>()
        val numFmts = doc.getElementsByTagName("numFmt")
        for (i in 0 until numFmts.length) {
            val element = numFmts.item(i) as? Element ?: continue
            val id = element.getAttribute("numFmtId").toIntOrNull() ?: continue
            val code = element.getAttribute("formatCode").orEmpty()
            if (looksLikeDateFormat(code)) customDateFormats.add(id)
        }
        val result = HashSet<Int>()
        val cellXfs = doc.getElementsByTagName("cellXfs")
        if (cellXfs.length > 0) {
            val xfs = (cellXfs.item(0) as? Element)?.getElementsByTagName("xf") ?: return result
            for (i in 0 until xfs.length) {
                val xf = xfs.item(i) as? Element ?: continue
                val numFmtId = xf.getAttribute("numFmtId").toIntOrNull() ?: continue
                if (numFmtId in 14..22 || numFmtId in 45..47 || customDateFormats.contains(numFmtId)) {
                    result.add(i)
                }
            }
        }
        return result
    }

    private fun looksLikeDateFormat(code: String): Boolean {
        val stripped = code
            .replace("\"[^\"]*\"".toRegex(), "")
            .replace("""\[[^\]]*]""".toRegex(), "")
            .lowercase()
        if (stripped.isBlank()) return false
        val hasDateToken = stripped.contains("yy") || stripped.contains("dd") ||
            (stripped.contains("mm") && !stripped.contains("mm:ss") && !stripped.contains("h:mm"))
        val hasTimeToken = stripped.contains("h") || stripped.contains("ss")
        return hasDateToken || hasTimeToken && stripped.contains(":")
    }

    private fun readSheetRows(
        xml: ByteArray,
        sharedStrings: List<String>,
        dateStyles: Set<Int>,
    ): List<List<String>> {
        val doc = parse(xml) ?: return emptyList()
        val rowNodes = doc.getElementsByTagName("row")
        val rows = ArrayList<List<String>>(rowNodes.length)
        for (i in 0 until rowNodes.length) {
            if (rows.size >= MAX_ROWS) break
            val rowElement = rowNodes.item(i) as? Element ?: continue
            // الملفات الحقيقية بتسيب صفوف فاضية (عناوين فوق الجدول). بنحافظ على رقم الصف
            // الحقيقي بصفوف فاضية، عشان رقم صف العناوين اللي بنقوله للمستخدم يبقى صح.
            val declaredRow = rowElement.getAttribute("r").toIntOrNull()
            if (declaredRow != null) {
                while (rows.size < declaredRow - 1 && rows.size < MAX_ROWS) rows.add(emptyList())
            }
            val cells = ArrayList<String>()
            var cursor = 0
            val children = rowElement.getElementsByTagName("c")
            for (j in 0 until children.length) {
                val cell = children.item(j) as? Element ?: continue
                val ref = cell.getAttribute("r").orEmpty()
                val index = if (ref.isNotBlank()) columnIndex(ref) else cursor
                if (index >= MAX_COLS) continue
                while (cells.size < index) cells.add("")
                val style = cell.getAttribute("s").toIntOrNull() ?: -1
                cells.add(cellText(cell, sharedStrings, style in dateStyles))
                cursor = cells.size
            }
            rows.add(trimTrailingBlanks(cells))
        }
        return rows
    }

    private fun cellText(cell: Element, sharedStrings: List<String>, isDateStyle: Boolean): String {
        val type = cell.getAttribute("t").orEmpty()
        if (type == "inlineStr") {
            val isNode = cell.getElementsByTagName("is")
            if (isNode.length > 0) return collectText(isNode.item(0) as? Element ?: return "").trim()
        }
        val values = cell.getElementsByTagName("v")
        if (values.length == 0) return ""
        val raw = values.item(0).textContent.orEmpty().trim()
        if (raw.isEmpty()) return ""
        return when (type) {
            "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty().trim()
            "b" -> if (raw == "1") "TRUE" else "FALSE"
            "str", "e" -> raw
            else -> if (isDateStyle) excelSerialToText(raw.toDoubleOrNull()) ?: raw else raw
        }
    }

    /** Excel stores dates as days since 1899-12-30; the fraction is the time of day. */
    private fun excelSerialToText(serial: Double?): String? {
        val value = serial ?: return null
        if (value < 1.0 || value > 2_958_465.0) return null
        val days = value.toLong()
        val seconds = ((value - days) * 86_400.0).toLong().coerceIn(0L, 86_399L)
        val date = LocalDate.of(1899, 12, 30).plusDays(days)
        return if (seconds == 0L) {
            date.toString()
        } else {
            val time = LocalDateTime.of(date, java.time.LocalTime.ofSecondOfDay(seconds))
            "%04d-%02d-%02d %02d:%02d".format(
                time.year, time.monthValue, time.dayOfMonth, time.hour, time.minute,
            )
        }
    }

    private fun columnIndex(ref: String): Int {
        var index = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                index = index * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (index - 1).coerceAtLeast(0)
    }

    private fun trimTrailingBlanks(cells: MutableList<String>): List<String> {
        while (cells.isNotEmpty() && cells.last().isBlank()) cells.removeAt(cells.size - 1)
        return cells
    }

    private fun parse(xml: ByteArray) = runCatching {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        factory.newDocumentBuilder().parse(ByteArrayInputStream(xml))
    }.getOrNull()

    // ---------------------------------------------------------------- Text

    private fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFF && b1 == 0xFE) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            if (b0 == 0xFE && b1 == 0xFF) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val strictUtf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(bytes))
                .toString()
        }.getOrNull()
        val text = strictUtf8 ?: runCatching { String(bytes, Charset.forName("windows-1256")) }
            .getOrElse { String(bytes, Charsets.UTF_8) }
        return text.removePrefix("\uFEFF")
    }
}

/** Delimited text to rows: comma, semicolon, tab or pipe, quote aware. */
internal object CsvRows {

    fun parse(text: String): List<List<String>> {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val delimiter = detectDelimiter(lines)
        return lines.map { splitLine(it, delimiter) }
            .map { row -> row.map { it.trim() } }
            .filter { row -> row.any { it.isNotBlank() } }
    }

    fun detectDelimiter(lines: List<String>): Char {
        val candidates = charArrayOf(',', ';', '\t', '|')
        val sample = lines.filter { it.isNotBlank() }.take(20)
        if (sample.isEmpty()) return ','
        var best = ','
        var bestScore = -1.0
        for (candidate in candidates) {
            val counts = sample.map { line -> splitLine(line, candidate).size }
            val max = counts.maxOrNull() ?: 0
            if (max < 2) continue
            val consistent = counts.count { it == max }.toDouble() / counts.size
            val score = max * consistent
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return best
    }

    fun splitLine(line: String, delimiter: Char): List<String> {
        val cells = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    cells.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
            i++
        }
        cells.add(sb.toString())
        return cells
    }
}
