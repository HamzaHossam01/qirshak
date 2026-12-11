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
enum class QirshakGlyph {
    Savings, Gold, Stats, Rules, Bank, Shield,
    Restaurant, Cart, Car, Fuel, Receipt, Wifi, Home, Medical, School, Movie,
    Clothes, Heart, Calendar, Swap, Atm, Cash, Incoming, Generic,
}

/** مفتاح التصنيف في الداتابيز → أيقونة قرشك المرسومة. */
fun categoryGlyph(key: String): QirshakGlyph = when (key) {
    "restaurant", "food", "cafe" -> QirshakGlyph.Restaurant
    "shopping_cart", "cart", "shopping" -> QirshakGlyph.Cart
    "directions_car", "car", "transport" -> QirshakGlyph.Car
    "local_gas_station" -> QirshakGlyph.Fuel
    "receipt_long", "receipt", "bills" -> QirshakGlyph.Receipt
    "wifi" -> QirshakGlyph.Wifi
    "home", "house" -> QirshakGlyph.Home
    "medical_services" -> QirshakGlyph.Medical
    "school" -> QirshakGlyph.School
    "movie" -> QirshakGlyph.Movie
    "checkroom" -> QirshakGlyph.Clothes
    "volunteer_activism" -> QirshakGlyph.Heart
    "calendar_month", "calendar" -> QirshakGlyph.Calendar
    "swap_horiz" -> QirshakGlyph.Swap
    "atm" -> QirshakGlyph.Atm
    "payments", "cash" -> QirshakGlyph.Cash
    "call_received" -> QirshakGlyph.Incoming
    "savings" -> QirshakGlyph.Savings
    else -> QirshakGlyph.Generic
}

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
        // مطعم: شوكة وسكينة
        QirshakGlyph.Restaurant -> {
            seg(0.34f, 0.14f, 0.34f, 0.86f)
            seg(0.24f, 0.14f, 0.24f, 0.40f)
            seg(0.44f, 0.14f, 0.44f, 0.40f)
            seg(0.24f, 0.40f, 0.44f, 0.40f)
            seg(0.68f, 0.14f, 0.68f, 0.86f)
            seg(0.68f, 0.14f, 0.80f, 0.34f)
            seg(0.80f, 0.34f, 0.68f, 0.52f)
        }
        // عربة تسوق
        QirshakGlyph.Cart -> {
            seg(0.12f, 0.18f, 0.24f, 0.18f)
            seg(0.24f, 0.18f, 0.34f, 0.66f)
            seg(0.34f, 0.66f, 0.80f, 0.66f)
            seg(0.26f, 0.30f, 0.84f, 0.30f)
            drawCircle(tint, radius = 0.07f * s, center = p(0.40f, 0.82f), style = Stroke(width = stroke * 0.9f))
            drawCircle(tint, radius = 0.07f * s, center = p(0.74f, 0.82f), style = Stroke(width = stroke * 0.9f))
        }
        // عربية
        QirshakGlyph.Car -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.12f, 0.46f),
                size = Size(0.76f * s, 0.28f * s),
                cornerRadius = CornerRadius(0.08f * s, 0.08f * s),
                style = line,
            )
            seg(0.28f, 0.46f, 0.40f, 0.28f)
            seg(0.40f, 0.28f, 0.66f, 0.28f)
            seg(0.66f, 0.28f, 0.76f, 0.46f)
            drawCircle(tint, radius = 0.07f * s, center = p(0.30f, 0.76f), style = Stroke(width = stroke * 0.9f))
            drawCircle(tint, radius = 0.07f * s, center = p(0.70f, 0.76f), style = Stroke(width = stroke * 0.9f))
        }
        // بنزين: مضخة
        QirshakGlyph.Fuel -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.20f, 0.16f),
                size = Size(0.40f * s, 0.68f * s),
                cornerRadius = CornerRadius(0.08f * s, 0.08f * s),
                style = line,
            )
            seg(0.20f, 0.36f, 0.60f, 0.36f)
            seg(0.60f, 0.30f, 0.76f, 0.44f)
            seg(0.76f, 0.44f, 0.76f, 0.66f)
        }
        // فاتورة
        QirshakGlyph.Receipt -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.24f, 0.12f),
                size = Size(0.52f * s, 0.76f * s),
                cornerRadius = CornerRadius(0.08f * s, 0.08f * s),
                style = line,
            )
            seg(0.36f, 0.36f, 0.64f, 0.36f)
            seg(0.36f, 0.52f, 0.64f, 0.52f)
            seg(0.36f, 0.68f, 0.54f, 0.68f)
        }
        // واي فاي
        QirshakGlyph.Wifi -> {
            drawArc(
                color = tint,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = p(0.18f, 0.26f),
                size = Size(0.64f * s, 0.64f * s),
                style = line,
            )
            drawArc(
                color = tint,
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = p(0.32f, 0.44f),
                size = Size(0.36f * s, 0.36f * s),
                style = line,
            )
            drawCircle(tint, radius = 0.06f * s, center = p(0.50f, 0.74f))
        }
        // بيت
        QirshakGlyph.Home -> {
            seg(0.14f, 0.50f, 0.50f, 0.18f)
            seg(0.50f, 0.18f, 0.86f, 0.50f)
            seg(0.24f, 0.46f, 0.24f, 0.84f)
            seg(0.76f, 0.46f, 0.76f, 0.84f)
            seg(0.24f, 0.84f, 0.76f, 0.84f)
        }
        // صحة: صليب
        QirshakGlyph.Medical -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.16f, 0.16f),
                size = Size(0.68f * s, 0.68f * s),
                cornerRadius = CornerRadius(0.14f * s, 0.14f * s),
                style = line,
            )
            seg(0.50f, 0.34f, 0.50f, 0.66f)
            seg(0.34f, 0.50f, 0.66f, 0.50f)
        }
        // تعليم: قبعة
        QirshakGlyph.School -> {
            val cap = Path().apply {
                moveTo(0.12f * s, 0.40f * s)
                lineTo(0.50f * s, 0.22f * s)
                lineTo(0.88f * s, 0.40f * s)
                lineTo(0.50f * s, 0.58f * s)
                close()
            }
            drawPath(cap, tint, style = line)
            seg(0.30f, 0.50f, 0.30f, 0.70f)
            seg(0.70f, 0.50f, 0.70f, 0.70f)
        }
        // سينما: تذكرة
        QirshakGlyph.Movie -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.14f, 0.28f),
                size = Size(0.72f * s, 0.44f * s),
                cornerRadius = CornerRadius(0.10f * s, 0.10f * s),
                style = line,
            )
            drawCircle(tint, radius = 0.06f * s, center = p(0.34f, 0.50f), style = Stroke(width = stroke * 0.8f))
            drawCircle(tint, radius = 0.06f * s, center = p(0.50f, 0.50f), style = Stroke(width = stroke * 0.8f))
            drawCircle(tint, radius = 0.06f * s, center = p(0.66f, 0.50f), style = Stroke(width = stroke * 0.8f))
        }
        // هدوم: علاقة
        QirshakGlyph.Clothes -> {
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = p(0.40f, 0.14f),
                size = Size(0.20f * s, 0.20f * s),
                style = line,
            )
            seg(0.50f, 0.34f, 0.50f, 0.44f)
            seg(0.50f, 0.44f, 0.16f, 0.70f)
            seg(0.16f, 0.70f, 0.84f, 0.70f)
            seg(0.84f, 0.70f, 0.50f, 0.44f)
        }
        // تبرع: قلب
        QirshakGlyph.Heart -> {
            val heart = Path().apply {
                moveTo(0.50f * s, 0.82f * s)
                cubicTo(0.10f * s, 0.56f * s, 0.16f * s, 0.20f * s, 0.50f * s, 0.34f * s)
                cubicTo(0.84f * s, 0.20f * s, 0.90f * s, 0.56f * s, 0.50f * s, 0.82f * s)
                close()
            }
            drawPath(heart, tint, style = line)
        }
        // تقويم
        QirshakGlyph.Calendar -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.16f, 0.22f),
                size = Size(0.68f * s, 0.62f * s),
                cornerRadius = CornerRadius(0.10f * s, 0.10f * s),
                style = line,
            )
            seg(0.16f, 0.40f, 0.84f, 0.40f)
            seg(0.34f, 0.14f, 0.34f, 0.30f)
            seg(0.66f, 0.14f, 0.66f, 0.30f)
        }
        // تحويل: سهمين
        QirshakGlyph.Swap -> {
            seg(0.16f, 0.36f, 0.80f, 0.36f)
            seg(0.80f, 0.36f, 0.66f, 0.22f)
            seg(0.16f, 0.64f, 0.80f, 0.64f)
            seg(0.16f, 0.64f, 0.30f, 0.78f)
        }
        // ماكينة: كارت + شاشة
        QirshakGlyph.Atm -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.14f, 0.24f),
                size = Size(0.72f * s, 0.52f * s),
                cornerRadius = CornerRadius(0.10f * s, 0.10f * s),
                style = line,
            )
            seg(0.14f, 0.40f, 0.86f, 0.40f)
            seg(0.28f, 0.62f, 0.48f, 0.62f)
        }
        // فلوس: ورقة نقدية
        QirshakGlyph.Cash -> {
            drawRoundRect(
                color = tint,
                topLeft = p(0.12f, 0.30f),
                size = Size(0.76f * s, 0.40f * s),
                cornerRadius = CornerRadius(0.08f * s, 0.08f * s),
                style = line,
            )
            drawCircle(tint, radius = 0.09f * s, center = p(0.50f, 0.50f), style = Stroke(width = stroke * 0.85f))
        }
        // دخل: سهم داخل
        QirshakGlyph.Incoming -> {
            seg(0.24f, 0.24f, 0.72f, 0.72f)
            seg(0.72f, 0.72f, 0.44f, 0.72f)
            seg(0.72f, 0.72f, 0.72f, 0.44f)
        }
        // تصنيف عام
        QirshakGlyph.Generic -> {
            drawCircle(tint, radius = 0.09f * s, center = p(0.32f, 0.32f), style = Stroke(width = stroke * 0.9f))
            drawCircle(tint, radius = 0.09f * s, center = p(0.68f, 0.32f), style = Stroke(width = stroke * 0.9f))
            drawCircle(tint, radius = 0.09f * s, center = p(0.32f, 0.68f), style = Stroke(width = stroke * 0.9f))
            drawCircle(tint, radius = 0.09f * s, center = p(0.68f, 0.68f), style = Stroke(width = stroke * 0.9f))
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
