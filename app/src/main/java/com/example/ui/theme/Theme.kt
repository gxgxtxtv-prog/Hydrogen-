package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalIsAmoledMode = staticCompositionLocalOf { false }

@Immutable
data class SanctuaryBorderColors(
    val isAmoled: Boolean,
    val primary: Color,
    val gold: Color,
    val outline: Color
)

@Immutable
data class SanctuaryHeroColors(
    val backdropTop: Color,
    val backdropMid: Color,
    val backdropBottom: Color,
    val libraryTop: Color,
    val libraryMid: Color,
    val libraryEnd: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val goldAccent: Color,
    val onGoldAccent: Color,
    val emeraldGlow: Color,
    val onEmeraldGlow: Color,
    val glassSurface: Color,
    val glassBorder: Color
)

object SanctuarySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object SanctuaryRadius {
    val xs = 10.dp
    val sm = 14.dp
    val md = 18.dp
    val lg = 22.dp
    val xl = 28.dp
    val hero = 30.dp
}

private val LightSanctuaryHeroColors = SanctuaryHeroColors(
    backdropTop = Color(0xD80E3C34),
    backdropMid = Color(0xC60B2F28),
    backdropBottom = Color(0xED08231E),
    libraryTop = Color(0xEB0E3A32),
    libraryMid = Color(0xD612483E),
    libraryEnd = Color(0x94165347),
    inkPrimary = Color(0xFFFCFBF7),
    inkSecondary = Color(0xFFE7EDE9),
    inkMuted = Color(0xFFCDE0D9),
    goldAccent = Color(0xFFE7C478),
    onGoldAccent = Color(0xFF1F1604),
    emeraldGlow = Color(0xFF5FE2BA),
    onEmeraldGlow = Color(0xFF042119),
    glassSurface = Color.White.copy(alpha = 0.13f),
    glassBorder = Color.White.copy(alpha = 0.20f)
)

private val DarkSanctuaryHeroColors = SanctuaryHeroColors(
    backdropTop = Color(0xD80B1C1E),
    backdropMid = Color(0xC40D2726),
    backdropBottom = Color(0xF0081617),
    libraryTop = Color(0xEB0B1B1B),
    libraryMid = Color(0xD4102A28),
    libraryEnd = Color(0x8E14322F),
    inkPrimary = Color(0xFFF6F4EE),
    inkSecondary = Color(0xFFDDE5E2),
    inkMuted = Color(0xFFBAC8C3),
    goldAccent = CalmGold,
    onGoldAccent = Color(0xFF1E1605),
    emeraldGlow = PremiumGreen,
    onEmeraldGlow = Color(0xFF052119),
    glassSurface = Color.White.copy(alpha = 0.10f),
    glassBorder = Color.White.copy(alpha = 0.16f)
)

private val AmoledSanctuaryHeroColors = SanctuaryHeroColors(
    backdropTop = Color(0xDC061011),
    backdropMid = Color(0xCC081819),
    backdropBottom = Color(0xF5040A0B),
    libraryTop = Color(0xEE061011),
    libraryMid = Color(0xD80B1D1D),
    libraryEnd = Color(0x900E2423),
    inkPrimary = AmoledWarmWhite,
    inkSecondary = Color(0xFFE2E6E4),
    inkMuted = AmoledMutedInk,
    goldAccent = AmoledGoldRadiant,
    onGoldAccent = Color(0xFF1C1404),
    emeraldGlow = AmoledEmeraldGlow,
    onEmeraldGlow = Color(0xFF031913),
    glassSurface = Color.White.copy(alpha = 0.09f),
    glassBorder = Color.White.copy(alpha = 0.15f)
)

val LocalSanctuaryBorderColors = staticCompositionLocalOf {
    SanctuaryBorderColors(
        isAmoled = false,
        primary = LightDeepEmerald,
        gold = LightBurnishedGold,
        outline = LightOutline
    )
}

val LocalSanctuaryHeroColors = staticCompositionLocalOf { LightSanctuaryHeroColors }

private val DarkColorScheme = darkColorScheme(
    primary = PremiumGreen,
    onPrimary = Color(0xFF052119),
    primaryContainer = DeepGreen,
    onPrimaryContainer = Color(0xFFD4F3E8),
    secondary = CalmGold,
    onSecondary = Color(0xFF241B07),
    secondaryContainer = Color(0xFF2A2212),
    onSecondaryContainer = Color(0xFFF6E2B3),
    tertiary = DarkLapis,
    tertiaryContainer = DarkLapisContainer,
    onTertiaryContainer = Color(0xFFD5EDF6),
    background = BgDarkWarm,
    onBackground = WarmWhite,
    surface = DarkCard,
    onSurface = WarmWhite,
    surfaceVariant = DarkElevatedCard,
    onSurfaceVariant = Color(0xFFA8B3AE),
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.55f),
    error = AlertRed
)

private val AmoledColorScheme = darkColorScheme(
    primary = AmoledEmeraldGlow,
    onPrimary = Color.Black,
    primaryContainer = AmoledEmeraldContainer,
    onPrimaryContainer = AmoledWarmWhite,
    secondary = AmoledGoldRadiant,
    onSecondary = AmoledPureBlack,
    secondaryContainer = AmoledGoldContainer,
    onSecondaryContainer = AmoledGoldRadiant,
    tertiary = AmoledLapis,
    tertiaryContainer = Color(0xFF0F212B),
    onTertiaryContainer = Color(0xFFD6EEF8),
    background = AmoledPureBlack,
    onBackground = AmoledWarmWhite,
    surface = AmoledSurface,
    onSurface = AmoledWarmWhite,
    surfaceVariant = AmoledElevatedSurface,
    onSurfaceVariant = AmoledMutedInk,
    outline = AmoledOutline,
    outlineVariant = AmoledOutline.copy(alpha = 0.65f),
    error = AlertRed
)

private val LightColorScheme = lightColorScheme(
    primary = LightDeepEmerald,
    onPrimary = Color.White,
    primaryContainer = LightSageContainer,
    onPrimaryContainer = LightOnEmeraldContainer,
    secondary = LightBurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = LightOnGoldContainer,
    tertiary = LightLapis,
    tertiaryContainer = LightLapisContainer,
    onTertiaryContainer = Color(0xFF12303D),
    background = BgLightParchment,
    onBackground = LightInkText,
    surface = LightCardSurface,
    onSurface = LightInkText,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightMutedInk,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.65f),
    error = AlertRed
)

val HidayatShapes = Shapes(
    extraSmall = RoundedCornerShape(SanctuaryRadius.xs),
    small = RoundedCornerShape(SanctuaryRadius.sm),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun HidayatTheme(
    themeMode: Int = 0, // 0: Auto, 1: Alabaster Daylight, 2: Velvet Midnight, 3: Void AMOLED
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == 3
    val isDark = when (themeMode) {
        1 -> false
        2, 3 -> true
        else -> systemDark
    }

    val colorScheme = when {
        isAmoled -> AmoledColorScheme
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val borderColors = androidx.compose.runtime.remember(
        isAmoled,
        colorScheme.primary,
        colorScheme.secondary,
        colorScheme.outline
    ) {
        SanctuaryBorderColors(
            isAmoled = isAmoled,
            primary = colorScheme.primary,
            gold = colorScheme.secondary,
            outline = colorScheme.outline
        )
    }

    val heroColors = when {
        isAmoled -> AmoledSanctuaryHeroColors
        isDark -> DarkSanctuaryHeroColors
        else -> LightSanctuaryHeroColors
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalIsAmoledMode provides isAmoled,
        LocalSanctuaryBorderColors provides borderColors,
        LocalSanctuaryHeroColors provides heroColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HidayatShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    HidayatTheme(themeMode = if (darkTheme) 2 else 1, content = content)
}
