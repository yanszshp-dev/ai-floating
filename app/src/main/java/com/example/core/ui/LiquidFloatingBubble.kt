package com.example.core.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.domain.model.BubbleTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidFloatingBubble(
    theme: BubbleTheme,
    sizeDp: Dp,
    opacityPercent: Int,
    incognitoMode: Boolean,
    animationEnabled: Boolean,
    isAutoSolving: Boolean = false,
    modifier: Modifier = Modifier
) {
    val effectiveSize = if (incognitoMode) (sizeDp * 0.78f).coerceAtLeast(48.dp) else sizeDp
    val baseAlpha = (opacityPercent / 100f).coerceIn(0.10f, 1f)
    val effectiveAlpha = if (incognitoMode) (baseAlpha * 0.58f).coerceIn(0.15f, 0.72f) else baseAlpha

    val transition = rememberInfiniteTransition(label = "bubble_idle")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (incognitoMode) 3600 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (incognitoMode) 12000 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val phase = if (animationEnabled && !incognitoMode) pulse else if (animationEnabled) pulse * 0.25f else 0.5f
    val rot = if (animationEnabled && !incognitoMode) rotation else 0f

    Box(
        modifier = modifier
            .size(effectiveSize)
            .alpha(effectiveAlpha)
            .testTag("liquid_floating_bubble")
            .semantics {
                contentDescription = if (incognitoMode) {
                    "Bubble AI Mode Incognito (${theme.displayName})"
                } else {
                    "Bubble AI ${theme.displayName}"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = (minOf(w, h) / 2f) * 0.90f

            // Outer ambient glass halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.primaryColor.copy(alpha = if (incognitoMode) 0.16f else 0.34f + phase * 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.15f
                ),
                center = Offset(cx, cy),
                radius = r * 1.15f
            )

            // Frosted liquid glass sphere body
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        DeepNavy.copy(alpha = 0.92f),
                        MidnightBlack.copy(alpha = 0.95f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                center = Offset(cx, cy),
                radius = r
            )

            // Specular top-left glass reflection
            drawArc(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                ),
                startAngle = 200f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.82f, cy - r * 0.82f),
                size = Size(r * 1.64f, r * 1.64f),
                style = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
            )

            // Outer iridescent ring
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        theme.primaryColor,
                        theme.secondaryColor,
                        PureWhite.copy(alpha = 0.65f),
                        theme.primaryColor
                    )
                ),
                center = Offset(cx, cy),
                radius = r,
                style = Stroke(width = if (isAutoSolving) r * 0.10f else r * 0.06f)
            )

            // Theme-specific custom vector artwork
            drawThemeEmblem(
                theme = theme,
                cx = cx,
                cy = cy,
                r = r,
                phase = phase,
                rot = rot
            )
        }

        if (incognitoMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MidnightBlack)
                    .border(1.5.dp, CyanAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CyanAccent)
                )
            }
        } else if (isAutoSolving) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
                    .border(1.5.dp, PureWhite, CircleShape)
            )
        }
    }
}

private fun DrawScope.drawThemeEmblem(
    theme: BubbleTheme,
    cx: Float,
    cy: Float,
    r: Float,
    phase: Float,
    rot: Float
) {
    val primary = theme.primaryColor
    val secondary = theme.secondaryColor
    val hoverY = (phase - 0.5f) * r * 0.14f

    when (theme) {
        BubbleTheme.UFO -> {
            // Tractor beam
            val beam = Path().apply {
                moveTo(cx - r * 0.25f, cy + r * 0.12f + hoverY)
                lineTo(cx + r * 0.25f, cy + r * 0.12f + hoverY)
                lineTo(cx + r * 0.42f, cy + r * 0.55f)
                lineTo(cx - r * 0.42f, cy + r * 0.55f)
                close()
            }
            drawPath(beam, Brush.verticalGradient(listOf(secondary.copy(alpha = 0.45f), Color.Transparent)))
            // Dome
            drawArc(
                color = secondary.copy(alpha = 0.85f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.30f, cy - r * 0.34f + hoverY),
                size = Size(r * 0.60f, r * 0.46f)
            )
            // Saucer disc
            drawOval(
                brush = Brush.horizontalGradient(listOf(primary, secondary, primary)),
                topLeft = Offset(cx - r * 0.56f, cy - r * 0.12f + hoverY),
                size = Size(r * 1.12f, r * 0.32f)
            )
        }

        BubbleTheme.ROBOT -> {
            // Antenna
            drawLine(secondary, Offset(cx, cy - r * 0.52f), Offset(cx, cy - r * 0.34f), strokeWidth = r * 0.06f)
            drawCircle(secondary, radius = r * 0.08f, center = Offset(cx, cy - r * 0.55f))
            // Head
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(primary, secondary)),
                topLeft = Offset(cx - r * 0.42f, cy - r * 0.34f),
                size = Size(r * 0.84f, r * 0.68f),
                cornerRadius = CornerRadius(r * 0.2f, r * 0.2f),
                style = Stroke(width = r * 0.07f)
            )
            // Visor eyes
            drawRoundRect(
                color = MidnightBlack.copy(alpha = 0.8f),
                topLeft = Offset(cx - r * 0.30f, cy - r * 0.14f),
                size = Size(r * 0.60f, r * 0.24f),
                cornerRadius = CornerRadius(r * 0.1f, r * 0.1f)
            )
            val eyeAlpha = 0.6f + phase * 0.4f
            drawCircle(secondary.copy(alpha = eyeAlpha), radius = r * 0.07f, center = Offset(cx - r * 0.14f, cy - r * 0.02f))
            drawCircle(secondary.copy(alpha = eyeAlpha), radius = r * 0.07f, center = Offset(cx + r * 0.14f, cy - r * 0.02f))
        }

        BubbleTheme.ALIEN -> {
            val head = Path().apply {
                moveTo(cx, cy + r * 0.48f)
                cubicTo(cx - r * 0.52f, cy + r * 0.16f, cx - r * 0.48f, cy - r * 0.44f, cx, cy - r * 0.48f)
                cubicTo(cx + r * 0.48f, cy - r * 0.44f, cx + r * 0.52f, cy + r * 0.16f, cx, cy + r * 0.48f)
            }
            drawPath(head, Brush.verticalGradient(listOf(primary.copy(alpha = 0.85f), secondary.copy(alpha = 0.55f))))
            rotate(-22f, pivot = Offset(cx - r * 0.17f, cy - r * 0.04f)) {
                drawOval(MidnightBlack, Offset(cx - r * 0.29f, cy - r * 0.14f), Size(r * 0.24f, r * 0.16f))
            }
            rotate(22f, pivot = Offset(cx + r * 0.17f, cy - r * 0.04f)) {
                drawOval(MidnightBlack, Offset(cx + r * 0.05f, cy - r * 0.14f), Size(r * 0.24f, r * 0.16f))
            }
        }

        BubbleTheme.CAT -> {
            // Ears
            val leftEar = Path().apply {
                moveTo(cx - r * 0.36f, cy - r * 0.12f)
                lineTo(cx - r * 0.38f, cy - r * 0.52f)
                lineTo(cx - r * 0.10f, cy - r * 0.30f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + r * 0.36f, cy - r * 0.12f)
                lineTo(cx + r * 0.38f, cy - r * 0.52f)
                lineTo(cx + r * 0.10f, cy - r * 0.30f)
                close()
            }
            drawPath(leftEar, primary)
            drawPath(rightEar, primary)
            drawCircle(
                brush = Brush.radialGradient(listOf(primary, secondary)),
                radius = r * 0.36f,
                center = Offset(cx, cy + r * 0.04f)
            )
            drawCircle(PureWhite, r * 0.06f, Offset(cx - r * 0.14f, cy))
            drawCircle(PureWhite, r * 0.06f, Offset(cx + r * 0.14f, cy))
            drawCircle(secondary, r * 0.045f, Offset(cx, cy + r * 0.12f))
        }

        BubbleTheme.PLANET -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(secondary, primary), Offset(cx - r * 0.15f, cy - r * 0.15f), r * 0.55f),
                radius = r * 0.36f,
                center = Offset(cx, cy)
            )
            rotate(-24f + sin(rot * PI / 180.0).toFloat() * 6f, pivot = Offset(cx, cy)) {
                drawOval(
                    brush = Brush.horizontalGradient(listOf(secondary, PureWhite, primary)),
                    topLeft = Offset(cx - r * 0.64f, cy - r * 0.14f),
                    size = Size(r * 1.28f, r * 0.28f),
                    style = Stroke(width = r * 0.07f)
                )
            }
        }

        BubbleTheme.NEON_ORB -> {
            val coreR = r * (0.34f + phase * 0.08f)
            drawCircle(
                brush = Brush.radialGradient(listOf(PureWhite, secondary, primary, Color.Transparent)),
                radius = coreR * 1.45f,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.linearGradient(listOf(secondary, primary)),
                radius = coreR * 0.72f,
                center = Offset(cx, cy)
            )
        }

        BubbleTheme.CRYSTAL -> {
            rotate(rot * 0.2f, pivot = Offset(cx, cy)) {
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 0.54f)
                    lineTo(cx + r * 0.38f, cy)
                    lineTo(cx, cy + r * 0.54f)
                    lineTo(cx - r * 0.38f, cy)
                    close()
                }
                drawPath(diamond, Brush.linearGradient(listOf(secondary.copy(alpha = 0.9f), primary.copy(alpha = 0.75f))))
                drawPath(diamond, PureWhite.copy(alpha = 0.7f), style = Stroke(width = r * 0.05f))
                drawLine(PureWhite.copy(alpha = 0.5f), Offset(cx, cy - r * 0.52f), Offset(cx, cy + r * 0.52f), r * 0.03f)
            }
        }

        BubbleTheme.ENERGY_BALL -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(PureWhite, secondary, Color.Transparent)),
                radius = r * 0.42f,
                center = Offset(cx, cy)
            )
            rotate(rot, pivot = Offset(cx, cy)) {
                for (i in 0 until 3) {
                    val angle = i * 120f
                    rotate(angle, pivot = Offset(cx, cy)) {
                        drawArc(
                            color = secondary,
                            startAngle = 0f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(cx - r * 0.52f, cy - r * 0.36f),
                            size = Size(r * 1.04f, r * 0.72f),
                            style = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        BubbleTheme.GHOST -> {
            val ghost = Path().apply {
                moveTo(cx - r * 0.34f, cy + r * 0.42f + hoverY)
                lineTo(cx - r * 0.34f, cy - r * 0.06f + hoverY)
                cubicTo(cx - r * 0.34f, cy - r * 0.52f + hoverY, cx + r * 0.34f, cy - r * 0.52f + hoverY, cx + r * 0.34f, cy - r * 0.06f + hoverY)
                lineTo(cx + r * 0.34f, cy + r * 0.42f + hoverY)
                lineTo(cx + r * 0.17f, cy + r * 0.28f + hoverY)
                lineTo(cx, cy + r * 0.44f + hoverY)
                lineTo(cx - r * 0.17f, cy + r * 0.28f + hoverY)
                close()
            }
            drawPath(ghost, Brush.verticalGradient(listOf(PureWhite.copy(alpha = 0.9f), secondary.copy(alpha = 0.55f))))
            drawCircle(MidnightBlack, r * 0.06f, Offset(cx - r * 0.12f, cy - r * 0.08f + hoverY))
            drawCircle(MidnightBlack, r * 0.06f, Offset(cx + r * 0.12f, cy - r * 0.08f + hoverY))
        }

        BubbleTheme.HOLOGRAM -> {
            for (i in -3..3) {
                val y = cy + i * r * 0.14f
                val halfW = r * (0.48f - kotlin.math.abs(i) * 0.08f)
                drawLine(
                    color = primary.copy(alpha = 0.55f + phase * 0.35f),
                    start = Offset(cx - halfW, y),
                    end = Offset(cx + halfW, y),
                    strokeWidth = r * 0.045f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(secondary, r * 0.14f, Offset(cx, cy), style = Stroke(width = r * 0.05f))
        }

        BubbleTheme.CYBER_CORE -> {
            rotate(rot * 0.5f, pivot = Offset(cx, cy)) {
                val hex = Path()
                for (i in 0 until 6) {
                    val rad = (i * 60.0) * PI / 180.0
                    val x = cx + (r * 0.48f * cos(rad)).toFloat()
                    val y = cy + (r * 0.48f * sin(rad)).toFloat()
                    if (i == 0) hex.moveTo(x, y) else hex.lineTo(x, y)
                }
                hex.close()
                drawPath(hex, Brush.linearGradient(listOf(primary, secondary)), style = Stroke(width = r * 0.07f))
            }
            drawCircle(secondary, r * (0.16f + phase * 0.06f), Offset(cx, cy))
        }

        BubbleTheme.MINIMAL_CIRCLE -> {
            drawCircle(
                color = PureWhite.copy(alpha = 0.22f + phase * 0.15f),
                radius = r * 0.44f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = PureWhite.copy(alpha = 0.85f),
                radius = r * 0.18f,
                center = Offset(cx, cy)
            )
        }
    }
}
