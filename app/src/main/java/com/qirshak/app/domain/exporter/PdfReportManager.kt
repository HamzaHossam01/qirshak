package com.qirshak.app.domain.exporter

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.util.Locale

/**
 * Arabic PDF report built with the platform's own PdfDocument, so Arabic text is
 * shaped and right-aligned correctly and nothing extra has to be bundled.
 */
object PdfReportManager {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val BOTTOM_LIMIT = 780f

    data class Line(val label: String, val value: String)

    data class ReportData(
        val title: String,
        val periodLabel: String,
        val currency: String,
        val totalIncomeMinor: Long,
        val totalExpenseMinor: Long,
        val transactionCount: Int,
        val topCategories: List<Line>,
        val topPayees: List<Line>,
        val footer: String,
    )

    fun write(output: OutputStream, data: ReportData) {
        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 13f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = 70f
        val right = PAGE_WIDTH - MARGIN
        val left = MARGIN

        fun newPage() {
            doc.finishPage(page)
            pageNumber += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = 70f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > BOTTOM_LIMIT) newPage()
        }

        fun line(text: String, paint: Paint) {
            ensureSpace(28f)
            canvas.drawText(text, right, y, paint)
            y += paint.textSize + 8f
        }

        fun divider() {
            ensureSpace(18f)
            canvas.drawLine(left, y, right, y, dividerPaint)
            y += 12f
        }

        canvas.drawText(data.title, right, y, titlePaint)
        y += 30f
        line(data.periodLabel, bodyPaint)
        divider()

        line("إجمالي الدخل: ${money(data.totalIncomeMinor, data.currency)}", headingPaint)
        line("إجمالي المصروف: ${money(data.totalExpenseMinor, data.currency)}", headingPaint)
        val net = data.totalIncomeMinor - data.totalExpenseMinor
        line("الصافي: ${money(net, data.currency)}", headingPaint)
        line("عدد الحركات: ${data.transactionCount}", bodyPaint)
        divider()

        if (data.topCategories.isNotEmpty()) {
            line("أكبر البنود", headingPaint)
            data.topCategories.forEach { line("${it.label} — ${it.value}", bodyPaint) }
            divider()
        }
        if (data.topPayees.isNotEmpty()) {
            line("أكبر المستفيدين", headingPaint)
            data.topPayees.forEach { line("${it.label} — ${it.value}", bodyPaint) }
            divider()
        }

        line(data.footer, bodyPaint)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun money(minor: Long, currency: String): String =
        String.format(Locale.US, "%,.2f", minor / 100.0) + " " + currency
}
