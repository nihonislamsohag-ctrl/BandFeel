package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BandFeelUiState
import com.example.model.InstrumentMode
import com.example.model.InstrumentType
import com.example.model.MixerChannel
import com.example.model.RecordingEntry
import com.example.ui.theme.BengaliFamily
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDark
import com.example.ui.theme.ChassisElevated
import com.example.ui.theme.ChassisPanel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedGreenStart
import com.example.ui.theme.LedOrangeStart
import com.example.ui.theme.LedRedStart
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SoundPanelOverlay(
    state: BandFeelUiState,
    onSelectInstrument: (InstrumentType) -> Unit,
    onSelectToneVariant: (Int) -> Unit,
    onToggleLayer: (Boolean) -> Unit,
    onSelectLayer: (InstrumentType?) -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(
        title = "Sound Bank • বাদ্যযন্ত্র তালিকা (Original Stereo Voices)",
        onClose = onClose,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Voice:",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    listOf(0 to "Classic", 1 to "Stage Rich", 2 to "Soft Solo").forEach { (idx, label) ->
                        HardwareButton(
                            text = label,
                            onClick = { onSelectToneVariant(idx) },
                            style = if (state.toneVariant == idx) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.DARK,
                            fontSize = 10.sp,
                            height = 26.dp,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Dual Layer:",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = if (state.layerEnabled) LedOrangeStart else TextSecondary,
                    )
                    Switch(
                        checked = state.layerEnabled,
                        onCheckedChange = onToggleLayer,
                        colors = SwitchDefaults.colors(checkedTrackColor = LedOrangeStart),
                    )
                    if (state.layerEnabled) {
                        val layerChoices = InstrumentType.entries.filter { it.surfaceMode == InstrumentMode.KEYBOARD }
                        layerChoices.take(4).forEach { inst ->
                            HardwareButton(
                                text = inst.shortName,
                                onClick = { onSelectLayer(inst) },
                                style = if (state.secondaryLayerInstrument == inst) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.DARK,
                                fontSize = 10.sp,
                                height = 26.dp,
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 132.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(InstrumentType.entries) { inst ->
                    val selected = state.selectedInstrument == inst
                    Box(
                        modifier = Modifier
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) inst.accent.copy(alpha = 0.22f) else ChassisElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) inst.accent else ChassisBorder,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectInstrument(inst) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("sound_card_${inst.name}"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(inst.accent.copy(alpha = 0.25f))
                                    .border(1.dp, inst.accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = inst.accent, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(inst.bengaliName, fontFamily = BengaliFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
                                Text(inst.englishName, fontFamily = SpaceGroteskFamily, fontSize = 10.sp, color = inst.accent, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FxPanelOverlay(
    state: BandFeelUiState,
    onReverb: (Float) -> Unit,
    onDelay: (Float) -> Unit,
    onDelayTime: (Float) -> Unit,
    onBrightness: (Float) -> Unit,
    onVibrato: (Float) -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(title = "FX Processor • সাউন্ড ইফেক্ট", onClose = onClose) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            FxSliderRow("Reverb (রিভার্ব)", state.fx.reverbAmount, 0f..1f, "${(state.fx.reverbAmount * 100).toInt()}%", LedCyan, onReverb)
            FxSliderRow("Delay / Echo (ইকো)", state.fx.delayAmount, 0f..1f, "${(state.fx.delayAmount * 100).toInt()}%", LedOrangeStart, onDelay)
            FxSliderRow("Echo Time", state.fx.delayTimeMs, 100f..600f, "${state.fx.delayTimeMs.toInt()} ms", LedOrangeStart, onDelayTime)
            FxSliderRow("Brightness / Tone", state.fx.brightness, 0f..1f, "${(state.fx.brightness * 100).toInt()}%", LedGreenStart, onBrightness)
            FxSliderRow("Flute / Reed Vibrato", state.fx.vibratoDepth, 0f..1f, "${(state.fx.vibratoDepth * 100).toInt()}%", LedCyan, onVibrato)
        }
    }
}

@Composable
fun MixPanelOverlay(
    state: BandFeelUiState,
    onMaster: (Float) -> Unit,
    onLead: (Float) -> Unit,
    onDrum: (Float) -> Unit,
    onBass: (Float) -> Unit,
    onAcc1: (Float) -> Unit,
    onAcc2: (Float) -> Unit,
    onPad: (Float) -> Unit,
    onToggleMute: (MixerChannel) -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(title = "Console Mixer • মিক্সার", onClose = onClose) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            FxSliderRow("Master Volume", state.mixer.masterVolume, 0f..1f, "${(state.mixer.masterVolume * 100).toInt()}%", LedOrangeStart, onMaster)
            FxSliderRow("Lead Instrument", state.mixer.leadVolume, 0f..1f, "${(state.mixer.leadVolume * 100).toInt()}%", LedCyan, onLead)
            MixerChannelRow("Drum / Tabla / Dhol", state.mixer.drumVolume, MixerChannel.DRUM in state.mixer.mutedChannels, { onToggleMute(MixerChannel.DRUM) }, onDrum)
            MixerChannelRow("Bass Guitar", state.mixer.bassVolume, MixerChannel.BASS in state.mixer.mutedChannels, { onToggleMute(MixerChannel.BASS) }, onBass)
            MixerChannelRow("ACC1 (Dotara/Chord)", state.mixer.acc1Volume, MixerChannel.ACC1 in state.mixer.mutedChannels, { onToggleMute(MixerChannel.ACC1) }, onAcc1)
            MixerChannelRow("ACC2 (Flute Fill)", state.mixer.acc2Volume, MixerChannel.ACC2 in state.mixer.mutedChannels, { onToggleMute(MixerChannel.ACC2) }, onAcc2)
            MixerChannelRow("Ambient PAD", state.mixer.padVolume, MixerChannel.PAD in state.mixer.mutedChannels, { onToggleMute(MixerChannel.PAD) }, onPad)
        }
    }
}

@Composable
fun SettingPanelOverlay(
    state: BandFeelUiState,
    onToggleSargam: () -> Unit,
    onSetKeyCount: (Int) -> Unit,
    onPlayRecording: (RecordingEntry) -> Unit,
    onDeleteRecording: (RecordingEntry) -> Unit,
    onShowLogoSplash: () -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(title = "Settings & Recordings • সেটিং ও রেকর্ডিং", onClose = onClose) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Left: preferences & logo
            Column(
                modifier = Modifier.weight(0.45f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChassisElevated, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.bandfeel_logo),
                        contentDescription = stringResource(R.string.cd_bandfeel_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BandFeel Studio", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                        Text("বাজনার অ্যাপ • Niyon Islam Sohag", fontFamily = BengaliFamily, fontSize = 11.sp, color = LedOrangeStart)
                    }
                    HardwareButton("Logo", onClick = onShowLogoSplash, style = HardwareBtnStyle.DARK, fontSize = 10.sp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChassisElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("বাংলা সারগাম (সা রে গা মা)", fontFamily = BengaliFamily, fontSize = 13.sp, color = TextPrimary)
                    Switch(checked = state.showBengaliSargam, onCheckedChange = { onToggleSargam() })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChassisElevated, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Visible White Keys", fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 13, 15, 18).forEach { count ->
                            HardwareButton(
                                text = "$count",
                                onClick = { onSetKeyCount(count) },
                                style = if (state.keyCount == count) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.DARK,
                                fontSize = 11.sp,
                                height = 28.dp,
                            )
                        }
                    }
                }
            }

            // Right: WAV Recordings Library
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .background(ChassisDark, RoundedCornerShape(10.dp))
                    .border(1.dp, ChassisBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
            ) {
                Text(
                    text = "Saved Recordings (${state.recordings.size})",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = LedOrangeStart,
                )
                Spacer(Modifier.height(6.dp))
                if (state.recordings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "REC বোতামে চাপ দিয়ে আপনার সুর রেকর্ড করুন!",
                            fontFamily = BengaliFamily,
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(state.recordings, key = { it.id }) { rec ->
                            val isPlaying = state.playingRecordingId == rec.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ChassisElevated, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { onPlayRecording(rec) }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_recording),
                                        tint = if (isPlaying) LedRedStart else LedGreenStart,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.name, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = TextPrimary, maxLines = 1)
                                    Text("${rec.durationSec} sec • WAV", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextSecondary)
                                }
                                IconButton(onClick = { onDeleteRecording(rec) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_recording),
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelScaffold(
    title: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisPanel.copy(alpha = 0.97f))
            .border(1.dp, ChassisBorder)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontFamily = BengaliFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = LedOrangeStart,
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_panel_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_panel), tint = TextPrimary)
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun FxSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    color: Color,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = TextPrimary, modifier = Modifier.width(145.dp), maxLines = 1)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
            modifier = Modifier.weight(1f).height(24.dp),
        )
        Text(readout, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = color, modifier = Modifier.width(56.dp))
    }
}

@Composable
private fun MixerChannelRow(
    label: String,
    value: Float,
    muted: Boolean,
    onToggleMute: () -> Unit,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, fontFamily = SpaceGroteskFamily, fontSize = 12.sp, color = if (muted) TextSecondary else TextPrimary, modifier = Modifier.width(145.dp), maxLines = 1)
        HardwareButton(
            text = if (muted) "MUTED" else "ON",
            onClick = onToggleMute,
            style = if (muted) HardwareBtnStyle.RED else HardwareBtnStyle.GREEN_ACTIVE,
            fontSize = 9.sp,
            height = 26.dp,
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = if (muted) Color.Gray else LedGreenStart, activeTrackColor = if (muted) Color.Gray else LedGreenStart),
            modifier = Modifier.weight(1f).height(24.dp),
        )
        Text("${(value * 100).toInt()}%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TextPrimary, modifier = Modifier.width(42.dp))
    }
}
