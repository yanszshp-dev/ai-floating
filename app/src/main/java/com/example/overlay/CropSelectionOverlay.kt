package com.example.overlay

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class DragHandle {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, NEW_BOX
}

@Composable
fun CropSelectionOverlay(
    onCancel: () -> Unit,
    onConfirm: (RectF) -> Unit
) {
    var containerW by remember { mutableFloatStateOf(1080f) }
    var containerH by remember { mutableFloatStateOf(1920f) }

    // Normalized coordinates (0f..1f)
    var left by remember { mutableFloatStateOf(0.12f) }
    var top by remember { mutableFloatStateOf(0.24f) }
    var right by remember { mutableFloatStateOf(0.88f) }
    var bottom by remember { mutableFloatStateOf(0.56f) }

    var activeHandle by remember { mutableStateOf(DragHandle.NONE) }
    var dragStartAnchor by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                if (it.width > 0 && it.height > 0) {
                    containerW = it.width.toFloat()
                    containerH = it.height.toFloat()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val nx = (start.x / containerW).coerceIn(0f, 1f)
                        val ny = (start.y / containerH).coerceIn(0f, 1f)
                        val tolX = 48f / containerW
                        val tolY = 48f / containerH

                        activeHandle = when {
                            abs(nx - left) < tolX && abs(ny - top) < tolY -> DragHandle.TOP_LEFT
                            abs(nx - right) < tolX && abs(ny - top) < tolY -> DragHandle.TOP_RIGHT
                            abs(nx - left) < tolX && abs(ny - bottom) < tolY -> DragHandle.BOTTOM_LEFT
                            abs(nx - right) < tolX && abs(ny - bottom) < tolY -> DragHandle.BOTTOM_RIGHT
                            nx in left..right && ny in top..bottom -> DragHandle.MOVE
                            else -> {
                                dragStartAnchor = Offset(nx, ny)
                                left = nx
                                top = ny
                                right = (nx + 0.05f).coerceAtMost(1f)
                                bottom = (ny + 0.05f).coerceAtMost(1f)
                                DragHandle.NEW_BOX
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dx = dragAmount.x / containerW
                        val dy = dragAmount.y / containerH
                        val minSize = 0.08f

                        when (activeHandle) {
                            DragHandle.MOVE -> {
                                val w = right - left
                                val h = bottom - top
                                val newL = (left + dx).coerceIn(0f, 1f - w)
                                val newT = (top + dy).coerceIn(0f, 1f - h)
                                left = newL
                                top = newT
                                right = newL + w
                                bottom = newT + h
                            }
                            DragHandle.TOP_LEFT -> {
                                left = (left + dx).coerceIn(0f, right - minSize)
                                top = (top + dy).coerceIn(0f, bottom - minSize)
                            }
                            DragHandle.TOP_RIGHT -> {
                                right = (right + dx).coerceIn(left + minSize, 1f)
                                top = (top + dy).coerceIn(0f, bottom - minSize)
                            }
                            DragHandle.BOTTOM_LEFT -> {
                                left = (left + dx).coerceIn(0f, right - minSize)
                                bottom = (bottom + dy).coerceIn(top + minSize, 1f)
                            }
                            DragHandle.BOTTOM_RIGHT -> {
                                right = (right + dx).coerceIn(left + minSize, 1f)
                                bottom = (bottom + dy).coerceIn(top + minSize, 1f)
                            }
                            DragHandle.NEW_BOX -> {
                                val curX = (change.position.x / containerW).coerceIn(0f, 1f)
                                val curY = (change.position.y / containerH).coerceIn(0f, 1f)
                                left = min(dragStartAnchor.x, curX)
                                right = max(dragStartAnchor.x, curX).coerceAtLeast(left + minSize)
                                top = min(dragStartAnchor.y, curY)
                                bottom = max(dragStartAnchor.y, curY).coerceAtLeast(top + minSize)
                            }
                            DragHandle.NONE -> Unit
                        }
                    },
                    onDragEnd = { activeHandle = DragHandle.NONE }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = MidnightBlack.copy(alpha = 0.62f))
            val lPx = left * size.width
            val tPx = top * size.height
            val rPx = right * size.width
            val bPx = bottom * size.height
            val boxW = (rPx - lPx).coerceAtLeast(24f)
            val boxH = (bPx - tPx).coerceAtLeast(24f)

            drawRect(
                color = Color.Transparent,
                topLeft = Offset(lPx, tPx),
                size = Size(boxW, boxH),
                blendMode = BlendMode.Clear
            )

            drawRect(
                color = CyanAccent,
                topLeft = Offset(lPx, tPx),
                size = Size(boxW, boxH),
                style = Stroke(width = 3.dp.toPx())
            )

            val handleR = 9.dp.toPx()
            listOf(
                Offset(lPx, tPx),
                Offset(rPx, tPx),
                Offset(lPx, bPx),
                Offset(rPx, bPx)
            ).forEach { corner ->
                drawCircle(color = ElectricPurple, radius = handleR, center = corner)
                drawCircle(color = PureWhite, radius = handleR * 0.5f, center = corner)
            }
        }

        // Instruction pill at top
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DeepNavy.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
                .border(1.dp, CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
        ) {
            Text(
                text = "Seret sudut untuk ubah ukuran, geser kotak untuk pindahkan",
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        // Action buttons (Cancel X & Confirm Check) anchored near bottom-right of selection or bottom screen
        val actionY = ((bottom * containerH) + 32f).coerceAtMost(containerH - 180f).roundToInt()
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
                .graphicsLayer { translationY = actionY.toFloat() },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDC2626))
                    .border(1.5.dp, PureWhite.copy(alpha = 0.7f), CircleShape)
                    .testTag("crop_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Batalkan Crop Area",
                    tint = PureWhite
                )
            }

            IconButton(
                onClick = { onConfirm(RectF(left, top, right, bottom)) },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
                    .border(1.5.dp, PureWhite.copy(alpha = 0.7f), CircleShape)
                    .testTag("crop_confirm_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Proses Crop Area dengan OCR",
                    tint = PureWhite
                )
            }
        }
    }
}
