package com.example.viewmodel

import android.app.Application
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.model.ActiveChord
import com.example.model.AmbientPadLoop
import com.example.model.BandFeelUiState
import com.example.model.ChordType
import com.example.model.InstrumentMode
import com.example.model.InstrumentType
import com.example.model.MixerChannel
import com.example.model.PadSound
import com.example.model.RecordingEntry
import com.example.model.RhythmStyle
import com.example.model.StyleSection
import com.example.model.WorkstationTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class BandFeelViewModel(application: Application) : AndroidViewModel(application) {

    val audioEngine = AudioEngine(application)
    private val _uiState = MutableStateFlow(BandFeelUiState())
    val uiState: StateFlow<BandFeelUiState> = _uiState.asStateFlow()

    private val tapTimestamps = ArrayDeque<Long>()
    private var recordingTimerJob: Job? = null
    private var takDumJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    init {
        audioEngine.onBeatStep = { stepInBar, returnedFromFill ->
            val playing = audioEngine.isPlayingStyle
            _uiState.update { state ->
                state.copy(
                    beatIndex = stepInBar / 4,
                    isPlayingStyle = playing,
                    arrangerPowerOn = playing,
                    activeSection = if (returnedFromFill) audioEngine.currentSection else state.activeSection,
                )
            }
        }
        audioEngine.onLiveLoopBeat = { beat ->
            _uiState.update { it.copy(liveLoopBeat = beat) }
        }
        audioEngine.start()
        loadExistingRecordings()
    }

    private fun loadExistingRecordings() {
        val dir = File(getApplication<Application>().filesDir, "recordings")
        if (!dir.exists()) return
        val files = dir.listFiles()?.filter { it.extension.equals("wav", true) }
            ?.sortedByDescending { it.lastModified() } ?: return
        val entries = files.map { f ->
            val approxSec = ((f.length() - 44L).coerceAtLeast(0L) / (44100L * 2L)).toInt().coerceAtLeast(1)
            RecordingEntry(
                id = f.lastModified().toString(),
                name = f.nameWithoutExtension.removePrefix("BandFeel_").take(26),
                filePath = f.absolutePath,
                durationSec = approxSec,
                timestampMs = f.lastModified(),
            )
        }
        _uiState.update { it.copy(recordings = entries) }
    }

    fun dismissWelcomeImage() {
        _uiState.update { it.copy(showWelcomeImage = false) }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun showSplashScreen() {
        _uiState.update { it.copy(showSplash = true) }
    }

    fun selectTab(tab: WorkstationTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectInstrument(instrument: InstrumentType) {
        _uiState.update { state ->
            val newOctave = if (instrument == InstrumentType.BASS_GUITAR) -1 else if (state.selectedInstrument == InstrumentType.BASS_GUITAR) 0 else state.octaveShift
            state.copy(
                selectedInstrument = instrument,
                octaveShift = newOctave,
                activeTab = WorkstationTab.PERFORM,
            )
        }
    }

    fun setSecondaryLayer(instrument: InstrumentType?) {
        _uiState.update {
            it.copy(
                secondaryLayerInstrument = instrument,
                layerEnabled = instrument != null,
            )
        }
    }

    fun toggleLayer(enabled: Boolean) {
        _uiState.update {
            it.copy(
                layerEnabled = enabled,
                secondaryLayerInstrument = if (enabled && it.secondaryLayerInstrument == null) InstrumentType.FLUTE else it.secondaryLayerInstrument,
            )
        }
    }

    fun toggleRhythmMenu(show: Boolean) {
        _uiState.update { it.copy(showRhythmMenu = show) }
    }

    fun selectRhythmStyle(style: RhythmStyle) {
        audioEngine.currentStyle = style
        audioEngine.currentBpm = style.defaultBpm
        audioEngine.resetArrangerClock()
        _uiState.update {
            it.copy(
                rhythmStyle = style,
                bpm = style.defaultBpm,
                showRhythmMenu = false,
            )
        }
    }

    fun selectSection(section: StyleSection) {
        audioEngine.currentSection = section
        if (!audioEngine.isPlayingStyle && section != StyleSection.END) {
            ensureStyleAudible()
            audioEngine.resetArrangerClock()
            audioEngine.isPlayingStyle = true
        }
        val playing = audioEngine.isPlayingStyle
        _uiState.update {
            it.copy(
                activeSection = section,
                isPlayingStyle = playing,
                arrangerPowerOn = playing,
                isSyncWaiting = false,
            )
        }
    }

    fun togglePlayStyle() {
        val next = !_uiState.value.isPlayingStyle
        if (next) {
            if (audioEngine.currentSection == StyleSection.END) {
                audioEngine.currentSection = StyleSection.VAR1
            }
            ensureStyleAudible()
            audioEngine.resetArrangerClock()
            audioEngine.isPlayingStyle = true
            _uiState.update {
                it.copy(
                    isPlayingStyle = true,
                    arrangerPowerOn = true,
                    activeSection = audioEngine.currentSection,
                    isSyncWaiting = false,
                )
            }
        } else {
            audioEngine.stopArrangerImmediate()
            _uiState.update {
                it.copy(
                    isPlayingStyle = false,
                    arrangerPowerOn = false,
                    isSyncWaiting = false,
                    activeAmbientPad = null,
                )
            }
        }
    }

    fun toggleSync() {
        _uiState.update { state ->
            if (state.isPlayingStyle) {
                state.copy(isSyncWaiting = !state.isSyncWaiting)
            } else {
                state.copy(isSyncWaiting = !state.isSyncWaiting)
            }
        }
    }

    fun changeBpm(delta: Int) {
        val next = (_uiState.value.bpm + delta).coerceIn(45, 220)
        audioEngine.currentBpm = next
        _uiState.update { it.copy(bpm = next) }
    }

    fun setBpm(bpm: Int) {
        val next = bpm.coerceIn(45, 220)
        audioEngine.currentBpm = next
        _uiState.update { it.copy(bpm = next) }
    }

    fun tapTempo() {
        val now = System.currentTimeMillis()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 5) tapTimestamps.removeFirst()
        if (tapTimestamps.size >= 2) {
            val intervals = tapTimestamps.zipWithNext { a, b -> b - a }
            val avgMs = intervals.average()
            val bpm = (60000.0 / avgMs).toInt().coerceIn(45, 220)
            setBpm(bpm)
        }
    }

    fun changeTranspose(delta: Int) {
        val next = (_uiState.value.transpose + delta).coerceIn(-12, 12)
        audioEngine.currentTranspose = next
        _uiState.update { it.copy(transpose = next) }
    }

    fun changeOctave(delta: Int) {
        val next = (_uiState.value.octaveShift + delta).coerceIn(-2, 2)
        val newScroll = ((next + 2) * 7f).coerceIn(0f, (TOTAL_WHITE_KEYS - _uiState.value.keyCount).toFloat())
        _uiState.update { it.copy(octaveShift = next, keyboardScrollWhiteOffset = newScroll) }
    }

    fun setKeyboardScroll(whiteOffset: Float) {
        val maxOffset = (TOTAL_WHITE_KEYS - _uiState.value.keyCount).coerceAtLeast(1).toFloat()
        val clamped = whiteOffset.coerceIn(0f, maxOffset)
        val approxOctave = ((clamped / 7f) - 2f).toInt().coerceIn(-2, 2)
        _uiState.update { it.copy(keyboardScrollWhiteOffset = clamped, octaveShift = approxOctave) }
    }

    fun shiftKeyboardScroll(deltaWhiteKeys: Float) {
        setKeyboardScroll(_uiState.value.keyboardScrollWhiteOffset + deltaWhiteKeys)
    }

    fun toggleKeyboardPanMode() {
        _uiState.update { it.copy(keyboardPanMode = !it.keyboardPanMode) }
    }

    fun setToneVariant(variant: Int) {
        audioEngine.toneVariant = variant
        _uiState.update { it.copy(toneVariant = variant) }
    }

    private fun ensureStyleAudible() {
        _uiState.update { state ->
            val unmuted = state.mixer.mutedChannels - MixerChannel.DRUM
            val newMaster = if (state.mixer.masterVolume < 0.1f) 0.90f else state.mixer.masterVolume
            val newStyle = if (state.mixer.styleVolume < 0.1f) 0.85f else state.mixer.styleVolume
            val newMixer = state.mixer.copy(
                masterVolume = newMaster,
                styleVolume = newStyle,
                mutedChannels = unmuted,
            )
            audioEngine.mixerState = newMixer
            state.copy(mixer = newMixer)
        }
    }

    private fun ensureLiveLoopAudible() {
        _uiState.update { state ->
            val unmuted = state.mixer.mutedChannels - MixerChannel.DRUM
            val newMaster = if (state.mixer.masterVolume < 0.1f) 0.90f else state.mixer.masterVolume
            val newLoopVol = if (state.mixer.liveLoopVolume < 0.1f) 0.92f else state.mixer.liveLoopVolume
            val newMixer = state.mixer.copy(
                masterVolume = newMaster,
                liveLoopVolume = newLoopVol,
                mutedChannels = unmuted,
            )
            audioEngine.mixerState = newMixer
            state.copy(mixer = newMixer)
        }
    }

    fun toggleArrangerPower() {
        val nextOn = !_uiState.value.arrangerPowerOn
        if (!nextOn) {
            // Stop backing beat & ambient loop immediately while keeping solo keys playable
            audioEngine.stopArrangerImmediate()
            _uiState.update {
                it.copy(
                    arrangerPowerOn = false,
                    isPlayingStyle = false,
                    isSyncWaiting = false,
                    activeAmbientPad = null,
                )
            }
        } else {
            if (audioEngine.currentSection == StyleSection.END) {
                audioEngine.currentSection = StyleSection.VAR1
            }
            ensureStyleAudible()
            audioEngine.resetArrangerClock()
            audioEngine.isPlayingStyle = true
            _uiState.update {
                it.copy(
                    arrangerPowerOn = true,
                    isPlayingStyle = true,
                    activeSection = audioEngine.currentSection,
                    isSyncWaiting = false,
                )
            }
        }
    }

    /** Front ON/OFF button on Row 2 Live Rhythm Loop Bar */
    fun toggleLiveLoopPower() {
        val next = !_uiState.value.liveLoopOn
        if (next) {
            ensureLiveLoopAudible()
            audioEngine.liveLoopOn = true
            audioEngine.resetLiveLoopClock()
            _uiState.update {
                it.copy(
                    liveLoopOn = true,
                    liveLoopBeat = 0,
                )
            }
        } else {
            audioEngine.stopLiveLoopImmediate()
            _uiState.update {
                it.copy(
                    liveLoopOn = false,
                    liveLoopBeat = 0,
                )
            }
        }
    }

    /** Tapping any loop button (ঢোলের বাদ্য / স্টিক প্যাড ঢোল / ড্রাম সেট বাদ্য / etc.) starts it immediately and keeps it playing! */
    fun selectLiveLoop(loop: com.example.model.LiveBeatLoop) {
        ensureLiveLoopAudible()
        audioEngine.selectedLiveLoop = loop
        audioEngine.liveLoopOn = true
        audioEngine.resetLiveLoopClock()
        _uiState.update {
            it.copy(
                selectedLiveLoop = loop,
                liveLoopOn = true,
                liveLoopBeat = 0,
            )
        }
    }

    fun selectSts(stsNumber: Int) {
        val (inst, style, bpm, layer) = when (stsNumber) {
            1 -> Quad(InstrumentType.CASIO, RhythmStyle.POP_8BEAT, 120, null)
            2 -> Quad(InstrumentType.HARMONIUM, RhythmStyle.BAUL_FOLK, 104, InstrumentType.FLUTE)
            3 -> Quad(InstrumentType.DOTARA, RhythmStyle.KEHERWA, 112, InstrumentType.EKTARA)
            else -> Quad(InstrumentType.FLUTE, RhythmStyle.BHATIALI, 84, InstrumentType.HARMONIUM)
        }
        audioEngine.currentStyle = style
        audioEngine.currentBpm = bpm
        _uiState.update {
            it.copy(
                activeSts = stsNumber,
                selectedInstrument = inst,
                rhythmStyle = style,
                bpm = bpm,
                secondaryLayerInstrument = layer,
                layerEnabled = layer != null,
                statusMessage = "STS $stsNumber: ${inst.bengaliName} + ${style.bengaliName}",
            )
        }
    }

    fun toggleAmbientPad(pad: AmbientPadLoop?) {
        val next = if (pad == null || _uiState.value.activeAmbientPad == pad) null else pad
        audioEngine.activeAmbientPad = next
        _uiState.update { it.copy(activeAmbientPad = next) }
    }

    fun toggleMute(channel: MixerChannel) {
        _uiState.update { state ->
            val updated = state.mixer.mutedChannels.toMutableSet()
            if (!updated.add(channel)) updated.remove(channel)
            val newMixer = state.mixer.copy(mutedChannels = updated)
            audioEngine.mixerState = newMixer
            state.copy(mixer = newMixer)
        }
    }

    fun toggleChordMemory() {
        _uiState.update { it.copy(chordMemoryOn = !it.chordMemoryOn) }
    }

    fun toggleAutoFill() {
        _uiState.update { it.copy(autoFillOn = !it.autoFillOn) }
    }

    fun toggleMetronome() {
        val next = !_uiState.value.metronomeOn
        audioEngine.metronomeEnabled = next
        _uiState.update { it.copy(metronomeOn = next) }
    }

    fun toggleSplit() {
        _uiState.update { it.copy(splitOn = !it.splitOn) }
    }

    fun toggleSustain() {
        val next = !_uiState.value.sustainOn
        audioEngine.sustainEnabled = next
        if (!next) {
            audioEngine.releaseAllSustained()
        }
        _uiState.update { it.copy(sustainOn = next) }
    }

    fun toggleBengaliSargam() {
        _uiState.update { it.copy(showBengaliSargam = !it.showBengaliSargam) }
    }

    fun setKeyCount(count: Int) {
        val clampedCount = count.coerceIn(10, 21)
        val maxOffset = (TOTAL_WHITE_KEYS - clampedCount).coerceAtLeast(1).toFloat()
        _uiState.update {
            it.copy(
                keyCount = clampedCount,
                keyboardScrollWhiteOffset = it.keyboardScrollWhiteOffset.coerceIn(0f, maxOffset),
            )
        }
    }

    companion object {
        const val TOTAL_WHITE_KEYS = 42 // C1..B6 (6 full octaves!)
    }

    // Play a piano key (with automatic CHORD ZONE detection only when user turns SPLIT ON!)
    fun onKeyPressed(midiNote: Int) {
        val state = _uiState.value
        val splitPoint = 60 // Exact C4 split line drawn on the keyboard
        val isChordZone = state.splitOn && midiNote < splitPoint

        if (isChordZone) {
            val root = ((midiNote % 12) + 12) % 12
            val currentPressedInChord = state.pressedMidiNotes.filter { it < splitPoint } + midiNote
            val chordType = when {
                currentPressedInChord.any { ((it - root + 12) % 12) == 3 } -> ChordType.MINOR
                currentPressedInChord.any { ((it - root + 12) % 12) == 10 } -> ChordType.SEVENTH
                else -> ChordType.MAJOR
            }
            val chord = ActiveChord(root, chordType)
            audioEngine.currentChord = chord
            if (state.isSyncWaiting && !state.isPlayingStyle) {
                audioEngine.resetArrangerClock()
                audioEngine.isPlayingStyle = true
            }
            // Voice chord-zone key cleanly with selected keyboard instrument (no muted drop!)
            val chordInst = if (state.selectedInstrument.surfaceMode == InstrumentMode.KEYBOARD) {
                state.selectedInstrument
            } else {
                InstrumentType.HARMONIUM
            }
            audioEngine.noteOn(midiNote, chordInst, 0.85f)
            _uiState.update {
                it.copy(
                    chordRoot = chord,
                    isPlayingStyle = audioEngine.isPlayingStyle,
                    isSyncWaiting = false,
                    pressedMidiNotes = it.pressedMidiNotes + midiNote,
                )
            }
        } else {
            val layer = if (state.layerEnabled) state.secondaryLayerInstrument else null
            val inst = if (state.selectedInstrument.surfaceMode == InstrumentMode.KEYBOARD ||
                state.selectedInstrument.surfaceMode == InstrumentMode.DOTARA_BANJO ||
                state.selectedInstrument.surfaceMode == InstrumentMode.EKTARA
            ) state.selectedInstrument else InstrumentType.HARMONIUM
            audioEngine.noteOn(midiNote, inst, 0.9f, layer)
            _uiState.update { it.copy(pressedMidiNotes = it.pressedMidiNotes + midiNote) }
        }
    }

    fun onKeyReleased(midiNote: Int) {
        audioEngine.noteOff(midiNote)
        _uiState.update { it.copy(pressedMidiNotes = it.pressedMidiNotes - midiNote) }
    }

    fun triggerPad(pad: PadSound) {
        when (pad) {
            PadSound.DHOL_DHOM -> {
                // Punchy booming Dhol bass beat ("ধোম" বিট)
                audioEngine.playPercussion(PadSound.DHOL_DHOM, 1.0f)
                audioEngine.playPercussion(PadSound.STICK_KICK, 0.72f)
                _uiState.update { it.copy(activePads = it.activePads + pad) }
                viewModelScope.launch {
                    delay(160)
                    _uiState.update { it.copy(activePads = it.activePads - pad) }
                }
            }
            PadSound.DHOL_GHA -> {
                // Iconic Bengali folk Dhol "টাকডুম টাকডুম" (TAK-DUM TAK-DUM) rhythmic phrase
                takDumJob?.cancel()
                _uiState.update { it.copy(activePads = it.activePads + pad) }
                takDumJob = viewModelScope.launch {
                    // 1st "টাক" (crisp bamboo tilli crack)
                    audioEngine.playPercussion(PadSound.DHOL_TA, 0.94f)
                    delay(125)
                    // 1st "ডুম" (deep Dagga boom + subtle heel slide)
                    audioEngine.playPercussion(PadSound.DHOL_DHOM, 0.96f)
                    audioEngine.playPercussion(PadSound.DHOL_GHA, 0.45f)
                    delay(220)
                    // 2nd "টাক" (bright tilli crack)
                    audioEngine.playPercussion(PadSound.DHOL_TA, 0.92f)
                    delay(125)
                    // 2nd "ডুম" (resonant closing Dhol bass beat)
                    audioEngine.playPercussion(PadSound.DHOL_DHOM, 1.0f)
                    audioEngine.playPercussion(PadSound.STICK_KICK, 0.52f)
                    delay(160)
                    _uiState.update { it.copy(activePads = it.activePads - pad) }
                }
            }
            else -> {
                audioEngine.playPercussion(pad, 0.95f)
                _uiState.update { it.copy(activePads = it.activePads + pad) }
                viewModelScope.launch {
                    delay(130)
                    _uiState.update { it.copy(activePads = it.activePads - pad) }
                }
            }
        }
    }

    fun triggerInstrumentString(midiNote: Int, instrument: InstrumentType) {
        audioEngine.noteOn(midiNote, instrument, 0.95f)
        _uiState.update { it.copy(pressedMidiNotes = it.pressedMidiNotes + midiNote) }
        viewModelScope.launch {
            delay(180)
            audioEngine.noteOff(midiNote)
            _uiState.update { it.copy(pressedMidiNotes = it.pressedMidiNotes - midiNote) }
        }
    }

    // Mixer updates (used by both Mixer Console and per-row inline volume sliders!)
    fun updateMasterVolume(v: Float) = updateMixer { it.copy(masterVolume = v.coerceIn(0f, 1f)) }
    fun updateLeadVolume(v: Float) = updateMixer { it.copy(leadVolume = v.coerceIn(0f, 1f)) }
    fun updateLiveLoopVolume(v: Float) = updateMixer { it.copy(liveLoopVolume = v.coerceIn(0f, 1f)) }
    fun updateStyleVolume(v: Float) = updateMixer { it.copy(styleVolume = v.coerceIn(0f, 1f)) }
    fun updateDrumVolume(v: Float) = updateMixer { it.copy(drumVolume = v.coerceIn(0f, 1f)) }
    fun updateBassVolume(v: Float) = updateMixer { it.copy(bassVolume = v.coerceIn(0f, 1f)) }
    fun updateAcc1Volume(v: Float) = updateMixer { it.copy(acc1Volume = v.coerceIn(0f, 1f)) }
    fun updateAcc2Volume(v: Float) = updateMixer { it.copy(acc2Volume = v.coerceIn(0f, 1f)) }
    fun updateAccVolume(v: Float) = updateMixer {
        val c = v.coerceIn(0f, 1f)
        it.copy(bassVolume = c, acc1Volume = c, acc2Volume = c)
    }
    fun updatePadVolume(v: Float) = updateMixer { it.copy(padVolume = v.coerceIn(0f, 1f)) }

    private fun updateMixer(transform: (com.example.model.MixerState) -> com.example.model.MixerState) {
        _uiState.update { state ->
            val updated = transform(state.mixer)
            audioEngine.mixerState = updated
            state.copy(mixer = updated)
        }
    }

    // FX updates
    fun updateReverb(v: Float) = updateFx { it.copy(reverbAmount = v) }
    fun updateDelay(v: Float) = updateFx { it.copy(delayAmount = v) }
    fun updateDelayTime(v: Float) = updateFx { it.copy(delayTimeMs = v) }
    fun updateBrightness(v: Float) = updateFx { it.copy(brightness = v) }
    fun updateVibrato(v: Float) = updateFx { it.copy(vibratoDepth = v) }

    private fun updateFx(transform: (com.example.model.FxState) -> com.example.model.FxState) {
        _uiState.update { state ->
            val updated = transform(state.fx)
            audioEngine.fxState = updated
            state.copy(fx = updated)
        }
    }

    // Recording
    fun toggleRecording() {
        val state = _uiState.value
        if (!state.isRecording) {
            audioEngine.startRecording()
            _uiState.update { it.copy(isRecording = true, recordingSeconds = 0) }
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1000)
                    _uiState.update { it.copy(recordingSeconds = it.recordingSeconds + 1) }
                }
            }
        } else {
            recordingTimerJob?.cancel()
            val entry = audioEngine.stopRecording(state.selectedInstrument.englishName)
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordingSeconds = 0,
                    recordings = if (entry != null) listOf(entry) + it.recordings else it.recordings,
                    statusMessage = if (entry != null) "Saved: ${entry.name}" else null,
                )
            }
        }
    }

    fun playRecording(entry: RecordingEntry) {
        if (_uiState.value.playingRecordingId == entry.id) {
            stopPlayback()
            return
        }
        stopPlayback()
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(entry.filePath)
                prepare()
                setOnCompletionListener { stopPlayback() }
                start()
            }
            _uiState.update { it.copy(playingRecordingId = entry.id) }
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    private fun stopPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _uiState.update { it.copy(playingRecordingId = null) }
    }

    fun deleteRecording(entry: RecordingEntry) {
        if (_uiState.value.playingRecordingId == entry.id) stopPlayback()
        try {
            File(entry.filePath).delete()
        } catch (_: Exception) {
        }
        _uiState.update { it.copy(recordings = it.recordings.filterNot { r -> r.id == entry.id }) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        stopPlayback()
        recordingTimerJob?.cancel()
        takDumJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
