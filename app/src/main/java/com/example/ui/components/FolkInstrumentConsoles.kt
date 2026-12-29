package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InstrumentMode
import com.example.model.InstrumentType
import com.example.model.PadSound
import com.example.ui.theme.AccentBanjo
import com.example.ui.theme.AccentDotara
import com.example.ui.theme.AccentEktara
import com.example.ui.theme.BengaliFamily
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisDark
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive Tabla console: realistic Bayan (left bass) + Dayan (right treble) drumheads
 * alongside instant bol trigger pads.
 */
@Composable
fun TablaConsole(
    activePads: Set<PadSound>,
    onTriggerPad: (PadSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hit: (PadSound) -> Unit = { pad ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTriggerPad(pad)
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A120E), ChassisBlack)))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Bayan drumhead
        DrumheadView(
            title = "গে • বায়া",
            subtitle = "Bayan Bass",
            isPressed = PadSound.TABLA_GE in activePads || PadSound.TABLA_DHA in activePads,
            rimColor = Color(0xFF9C5428),
            skinColors = listOf(Color(0xFFF3E2C5), Color(0xFFD5B58A)),
            syahiOffset = Offset(-0.14f, -0.05f),
            syahiRadiusFactor = 0.42f,
            onClick = { hit(PadSound.TABLA_GE) },
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .aspectRatio(1f)
                .testTag("tabla_bayan_head"),
        )

        // Center Bol pad matrix
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(PadSound.TABLA_DHA, PadSound.TABLA_DHIN, PadSound.TABLA_NA, PadSound.TABLA_TIN, PadSound.TABLA_TA).forEach { pad ->
                    PercussionPadTile(pad, pad in activePads, { hit(pad) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(PadSound.TABLA_GE, PadSound.TABLA_KE, PadSound.TABLA_TE, PadSound.TABLA_TIRA, PadSound.TABLA_KITA).forEach { pad ->
                    PercussionPadTile(pad, pad in activePads, { hit(pad) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }

        // Right Dayan drumhead
        DrumheadView(
            title = "না / ধা • ডায়া",
            subtitle = "Dayan Treble",
            isPressed = PadSound.TABLA_NA in activePads || PadSound.TABLA_TIN in activePads || PadSound.TABLA_TA in activePads,
            rimColor = Color(0xFFB56E32),
            skinColors = listOf(Color(0xFFFFF0D4), Color(0xFFD8BC93)),
            syahiOffset = Offset.Zero,
            syahiRadiusFactor = 0.46f,
            onClick = { hit(PadSound.TABLA_NA) },
            modifier = Modifier
                .fillMaxHeight(0.92f)
                .aspectRatio(1f)
                .testTag("tabla_dayan_head"),
        )
    }
}

/**
 * Interactive Bengali Folk Dhol console with booming Dagga & crisp bamboo-stick Tilli sides.
 */
@Composable
fun DholConsole(
    activePads: Set<PadSound>,
    onTriggerPad: (PadSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val hit: (PadSound) -> Unit = { pad ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTriggerPad(pad)
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF211010), ChassisBlack)))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrumheadView(
            title = "ধোম • বাম",
            subtitle = "Dagga Bass",
            isPressed = PadSound.DHOL_DHOM in activePads || PadSound.DHOL_GHA in activePads,
            rimColor = Color(0xFFB71C1C),
            skinColors = listOf(Color(0xFFF6DEC0), Color(0xFFCFA77B)),
            syahiOffset = Offset.Zero,
            syahiRadiusFactor = 0.28f,
            onClick = { hit(PadSound.DHOL_DHOM) },
            accentPomPoms = true,
            modifier = Modifier
                .fillMaxHeight(0.96f)
                .aspectRatio(1f)
                .testTag("dhol_bass_head"),
        )

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(PadSound.DHOL_DHOM, PadSound.DHOL_GHA, PadSound.DHOL_DHIN, PadSound.DHOL_ROLL).forEach { pad ->
                    PercussionPadTile(pad, pad in activePads, { hit(pad) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(PadSound.DHOL_TA, PadSound.DHOL_NA, PadSound.DHOL_THAP, PadSound.DHOL_CHIK).forEach { pad ->
                    PercussionPadTile(pad, pad in activePads, { hit(pad) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }

        DrumheadView(
            title = "তা • কাঠি",
            subtitle = "Tilli Stick",
            isPressed = PadSound.DHOL_TA in activePads || PadSound.DHOL_NA in activePads,
            rimColor = Color(0xFFE65100),
            skinColors = listOf(Color(0xFFFFF3DC), Color(0xFFE2C39B)),
            syahiOffset = Offset.Zero,
            syahiRadiusFactor = 0.20f,
            onClick = { hit(PadSound.DHOL_TA) },
            accentPomPoms = true,
            modifier = Modifier
                .fillMaxHeight(0.92f)
                .aspectRatio(1f)
                .testTag("dhol_tilli_head"),
        )
    }
}

/**
 * 12-Pad electronic Octapad & Bengali folk Stick/Manjira/Ghungroo console.
 */
@Composable
fun StickPadConsole(
    activePads: Set<PadSound>,
    onTriggerPad: (PadSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val pads = remember { PadSound.entries.filter { it.category == InstrumentMode.STICK_PAD } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF13111E), ChassisBlack)))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (rowIdx in 0..1) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (colIdx in 0..5) {
                    val pad = pads[rowIdx * 6 + colIdx]
                    PercussionPadTile(
                        pad = pad,
                        isActive = pad in activePads,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTriggerPad(pad)
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * Expressive Bengali folk Ektara single-string pluck console with vibrating string Canvas.
 */
@Composable
fun EktaraConsole(
    pressedMidiNotes: Set<Int>,
    octaveShift: Int,
    onPluckNote: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notes = listOf(
        Triple(60 + octaveShift * 12, "সা", "C"),
        Triple(62 + octaveShift * 12, "রে", "D"),
        Triple(64 + octaveShift * 12, "গা", "E"),
        Triple(65 + octaveShift * 12, "মা", "F"),
        Triple(67 + octaveShift * 12, "পা", "G"),
        Triple(69 + octaveShift * 12, "ধা", "A"),
        Triple(71 + octaveShift * 12, "নি", "B"),
        Triple(72 + octaveShift * 12, "সা'", "C+"),
    )
    val anyActive = pressedMidiNotes.isNotEmpty()

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF211A0A), ChassisBlack)))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Ektara Gourd visual pluck pad
        Box(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .aspectRatio(1.1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF3E290F), Color(0xFF140D05))))
                .border(2.dp, if (anyActive) AccentEktara else AccentEktara.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = AccentEktara),
                    onClick = { onPluckNote(60 + octaveShift * 12) },
                )
                .testTag("ektara_drone_pad"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val cx = size.width / 2f
                val cy = size.height * 0.65f
                val gourdR = size.minDimension * 0.30f
                // Bamboo neck
                drawLine(Color(0xFFBC7B2C), Offset(cx, 6f), Offset(cx, cy), strokeWidth = 10f, cap = StrokeCap.Round)
                // Resonator gourd
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFE09134), Color(0xFF8C4912))),
                    radius = gourdR,
                    center = Offset(cx, cy),
                )
                drawCircle(Color(0xFFFFCA28), radius = gourdR * 0.92f, center = Offset(cx, cy), style = Stroke(2f))
                // Vibrant string
                val path = Path().apply {
                    moveTo(cx, 6f)
                    if (anyActive) {
                        quadraticTo(cx + 18f, size.height * 0.35f, cx, cy)
                    } else {
                        lineTo(cx, cy)
                    }
                }
                drawPath(path, color = if (anyActive) Color(0xFFFFF59D) else Color(0xFFECEFF1), style = Stroke(if (anyActive) 4f else 2.5f))
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("একতারা ড্রোন", fontFamily = BengaliFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AccentEktara)
                Text("Tap to Pluck", fontFamily = SpaceGroteskFamily, fontSize = 9.sp, color = TextSecondary)
            }
        }

        // Sargam string pluck buttons
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            notes.forEach { (midi, sargam, noteLabel) ->
                val isHit = midi in pressedMidiNotes
                val scale by animateFloatAsState(if (isHit) 0.94f else 1f, spring(), label = "ekScale")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .scale(scale)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isHit) Brush.verticalGradient(listOf(AccentEktara, Color(0xFFF57F17)))
                            else Brush.verticalGradient(listOf(Color(0xFF332610), Color(0xFF1A1308))),
                        )
                        .border(1.5.dp, if (isHit) Color.White else AccentEktara.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { onPluckNote(midi) }
                        .testTag("ektara_note_$noteLabel"),
                    contentAlignment = Alignment.Center,
                ) {
                    // Decorative string line behind label
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = if (isHit) Color.White.copy(alpha = 0.65f) else AccentEktara.copy(alpha = 0.25f),
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = if (isHit) 4f else 2f,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(sargam, fontFamily = BengaliFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (isHit) ChassisBlack else TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(noteLabel, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = if (isHit) ChassisBlack else AccentEktara)
                    }
                }
            }
        }
    }
}

/**
 * Interactive Dotara / Banjo strum & melody fretboard console!
 */
@Composable
fun DotaraBanjoConsole(
    instrument: InstrumentType,
    pressedMidiNotes: Set<Int>,
    octaveShift: Int,
    onPluckNote: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBanjo = instrument == InstrumentType.BANJO
    val accent = if (isBanjo) AccentBanjo else AccentDotara
    val baseMidi = 55 + octaveShift * 12 // G3 base typical of Dotara/Banjo tuning
    val openStrings = listOf(
        Pair(baseMidi + 12, if (isBanjo) "D4" else "পা (G)"),
        Pair(baseMidi + 7, if (isBanjo) "B3" else "সা (C)"),
        Pair(baseMidi + 5, if (isBanjo) "G3" else "পা (Lo)"),
        Pair(baseMidi, if (isBanjo) "D3" else "সা (Lo)"),
    )
    val fretOffsets = listOf(0, 2, 4, 5, 7, 9, 11, 12)
    val fretLabels = listOf("সা", "রে", "গা", "মা", "পা", "ধা", "নি", "সা'")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(if (isBanjo) Color(0xFF23180C) else Color(0xFF240E1A), ChassisBlack),
                ),
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // String header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isBanjo) "বেঞ্জো ফ্রেটবোর্ড  •  Banjo Strings" else "দোতারা ফ্রেটবোর্ড  •  Folk Double-String Dotara",
                fontFamily = BengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = accent,
            )
            Text(
                text = "Tap frets to pluck • প্রতি তারে সুর বাজান",
                fontFamily = BengaliFamily,
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }

        // 4 Horizontal strings with fret pads
        openStrings.forEachIndexed { sIdx, (openMidi, stringName) ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(Color(0xFF1F1612), RoundedCornerShape(6.dp))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .clickable { onPluckNote(openMidi) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringName, fontFamily = BengaliFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = accent)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Underlying metallic string visual
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = accent.copy(alpha = 0.55f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = (5f - sIdx * 0.7f).coerceAtLeast(2f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        fretOffsets.forEachIndexed { fIdx, semitones ->
                            val midi = openMidi + semitones
                            val active = midi in pressedMidiNotes
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (active) accent.copy(alpha = 0.9f)
                                        else Color(0xFF1F2229).copy(alpha = 0.76f),
                                    )
                                    .border(
                                        1.dp,
                                        if (active) Color.White else accent.copy(alpha = 0.25f),
                                        RoundedCornerShape(5.dp),
                                    )
                                    .clickable { onPluckNote(midi) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = fretLabels[fIdx],
                                    fontFamily = BengaliFamily,
                                    fontWeight = if (fIdx == 0 || fIdx == 4 || fIdx == 7) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp,
                                    color = if (active) ChassisBlack else TextPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrumheadView(
    title: String,
    subtitle: String,
    isPressed: Boolean,
    rimColor: Color,
    skinColors: List<Color>,
    syahiOffset: Offset,
    syahiRadiusFactor: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentPomPoms: Boolean = false,
) {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 900f),
        label = "drumScale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(if (isPressed) 14.dp else 6.dp, CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.4f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer wooden rim
            drawCircle(color = rimColor, radius = r, center = center)
            // Drum skin
            drawCircle(
                brush = Brush.radialGradient(skinColors, center = center, radius = r * 0.88f),
                radius = r * 0.85f,
                center = center,
            )
            // Leather braid knots around rim
            val knots = 12
            for (i in 0 until knots) {
                val a = (2.0 * Math.PI * i) / knots
                val kx = center.x + (cos(a) * r * 0.91f).toFloat()
                val ky = center.y + (sin(a) * r * 0.91f).toFloat()
                val dotColor = if (accentPomPoms) {
                    when (i % 3) {
                        0 -> Color(0xFFFFD54F)
                        1 -> Color(0xFFEF5350)
                        else -> Color(0xFF4CAF50)
                    }
                } else Color(0xFF5D3A1A)
                drawCircle(color = dotColor, radius = r * 0.055f, center = Offset(kx, ky))
            }
            // Syahi (traditional black tuning paste)
            val sCenter = Offset(center.x + syahiOffset.x * r, center.y + syahiOffset.y * r)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF33363B), Color(0xFF0A0B0D))),
                radius = r * syahiRadiusFactor,
                center = sCenter,
            )
            if (isPressed) {
                drawCircle(color = Color.White.copy(alpha = 0.25f), radius = r * 0.85f, center = center)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontFamily = BengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                fontFamily = SpaceGroteskFamily,
                fontSize = 8.sp,
                color = Color.White.copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
private fun PercussionPadTile(
    pad: PadSound,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isActive) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 850f),
        label = "padScale",
    )
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                if (isActive) Brush.verticalGradient(listOf(pad.color, pad.color.copy(alpha = 0.72f)))
                else Brush.verticalGradient(listOf(Color(0xFF282B33), ChassisDark)),
            )
            .border(
                width = if (isActive) 2.2.dp else 1.3.dp,
                color = if (isActive) Color.White else pad.color.copy(alpha = 0.65f),
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = pad.color),
                onClick = onClick,
            )
            .testTag("pad_${pad.id}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = pad.bengaliLabel,
                fontFamily = BengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isActive) ChassisBlack else TextPrimary,
                maxLines = 1,
            )
            Text(
                text = pad.label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                color = if (isActive) ChassisBlack.copy(alpha = 0.85f) else pad.color,
                maxLines = 1,
            )
        }
    }
}
