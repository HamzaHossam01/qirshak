package com.qirshak.app.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.qirshak.app.domain.monthlyreport.CategorySpend
import com.qirshak.app.domain.monthlyreport.MonthlyReportData
import kotlin.math.abs

/**
 * Draws the monthly report card onto a bitmap so it can be shared as a picture.
 * Drawn with the direction 2 «لوحة القيادة» tokens: white ground, one accent hue,
 * hairlines instead of boxes, tabular Western numerals.
 */
object MonthlyReportRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    private const val BG = "#FFFFFF"
    private const val INK = "#0B0E14"
    private const val INK2 = "#5B6270"
    private const val INK3 = "#8B929E"
    private const val HAIR = "#E4E7EC"
    private const val ACCENT = "#1E6BFF"

    fun render(
        data: MonthlyReportData,
        useArabicDigits: Boolean,
        isArabic: Boolean,
        currency: String = "EGP",
        categorySpends: List<CategorySpend> = emptyList(),
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor(BG))

        val gutter = 64f
        val inlineStart = WIDTH - gutter
        val inlineEnd = gutter

        fun paint(size: Float, color: String, bold: Boolean = false, align: Paint.Align = Paint.Align.RIGHT) = Paint().apply {
            this.color = Color.parseColor(color)
            textSize = size
            isAntiAlias = true
            textAlign = align
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        val heroHeight = 620f
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), heroHeight, Paint().apply {
            color = Color.parseColor(ACCENT)
            isAntiAlias = true
        })

        fun amount(minor: Long): String {
            val nf = java.text.NumberFormat.getNumberInstance(java.util.Locale.US)
            nf.minimumFractionDigits = 2
            nf.maximumFractionDigits = 2
            nf.isGroupingUsed = true
            return nf.format(minor / 100.0)
        }

        val heroLabel = paint(30f, "#FFFFFF", align = Paint.Align.RIGHT).apply { alpha = 190 }
        val heroNumber = paint(180f, "#FFFFFF", bold = true)
        val heroUnit = paint(38f, "#FFFFFF", align = Paint.Align.RIGHT).apply { alpha = 190 }
        val heroMeta = paint(30f, "#FFFFFF", align = Paint.Align.RIGHT).apply { alpha = 190 }
        val heroMetaEnd = paint(30f, "#FFFFFF", align = Paint.Align.LEFT).apply { alpha = 190 }

        canvas.drawText(
            if (isArabic) "صرفت في ${data.monthLabel}" else "Spent in ${data.monthLabelEn}",
            inlineStart,
            110f,
            heroLabel,
        )

        val totalText = amount(data.totalSpentMinor)
        canvas.drawText(totalText, inlineStart, 320f, heroNumber)
        val numberWidth = heroNumber.measureText(totalText)
        canvas.drawText("ج.م", inlineStart - numberWidth - 18f, 300f, heroUnit)

        // meter, anchored to the inline-start edge
        val trackTop = 390f
        val trackHeight = 12f
        val track = RectF(inlineEnd, trackTop, inlineStart, trackTop + trackHeight)
        canvas.drawRoundRect(track, 6f, 6f, Paint().apply {
            color = Color.parseColor("#FFFFFF")
            alpha = 72
            isAntiAlias = true
        })
        val ratio = data.budgetLimitMinor?.takeIf { it > 0L }
            ?.let { data.totalSpentMinor.toFloat() / it.toFloat() }?.coerceIn(0f, 1f) ?: 0f
        if (ratio > 0f) {
            val fillWidth = (inlineStart - inlineEnd) * ratio
            val fill = RectF(inlineStart - fillWidth, trackTop, inlineStart, trackTop + trackHeight)
            canvas.drawRoundRect(fill, 6f, 6f, Paint().apply {
                color = Color.parseColor("#FFFFFF")
                isAntiAlias = true
            })
        }

        canvas.drawText(
            if (isArabic) "صرفت ${amount(data.totalSpentMinor)}" else "Spent ${amount(data.totalSpentMinor)}",
            inlineStart,
            470f,
            heroMeta,
        )
        canvas.drawText(
            if (isArabic) "من ${data.budgetLimitMinor?.let { amount(it) } ?: "—"}" else "of ${data.budgetLimitMinor?.let { amount(it) } ?: "—"}",
            inlineEnd,
            470f,
            heroMetaEnd,
        )

        // readout grid, 2 x 2, hairlines as gaps
        val cellLabel = paint(26f, INK3)
        val cellValue = paint(46f, INK, bold = true)
        val cellMeta = paint(24f, INK3)
        val hairPaint = Paint().apply {
            color = Color.parseColor(HAIR)
            isAntiAlias = false
        }
        val gridTop = heroHeight
        val cellHeight = 150f
        val midX = WIDTH / 2f
        canvas.drawRect(0f, gridTop, WIDTH.toFloat(), gridTop + 2f, hairPaint)
        canvas.drawRect(midX - 1f, gridTop, midX + 1f, gridTop + cellHeight * 2, hairPaint)
        canvas.drawRect(0f, gridTop + cellHeight, WIDTH.toFloat(), gridTop + cellHeight + 2f, hairPaint)

        fun cell(column: Int, row: Int, label: String, value: String, meta: String? = null) {
            val x = if (column == 0) inlineStart else midX - gutter
            val top = gridTop + cellHeight * row
            val align = Paint.Align.RIGHT
            cellLabel.textAlign = align
            cellValue.textAlign = align
            cellMeta.textAlign = align
            canvas.drawText(label, x, top + 52f, cellLabel)
            canvas.drawText(value, x, top + 100f, cellValue)
            if (meta != null) canvas.drawText(meta, x, top + 134f, cellMeta)
        }

        val avg = if (data.elapsedDays > 0) data.totalSpentMinor / data.elapsedDays else 0L
        val changeText = if (data.previousMonthSpentMinor <= 0L) "—" else {
            val sign = if (data.changePercentVsPrevious > 0) "+" else ""
            "$sign${NumberFormatter.formatDouble(abs(data.changePercentVsPrevious), 1, useArabicDigits)}%"
        }
        cell(0, 0, if (isArabic) "متوسط اليوم" else "Daily average", amount(avg))
        cell(1, 0, if (isArabic) "أكبر بند" else "Biggest category", data.biggestCategory?.let { amount(it.amountMinor) } ?: "—", data.biggestCategory?.name)
        cell(0, 1, if (isArabic) "مقارنة بالشهر اللي فات" else "Vs last month", changeText)
        cell(1, 1, if (isArabic) "أيام بدون صرف" else "No-spend days", "${data.noSpendDays}")

        // category bars
        var y = gridTop + cellHeight * 2 + 80f
        val sectionTitle = paint(28f, INK, bold = true)
        canvas.drawText(if (isArabic) "البنود" else "Categories", inlineStart, y, sectionTitle)
        y += 60f
        val trackColor = Paint().apply {
            color = Color.parseColor(HAIR)
            isAntiAlias = true
        }
        val fillColor = Paint().apply {
            color = Color.parseColor(ACCENT)
            isAntiAlias = true
        }
        val catLabel = paint(30f, INK2)
        val catValue = paint(30f, INK)
        val cats = (if (categorySpends.isNotEmpty()) {
            categorySpends.sortedByDescending { it.amountMinor }
        } else {
            listOfNotNull(data.biggestCategory)
        }).take(5)
        val maxAmount = cats.firstOrNull()?.amountMinor ?: 0L
        cats.forEach { cat ->
            val labelWidth = 300f
            canvas.drawText(cat.name, inlineStart, y + 12f, catLabel)
            val barStart = inlineEnd + 320f
            val barEnd = inlineStart - labelWidth
            val barTop = y - 8f
            canvas.drawRoundRect(RectF(barStart, barTop, barEnd, barTop + 18f), 9f, 9f, trackColor)
            val r = if (maxAmount > 0L) (cat.amountMinor.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f) else 0f
            if (r > 0f) {
                val w = (barEnd - barStart) * r
                canvas.drawRoundRect(RectF(barEnd - w, barTop, barEnd, barTop + 18f), 9f, 9f, fillColor)
            }
            catValue.textAlign = Paint.Align.LEFT
            canvas.drawText(amount(cat.amountMinor), inlineEnd, y + 12f, catValue)
            y += 70f
        }

        val footer = paint(26f, INK3)
        canvas.drawText(
            if (isArabic) "كل الأرقام دي على الجهاز. مفيش داتا خرجت من الموبايل." else "Every figure stays on the device.",
            inlineStart,
            HEIGHT - 60f,
            footer,
        )
        val wordmark = paint(26f, ACCENT, bold = true)
        canvas.drawText(if (isArabic) "قرشك" else "Qirshak", inlineEnd, HEIGHT - 60f, wordmark.apply { textAlign = Paint.Align.LEFT })

        return bitmap
    }
}
