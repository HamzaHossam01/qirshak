package com.qirshak.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Direction 2 «لوحة القيادة» colour tokens.
 * One accent hue only. No elevation, no shadows: hairlines are the only separator.
 */
@Immutable
data class DashColors(
    val bg: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val hair: Color,
    val hair2: Color,
    val accent: Color,
    val heroBg: Color,
    val heroInk: Color,
    val heroInk2: Color,
    val heroTrack: Color,
    val meterFill: Color,
    val navBg: Color,
    val isDark: Boolean,
)

val DashLightColors = DashColors(
    bg = Color(0xFFFFFFFF),
    ink = Color(0xFF0B0E14),
    ink2 = Color(0xFF5B6270),
    ink3 = Color(0xFF8B929E),
    hair = Color(0xFFE4E7EC),
    hair2 = Color(0xFFD3D8E0),
    accent = Color(0xFF1E6BFF),
    heroBg = Color(0xFF1E6BFF),
    heroInk = Color(0xFFFFFFFF),
    heroInk2 = Color(0xFFFFFFFF).copy(alpha = 0.74f),
    heroTrack = Color(0xFFFFFFFF).copy(alpha = 0.28f),
    meterFill = Color(0xFFFFFFFF),
    navBg = Color(0xFFFFFFFF),
    isDark = false,
)

val DashDarkColors = DashColors(
    bg = Color(0xFF08090C),
    ink = Color(0xFFF2F3F5),
    ink2 = Color(0xFF9BA2AE),
    ink3 = Color(0xFF6B7280),
    hair = Color(0xFF1B1E24),
    hair2 = Color(0xFF2A2F37),
    accent = Color(0xFF4C86FF),
    heroBg = Color(0xFF11141A),
    heroInk = Color(0xFFF2F3F5),
    heroInk2 = Color(0xFF9BA2AE),
    heroTrack = Color(0xFF232830),
    meterFill = Color(0xFF4C86FF),
    navBg = Color(0xFF08090C),
    isDark = true,
)

val LocalDashColors = staticCompositionLocalOf { DashLightColors }

/** Type scale from the direction 2 spec (sp / weight). Tabular figures everywhere. */
object DashType {
    private val base = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontFeatureSettings = "tnum",
    )

    val heroNumber = base.copy(fontSize = 70.sp, lineHeight = 70.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.03f).em)
    val heroNumberCompact = base.copy(fontSize = 54.sp, lineHeight = 54.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.03f).em)
    val heroNumberSmall = base.copy(fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.03f).em)
    val heroUnit = base.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val heroLabel = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
    val heroMeta = base.copy(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)

    val cellValue = base.copy(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02f).em)
    val cellLabel = base.copy(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)
    val cellMeta = base.copy(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)

    val sectionTitle = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
    val sectionAction = base.copy(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)

    val rowTitle = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
    val rowSubtitle = base.copy(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)
    val rowAmount = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.01f).em)

    val upcomingTitle = base.copy(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val upcomingSub = base.copy(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)
    val upcomingAmount = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)

    val billLabel = base.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Normal)
    val billValue = base.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)

    val catLabel = base.copy(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)
    val catAmount = base.copy(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
    val catPct = base.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Normal)

    val button = base.copy(fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val note = base.copy(fontSize = 10.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)
    val wordmark = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
    val date = base.copy(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
    val navLabel = base.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Normal)
    val navLabelActive = base.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold)
}
