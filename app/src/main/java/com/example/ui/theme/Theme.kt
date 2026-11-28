package com.example.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LiquidGlassColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = PureWhite,
    primaryContainer = DeepNavy,
    onPrimaryContainer = ElectricPurpleGlow,
    secondary = NeonBlue,
    onSecondary = PureWhite,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = CyanGlow,
    tertiary = CyanAccent,
    onTertiary = MidnightBlack,
    background = MidnightBlack,
    onBackground = PureWhite,
    surface = DeepNavy,
    onSurface = PureWhite,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = SoftGray,
    outline = GlassBorderSubtle,
    outlineVariant = GlassWhiteLow,
    error = CrimsonDanger,
    onError = PureWhite
)

val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FloatingBubbleAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassColorScheme,
        typography = LiquidGlassTypography,
        shapes = LiquidGlassShapes,
        content = content
    )
}
