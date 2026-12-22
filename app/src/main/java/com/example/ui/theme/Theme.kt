package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FoysalDarkColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = TextDarkOnNeon,
    primaryContainer = NeonEmeraldDim,
    onPrimaryContainer = NeonEmerald,
    secondary = NeonCyan,
    onSecondary = TextDarkOnNeon,
    secondaryContainer = NeonCyanDim,
    onSecondaryContainer = NeonCyan,
    tertiary = NeonViolet,
    onTertiary = TextPrimary,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ConsoleBg,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = HairlineDivider,
    error = NeonRose,
    onError = TextPrimary,
    errorContainer = NeonRoseDim,
    onErrorContainer = NeonRose,
)

private val FoysalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun FoysalGloryTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FoysalDarkColorScheme,
        typography = Typography,
        shapes = FoysalShapes,
        content = content,
    )
}
