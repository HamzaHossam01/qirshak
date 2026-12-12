package com.qirshak.app.domain.exporter

import android.content.Context
import com.qirshak.app.R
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

    fun write(output: OutputStream, data: ReportData, context: Context) {
        val doc = PdfDocument()
        val rtl = context.resources.configuration.locales[0].language == "ar"
        val alignment = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = alignment
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = alignment
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 13f
            textAlign = alignment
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
        val textX = if (rtl) right else left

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
            canvas.drawText(text, textX, y, paint)
            y += paint.textSize + 8f
        }

        fun divider() {
            ensureSpace(18f)
            canvas.drawLine(left, y, right, y, dividerPaint)
            y += 12f
        }

        canvas.drawText(data.title, textX, y, titlePaint)
        y += 30f
        line(data.periodLabel, bodyPaint)
        divider()

        line(context.getString(R.string.pdf_report_income, money(data.totalIncomeMinor, data.currency)), headingPaint)
        line(context.getString(R.string.pdf_report_expense, money(data.totalExpenseMinor, data.currency)), headingPaint)
        val net = data.totalIncomeMinor - data.totalExpenseMinor
        line(context.getString(R.string.pdf_report_net, money(net, data.currency)), headingPaint)
        line(context.getString(R.string.pdf_report_transactions, data.transactionCount.toString()), bodyPaint)
        divider()

        if (data.topCategories.isNotEmpty()) {
            line(context.getString(R.string.pdf_report_categories), headingPaint)
            data.topCategories.forEach { line("${it.label} — ${it.value}", bodyPaint) }
            divider()
        }
        if (data.topPayees.isNotEmpty()) {
            line(context.getString(R.string.pdf_report_payees), headingPaint)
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
