package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KortexDarkScheme = darkColorScheme(
    primary = KortexCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = KortexCyanGlow,
    onPrimaryContainer = KortexCyan,
    secondary = KortexEmerald,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = KortexEmerald,
    tertiary = KortexIndigo,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = KortexCyanBorder,
    error = KortexCrimson,
    onError = ObsidianVoid
)

private val KortexShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KortexDarkScheme,
        typography = KortexTypography,
        shapes = KortexShapes,
        content = content
    )
}
