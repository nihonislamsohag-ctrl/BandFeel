package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ButtonDarkBottom
import com.example.ui.theme.ButtonDarkTop
import com.example.ui.theme.ButtonGreyBottom
import com.example.ui.theme.ButtonGreyTop
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDark
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreenEnd
import com.example.ui.theme.LedGreenStart
import com.example.ui.theme.LedOffDot
import com.example.ui.theme.LedOrangeEnd
import com.example.ui.theme.LedOrangeStart
import com.example.ui.theme.LedRedEnd
import com.example.ui.theme.LedRedStart
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import kotlin.math.cos
import kotlin.math.sin

enum class HardwareBtnStyle {
    STEEL,
    DARK,
    ORANGE_ACTIVE,
    GREEN_ACTIVE,
    RED,
}

@Composable
fun HardwareButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HardwareBtnStyle = HardwareBtnStyle.STEEL,
    showLed: Boolean = false,
    ledOn: Boolean = false,
    ledColor: Color = LedAmber,
    fontSize: TextUnit = 11.sp,
    height: Dp = 32.dp,
    minWidth: Dp = Dp.Unspecified,
    tag: String = "",
    contentPaddingHorizontal: Dp = 8.dp,
) {
    val brush = when (style) {
        HardwareBtnStyle.STEEL -> Brush.verticalGradient(listOf(ButtonGreyTop, ButtonGreyBottom))
        HardwareBtnStyle.DARK -> Brush.verticalGradient(listOf(ButtonDarkTop, ButtonDarkBottom))
        HardwareBtnStyle.ORANGE_ACTIVE -> Brush.verticalGradient(listOf(LedOrangeStart, LedOrangeEnd))
        HardwareBtnStyle.GREEN_ACTIVE -> Brush.verticalGradient(listOf(LedGreenStart, LedGreenEnd))
        HardwareBtnStyle.RED -> Brush.verticalGradient(listOf(LedRedStart, LedRedEnd))
    }

    val borderColor = when (style) {
        HardwareBtnStyle.ORANGE_ACTIVE -> Color(0xFFFFCC80)
        HardwareBtnStyle.GREEN_ACTIVE -> Color(0xFFA5D6A7)
        HardwareBtnStyle.RED -> Color(0xFFEF9A9A).copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .then(if (minWidth != Dp.Unspecified) Modifier.widthIn(min = minWidth) else Modifier)
            .height(height)
            .shadow(elevation = if (style == HardwareBtnStyle.ORANGE_ACTIVE || style == HardwareBtnStyle.GREEN_ACTIVE) 4.dp else 1.dp, shape = shape)
            .clip(shape)
            .background(brush)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = contentPaddingHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = text,
                color = TextPrimary,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            if (showLed) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (ledOn) {
                                Brush.radialGradient(listOf(Color.White, ledColor, ledColor))
                            } else {
                                Brush.radialGradient(listOf(Color(0xFF3E4148), LedOffDot))
                            },
                        )
                        .border(0.6.dp, Color.Black.copy(alpha = 0.55f), CircleShape),
                )
            }
        }
    }
}

/**
 * Brushed-metal rotary jog dial for BPM control (matches workstation screenshot).
 */
@Composable
fun BpmRotaryDial(
    bpm: Int,
    onBpmDelta: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val angleDeg = ((bpm - 45f) / (220f - 45f)) * 270f - 225f
    Box(
        modifier = modifier
            .size(34.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = (-dragAmount.y * 0.45f + dragAmount.x * 0.35f).toInt()
                    if (delta != 0) onBpmDelta(delta)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 1.5f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer bezel
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFFCFD4DC), Color(0xFF5D626B), Color(0xFFE7EBF2), Color(0xFF4A4E55), Color(0xFFCFD4DC)),
                ),
                radius = r,
                center = center,
            )
            drawCircle(
                color = Color(0xFF22252A),
                radius = r,
                center = center,
                style = Stroke(width = 1.5f),
            )
            // Inner metallic knob face
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFECEFF4), Color(0xFFB5BAC4), Color(0xFF7B818C)),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 1.1f,
                ),
                radius = r * 0.78f,
                center = center,
            )
            // Red/Orange pointer indicator
            val rad = Math.toRadians(angleDeg.toDouble())
            val start = Offset(
                center.x + (cos(rad) * r * 0.2f).toFloat(),
                center.y + (sin(rad) * r * 0.2f).toFloat(),
            )
            val end = Offset(
                center.x + (cos(rad) * r * 0.72f).toFloat(),
                center.y + (sin(rad) * r * 0.72f).toFloat(),
            )
            drawLine(
                color = LedRedStart,
                start = start,
                end = end,
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Miniature full-range keyboard showing the currently active octave window highlighted in amber.
 */
@Composable
fun MiniKeyboardRangeBar(
    scrollWhiteOffset: Float,
    visibleWhiteKeys: Int,
    totalWhiteKeys: Int = 42,
    onScrollChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxOffset = (totalWhiteKeys - visibleWhiteKeys).coerceAtLeast(1).toFloat()
    val startFraction = (scrollWhiteOffset / totalWhiteKeys.toFloat()).coerceIn(0f, 1f)
    val widthFraction = (visibleWhiteKeys.toFloat() / totalWhiteKeys.toFloat()).coerceIn(0.15f, 1f)

    Box(
        modifier = modifier
            .height(28.dp)
            .width(136.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ChassisDark)
            .border(1.dp, ChassisBorder, RoundedCornerShape(4.dp))
            .pointerInput(visibleWhiteKeys, totalWhiteKeys) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.pressed) {
                            val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val targetOffset = (fraction * totalWhiteKeys) - (visibleWhiteKeys / 2f)
                            onScrollChanged(targetOffset.coerceIn(0f, maxOffset))
                            change.consume()
                        }
                    }
                }
            }
            .testTag("mini_keyboard_scrollbar"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val kw = size.width / totalWhiteKeys.toFloat()
            val h = size.height

            val activeStart = startFraction * size.width
            val activeWidth = widthFraction * size.width

            for (i in 0 until totalWhiteKeys) {
                val x = i * kw
                val inWindow = x + kw >= activeStart && x <= activeStart + activeWidth
                drawRect(
                    color = if (inWindow) Color(0xFFFFF6E5) else Color(0xFF4F535C),
                    topLeft = Offset(x, 0f),
                    size = Size(kw - 0.6f, h),
                )
            }
            val blackOffsets = setOf(0, 1, 3, 4, 5)
            for (i in 0 until totalWhiteKeys - 1) {
                if (i % 7 in blackOffsets) {
                    val x = (i + 0.68f) * kw
                    drawRect(
                        color = Color(0xFF131519),
                        topLeft = Offset(x, 0f),
                        size = Size(kw * 0.62f, h * 0.58f),
                    )
                }
            }
            // Amber draggable window frame
            drawRoundRect(
                color = LedOrangeStart,
                topLeft = Offset(activeStart.coerceAtLeast(0.5f), 1f),
                size = Size(activeWidth.coerceAtMost(size.width - activeStart), h - 2f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 2.6f),
            )
        }
    }
}

/**
 * Brushed dark steel background panel modifier mimicking the physical arranger chassis.
 */
@Composable
fun BrushedMetalBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1F2126), Color(0xFF121417), Color(0xFF1C1F24), Color(0xFF0D0E11)),
            ),
        )
        // Subtle brushed-metal hairlines
        val lineStep = 6f
        var y = 0f
        var idx = 0
        while (y < size.height) {
            val alpha = if (idx % 3 == 0) 0.045f else 0.02f
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += lineStep
            idx++
        }
    }
}

/**
 * Compact hardware-style LED volume slider placed in front of each workstation row.
 * Drag horizontally anywhere along the bar to smoothly raise/lower that row's volume (0–100%).
 */
@Composable
fun CompactRowVolumeControl(
    volume: Float,
    accentColor: Color,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 66.dp,
    tag: String = "",
) {
    val pct = (volume.coerceIn(0f, 1f) * 100f).toInt()
    Row(
        modifier = modifier
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .width(width)
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A0C10))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        if (change.pressed) {
                            val v = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onVolumeChange(v)
                            change.consume()
                        }
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Filled LED level bar
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillW = size.width * volume.coerceIn(0f, 1f)
                if (fillW > 1f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(accentColor.copy(alpha = 0.55f), accentColor.copy(alpha = 0.90f)),
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                    )
                }
            }
            // Crisp percentage readout overlaid cleanly
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "V$pct%",
                    color = Color.White,
                    fontFamily = com.example.ui.theme.JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
