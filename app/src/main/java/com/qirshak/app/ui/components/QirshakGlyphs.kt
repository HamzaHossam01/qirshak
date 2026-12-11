package com.qirshak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * أيقونات قرشك المرسومة بإيدينا: خط واحد، سماكة واحدة، أطراف مدوّرة، على شبكة 24×24.
 * مش أيقونات جاهزة، ومفيش حروف جواها.
 */
enum class QirshakGlyph { Savings, Gold, Stats, Rules, Bank, Shield }

@Composable
fun QirshakGlyphIcon(
    glyph: QirshakGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        drawGlyph(glyph, tint)
    }
}

private fun DrawScope.drawGlyph(glyph: QirshakGlyph, tint: Color) {
    val s = this.size.minDimension
    val stroke = s * 0.085f
    val line = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    fun seg(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(tint, p(x1, y1), p(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)

    when (glyph) {
        // حصالة: جسم مستدير + غطا + عملة داخلها
        QirshakGlyph.Savings -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.10f, 0.26f),
                size = Size(0.80f * s, 0.66f * s),
                cornerRadius = CornerRadius(0.16f * s, 0.16f * s),
                style = line,
            )
            seg(0.34f, 0.26f, 0.66f, 0.26f)
            drawCircle(tint, radius = 0.11f * s, center = p(0.50f, 0.58f), style = Stroke(width = stroke * 0.9f))
        }
        // سبيكة ذهب
        QirshakGlyph.Gold -> {
            val ingot = Path().apply {
                moveTo(0.16f * s, 0.66f * s)
                lineTo(0.32f * s, 0.38f * s)
                lineTo(0.68f * s, 0.38f * s)
                lineTo(0.84f * s, 0.66f * s)
                close()
            }
            drawPath(ingot, tint, style = line)
            seg(0.24f, 0.82f, 0.76f, 0.82f)
        }
        // أعمدة إحصائية
        QirshakGlyph.Stats -> {
            seg(0.14f, 0.82f, 0.86f, 0.82f)
            seg(0.30f, 0.82f, 0.30f, 0.58f)
            seg(0.50f, 0.82f, 0.50f, 0.34f)
            seg(0.70f, 0.82f, 0.70f, 0.48f)
        }
        // ورقة قواعد: إطار + سطرين
        QirshakGlyph.Rules -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.20f, 0.12f),
                size = Size(0.60f * s, 0.76f * s),
                cornerRadius = CornerRadius(0.10f * s, 0.10f * s),
                style = line,
            )
            seg(0.34f, 0.40f, 0.66f, 0.40f)
            seg(0.34f, 0.60f, 0.58f, 0.60f)
        }
        // بنك: مثلث + أعمدة + قاعدة
        QirshakGlyph.Bank -> {
            val roof = Path().apply {
                moveTo(0.12f * s, 0.38f * s)
                lineTo(0.50f * s, 0.16f * s)
                lineTo(0.88f * s, 0.38f * s)
                close()
            }
            drawPath(roof, tint, style = line)
            seg(0.26f, 0.46f, 0.26f, 0.72f)
            seg(0.50f, 0.46f, 0.50f, 0.72f)
            seg(0.74f, 0.46f, 0.74f, 0.72f)
            seg(0.14f, 0.84f, 0.86f, 0.84f)
        }
        // درع
        QirshakGlyph.Shield -> {
            val shield = Path().apply {
                moveTo(0.50f * s, 0.12f * s)
                lineTo(0.82f * s, 0.26f * s)
                lineTo(0.82f * s, 0.52f * s)
                cubicTo(0.82f * s, 0.74f * s, 0.66f * s, 0.84f * s, 0.50f * s, 0.90f * s)
                cubicTo(0.34f * s, 0.84f * s, 0.18f * s, 0.74f * s, 0.18f * s, 0.52f * s)
                lineTo(0.18f * s, 0.26f * s)
                close()
            }
            drawPath(shield, tint, style = line)
            drawCircle(tint, radius = 0.08f * s, center = p(0.50f, 0.50f), style = Stroke(width = stroke * 0.9f))
        }
    }
}
