package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AuvoraDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = TextPrimary,
    primaryContainer = VioletDeep,
    onPrimaryContainer = LavenderAccent,
    secondary = VioletBright,
    onSecondary = ObsidianBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanGlow,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalBase,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceCard,
    surfaceContainerHighest = SurfaceElevated,
    outline = GlassStroke,
    outlineVariant = SurfacePill,
    error = LiveCrimson,
    onError = TextPrimary,
)

val AuvoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AuvoraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AuvoraDarkColorScheme,
        typography = SonoraTypography,
        shapes = AuvoraShapes,
        content = content,
    )
}
