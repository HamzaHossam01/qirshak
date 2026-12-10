package com.qirshak.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.qirshak.app.R

@OptIn(ExperimentalTextApi::class)
val ReadexProFontFamily = FontFamily(
    Font(
        resId = R.font.readex_pro,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.readex_pro,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.readex_pro,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.readex_pro,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.readex_pro,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

@OptIn(ExperimentalTextApi::class)
val NotoKufiArabicFontFamily = FontFamily(
    Font(
        resId = R.font.noto_kufi_arabic,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.noto_kufi_arabic,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.noto_kufi_arabic,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.noto_kufi_arabic,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = R.font.noto_kufi_arabic,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(FontVariation.weight(900)),
    ),
)

fun qirshakAmountStyle(isArabic: Boolean): TextStyle = TextStyle(
    fontFamily = ReadexProFontFamily,
    fontWeight = FontWeight.Black,
    fontSize = 34.sp,
    lineHeight = 42.sp,
)

val QirshakAmountStyle = qirshakAmountStyle(isArabic = true)

fun qirshakTypography(isArabic: Boolean): Typography {
    val family = ReadexProFontFamily
    fun t(size: Float, line: Float, weight: FontWeight) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
    )
    return Typography(
        displayLarge = t(32f, 38f, FontWeight.Medium),
        displayMedium = t(27f, 33f, FontWeight.Medium),
        displaySmall = t(23f, 29f, FontWeight.Medium),
        headlineLarge = t(21f, 27f, FontWeight.Medium),
        headlineMedium = t(19f, 25f, FontWeight.Medium),
        headlineSmall = t(17f, 23f, FontWeight.Medium),
        titleLarge = t(17f, 23f, FontWeight.Medium),
        titleMedium = t(15f, 20f, FontWeight.Medium),
        titleSmall = t(13f, 17f, FontWeight.Medium),
        bodyLarge = t(14.5f, 21f, FontWeight.Normal),
        bodyMedium = t(13.5f, 19f, FontWeight.Normal),
        bodySmall = t(11.5f, 16f, FontWeight.Normal),
        labelLarge = t(12.5f, 17f, FontWeight.Medium),
        labelMedium = t(11.5f, 15f, FontWeight.Medium),
        labelSmall = t(10.5f, 14f, FontWeight.Normal),
    )
}

val Typography = qirshakTypography(isArabic = true)
