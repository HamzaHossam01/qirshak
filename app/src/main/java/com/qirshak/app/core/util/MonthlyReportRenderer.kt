package com.qirshak.app.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.qirshak.app.domain.monthlyreport.MonthlyReportData

/**
 * Draws the monthly report card onto a bitmap so it can be shared as a picture.
 * Everything is drawn on the device; no network, no server.
 */
object MonthlyReportRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun render(
        data: MonthlyReportData,
        useArabicDigits: Boolean,
        isArabic: Boolean,
        currency: String = "EGP",
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#0B1220"))

        val card = Paint().apply {
            color = Color.parseColor("#13203A")
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(60f, 60f, WIDTH - 60f, HEIGHT - 60f), 48f, 48f, card)

        val title = Paint().apply {
            color = Color.parseColor("#7FC4FF")
            textSize = 44f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val big = Paint().apply {
            color = Color.WHITE
            textSize = 120f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val label = Paint().apply {
            color = Color.parseColor("#9FB3D1")
            textSize = 38f
            isAntiAlias = true
        }
        val value = Paint().apply {
            color = Color.WHITE
            textSize = 46f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val right = WIDTH - 140f
        val left = 140f
        fun amount(minor: Long) = NumberFormatter.formatMinorAmount(minor, currency, useArabicDigits)

        canvas.drawText(if (isArabic) data.monthLabel else data.monthLabelEn, left, 200f, title)
        canvas.drawText(amount(data.totalSpentMinor), left, 340f, big)
        canvas.drawText(if (isArabic) "إجمالي المصروف" else "Total spent", left, 400f, label)

        var y = 520f
        fun row(text: String, textValue: String) {
            canvas.drawText(text, left, y, label)
            canvas.drawText(textValue, right - value.measureText(textValue), y, value)
            y += 110f
        }

        row(
            if (isArabic) "أكبر فئة" else "Biggest category",
            data.biggestCategory?.name ?: "—",
        )
        row(
            if (isArabic) "أيام من غير صرف" else "No-spend days",
            "${data.noSpendDays} / ${data.elapsedDays}",
        )
        if (data.budgetLimitMinor != null) {
            row(
                if (isArabic) "وفرت من الميزانية" else "Saved vs budget",
                amount(data.savedVsBudgetMinor),
            )
        }
        row(
            if (isArabic) "مقارنة بالشهر اللي فات" else "Vs last month",
            if (data.previousMonthSpentMinor <= 0L) "—" else {
                val sign = if (data.changePercentVsPrevious > 0) "+" else ""
                "$sign${NumberFormatter.formatDouble(kotlin.math.abs(data.changePercentVsPrevious), 0, useArabicDigits)}%"
            },
        )

        val footer = Paint().apply {
            color = Color.parseColor("#5C7091")
            textSize = 32f
            isAntiAlias = true
        }
        canvas.drawText(if (isArabic) "قرشك" else "Qirshak", left, HEIGHT - 120f, footer)
        return bitmap
    }
}
