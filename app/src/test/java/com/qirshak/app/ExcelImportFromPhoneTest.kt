package com.qirshak.app

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.qirshak.app.data.local.DefaultSeedData
import com.qirshak.app.data.local.QirshakDatabase
import com.qirshak.app.di.qirshakModule
import com.qirshak.app.ui.viewmodel.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * استيراد ملف إكسل حقيقي من الموبايل: الملف بيتقرا من الـUri زي ما منتقي الملفات بيرجّعه،
 * والصفوف بتظهر في المعاينة، وبعد الحفظ بتتسجل في القاعدة.
 *
 * الملفات هنا بتتولّد بنفس صيغة Excel (OOXML) وبأعمدة مختلفة عن اللي في الاختبارات التانية،
 * عشان أي عطل في القراءة أو في الأعمدة يبان هنا مش على تليفون حمزة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "ar-rEG")
class ExcelImportFromPhoneTest {

    private lateinit var koin: KoinApplication
    private lateinit var db: QirshakDatabase
    private lateinit var vm: MainViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        koin = koinApplication {
            androidContext(context)
            allowOverride(true)
            modules(
                qirshakModule,
                module {
                    single {
                        androidx.room.Room.inMemoryDatabaseBuilder(context, QirshakDatabase::class.java)
                            .allowMainThreadQueries()
                            .build()
                    }
                },
            )
        }
        db = koin.koin.get()
        runBlocking {
            db.categoryDao().insertAll(DefaultSeedData.defaultCategories)
            db.accountDao().insertAll(DefaultSeedData.defaultAccounts)
        }
        vm = koin.koin.get()
    }

    @After
    fun tearDown() {
        koin.close()
    }

    private fun importFile(bytes: ByteArray, fileName: String) {
        val file = File(
            ApplicationProvider.getApplicationContext<Application>().cacheDir,
            fileName,
        )
        file.writeBytes(bytes)
        vm.parseStatementFile(Uri.fromFile(file), fileName)
        idleUntil { !vm.statementImportState.value.isParsing }
    }

    private fun idleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000L
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10L)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun dateOf(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    @Test
    fun `a phone export with arabic headers imports every row`() {
        importFile(XlsxBuilder.expenseExport(), "مصاريفي.xlsx")

        val state = vm.statementImportState.value
        assertNull("مفيش رسالة خطأ", state.errorMessage)
        assertEquals("تلات حركات", 3, state.currentRows.size)
        assertEquals("١٢٥.٥٠", 12_550L, state.currentRows[0].amountMinor)
        assertEquals(LocalDate.of(2026, 12, 1), dateOf(state.currentRows[0].timestamp))
        assertEquals("سوبر ماركت", state.currentRows[0].merchant)
        assertEquals("١٢٠٠", 120_000L, state.currentRows[2].amountMinor)
    }

    @Test
    fun `excel serial dates with a date style are read as real dates`() {
        val serial = LocalDate.of(2026, 12, 1).toEpochDay() -
            LocalDate.of(1899, 12, 30).toEpochDay()
        importFile(XlsxBuilder.serialDateExport(serial), "serial.xlsx")

        val rows = vm.statementImportState.value.currentRows
        assertEquals(2, rows.size)
        assertEquals(LocalDate.of(2026, 12, 1), dateOf(rows[0].timestamp))
    }

    @Test
    fun `a workbook whose name has no extension still imports`() {
        importFile(XlsxBuilder.expenseExport(), "تقرير المصاريف")

        val state = vm.statementImportState.value
        assertNull(state.errorMessage)
        assertEquals("الملف بيتعرف من محتواه مش من اسمه", 3, state.currentRows.size)
    }

    /**
     * الصفوف اللي طلعت من الملف بتتحفظ كعمليات في القاعدة بنفس الشكل اللي شاشة المعاينة
     * بتبعته (نفس الحقول ونفس الحساب). الحفظ هنا بيتنادى على الـrepository مباشرة عشان
     * الاختبار يفضل عن الاستيراد نفسه، وتحديث الويدجت اللي بعد الحفظ ليه اختباراته.
     */
    @Test
    fun `the imported rows are saved as transactions`() {
        importFile(XlsxBuilder.expenseExport(), "مصاريفي.xlsx")
        val rows = vm.statementImportState.value.currentRows
        assertEquals(3, rows.size)

        val accountId = DefaultSeedData.defaultAccounts.first().id
        val before = runBlocking { db.transactionDao().getAllSnapshot().size }
        val saved = runBlocking {
            koin.koin.get<com.qirshak.app.data.repository.QirshakRepository>()
                .saveTransactionsBatch(
                    rows.map { row ->
                        com.qirshak.app.data.local.entity.TransactionEntity(
                            amount = row.amountMinor,
                            currency = row.currency,
                            type = row.type,
                            categoryId = row.suggestedCategoryId,
                            merchant = row.merchant,
                            note = row.note,
                            timestamp = row.timestamp,
                            source = com.qirshak.app.data.local.entity.TransactionSource.MANUAL,
                            accountId = accountId,
                        )
                    },
                )
        }

        assertEquals("التلات حركات اتحفظوا", 3, saved)
        val after = runBlocking { db.transactionDao().getAllSnapshot() }
        assertEquals(before + 3, after.size)
        val imported = after.filter { it.merchant == "سوبر ماركت" }
        assertTrue("الحركة المستوردة موجودة بالقاعدة", imported.isNotEmpty())
        assertEquals(12_550L, imported.first().amount)
        assertEquals(accountId, imported.first().accountId)
    }

    @Test
    fun `an old xls file says so instead of falling back to the text parser`() {
        val ole = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte(),
        ) + ByteArray(512)
        importFile(ole, "تقرير.xls")

        val state = vm.statementImportState.value
        assertEquals("مفيش صفوف من ملف مش مدعوم", 0, state.currentRows.size)
        assertEquals(
            ApplicationProvider.getApplicationContext<Application>()
                .getString(R.string.vm_stmt_old_excel),
            state.errorMessage,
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
            listOf("2026-12-03", "1200", "فواتير", "كهربا"),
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
        val all = listOf(header) + rows
        all.forEachIndexed { rowIndex, row ->
            val r = rowIndex + 1
            sheet.append("""<row r="$r">""")
            row.forEachIndexed { columnIndex, value ->
                val ref = "${'A' + columnIndex}$r"
                if (value.startsWith("SERIAL:")) {
                    val serial = value.removePrefix("SERIAL:")
                    sheet.append("""<c r="$ref" s="1"><v>$serial</v></c>""")
                } else {
                    sheet.append(
                        """<c r="$ref" t="inlineStr"><is><t>${escape(value)}</t></is></c>""",
                    )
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
