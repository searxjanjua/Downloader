package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClipPulseColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = NeonCyanDark,
    onPrimaryContainer = NeonCyan,
    secondary = NeonViolet,
    onSecondary = FrostWhite,
    secondaryContainer = NeonVioletDark,
    onSecondaryContainer = NeonViolet,
    tertiary = NeonMagenta,
    onTertiary = FrostWhite,
    background = ObsidianBg,
    onBackground = FrostWhite,
    surface = SlateSurface,
    onSurface = FrostWhite,
    surfaceVariant = NightCard,
    onSurfaceVariant = SilverMist,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightCardHigh,
    surfaceContainerHighest = NightCardHighest,
    outline = HairlineSlate,
    outlineVariant = HairlineSlate.copy(alpha = 0.5f),
    error = NeonError,
    onError = ObsidianBg
)

private val ClipPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClipPulseColorScheme,
        typography = ClipPulseTypography,
        shapes = ClipPulseShapes,
        content = content
    )
}
