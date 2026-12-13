package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ThemePreference

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = RegolithRed,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = RegolithRedSoft,
    onPrimaryContainer = Color(0xFFFFC9B9),
    secondary = TelemetryAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = Color(0xFF2B2110),
    onSecondaryContainer = Color(0xFFFFE5B8),
    tertiary = OrbitalCyan,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = SilverTextPrimary,
    surface = BasaltSurface,
    onSurface = SilverTextPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = BasaltSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = Color(0xFF262E3A),
    outline = HairlineBorder,
    outlineVariant = Color(0xFF191F27),
    error = FaultCrimson,
    onError = Color(0xFFFFFFFF)
)

private val HighContrastDarkColorScheme = ObsidianDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF07090C),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF07090C),
    surfaceContainer = Color(0xFF10141A),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    outline = Color(0xFF3E4A5C)
)

private val DaylightLabColorScheme = lightColorScheme(
    primary = OxideRust,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD1),
    onPrimaryContainer = Color(0xFF3E0E03),
    secondary = Color(0xFF8C6213),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF2B6B91),
    background = DaylightLabBg,
    onBackground = DaylightTextPrimary,
    surface = DaylightSurface,
    onSurface = DaylightTextPrimary,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = DaylightTextSecondary,
    outline = DaylightBorder,
    error = Color(0xFFC62828)
)

@Composable
fun MarsRawTheme(
    themePreference: ThemePreference = ThemePreference.OBSIDIAN_DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themePreference) {
        ThemePreference.OBSIDIAN_DARK -> ObsidianDarkColorScheme
        ThemePreference.HIGH_CONTRAST_DARK -> HighContrastDarkColorScheme
        ThemePreference.DAYLIGHT_LAB -> DaylightLabColorScheme
        ThemePreference.SYSTEM -> if (systemDark) ObsidianDarkColorScheme else DaylightLabColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MarsRawTypography,
        shapes = MarsRawShapes,
        content = content
    )
}
