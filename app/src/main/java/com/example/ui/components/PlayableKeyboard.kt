package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.midiToNoteName
import com.example.model.midiToSargam
import com.example.ui.theme.BengaliFamily
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDark
import com.example.ui.theme.KeyBlackBottom
import com.example.ui.theme.KeyBlackPressed
import com.example.ui.theme.KeyBlackTop
import com.example.ui.theme.KeyChordZoneTint
import com.example.ui.theme.KeyWhiteBottom
import com.example.ui.theme.KeyWhitePressed
import com.example.ui.theme.KeyWhiteTop
import com.example.ui.theme.LedBlue
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedGreenStart
import com.example.ui.theme.LedOrangeStart
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SplitLineRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class KeyRect(
    val midi: Int,
    val isBlack: Boolean,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

private val WHITE_STEPS = intArrayOf(0, 2, 4, 5, 7, 9, 11)
private val BLACK_AFTER_WHITE = mapOf(0 to 1, 2 to 3, 5 to 6, 7 to 8, 9 to 10)
private const val BASE_MIDI_C1 = 24
private const val TOTAL_WHITE_KEYS = 42 // C1..B6 (6 full octaves!)

private val ALL_WHITE_MIDIS: IntArray = IntArray(TOTAL_WHITE_KEYS).also { arr ->
    var m = BASE_MIDI_C1
    for (i in 0 until TOTAL_WHITE_KEYS) {
        arr[i] = m
        val step = m % 12
        m += if (step == 4 || step == 11) 1 else 2
    }
}

/**
 * Full 6-octave (C1..B6) smoothly finger-draggable multi-touch piano keyboard!
 * Includes:
 * - Dedicated top drag/scroll handle strip (drag left/right anywhere along the rail!)
 * - Optional DRAG mode toggle so dragging directly across the white/black keys pans smoothly
 * - Multi-touch chord + melody playing with CHORD ZONE / MELODY ZONE red split line
 * - Crisp note badges + optional Bengali Sargam labels!
 */
@Composable
fun PlayableKeyboard(
    scrollWhiteOffset: Float,
    whiteKeyCount: Int,
    splitOn: Boolean,
    splitMidiNote: Int,
    panMode: Boolean,
    pressedMidiNotes: Set<Int>,
    showSargam: Boolean,
    sargamRootSemitone: Int,
    onScrollChanged: (Float) -> Unit,
    onScrollDelta: (Float) -> Unit,
    onTogglePanMode: () -> Unit,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePointers = remember { mutableStateMapOf<Long, Int>() }
    val latestOnNoteOn by rememberUpdatedState(onNoteOn)
    val latestOnNoteOff by rememberUpdatedState(onNoteOff)
    val latestScrollOffset by rememberUpdatedState(scrollWhiteOffset)
    val latestScrollDelta by rememberUpdatedState(onScrollDelta)
    val latestScrollChanged by rememberUpdatedState(onScrollChanged)
    val latestWhiteCount by rememberUpdatedState(whiteKeyCount)
    val latestPanMode by rememberUpdatedState(panMode)

    DisposableEffect(Unit) {
        onDispose {
            activePointers.values.toSet().forEach { latestOnNoteOff(it) }
            activePointers.clear()
        }
    }

    fun buildKeyRects(width: Float, height: Float, scrollOffset: Float, visibleCount: Int): List<KeyRect> {
        val kw = width / visibleCount.toFloat()
        val blackW = kw * 0.58f
        val blackH = height * 0.58f
        val offsetPx = scrollOffset * kw

        val whites = mutableListOf<KeyRect>()
        val blacks = mutableListOf<KeyRect>()

        for (i in 0 until TOTAL_WHITE_KEYS) {
            val left = i * kw - offsetPx
            val right = left + kw
            if (right < -kw || left > width + kw) continue
            val whiteMidi = ALL_WHITE_MIDIS[i]
            whites.add(KeyRect(whiteMidi, false, left, 0f, right, height))

            val pc = whiteMidi % 12
            if (pc in BLACK_AFTER_WHITE && i < TOTAL_WHITE_KEYS - 1) {
                val bx = right - blackW / 2f
                blacks.add(KeyRect(whiteMidi + 1, true, bx, 0f, bx + blackW, blackH))
            }
        }
        // Black keys listed FIRST so hit-testing prioritizes black keys over white keys
        return blacks + whites
    }

    fun findMidiAt(pos: Offset, width: Float, height: Float): Int? {
        val keys = buildKeyRects(width, height, latestScrollOffset, latestWhiteCount)
        return keys.firstOrNull { pos.x in it.left..it.right && pos.y in it.top..it.bottom }?.midi
    }

    val maxOffset = (TOTAL_WHITE_KEYS - whiteKeyCount).coerceAtLeast(1).toFloat()
    val startFraction = (scrollWhiteOffset / TOTAL_WHITE_KEYS.toFloat()).coerceIn(0f, 1f)
    val widthFraction = (whiteKeyCount.toFloat() / TOTAL_WHITE_KEYS.toFloat()).coerceIn(0.15f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0D))
            .testTag("playable_keyboard"),
    ) {
        // Dedicated Interactive Keyboard Pan / Scroll Strip ("◀ টেনে ডানে-বামে নিন ▶")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(Color(0xFF14171D))
                .border(0.8.dp, ChassisBorder)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "◀ ডানে-বামে টানুন",
                fontFamily = BengaliFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                color = LedOrangeStart,
                maxLines = 1,
            )

            // Interactive horizontal slider thumb showing position across 6 octaves
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(ChassisDark)
                    .border(1.dp, ChassisBorder, RoundedCornerShape(7.dp))
                    .pointerInput(whiteKeyCount) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: continue
                                if (change.pressed) {
                                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val target = fraction * TOTAL_WHITE_KEYS - (whiteKeyCount / 2f)
                                    latestScrollChanged(target.coerceIn(0f, maxOffset))
                                    change.consume()
                                }
                            }
                        }
                    }
                    .testTag("keyboard_drag_strip"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tx = startFraction * size.width
                    val tw = widthFraction * size.width
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(LedOrangeStart, Color(0xFFFF7A33))),
                        topLeft = Offset(tx, 1.5f),
                        size = Size(tw.coerceAtLeast(18f), size.height - 3f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    // Subtle grip lines inside thumb
                    val cx = tx + tw / 2f
                    for (dx in listOf(-6f, 0f, 6f)) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(cx + dx, 4f),
                            end = Offset(cx + dx, size.height - 4f),
                            strokeWidth = 1.4f,
                        )
                    }
                }
            }

            // Toggle chip: Drag directly on keys (DRAG) vs Play/Glissando (PLAY)
            Box(
                modifier = Modifier
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (panMode) LedCyan else Color(0xFF282D38))
                    .border(1.dp, if (panMode) Color.White else LedCyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onTogglePanMode)
                    .padding(horizontal = 6.dp)
                    .testTag("keyboard_pan_mode_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (panMode) "DRAG ⇄" else "SLIDE ♪",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = if (panMode) Color(0xFF0A0C10) else TextPrimary,
                )
            }
        }

        // Main Playable Piano Keys Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(panMode) {
                        if (panMode) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                val kw = size.width.toFloat() / latestWhiteCount.toFloat()
                                if (kw > 1f) {
                                    latestScrollDelta(-dragAmount / kw)
                                }
                            }
                        } else {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    when (event.type) {
                                        PointerEventType.Press, PointerEventType.Move -> {
                                            val stillDown = mutableSetOf<Long>()
                                            for (change in event.changes) {
                                                if (change.pressed) {
                                                    stillDown.add(change.id.value)
                                                    val midi = findMidiAt(change.position, w, h)
                                                    val prev = activePointers[change.id.value]
                                                    if (midi != prev) {
                                                        if (prev != null) {
                                                            activePointers.remove(change.id.value)
                                                            if (!activePointers.values.contains(prev)) {
                                                                latestOnNoteOff(prev)
                                                            }
                                                        }
                                                        if (midi != null) {
                                                            val alreadyHeld = activePointers.values.contains(midi)
                                                            activePointers[change.id.value] = midi
                                                            if (!alreadyHeld) {
                                                                latestOnNoteOn(midi)
                                                            }
                                                        }
                                                    }
                                                    change.consume()
                                                }
                                            }
                                            val toRemove = activePointers.keys.filter { it !in stillDown }
                                            for (pid in toRemove) {
                                                val midi = activePointers.remove(pid)
                                                if (midi != null && !activePointers.values.contains(midi)) {
                                                    latestOnNoteOff(midi)
                                                }
                                            }
                                        }
                                        PointerEventType.Release, PointerEventType.Exit -> {
                                            val toRemove = activePointers.keys.toList()
                                            for (pid in toRemove) {
                                                val pressedStill = event.changes.any { it.id.value == pid && it.pressed }
                                                if (!pressedStill) {
                                                    val midi = activePointers.remove(pid)
                                                    if (midi != null && !activePointers.values.contains(midi)) {
                                                        latestOnNoteOff(midi)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val keys = buildKeyRects(w, h, scrollWhiteOffset, whiteKeyCount)
                val whiteKeys = keys.filter { !it.isBlack }
                val blackKeys = keys.filter { it.isBlack }

                val splitX = whiteKeys.firstOrNull { it.midi >= splitMidiNote }?.left ?: -1f

                // Draw white keys
                for (k in whiteKeys) {
                    val isPressed = k.midi in pressedMidiNotes
                    val inChordZone = splitOn && k.midi < splitMidiNote
                    val topColor = when {
                        isPressed -> KeyWhitePressed
                        inChordZone -> KeyChordZoneTint
                        else -> KeyWhiteTop
                    }
                    val bottomColor = when {
                        isPressed -> Color(0xFFFFB270)
                        inChordZone -> Color(0xFFF6E3E3)
                        else -> KeyWhiteBottom
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                        topLeft = Offset(k.left + 1f, 0f),
                        size = Size(k.right - k.left - 2f, h - 2f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    drawRect(
                        color = Color(0xFF1A1D22).copy(alpha = 0.45f),
                        topLeft = Offset(k.right - 1f, 0f),
                        size = Size(1.5f, h),
                    )
                    drawWhiteKeyLabel(
                        midi = k.midi,
                        centerX = (k.left + k.right) / 2f,
                        bottomY = h,
                        keyWidth = k.right - k.left,
                        showSargam = showSargam,
                        sargamRoot = sargamRootSemitone,
                    )
                }

                // Draw black keys
                for (k in blackKeys) {
                    val isPressed = k.midi in pressedMidiNotes
                    val bodyBrush = if (isPressed) {
                        Brush.verticalGradient(listOf(KeyBlackPressed, Color(0xFFD84315)))
                    } else {
                        Brush.verticalGradient(listOf(KeyBlackTop, KeyBlackBottom))
                    }
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(k.left + 2f, 2f),
                        size = Size(k.right - k.left, k.bottom),
                        cornerRadius = CornerRadius(5f, 5f),
                    )
                    drawRoundRect(
                        brush = bodyBrush,
                        topLeft = Offset(k.left, 0f),
                        size = Size(k.right - k.left, k.bottom),
                        cornerRadius = CornerRadius(5f, 5f),
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isPressed) 0.3f else 0.16f),
                        topLeft = Offset(k.left + 3f, 2f),
                        size = Size(k.right - k.left - 6f, k.bottom * 0.72f),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }

                // Split line with crisp readable dark-outline pills so labels never clash with black keys!
                if (splitOn && splitX > 20f && splitX < w - 20f) {
                    drawLine(
                        color = SplitLineRed,
                        start = Offset(splitX, 0f),
                        end = Offset(splitX, h),
                        strokeWidth = 4.5f,
                    )

                    val pillH = 26f
                    val pillY = 6f
                    // Left pill: CHORD ZONE
                    drawRoundRect(
                        color = Color(0xD90E1015),
                        topLeft = Offset(splitX - 142f, pillY),
                        size = Size(134f, pillH),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    // Right pill: MELODY ZONE
                    drawRoundRect(
                        color = Color(0xD90E1015),
                        topLeft = Offset(splitX + 8f, pillY),
                        size = Size(146f, pillH),
                        cornerRadius = CornerRadius(12f, 12f),
                    )

                    val paintLeft = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#FF8A80")
                        textSize = 18f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.RIGHT
                        isAntiAlias = true
                    }
                    val paintRight = android.graphics.Paint(paintLeft).apply {
                        color = android.graphics.Color.parseColor("#FFD54F")
                        textAlign = android.graphics.Paint.Align.LEFT
                    }
                    drawContext.canvas.nativeCanvas.drawText("CHORD ZONE ◀", splitX - 16f, pillY + 19f, paintLeft)
                    drawContext.canvas.nativeCanvas.drawText("▶ MELODY ZONE", splitX + 16f, pillY + 19f, paintRight)
                }
            }

            // Helpful banner overlay when user turns on DRAG mode to slide directly on keys
            if (panMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0D1017))
                        .border(1.5.dp, LedCyan, RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "◀ আঙুল দিয়ে টেনে ডানে-বামে নিন  •  Tap SLIDE ♪ to play ▶",
                        fontFamily = BengaliFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = LedCyan,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawWhiteKeyLabel(
    midi: Int,
    centerX: Float,
    bottomY: Float,
    keyWidth: Float,
    showSargam: Boolean,
    sargamRoot: Int,
) {
    val label = midiToNoteName(midi)
    val isC = midi % 12 == 0
    val badgeColor = when (midi) {
        36 -> Color(0xFF5C6BC0)
        48 -> LedBlue
        60 -> LedGreenStart
        72 -> LedOrangeStart
        84 -> Color(0xFFAB47BC)
        else -> if (isC) Color(0xFF455A64) else null
    }

    val yNote = bottomY - (bottomY * 0.13f)
    if (badgeColor != null) {
        val r = (keyWidth * 0.30f).coerceIn(13f, 24f)
        drawCircle(
            color = badgeColor,
            radius = r,
            center = Offset(centerX, yNote - 6f),
        )
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = (r * 0.90f).coerceIn(14f, 26f)
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        drawContext.canvas.nativeCanvas.drawText(label, centerX, yNote + (p.textSize * 0.15f), p)
    } else {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#2B303A")
            textSize = (keyWidth * 0.30f).coerceIn(14f, 22f)
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        drawContext.canvas.nativeCanvas.drawText(label, centerX, yNote, p)
    }

    if (showSargam) {
        val sargam = midiToSargam(midi, sargamRoot)
        val sp = android.graphics.Paint().apply {
            color = if (isC) android.graphics.Color.parseColor("#D84315") else android.graphics.Color.parseColor("#5C6B7F")
            textSize = (keyWidth * 0.25f).coerceIn(12f, 20f)
            isFakeBoldText = isC
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        drawContext.canvas.nativeCanvas.drawText(sargam, centerX, bottomY - (bottomY * 0.29f), sp)
    }
}
