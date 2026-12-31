package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTheme

@Immutable
data class DriftAccessibilityConfig(
    val reducedMotion: Boolean = false,
    val highContrastGlass: Boolean = false
)

val LocalDriftAccessibility = staticCompositionLocalOf { DriftAccessibilityConfig() }
val LocalAppTheme = staticCompositionLocalOf { AppTheme.LIGHT_BLUE_BLACK }

private val LightBlueBlackColorScheme = darkColorScheme(
    primary = SkyBluePrimary,
    onPrimary = Color(0xFF04192B),
    primaryContainer = Color(0xFF143552),
    onPrimaryContainer = Color(0xFFD5EEFF),
    secondary = SkyBlueSecondary,
    onSecondary = Color(0xFF061B2E),
    secondaryContainer = Color(0xFF1A2D42),
    onSecondaryContainer = Color(0xFFDCF0FF),
    tertiary = Color(0xFF63D2FF),
    onTertiary = Color(0xFF031B26),
    tertiaryContainer = Color(0xFF10374A),
    onTertiaryContainer = Color(0xFFCFF0FF),
    background = SkyBlackBg,
    onBackground = SkyBlackInk,
    surface = SkyBlackSurface,
    onSurface = SkyBlackInk,
    surfaceVariant = SkyBlackContainer,
    onSurfaceVariant = SkyBlackMuted,
    surfaceContainerLowest = SkyBlackBg,
    surfaceContainerLow = SkyBlackContainerLow,
    surfaceContainer = SkyBlackContainer,
    surfaceContainerHigh = SkyBlackContainerHigh,
    surfaceContainerHighest = Color(0xFF2D313B),
    outline = SkyBlackOutline,
    outlineVariant = SkyBlackOutlineSubtle,
    error = RoseCoral,
    onError = SkyBlackBg
)

private val YellowBlackColorScheme = darkColorScheme(
    primary = CanaryYellowPrimary,
    onPrimary = Color(0xFF141100),
    primaryContainer = Color(0xFF3A3006),
    onPrimaryContainer = Color(0xFFFFEE99),
    secondary = CanaryYellowSecondary,
    onSecondary = Color(0xFF181400),
    secondaryContainer = Color(0xFF2B250C),
    onSecondaryContainer = Color(0xFFFFF1B8),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF1B1000),
    tertiaryContainer = Color(0xFF3E2908),
    onTertiaryContainer = Color(0xFFFFE0B2),
    background = YellowBlackBg,
    onBackground = YellowBlackInk,
    surface = YellowBlackSurface,
    onSurface = YellowBlackInk,
    surfaceVariant = YellowBlackContainer,
    onSurfaceVariant = YellowBlackMuted,
    surfaceContainerLowest = YellowBlackBg,
    surfaceContainerLow = YellowBlackContainerLow,
    surfaceContainer = YellowBlackContainer,
    surfaceContainerHigh = YellowBlackContainerHigh,
    surfaceContainerHighest = Color(0xFF323026),
    outline = YellowBlackOutline,
    outlineVariant = YellowBlackOutlineSubtle,
    error = Color(0xFFFF6E6E),
    onError = YellowBlackBg
)

private val BlackWhiteColorScheme = darkColorScheme(
    primary = MonoWhitePrimary,
    onPrimary = Color(0xFF0B0B0C),
    primaryContainer = Color(0xFF29292E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = MonoWhiteSecondary,
    onSecondary = Color(0xFF0B0B0C),
    secondaryContainer = Color(0xFF212126),
    onSecondaryContainer = Color(0xFFF4F4F5),
    tertiary = Color(0xFFE4E4E7),
    onTertiary = Color(0xFF0B0B0C),
    tertiaryContainer = Color(0xFF27272A),
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = MonoBlackBg,
    onBackground = MonoWhiteInk,
    surface = MonoBlackSurface,
    onSurface = MonoWhiteInk,
    surfaceVariant = MonoBlackContainer,
    onSurfaceVariant = MonoWhiteMuted,
    surfaceContainerLowest = MonoBlackBg,
    surfaceContainerLow = MonoBlackContainerLow,
    surfaceContainer = MonoBlackContainer,
    surfaceContainerHigh = MonoBlackContainerHigh,
    surfaceContainerHighest = Color(0xFF323238),
    outline = MonoBlackOutline,
    outlineVariant = MonoBlackOutlineSubtle,
    error = Color(0xFFF87171),
    onError = MonoBlackBg
)

private val SepiaColorScheme = lightColorScheme(
    primary = SepiaPrimary,
    onPrimary = Color(0xFFFFF8EE),
    primaryContainer = Color(0xFFE0C2A0),
    onPrimaryContainer = Color(0xFF331705),
    secondary = SepiaSecondary,
    onSecondary = Color(0xFFFFF8EE),
    secondaryContainer = Color(0xFFE2CEB5),
    onSecondaryContainer = Color(0xFF2E1E12),
    tertiary = Color(0xFF5D6B4A),
    onTertiary = Color(0xFFFFF8EE),
    tertiaryContainer = Color(0xFFDCE4CE),
    onTertiaryContainer = Color(0xFF1D2612),
    background = SepiaBg,
    onBackground = SepiaInk,
    surface = SepiaSurface,
    onSurface = SepiaInk,
    surfaceVariant = SepiaContainer,
    onSurfaceVariant = SepiaMuted,
    surfaceContainerLowest = Color(0xFFFAF3E6),
    surfaceContainerLow = SepiaContainerLow,
    surfaceContainer = SepiaContainer,
    surfaceContainerHigh = SepiaContainerHigh,
    surfaceContainerHighest = Color(0xFFCCB794),
    outline = SepiaOutline,
    outlineVariant = SepiaOutlineSubtle,
    error = Color(0xFFA93226),
    onError = Color(0xFFFFF8F6)
)

fun colorSchemeFor(appTheme: AppTheme): ColorScheme = when (appTheme) {
    AppTheme.LIGHT_BLUE_BLACK -> LightBlueBlackColorScheme
    AppTheme.YELLOW_BLACK -> YellowBlackColorScheme
    AppTheme.BLACK_WHITE -> BlackWhiteColorScheme
    AppTheme.SEPIA -> SepiaColorScheme
}

val DriftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DriftTheme(
    appTheme: AppTheme = AppTheme.LIGHT_BLUE_BLACK,
    accessibilityConfig: DriftAccessibilityConfig = DriftAccessibilityConfig(),
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(appTheme)

    CompositionLocalProvider(
        LocalDriftAccessibility provides accessibilityConfig,
        LocalAppTheme provides appTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DriftTypography,
            shapes = DriftShapes,
            content = content
        )
    }
}
