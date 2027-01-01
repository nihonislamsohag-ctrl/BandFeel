package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AmbientPadLoop
import com.example.model.BandFeelUiState
import com.example.model.InstrumentMode
import com.example.model.InstrumentType
import com.example.model.LiveBeatLoop
import com.example.model.MixerChannel
import com.example.model.RhythmStyle
import com.example.model.StyleSection
import com.example.model.WorkstationTab
import com.example.ui.components.BandFeelSplashScreen
import com.example.ui.components.BandFeelWelcomeImageOverlay
import com.example.ui.components.BpmRotaryDial
import com.example.ui.components.BrushedMetalBackground
import com.example.ui.components.CompactRowVolumeControl
import com.example.ui.components.DotaraBanjoConsole
import com.example.ui.components.DholConsole
import com.example.ui.components.EktaraConsole
import com.example.ui.components.FxPanelOverlay
import com.example.ui.components.HardwareBtnStyle
import com.example.ui.components.HardwareButton
import com.example.ui.components.MiniKeyboardRangeBar
import com.example.ui.components.MixPanelOverlay
import com.example.ui.components.PlayableKeyboard
import com.example.ui.components.SettingPanelOverlay
import com.example.ui.components.SoundPanelOverlay
import com.example.ui.components.StickPadConsole
import com.example.ui.components.TablaConsole
import com.example.ui.theme.BengaliFamily
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.ChassisBorder
import com.example.ui.theme.ChassisDark
import com.example.ui.theme.ChassisElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedGreenStart
import com.example.ui.theme.LedOrangeStart
import com.example.ui.theme.LedRedStart
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BandFeelViewModel

@Composable
fun BandFeelApp(
    state: BandFeelUiState,
    viewModel: BandFeelViewModel,
    onExitApp: () -> Unit,
) {
    if (!state.showSplash && state.activeTab != WorkstationTab.PERFORM) {
        BackHandler { viewModel.selectTab(WorkstationTab.PERFORM) }
    }

    Box(modifier = Modifier.fillMaxSize().background(ChassisBlack)) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChassisBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Main Arranger Workstation
        Column(modifier = Modifier.fillMaxSize()) {
            // Console Top Section with brushed dark steel backdrop
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f),
            ) {
                BrushedMetalBackground()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // ROW 1: Master Vol | EXIT | Logo | Perform | Sound | FX | Mix | Setting | Rhythm Picker | Start | REC | OUT
                    TopWorkstationBar(
                        state = state,
                        onExit = onExitApp,
                        onLogoClick = viewModel::showSplashScreen,
                        onSelectTab = viewModel::selectTab,
                        onToggleRhythmMenu = viewModel::toggleRhythmMenu,
                        onSelectRhythm = viewModel::selectRhythmStyle,
                        onTogglePlay = viewModel::togglePlayStyle,
                        onToggleRec = viewModel::toggleRecording,
                        onMasterVolumeChange = viewModel::updateMasterVolume,
                    )

                    // ROW 2 (Live Badyo Loop Bar): [Vol] | [ON/OFF] | ঢোলের বাদ্য | স্টিক প্যাড ঢোল | ড্রাম সেট বাদ্য | তবলা বাদ্য | বাউল ঢোল
                    LiveRhythmLoopBar(
                        liveLoopOn = state.liveLoopOn,
                        selectedLoop = state.selectedLiveLoop,
                        beatIndex = state.liveLoopBeat,
                        volume = state.mixer.liveLoopVolume,
                        onVolumeChange = viewModel::updateLiveLoopVolume,
                        onTogglePower = viewModel::toggleLiveLoopPower,
                        onSelectLoop = viewModel::selectLiveLoop,
                    )

                    // ROW 3: [Vol] | Intro | Var 1-4 | F1-F4 | Break | End | T- +0 T+ | [ON/OFF]
                    SectionAndTransposeRow(
                        activeSection = state.activeSection,
                        isPlaying = state.isPlayingStyle,
                        transpose = state.transpose,
                        arrangerPowerOn = state.arrangerPowerOn,
                        volume = state.mixer.styleVolume,
                        onVolumeChange = viewModel::updateStyleVolume,
                        onSelectSection = viewModel::selectSection,
                        onTransposeDelta = viewModel::changeTranspose,
                        onTogglePower = viewModel::toggleArrangerPower,
                    )

                    // ROW 4: [Vol] | BPM dial + 120 + TAP | 8- MiniKeys(draggable!) 8+ | STS 1-4 | PAD P1-P4 Stop
                    BpmOctaveStsPadRow(
                        state = state,
                        onPadVolumeChange = viewModel::updatePadVolume,
                        onBpmDelta = viewModel::changeBpm,
                        onTapTempo = viewModel::tapTempo,
                        onOctaveDelta = viewModel::changeOctave,
                        onScrollChanged = viewModel::setKeyboardScroll,
                        onSelectSts = viewModel::selectSts,
                        onTogglePad = viewModel::toggleAmbientPad,
                    )

                    // ROW 5: [Vol] | MUTE Drum/Bass/ACC1/ACC2/PAD | SYNC | C.MEM | AUTO | METRO | SPLIT ON | SUSTAIN
                    MuteAndPerformanceRow(
                        state = state,
                        onAccVolumeChange = viewModel::updateAccVolume,
                        onToggleMute = viewModel::toggleMute,
                        onToggleSync = viewModel::toggleSync,
                        onToggleCmem = viewModel::toggleChordMemory,
                        onToggleAuto = viewModel::toggleAutoFill,
                        onToggleMetro = viewModel::toggleMetronome,
                        onToggleSplit = viewModel::toggleSplit,
                        onToggleSustain = viewModel::toggleSustain,
                    )

                    // ROW 6: [Vol] | BandFeel Bengali Instrument Quick-Bar (all 11 instruments one tap away!)
                    InstrumentQuickBar(
                        selectedInstrument = state.selectedInstrument,
                        chordLabel = state.chordRoot.label,
                        leadVolume = state.mixer.leadVolume,
                        onLeadVolumeChange = viewModel::updateLeadVolume,
                        onSelectInstrument = viewModel::selectInstrument,
                    )
                }
            }

            // Bottom Playable Surface (Keyboard OR dedicated Folk Console!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .background(ChassisBlack),
            ) {
                when (state.selectedInstrument.surfaceMode) {
                    InstrumentMode.KEYBOARD -> {
                        val splitMidi = 60 // Middle C (C4) split line on full 6-octave range
                        PlayableKeyboard(
                            scrollWhiteOffset = state.keyboardScrollWhiteOffset,
                            whiteKeyCount = state.keyCount,
                            splitOn = state.splitOn,
                            splitMidiNote = splitMidi,
                            panMode = state.keyboardPanMode,
                            pressedMidiNotes = state.pressedMidiNotes,
                            showSargam = state.showBengaliSargam,
                            sargamRootSemitone = if (state.splitOn) state.chordRoot.rootSemitone else 0,
                            onScrollChanged = viewModel::setKeyboardScroll,
                            onScrollDelta = viewModel::shiftKeyboardScroll,
                            onTogglePanMode = viewModel::toggleKeyboardPanMode,
                            onNoteOn = viewModel::onKeyPressed,
                            onNoteOff = viewModel::onKeyReleased,
                        )
                    }
                    InstrumentMode.TABLA -> {
                        TablaConsole(
                            activePads = state.activePads,
                            onTriggerPad = viewModel::triggerPad,
                        )
                    }
                    InstrumentMode.DHOL -> {
                        DholConsole(
                            activePads = state.activePads,
                            onTriggerPad = viewModel::triggerPad,
                        )
                    }
                    InstrumentMode.STICK_PAD -> {
                        StickPadConsole(
                            activePads = state.activePads,
                            onTriggerPad = viewModel::triggerPad,
                        )
                    }
                    InstrumentMode.EKTARA -> {
                        EktaraConsole(
                            pressedMidiNotes = state.pressedMidiNotes,
                            octaveShift = state.octaveShift,
                            onPluckNote = { midi -> viewModel.triggerInstrumentString(midi, InstrumentType.EKTARA) },
                        )
                    }
                    InstrumentMode.DOTARA_BANJO -> {
                        DotaraBanjoConsole(
                            instrument = state.selectedInstrument,
                            pressedMidiNotes = state.pressedMidiNotes,
                            octaveShift = state.octaveShift,
                            onPluckNote = { midi -> viewModel.triggerInstrumentString(midi, state.selectedInstrument) },
                        )
                    }
                }

                // Overlay sub-panels (Sound, FX, Mix, Setting) right over the play area
                when (state.activeTab) {
                    WorkstationTab.SOUND -> SoundPanelOverlay(
                        state = state,
                        onSelectInstrument = viewModel::selectInstrument,
                        onSelectToneVariant = viewModel::setToneVariant,
                        onToggleLayer = viewModel::toggleLayer,
                        onSelectLayer = viewModel::setSecondaryLayer,
                        onClose = { viewModel.selectTab(WorkstationTab.PERFORM) },
                    )
                    WorkstationTab.FX -> FxPanelOverlay(
                        state = state,
                        onReverb = viewModel::updateReverb,
                        onDelay = viewModel::updateDelay,
                        onDelayTime = viewModel::updateDelayTime,
                        onBrightness = viewModel::updateBrightness,
                        onVibrato = viewModel::updateVibrato,
                        onClose = { viewModel.selectTab(WorkstationTab.PERFORM) },
                    )
                    WorkstationTab.MIX -> MixPanelOverlay(
                        state = state,
                        onMaster = viewModel::updateMasterVolume,
                        onLead = viewModel::updateLeadVolume,
                        onDrum = viewModel::updateDrumVolume,
                        onBass = viewModel::updateBassVolume,
                        onAcc1 = viewModel::updateAcc1Volume,
                        onAcc2 = viewModel::updateAcc2Volume,
                        onPad = viewModel::updatePadVolume,
                        onToggleMute = viewModel::toggleMute,
                        onClose = { viewModel.selectTab(WorkstationTab.PERFORM) },
                    )
                    WorkstationTab.SETTING -> SettingPanelOverlay(
                        state = state,
                        onToggleSargam = viewModel::toggleBengaliSargam,
                        onSetKeyCount = viewModel::setKeyCount,
                        onPlayRecording = viewModel::playRecording,
                        onDeleteRecording = viewModel::deleteRecording,
                        onShowLogoSplash = viewModel::showSplashScreen,
                        onClose = { viewModel.selectTab(WorkstationTab.PERFORM) },
                    )
                    WorkstationTab.PERFORM -> Unit
                }
            }
        }

        // BandFeel Branded Splash Screen with User's Uploaded Logo
        AnimatedVisibility(
            visible = state.showSplash && !state.showWelcomeImage,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            BandFeelSplashScreen(onEnterStudio = viewModel::dismissSplash)
        }
    }

        // First-launch edge-to-edge Welcome Bangladesh image overlay
        AnimatedVisibility(
            visible = state.showWelcomeImage,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            BandFeelWelcomeImageOverlay(onFinish = viewModel::dismissWelcomeImage)
        }
    }
}

@Composable
private fun TopWorkstationBar(
    state: BandFeelUiState,
    onExit: () -> Unit,
    onLogoClick: () -> Unit,
    onSelectTab: (WorkstationTab) -> Unit,
    onToggleRhythmMenu: (Boolean) -> Unit,
    onSelectRhythm: (RhythmStyle) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleRec: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        CompactRowVolumeControl(
            volume = state.mixer.masterVolume,
            accentColor = LedOrangeStart,
            onVolumeChange = onMasterVolumeChange,
            width = 52.dp,
            tag = "row1_master_volume",
        )
        HardwareButton(
            text = stringResource(R.string.btn_exit),
            onClick = onExit,
            style = HardwareBtnStyle.RED,
            height = 29.dp,
            fontSize = 9.5.sp,
            contentPaddingHorizontal = 6.dp,
            tag = "exit_button",
        )

        // BandFeel mini logo badge (user's uploaded image!)
        Row(
            modifier = Modifier
                .height(31.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White)
                .border(1.dp, LedOrangeStart, RoundedCornerShape(5.dp))
                .clickable(onClick = onLogoClick)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.bandfeel_logo),
                contentDescription = stringResource(R.string.cd_bandfeel_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "BandFeel",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = Color(0xFF0D47A1),
                maxLines = 1,
                softWrap = false,
            )
        }

        // Perform / Sound / FX / Mix / Setting tabs
        WorkstationTab.entries.forEach { tab ->
            HardwareButton(
                text = tab.label,
                onClick = { onSelectTab(tab) },
                style = if (state.activeTab == tab) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.DARK,
                height = 31.dp,
                fontSize = 10.sp,
                contentPaddingHorizontal = 9.dp,
                tag = "tab_${tab.name.lowercase()}",
            )
        }

        // Rhythm Style Dropdown LCD Display (exact dark slot in screenshot!)
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(31.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0C0E12), Color(0xFF1A1E24))))
                    .border(1.dp, ChassisBorder, RoundedCornerShape(5.dp))
                    .clickable { onToggleRhythmMenu(true) }
                    .padding(horizontal = 8.dp)
                    .testTag("rhythm_selector"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = state.rhythmStyle.displayName,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "(${state.rhythmStyle.bengaliName})",
                        fontFamily = BengaliFamily,
                        fontSize = 9.sp,
                        color = LedAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    // Beat indicator dots
                    repeat(4) { b ->
                        val lit = state.isPlayingStyle && state.beatIndex == b
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (lit) (if (b == 0) LedOrangeStart else LedGreenStart) else Color(0xFF2D323A)),
                        )
                    }
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = stringResource(R.string.cd_rhythm_picker), tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
            }

            DropdownMenu(
                expanded = state.showRhythmMenu,
                onDismissRequest = { onToggleRhythmMenu(false) },
                containerColor = ChassisElevated,
            ) {
                RhythmStyle.entries.forEach { style ->
                    DropdownMenuItem(
                        text = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(style.displayName, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                Text(style.bengaliName, fontFamily = BengaliFamily, color = LedAmber, fontSize = 12.sp)
                                Text("${style.defaultBpm} BPM", fontFamily = JetBrainsMonoFamily, color = TextSecondary, fontSize = 10.sp)
                            }
                        },
                        onClick = { onSelectRhythm(style) },
                    )
                }
            }
        }

        // Start / Stop green button
        HardwareButton(
            text = if (state.isPlayingStyle) stringResource(R.string.btn_stop) else stringResource(R.string.btn_start),
            onClick = onTogglePlay,
            style = if (state.isPlayingStyle) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.GREEN_ACTIVE,
            height = 31.dp,
            fontSize = 11.sp,
            contentPaddingHorizontal = 12.dp,
            tag = "start_stop_button",
        )

        // REC button
        HardwareButton(
            text = if (state.isRecording) "● ${state.recordingSeconds}s" else stringResource(R.string.btn_rec),
            onClick = onToggleRec,
            style = if (state.isRecording) HardwareBtnStyle.RED else HardwareBtnStyle.STEEL,
            showLed = !state.isRecording,
            ledOn = state.isRecording,
            ledColor = LedRedStart,
            height = 31.dp,
            fontSize = 10.sp,
            contentPaddingHorizontal = 9.dp,
            tag = "record_button",
        )

        // OUT button (opens recordings/settings or exits)
        HardwareButton(
            text = stringResource(R.string.btn_out),
            onClick = { onSelectTab(WorkstationTab.SETTING) },
            style = HardwareBtnStyle.RED,
            height = 31.dp,
            fontSize = 10.sp,
            contentPaddingHorizontal = 8.dp,
            tag = "out_button",
        )
    }
}

/**
 * Dedicated continuous Live Rhythm Loop Bar placed right below Row 1:
 * Front ON/OFF toggle button + authentic continuous Bengali/band percussion loops
 * (ঢোলের বাদ্য, স্টিক প্যাড ঢোল, ড্রাম সেট বাদ্য, তবলা বাদ্য, বাউল ঢোল).
 */
@Composable
private fun LiveRhythmLoopBar(
    liveLoopOn: Boolean,
    selectedLoop: LiveBeatLoop,
    beatIndex: Int,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onTogglePower: () -> Unit,
    onSelectLoop: (LiveBeatLoop) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(31.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0C0F14))
            .border(1.dp, if (liveLoopOn) selectedLoop.accent.copy(alpha = 0.65f) else ChassisBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Front Volume Slider specifically for Live Badyo Loop (ঢোল / স্টিক প্যাড ঢোল / ড্রাম সেট / তবলা / বাউল)
        CompactRowVolumeControl(
            volume = volume,
            accentColor = selectedLoop.accent,
            onVolumeChange = onVolumeChange,
            width = 56.dp,
            tag = "row2_liveloop_volume",
        )

        Spacer(Modifier.width(3.dp))

        // Front ON / OFF toggle button (generous touch area, separated from volume slider!)
        HardwareButton(
            text = if (liveLoopOn) "ON" else "OFF",
            onClick = onTogglePower,
            style = if (liveLoopOn) HardwareBtnStyle.GREEN_ACTIVE else HardwareBtnStyle.RED,
            showLed = true,
            ledOn = liveLoopOn,
            ledColor = if (liveLoopOn) Color(0xFFB9F6CA) else Color(0xFFFF8A80),
            fontSize = 10.sp,
            height = 26.dp,
            minWidth = 52.dp,
            contentPaddingHorizontal = 10.dp,
            tag = "live_loop_on_off_button",
        )

        // Live beat pulse dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            repeat(4) { b ->
                val lit = liveLoopOn && beatIndex == b
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .clip(CircleShape)
                        .background(
                            if (lit) {
                                if (b == 0) LedOrangeStart else selectedLoop.accent
                            } else {
                                Color(0xFF2B303A)
                            },
                        ),
                )
            }
        }

        // Scrollable live percussion loop buttons
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            LiveBeatLoop.entries.forEach { loop ->
                val isActive = liveLoopOn && selectedLoop == loop
                val isSelected = selectedLoop == loop
                Row(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            when {
                                isActive -> Brush.verticalGradient(listOf(loop.accent, loop.accent.copy(alpha = 0.72f)))
                                isSelected -> Brush.verticalGradient(listOf(loop.accent.copy(alpha = 0.28f), Color(0xFF1A1E26)))
                                else -> Brush.verticalGradient(listOf(Color(0xFF252932), Color(0xFF15181F)))
                            },
                        )
                        .border(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) Color.White else loop.accent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(5.dp),
                        )
                        .clickable { onSelectLoop(loop) }
                        .padding(horizontal = 9.dp)
                        .testTag("live_loop_${loop.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(if (isActive) ChassisBlack else loop.accent),
                    )
                    Text(
                        text = loop.bengaliName,
                        fontFamily = BengaliFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = if (isActive) ChassisBlack else TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionAndTransposeRow(
    activeSection: StyleSection,
    isPlaying: Boolean,
    transpose: Int,
    arrangerPowerOn: Boolean,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onSelectSection: (StyleSection) -> Unit,
    onTransposeDelta: (Int) -> Unit,
    onTogglePower: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CompactRowVolumeControl(
            volume = volume,
            accentColor = LedAmber,
            onVolumeChange = onVolumeChange,
            width = 56.dp,
            tag = "row3_style_volume",
        )
        // Scrollable section & transpose controls on the left
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            StyleSection.entries.forEach { sec ->
                val isActive = isPlaying && activeSection == sec
                HardwareButton(
                    text = sec.label,
                    onClick = { onSelectSection(sec) },
                    style = if (isActive) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL,
                    showLed = true,
                    ledOn = activeSection == sec,
                    ledColor = if (sec.isFill) LedCyan else LedAmber,
                    fontSize = 10.sp,
                    height = 28.dp,
                    contentPaddingHorizontal = 7.dp,
                    tag = "section_${sec.name.lowercase()}",
                )
            }

            Spacer(Modifier.width(4.dp))

            // Transpose T- / +0 / T+
            HardwareButton("T-", onClick = { onTransposeDelta(-1) }, height = 28.dp, fontSize = 10.sp, contentPaddingHorizontal = 8.dp, tag = "transpose_down")
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .width(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ChassisDark)
                    .border(1.dp, ChassisBorder, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (transpose >= 0) "+$transpose" else "$transpose",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (transpose == 0) TextPrimary else LedAmber,
                )
            }
            HardwareButton("T+", onClick = { onTransposeDelta(1) }, height = 28.dp, fontSize = 10.sp, contentPaddingHorizontal = 8.dp, tag = "transpose_up")
        }

        Spacer(Modifier.width(2.dp))

        // Pinned ON / OFF toggle button on the right side of Row 3!
        HardwareButton(
            text = if (arrangerPowerOn) "ON" else "OFF",
            onClick = onTogglePower,
            style = if (arrangerPowerOn) HardwareBtnStyle.GREEN_ACTIVE else HardwareBtnStyle.RED,
            showLed = true,
            ledOn = arrangerPowerOn,
            ledColor = if (arrangerPowerOn) Color(0xFFB9F6CA) else Color(0xFFFF8A80),
            fontSize = 10.sp,
            height = 28.dp,
            minWidth = 52.dp,
            contentPaddingHorizontal = 11.dp,
            tag = "row2_on_off_button",
        )
    }
}

@Composable
private fun BpmOctaveStsPadRow(
    state: BandFeelUiState,
    onPadVolumeChange: (Float) -> Unit,
    onBpmDelta: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onOctaveDelta: (Int) -> Unit,
    onScrollChanged: (Float) -> Unit,
    onSelectSts: (Int) -> Unit,
    onTogglePad: (AmbientPadLoop?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(33.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CompactRowVolumeControl(
            volume = state.mixer.padVolume,
            accentColor = Color(0xFFAB47BC),
            onVolumeChange = onPadVolumeChange,
            width = 56.dp,
            tag = "row4_pad_volume",
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
        Text(
            text = stringResource(R.string.label_bpm),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = TextSecondary,
        )
        BpmRotaryDial(bpm = state.bpm, onBpmDelta = onBpmDelta)
        Box(
            modifier = Modifier
                .height(26.dp)
                .width(38.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ChassisDark)
                .border(1.dp, ChassisBorder, RoundedCornerShape(4.dp))
                .clickable { onBpmDelta(2) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = state.bpm.toString(),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = LedAmber,
            )
        }
        HardwareButton(
            text = stringResource(R.string.label_tap),
            onClick = onTapTempo,
            height = 28.dp,
            fontSize = 10.sp,
            contentPaddingHorizontal = 8.dp,
            tag = "tap_tempo_button",
        )

        Spacer(Modifier.width(3.dp))

        // Octave 8- / Draggable Mini keyboard preview / 8+
        HardwareButton("8-", onClick = { onOctaveDelta(-1) }, height = 28.dp, fontSize = 10.sp, contentPaddingHorizontal = 8.dp, tag = "octave_down")
        MiniKeyboardRangeBar(
            scrollWhiteOffset = state.keyboardScrollWhiteOffset,
            visibleWhiteKeys = state.keyCount,
            onScrollChanged = onScrollChanged,
        )
        HardwareButton("8+", onClick = { onOctaveDelta(1) }, height = 28.dp, fontSize = 10.sp, contentPaddingHorizontal = 8.dp, tag = "octave_up")

        Spacer(Modifier.width(4.dp))

        // STS 1-4 registration memories
        Text(stringResource(R.string.label_sts), fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = TextSecondary)
        for (i in 1..4) {
            HardwareButton(
                text = "$i",
                onClick = { onSelectSts(i) },
                style = if (state.activeSts == i) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL,
                height = 28.dp,
                fontSize = 11.sp,
                contentPaddingHorizontal = 9.dp,
                tag = "sts_$i",
            )
        }

        Spacer(Modifier.width(4.dp))

        // Ambient Loop PAD P1-P4 + Stop
        Text(stringResource(R.string.label_pad), fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = TextSecondary)
        AmbientPadLoop.entries.forEach { pad ->
            HardwareButton(
                text = pad.label,
                onClick = { onTogglePad(pad) },
                style = if (state.activeAmbientPad == pad) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL,
                height = 28.dp,
                fontSize = 10.sp,
                contentPaddingHorizontal = 8.dp,
                tag = "ambient_${pad.name.lowercase()}",
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (state.activeAmbientPad != null) LedRedStart else Color(0xFF565A63))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(5.dp))
                .clickable { onTogglePad(null) }
                .testTag("ambient_pad_stop"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.cd_pad_stop), tint = Color.White, modifier = Modifier.size(16.dp))
        }
        }
    }
}

@Composable
private fun MuteAndPerformanceRow(
    state: BandFeelUiState,
    onAccVolumeChange: (Float) -> Unit,
    onToggleMute: (MixerChannel) -> Unit,
    onToggleSync: () -> Unit,
    onToggleCmem: () -> Unit,
    onToggleAuto: () -> Unit,
    onToggleMetro: () -> Unit,
    onToggleSplit: () -> Unit,
    onToggleSustain: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CompactRowVolumeControl(
            volume = state.mixer.bassVolume,
            accentColor = LedGreenStart,
            onVolumeChange = onAccVolumeChange,
            width = 56.dp,
            tag = "row5_acc_volume",
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
        Text(
            text = stringResource(R.string.label_mute),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = TextSecondary,
        )
        MixerChannel.entries.forEach { ch ->
            val isMuted = ch in state.mixer.mutedChannels
            HardwareButton(
                text = ch.label,
                onClick = { onToggleMute(ch) },
                style = if (isMuted) HardwareBtnStyle.RED else HardwareBtnStyle.STEEL,
                showLed = true,
                ledOn = !isMuted,
                ledColor = LedGreenStart,
                height = 27.dp,
                fontSize = 10.sp,
                contentPaddingHorizontal = 7.dp,
                tag = "mute_${ch.name.lowercase()}",
            )
        }

        Spacer(Modifier.width(4.dp))

        HardwareButton("SYNC", onClick = onToggleSync, style = if (state.isSyncWaiting) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL, showLed = true, ledOn = state.isSyncWaiting, height = 27.dp, fontSize = 10.sp, contentPaddingHorizontal = 7.dp)
        HardwareButton("C.MEM", onClick = onToggleCmem, style = if (state.chordMemoryOn) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL, showLed = true, ledOn = state.chordMemoryOn, height = 27.dp, fontSize = 10.sp, contentPaddingHorizontal = 7.dp)
        HardwareButton("AUTO", onClick = onToggleAuto, style = if (state.autoFillOn) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL, showLed = true, ledOn = state.autoFillOn, height = 27.dp, fontSize = 10.sp, contentPaddingHorizontal = 7.dp)
        HardwareButton("METRO", onClick = onToggleMetro, style = if (state.metronomeOn) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL, showLed = true, ledOn = state.metronomeOn, height = 27.dp, fontSize = 10.sp, contentPaddingHorizontal = 7.dp)
        HardwareButton(
            text = if (state.splitOn) "SPLIT ON" else "SPLIT OFF",
            onClick = onToggleSplit,
            style = if (state.splitOn) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL,
            showLed = true,
            ledOn = state.splitOn,
            height = 27.dp,
            fontSize = 10.sp,
            contentPaddingHorizontal = 8.dp,
            tag = "split_toggle_button",
        )
        HardwareButton(
            text = "SUSTAIN",
            onClick = onToggleSustain,
            style = if (state.sustainOn) HardwareBtnStyle.ORANGE_ACTIVE else HardwareBtnStyle.STEEL,
            showLed = true,
            ledOn = state.sustainOn,
            height = 27.dp,
            fontSize = 10.sp,
            contentPaddingHorizontal = 8.dp,
            tag = "sustain_toggle_button",
        )
        }
    }
}

/**
 * Dedicated BandFeel Bengali Instrument Quick-Bar giving 1-tap access to ALL 11 requested instruments:
 * কেছিও, হ্যারমোনিয়াম, পিয়ানো, তবলা, ঢোল, স্টিক প্যাড, বেস গিটার, বাঁশের বাঁশি, একতারা, বেঞ্জো, দোতারা!
 */
@Composable
private fun InstrumentQuickBar(
    selectedInstrument: InstrumentType,
    chordLabel: String,
    leadVolume: Float,
    onLeadVolumeChange: (Float) -> Unit,
    onSelectInstrument: (InstrumentType) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(31.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A0C10))
            .border(1.dp, ChassisBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Front Lead Instrument Volume Slider (controls Casio / Harmonium / Flute / Tabla / etc.)
        CompactRowVolumeControl(
            volume = leadVolume,
            accentColor = LedCyan,
            onVolumeChange = onLeadVolumeChange,
            width = 56.dp,
            tag = "row6_lead_volume",
        )
        // Active chord readout chip
        Box(
            modifier = Modifier
                .width(38.dp)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF172736))
                .border(1.dp, LedCyan, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = chordLabel,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = LedCyan,
                maxLines = 1,
            )
        }

        // Scrollable instrument selector strip
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InstrumentType.entries.forEach { inst ->
                val selected = selectedInstrument == inst
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (selected) Brush.verticalGradient(listOf(inst.accent, inst.accent.copy(alpha = 0.72f)))
                            else Brush.verticalGradient(listOf(Color(0xFF232730), Color(0xFF16181E))),
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) Color.White else inst.accent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(5.dp),
                        )
                        .clickable { onSelectInstrument(inst) }
                        .padding(horizontal = 8.dp)
                        .testTag("instrument_chip_${inst.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (selected) ChassisBlack else inst.accent),
                    )
                    Text(
                        text = inst.bengaliName,
                        fontFamily = BengaliFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (selected) ChassisBlack else TextPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
