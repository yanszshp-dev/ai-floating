package com.example.core.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.theme.DeepNavy
import com.example.core.theme.GlassBorderBright
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.GlassWhiteLow
import com.example.core.theme.GlassWhiteMid
import com.example.core.theme.LocalLiquidThemeConfig
import com.example.core.theme.MidnightBlack
import com.example.core.theme.ObsidianSurface
import com.example.core.theme.PureWhite
import com.example.core.theme.accentColor
import com.example.core.theme.primaryColor
import com.example.core.theme.secondaryColor
import com.example.core.theme.secondaryTextColor

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val accentGlow = theme.accentColor()
    val secondaryGlow = theme.secondaryColor()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightBlack, DeepNavy, MidnightBlack)
                )
            )
    ) {
        val blurRadiusDp = (theme.blurIntensity * 4.5f).coerceIn(8f, 110f).dp
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(blurRadiusDp)
        } else {
            // Pre-Android 12 fallback relies on soft translucent layered radial gradients
            Modifier
        }
        val glowBoost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1f else 0.72f
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow.copy(alpha = 0.25f * glowBoost), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentGlow.copy(alpha = 0.19f * glowBoost), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.35f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.35f),
                radius = size.width * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryGlow.copy(alpha = 0.17f * glowBoost), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.88f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.88f),
                radius = size.width * 0.6f
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alphaMultiplier: Float = 1f,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val accentGlow = theme.accentColor()
    val opacityScale = (theme.glassOpacity * alphaMultiplier).coerceIn(0.18f, 0.98f)
    val borderScale = theme.borderBrightness.coerceIn(0.15f, 1.0f)
    val reflectionScale = theme.reflectionIntensity.coerceIn(0.02f, 0.45f)

    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(
            listOf(
                primaryGlow.copy(alpha = (0.78f * borderScale * 1.4f).coerceIn(0.25f, 0.95f)),
                accentGlow.copy(alpha = (0.72f * borderScale * 1.4f).coerceIn(0.22f, 0.95f)),
                GlassBorderBright.copy(alpha = (0.5f * borderScale).coerceIn(0.15f, 0.85f))
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                GlassBorderBright.copy(alpha = (0.48f * borderScale).coerceIn(0.12f, 0.85f)),
                GlassBorderSubtle.copy(alpha = (0.28f * borderScale).coerceIn(0.08f, 0.65f)),
                accentGlow.copy(alpha = (0.34f * borderScale).coerceIn(0.10f, 0.72f))
            )
        )
    }

    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            ObsidianSurface.copy(alpha = (opacityScale * 0.96f).coerceIn(0.16f, 0.96f)),
            DeepNavy.copy(alpha = (opacityScale * 0.88f).coerceIn(0.14f, 0.94f))
        )
    )

    val cardModifier = modifier
        .shadow(
            elevation = ((if (highlightBorder) 1.35f else 0.85f) * theme.shadowStrength).coerceIn(0f, 24f).dp,
            shape = shape,
            ambientColor = primaryGlow.copy(alpha = 0.28f),
            spotColor = accentGlow.copy(alpha = 0.28f)
        )
        .clip(shape)
        .background(surfaceBrush)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    GlassWhiteMid.copy(alpha = reflectionScale),
                    GlassWhiteLow.copy(alpha = reflectionScale * 0.35f)
                )
            )
        )
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .let { base ->
            if (onClick != null) {
                base.clickable(onClick = onClick)
            } else {
                base
            }
        }

    Column(
        modifier = cardModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isPrimary: Boolean = true,
    isDanger: Boolean = false,
    testTag: String? = null
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val secondaryGlow = theme.secondaryColor()
    val accentGlow = theme.accentColor()
    val softText = theme.secondaryTextColor()

    val containerBrush = when {
        isDanger -> Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFEF4444)))
        isPrimary -> Brush.horizontalGradient(listOf(primaryGlow, secondaryGlow, accentGlow))
        else -> Brush.horizontalGradient(listOf(GlassWhiteMid, GlassWhiteLow))
    }

    val borderStroke = if (isPrimary || isDanger) {
        BorderStroke(1.dp, Color.White.copy(alpha = (0.28f * theme.borderBrightness).coerceIn(0.15f, 0.65f)))
    } else {
        BorderStroke(1.dp, GlassBorderBright.copy(alpha = (0.45f * theme.borderBrightness).coerceIn(0.15f, 0.75f)))
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = PureWhite,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = softText.copy(alpha = 0.5f)
        ),
        border = borderStroke,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) containerBrush
                else Brush.horizontalGradient(listOf(GlassWhiteLow, GlassWhiteLow))
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = PureWhite,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = PureWhite
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null
) {
    val theme = LocalLiquidThemeConfig.current
    val accentGlow = theme.accentColor()
    val softText = theme.secondaryTextColor()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = softText.copy(alpha = 0.65f)) }
        } else null,
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = accentGlow) }
        },
        trailingIcon = trailingContent,
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedContainerColor = DeepNavy.copy(alpha = (0.72f * theme.glassOpacity).coerceIn(0.35f, 0.9f)),
            unfocusedContainerColor = DeepNavy.copy(alpha = (0.52f * theme.glassOpacity).coerceIn(0.25f, 0.8f)),
            focusedBorderColor = accentGlow,
            unfocusedBorderColor = GlassBorderSubtle.copy(alpha = theme.borderBrightness.coerceIn(0.2f, 0.8f)),
            focusedLabelColor = accentGlow,
            unfocusedLabelColor = softText,
            cursorColor = accentGlow
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = "Batal",
    isDanger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        LiquidGlassCard(
            highlightBorder = true,
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Spacer(Modifier.height(12.dp))
            content()
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = dismissText,
                    onClick = onDismissRequest,
                    isPrimary = false,
                    modifier = Modifier.weight(1f),
                    testTag = "dialog_dismiss_button"
                )
                GlassButton(
                    text = confirmText,
                    onClick = onConfirm,
                    isPrimary = !isDanger,
                    isDanger = isDanger,
                    modifier = Modifier.weight(1f),
                    testTag = "dialog_confirm_button"
                )
            }
        }
    }
}

data class GlassNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

@Composable
fun GlassNavigationBar(
    items: List<GlassNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val accentGlow = theme.accentColor()
    val softText = theme.secondaryTextColor()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianSurface.copy(alpha = (0.94f * theme.glassOpacity).coerceIn(0.65f, 0.98f)),
                            DeepNavy.copy(alpha = (0.94f * theme.glassOpacity).coerceIn(0.65f, 0.98f))
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            primaryGlow.copy(alpha = (0.55f * theme.borderBrightness).coerceIn(0.2f, 0.9f)),
                            accentGlow.copy(alpha = (0.55f * theme.borderBrightness).coerceIn(0.2f, 0.9f))
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val pillColor by animateColorAsState(
                    targetValue = if (selected) primaryGlow.copy(alpha = 0.25f) else Color.Transparent,
                    label = "nav_pill"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) accentGlow else softText,
                    label = "nav_tint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillColor)
                        .clickable { onSelect(item.id) }
                        .testTag("nav_${item.id}")
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) PureWhite else softText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = DeepNavy,
        contentColor = PureWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 42.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(GlassBorderBright)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Spacer(Modifier.height(14.dp))
            content()
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun GlassSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val accentGlow = theme.accentColor()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = primaryGlow.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accentGlow.copy(alpha = 0.45f))
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentGlow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentGlow,
                activeTrackColor = primaryGlow,
                inactiveTrackColor = GlassWhiteMid
            ),
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it }
        )
    }
}
