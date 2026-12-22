package com.qirshak.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.data.preferences.ThemeMode

@Immutable
data class QirshakExtendedColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val gold: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroSecondary: Color,
    val heroPillContainer: Color,
    val progressTrack: Color,
    val isDark: Boolean,
    val isPureWhite: Boolean,
)

val LocalQirshakColors = staticCompositionLocalOf {
    QirshakExtendedColors(
        income = QirshakIncomeLight,
        expense = QirshakExpenseLight,
        warning = QirshakWarningLight,
        gold = QirshakGoldLight,
        heroStart = QirshakGreenBright,
        heroEnd = QirshakGreenDeep,
        onHero = QirshakDarkInk,
        onHeroSecondary = QirshakDarkInk,
        heroPillContainer = QirshakDarkInk.copy(alpha = 0.10f),
        progressTrack = QirshakLightProgressTrack,
        isDark = false,
        isPureWhite = false,
    )
}

internal val LightColorScheme = lightColorScheme(
    primary = QirshakAccent,
    onPrimary = QirshakPureWhite,
    primaryContainer = QirshakGreenContainerLight,
    onPrimaryContainer = QirshakGreenOnContainerLight,
    secondary = QirshakSecondaryLight,
    onSecondary = QirshakPureWhite,
    secondaryContainer = QirshakSecondaryContainerLight,
    onSecondaryContainer = QirshakSecondaryOnContainerLight,
    tertiary = QirshakTertiaryLight,
    onTertiary = QirshakPureWhite,
    tertiaryContainer = QirshakTertiaryContainerLight,
    onTertiaryContainer = QirshakTertiaryOnContainerLight,
    error = QirshakExpenseLight,
    onError = QirshakPureWhite,
    errorContainer = QirshakErrorContainerLight,
    onErrorContainer = QirshakOnErrorContainerLight,
    background = QirshakLightBackground,
    onBackground = QirshakLightTextPrimary,
    surface = QirshakLightBackground,
    onSurface = QirshakLightTextPrimary,
    surfaceVariant = QirshakLightCard,
    onSurfaceVariant = QirshakLightTextSecondary,
    surfaceContainerLowest = QirshakPureWhite,
    surfaceContainerLow = QirshakLightBackground,
    surfaceContainer = QirshakLightBackground,
    surfaceContainerHigh = QirshakLightCardHigh,
    surfaceContainerHighest = QirshakLightProgressTrack,
    outline = QirshakLightOutline,
    outlineVariant = QirshakLightProgressTrack,
)

internal val PureWhiteColorScheme = lightColorScheme(
    primary = QirshakAccent,
    onPrimary = QirshakPureWhite,
    primaryContainer = QirshakGreenContainerLight,
    onPrimaryContainer = QirshakGreenOnContainerLight,
    secondary = QirshakSecondaryLight,
    onSecondary = QirshakPureWhite,
    secondaryContainer = QirshakSecondaryContainerLight,
    onSecondaryContainer = QirshakSecondaryOnContainerLight,
    tertiary = QirshakTertiaryLight,
    onTertiary = QirshakPureWhite,
    tertiaryContainer = QirshakTertiaryContainerLight,
    onTertiaryContainer = QirshakTertiaryOnContainerLight,
    error = QirshakExpenseLight,
    onError = QirshakPureWhite,
    errorContainer = QirshakErrorContainerLight,
    onErrorContainer = QirshakOnErrorContainerLight,
    background = QirshakPureWhite,
    onBackground = QirshakLightTextPrimary,
    surface = QirshakPureWhite,
    onSurface = QirshakLightTextPrimary,
    surfaceVariant = QirshakPureWhiteSurfaceLow,
    onSurfaceVariant = QirshakLightTextSecondary,
    surfaceContainerLowest = QirshakPureWhite,
    surfaceContainerLow = QirshakPureWhite,
    surfaceContainer = QirshakPureWhite,
    surfaceContainerHigh = QirshakPureWhiteSurfaceHigh,
    surfaceContainerHighest = QirshakLightProgressTrack,
    outline = QirshakLightOutline,
    outlineVariant = QirshakLightProgressTrack,
)

internal val DarkColorScheme = darkColorScheme(
    primary = QirshakAccentDark,
    onPrimary = QirshakDarkInk,
    primaryContainer = QirshakGreenContainerDark,
    onPrimaryContainer = QirshakGreenOnContainerDark,
    secondary = QirshakSecondaryDark,
    onSecondary = QirshakDarkInk,
    secondaryContainer = QirshakSecondaryContainerDark,
    onSecondaryContainer = QirshakSecondaryOnContainerDark,
    tertiary = QirshakTertiaryDark,
    onTertiary = QirshakDarkInk,
    tertiaryContainer = QirshakTertiaryContainerDark,
    onTertiaryContainer = QirshakTertiaryOnContainerDark,
    error = QirshakDueErrorDark,
    onError = QirshakDarkInk,
    errorContainer = QirshakErrorContainerDark,
    onErrorContainer = QirshakOnErrorContainerDark,
    background = QirshakDarkBackground,
    onBackground = QirshakDarkTextPrimary,
    surface = QirshakDarkBackground,
    onSurface = QirshakDarkTextPrimary,
    surfaceVariant = QirshakDarkSurfaceVariant,
    onSurfaceVariant = QirshakDarkTextSecondary,
    surfaceContainerLowest = QirshakDarkBackground,
    surfaceContainerLow = QirshakDarkBackground,
    surfaceContainer = QirshakDarkBackground,
    surfaceContainerHigh = QirshakDarkCardHigh,
    surfaceContainerHighest = QirshakDarkProgressTrack,
    outline = QirshakDarkOutline,
    outlineVariant = QirshakDarkProgressTrack,
)

/** Direction 2 containers are flat blocks with hairline rules, not rounded cards. */
fun qirshakShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

// The UI tests drive the app by its test tags. Android only exposes a tag to the
// accessibility tree (and so to adb, uiautomator and Maestro) when the tree is told
// to treat tags as resource ids; without this every tag is invisible from outside.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun QirshakTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.PURE_WHITE -> false
    }
    val isPureWhite = themeMode == ThemeMode.PURE_WHITE

    val colorScheme = when {
        useDark -> DarkColorScheme
        isPureWhite -> PureWhiteColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (useDark) {
        QirshakExtendedColors(
            income = QirshakIncomeDark,
            expense = QirshakExpenseDark,
            warning = QirshakWarningDark,
            gold = QirshakGoldDark,
            heroStart = QirshakGreenBright,
            heroEnd = QirshakGreenDeep,
            onHero = QirshakDarkInk,
            onHeroSecondary = QirshakDarkInk.copy(alpha = 0.85f),
            heroPillContainer = QirshakDarkInk.copy(alpha = 0.12f),
            progressTrack = QirshakDarkProgressTrack,
            isDark = true,
            isPureWhite = false,
        )
    } else {
        QirshakExtendedColors(
            income = QirshakIncomeLight,
            expense = QirshakExpenseLight,
            warning = QirshakWarningLight,
            gold = QirshakGoldLight,
            heroStart = QirshakGreenBright,
            heroEnd = QirshakGreenDeep,
            onHero = QirshakDarkInk,
            onHeroSecondary = QirshakDarkInk.copy(alpha = 0.85f),
            heroPillContainer = QirshakDarkInk.copy(alpha = 0.10f),
            progressTrack = QirshakLightProgressTrack,
            isDark = false,
            isPureWhite = isPureWhite,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val config = LocalConfiguration.current
    val isArabic = LocaleController.isArabicConfiguration(config)
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalQirshakColors provides extendedColors,
        LocalDashColors provides if (useDark) DashDarkColors else DashLightColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = qirshakTypography(isArabic = isArabic),
            shapes = qirshakShapes(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
            ) {
                content()
            }
        }
    }
}
