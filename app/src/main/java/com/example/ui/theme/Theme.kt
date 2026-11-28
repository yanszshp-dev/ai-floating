package com.example.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.CustomThemeConfig

val LocalLiquidThemeConfig = compositionLocalOf { CustomThemeConfig() }

fun CustomThemeConfig.primaryColor(): Color = Color(primaryGlowArgb)
fun CustomThemeConfig.accentColor(): Color = Color(accentArgb)
fun CustomThemeConfig.secondaryColor(): Color = Color(secondaryArgb)
fun CustomThemeConfig.secondaryTextColor(): Color =
    if (highContrastText) Color(0xFFE2E8F0) else SoftGray

val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FloatingBubbleAITheme(
    themeConfig: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit
) {
    val primary = themeConfig.primaryColor()
    val secondary = themeConfig.secondaryColor()
    val accent = themeConfig.accentColor()
    val variantText = themeConfig.secondaryTextColor()

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = PureWhite,
        primaryContainer = DeepNavy,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = PureWhite,
        secondaryContainer = ObsidianSurface,
        onSecondaryContainer = accent,
        tertiary = accent,
        onTertiary = MidnightBlack,
        background = MidnightBlack,
        onBackground = PureWhite,
        surface = DeepNavy,
        onSurface = PureWhite,
        surfaceVariant = ObsidianSurface,
        onSurfaceVariant = variantText,
        outline = GlassBorderSubtle.copy(alpha = themeConfig.borderBrightness.coerceIn(0.15f, 0.9f)),
        outlineVariant = GlassWhiteLow,
        error = CrimsonDanger,
        onError = PureWhite
    )

    CompositionLocalProvider(LocalLiquidThemeConfig provides themeConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LiquidGlassTypography,
            shapes = LiquidGlassShapes,
            content = content
        )
    }
}
