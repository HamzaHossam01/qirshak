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
 * Money Emerald واحد للتفاعل، والذهبي المطفي للبطاقات المهمة والأيقونات المميزة.
 * No elevation, no shadows: hairlines are the only separator.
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
    val gold: Color,
    val goldDim: Color,
    val heroBg: Color,
    val heroInk: Color,
    val heroInk2: Color,
    val heroTrack: Color,
    val meterFill: Color,
    val navBg: Color,
    val isDark: Boolean,
)

val DashLightColors = DashColors(
    bg = Color(0xFFF3F6F4),
    ink = Color(0xFF0D1311),
    ink2 = Color(0xFF4A5A54),
    ink3 = Color(0xFF8FA39C),
    hair = Color(0xFFDCE6E1),
    hair2 = Color(0xFFC9D6D0),
    accent = Color(0xFF07734F),
    gold = Color(0xFF8A6A2A),
    goldDim = Color(0xFFB79C61),
    heroBg = Color(0xFFFFFFFF),
    heroInk = Color(0xFF0D1311),
    heroInk2 = Color(0xFF4A5A54),
    heroTrack = Color(0xFFDCE6E1),
    meterFill = Color(0xFF07734F),
    navBg = Color(0xFFFFFFFF),
    isDark = false,
)

val DashDarkColors = DashColors(
    bg = Color(0xFF0D1311),
    ink = Color(0xFFF3F5F4),
    ink2 = Color(0xFF8FA39C),
    ink3 = Color(0xFF6E7F79),
    hair = Color(0xFF1F2B27),
    hair2 = Color(0xFF2A3A34),
    accent = Color(0xFF10B981),
    gold = Color(0xFFD4AF37),
    goldDim = Color(0xFF8A7433),
    heroBg = Color(0xFF16201D),
    heroInk = Color(0xFFF3F5F4),
    heroInk2 = Color(0xFF8FA39C),
    heroTrack = Color(0xFF24322D),
    meterFill = Color(0xFF10B981),
    navBg = Color(0xFF0D1311),
    isDark = true,
)

val LocalDashColors = staticCompositionLocalOf { DashLightColors }

/** Type scale from the direction 2 spec (sp / weight). Tabular figures everywhere. */
object DashType {
    private val base = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontFeatureSettings = "tnum",
    )

    // الأرقام عريضة وبمسافات مريحة: شيلنا التقريب السلبي اللي كان بيلزق الأرقام في بعضها.
    val heroNumber = base.copy(fontSize = 68.sp, lineHeight = 74.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.em)
    val heroNumberCompact = base.copy(fontSize = 52.sp, lineHeight = 58.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.em)
    val heroNumberSmall = base.copy(fontSize = 43.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.em)
    val heroUnit = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
    val heroLabel = base.copy(fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val heroMeta = base.copy(fontSize = 10.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)

    val cellValue = base.copy(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.em)
    val cellLabel = base.copy(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
    val cellMeta = base.copy(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)

    val sectionTitle = base.copy(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    val sectionAction = base.copy(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)

    val rowTitle = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val rowSubtitle = base.copy(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
    val rowAmount = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.em)

    val upcomingTitle = base.copy(fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
    val upcomingSub = base.copy(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
    val upcomingAmount = base.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)

    val billLabel = base.copy(fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)
    val billValue = base.copy(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)

    val catLabel = base.copy(fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val catAmount = base.copy(fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val catPct = base.copy(fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)

    val button = base.copy(fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
    val note = base.copy(fontSize = 10.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)
    val wordmark = base.copy(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
    val date = base.copy(fontSize = 10.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)
    val navLabel = base.copy(fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Normal)
    val navLabelActive = base.copy(fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold)
}
