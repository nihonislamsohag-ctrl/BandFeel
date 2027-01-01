package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentBanjo
import com.example.ui.theme.AccentBass
import com.example.ui.theme.AccentCasio
import com.example.ui.theme.AccentDhol
import com.example.ui.theme.AccentDotara
import com.example.ui.theme.AccentEktara
import com.example.ui.theme.AccentFlute
import com.example.ui.theme.AccentHarmonium
import com.example.ui.theme.AccentPiano
import com.example.ui.theme.AccentStickPad
import com.example.ui.theme.AccentTabla

enum class InstrumentMode {
    KEYBOARD,
    TABLA,
    DHOL,
    STICK_PAD,
    EKTARA,
    DOTARA_BANJO,
}

enum class InstrumentType(
    val bengaliName: String,
    val englishName: String,
    val shortName: String,
    val accent: Color,
    val surfaceMode: InstrumentMode,
    val defaultOctaveOffset: Int = 0,
    val stsIndex: Int = 0,
) {
    CASIO("কেছিও", "Casio", "CASIO", AccentCasio, InstrumentMode.KEYBOARD, 0, 1),
    HARMONIUM("হ্যারমোনিয়াম", "Harmonium", "HARM", AccentHarmonium, InstrumentMode.KEYBOARD, 0, 2),
    PIANO("পিয়ানো", "Piano", "PIANO", AccentPiano, InstrumentMode.KEYBOARD, 0, 3),
    TABLA("তবলা", "Tabla", "TABLA", AccentTabla, InstrumentMode.TABLA, 0, 4),
    DHOL("ঢোল", "Dhol", "DHOL", AccentDhol, InstrumentMode.DHOL, 0, 4),
    STICK_PAD("স্টিক প্যাড", "Stick Pad", "PAD", AccentStickPad, InstrumentMode.STICK_PAD, 0, 4),
    BASS_GUITAR("বেস গিটার", "Bass Guitar", "BASS", AccentBass, InstrumentMode.KEYBOARD, -2, 3),
    FLUTE("বাঁশের বাঁশি", "Bamboo Flute", "FLUTE", AccentFlute, InstrumentMode.KEYBOARD, 0, 2),
    EKTARA("একতারা", "Ektara", "EKTARA", AccentEktara, InstrumentMode.EKTARA, 0, 1),
    BANJO("বেঞ্জো", "Banjo", "BANJO", AccentBanjo, InstrumentMode.DOTARA_BANJO, 0, 3),
    DOTARA("দোতারা", "Dotara", "DOTARA", AccentDotara, InstrumentMode.DOTARA_BANJO, 0, 2),
}

enum class WorkstationTab(val label: String) {
    PERFORM("Perform"),
    SOUND("Sound"),
    FX("FX"),
    MIX("Mix"),
    SETTING("Setting"),
}

enum class StyleSection(val label: String, val isFill: Boolean = false) {
    INTRO("Intro"),
    VAR1("Var 1"),
    VAR2("Var 2"),
    VAR3("Var 3"),
    VAR4("Var 4"),
    F1("F1", true),
    F2("F2", true),
    F3("F3", true),
    F4("F4", true),
    BREAK("Break", true),
    END("End"),
}

enum class RhythmStyle(
    val displayName: String,
    val bengaliName: String,
    val defaultBpm: Int,
    val stepsPerBar: Int,
    val isFolk: Boolean,
) {
    POP_8BEAT("8-Beat Pop", "পপ ৮-বিট", 120, 16, false),
    BAUL_FOLK("Baul Folk", "বাউল দাদরা", 104, 12, true),
    KEHERWA("Keherwa 4/4", "কাহারবা তাল", 112, 16, true),
    DADRA("Dadra 6/8", "দাদরা তাল", 98, 12, true),
    BHATIALI("Bhatiali", "ভাটিয়ালী", 82, 16, true),
    JHUMUR("Jhumur", "ঝুমুর ঢোল", 128, 16, true),
    QAWWALI("Qawwali", "কাওয়ালি", 118, 16, true),
    ROCK("Rock Beat", "রক বিট", 132, 16, false),
}

enum class LiveBeatLoop(
    val bengaliName: String,
    val englishHint: String,
    val accent: Color,
    val stepsPerBar: Int = 16,
) {
    DHOL_BADYO("ঢোলের বাদ্য", "Dhol", Color(0xFFEF5350), 16),
    STICK_PAD_DHOL("স্টিক প্যাড ঢোল", "Stick+Dhol", Color(0xFFAB47BC), 16),
    DRUM_SET("ড্রাম সেট বাদ্য", "Drum Set", Color(0xFF29B6F6), 16),
    TABLA_BADYO("তবলা বাদ্য", "Tabla", Color(0xFFFF9800), 16),
    BAUL_DHOL("বাউল ঢোল", "Baul", Color(0xFF66BB6A), 12),
}

enum class PadSound(
    val id: String,
    val label: String,
    val bengaliLabel: String,
    val category: InstrumentMode,
    val color: Color,
    val isLarge: Boolean = false,
) {
    // Tabla pads
    TABLA_GE("t_ge", "GE", "গে (বাঁয়া)", InstrumentMode.TABLA, Color(0xFFFF7043), true),
    TABLA_DHA("t_dha", "DHA", "ধা", InstrumentMode.TABLA, Color(0xFFFF9800), true),
    TABLA_DHIN("t_dhin", "DHIN", "ধিন", InstrumentMode.TABLA, Color(0xFFFFA726), true),
    TABLA_KE("t_ke", "KE", "কে", InstrumentMode.TABLA, Color(0xFF8D6E63), false),
    TABLA_NA("t_na", "NA", "না", InstrumentMode.TABLA, Color(0xFFFFCA28), false),
    TABLA_TIN("t_tin", "TIN", "তিন", InstrumentMode.TABLA, Color(0xFFFFEE58), false),
    TABLA_TA("t_ta", "TA", "তা", InstrumentMode.TABLA, Color(0xFFEF6C00), false),
    TABLA_TE("t_te", "TE", "তে", InstrumentMode.TABLA, Color(0xFFBF360C), false),
    TABLA_TIRA("t_tira", "TIRA", "তিরা", InstrumentMode.TABLA, Color(0xFFEC407A), false),
    TABLA_KITA("t_kita", "KITA", "কিট", InstrumentMode.TABLA, Color(0xFFAB47BC), false),

    // Dhol pads
    DHOL_DHOM("d_dhom", "DHOM", "ধোম (বাম)", InstrumentMode.DHOL, Color(0xFFEF5350), true),
    DHOL_GHA("d_gha", "GHA", "ঘা (স্লাইড)", InstrumentMode.DHOL, Color(0xFFE53935), true),
    DHOL_TA("d_ta", "TA", "তা (কাঠি)", InstrumentMode.DHOL, Color(0xFFFFB300), true),
    DHOL_DHIN("d_dhin", "DHIN", "ধিন", InstrumentMode.DHOL, Color(0xFFFF7043), true),
    DHOL_NA("d_na", "NA", "না", InstrumentMode.DHOL, Color(0xFFFFD54F), false),
    DHOL_CHIK("d_chik", "CHIK", "চিক", InstrumentMode.DHOL, Color(0xFF8D6E63), false),
    DHOL_THAP("d_thap", "THAP", "থাপ্পড়", InstrumentMode.DHOL, Color(0xFFEC407A), false),
    DHOL_ROLL("d_roll", "ROLL", "রোল", InstrumentMode.DHOL, Color(0xFF26C6DA), false),

    // Stick / Octapad
    STICK_KICK("s_kick", "KICK", "কিক", InstrumentMode.STICK_PAD, Color(0xFFEF5350)),
    STICK_SNARE("s_snare", "SNARE", "স্নেয়ার", InstrumentMode.STICK_PAD, Color(0xFFFF9800)),
    STICK_HIHAT_C("s_hhc", "CHH", "হাই-হ্যাট", InstrumentMode.STICK_PAD, Color(0xFFFFCA28)),
    STICK_HIHAT_O("s_hho", "OHH", "ওপেন হ্যাট", InstrumentMode.STICK_PAD, Color(0xFFFFEE58)),
    STICK_CLAP("s_clap", "CLAP", "ক্ল্যাপ", InstrumentMode.STICK_PAD, Color(0xFFEC407A)),
    STICK_CRASH("s_crash", "CRASH", "ক্র্যাশ", InstrumentMode.STICK_PAD, Color(0xFF26C6DA)),
    STICK_TOM_HI("s_tomh", "HI TOM", "হাই টম", InstrumentMode.STICK_PAD, Color(0xFF42A5F5)),
    STICK_TOM_LO("s_toml", "LO TOM", "লো টম", InstrumentMode.STICK_PAD, Color(0xFF5C6BC0)),
    STICK_WOOD("s_stick", "STICK", "স্টিক", InstrumentMode.STICK_PAD, Color(0xFFAB47BC)),
    STICK_MANJIRA("s_manj", "MANJIRA", "মন্দিরা", InstrumentMode.STICK_PAD, Color(0xFF66BB6A)),
    STICK_GHUNGROO("s_ghun", "GHUNG", "ঘুঙুর", InstrumentMode.STICK_PAD, Color(0xFFFF7043)),
    STICK_SHAKER("s_shak", "SHAKER", "শেকার", InstrumentMode.STICK_PAD, Color(0xFF29B6F6)),
}

enum class AmbientPadLoop(val label: String, val bengaliName: String) {
    P1("P1", "তানপুরা"),
    P2("P2", "ঘুঙুর লুপ"),
    P3("P3", "বাঁশি প্যাড"),
    P4("P4", "শেকার লুপ"),
}

enum class MixerChannel(val label: String) {
    DRUM("Drum"),
    BASS("Bass"),
    ACC1("ACC1"),
    ACC2("ACC2"),
    PAD("PAD"),
}

enum class ChordType(val suffix: String, val intervals: IntArray) {
    MAJOR("", intArrayOf(0, 4, 7)),
    MINOR("m", intArrayOf(0, 3, 7)),
    SEVENTH("7", intArrayOf(0, 4, 7, 10)),
}

data class ActiveChord(
    val rootSemitone: Int = 0, // 0 = C
    val type: ChordType = ChordType.MAJOR,
) {
    val label: String
        get() = "${NOTE_NAMES[rootSemitone % 12]}${type.suffix}"
}

data class RecordingEntry(
    val id: String,
    val name: String,
    val filePath: String,
    val durationSec: Int,
    val timestampMs: Long,
)

data class FxState(
    val reverbAmount: Float = 0.34f,
    val delayAmount: Float = 0.16f,
    val delayTimeMs: Float = 260f,
    val brightness: Float = 0.80f,
    val vibratoDepth: Float = 0.42f,
)

data class MixerState(
    val masterVolume: Float = 0.90f,
    val leadVolume: Float = 0.92f,
    val liveLoopVolume: Float = 0.92f,
    val styleVolume: Float = 0.85f,
    val drumVolume: Float = 0.88f,
    val bassVolume: Float = 0.78f,
    val acc1Volume: Float = 0.68f,
    val acc2Volume: Float = 0.62f,
    val padVolume: Float = 0.60f,
    val mutedChannels: Set<MixerChannel> = emptySet(),
)

data class BandFeelUiState(
    val showWelcomeImage: Boolean = true,
    val showSplash: Boolean = true,
    val activeTab: WorkstationTab = WorkstationTab.PERFORM,
    val selectedInstrument: InstrumentType = InstrumentType.HARMONIUM,
    val secondaryLayerInstrument: InstrumentType? = null,
    val layerEnabled: Boolean = false,
    val rhythmStyle: RhythmStyle = RhythmStyle.BAUL_FOLK,
    val activeSection: StyleSection = StyleSection.VAR1,
    val isPlayingStyle: Boolean = false,
    val isSyncWaiting: Boolean = false,
    val bpm: Int = 104,
    val beatIndex: Int = 0,
    val transpose: Int = 0,
    val octaveShift: Int = 0, // -2 to +2 relative to C3..C5
    val activeSts: Int = 1,
    val activeAmbientPad: AmbientPadLoop? = null,
    val chordMemoryOn: Boolean = true,
    val autoFillOn: Boolean = true,
    val metronomeOn: Boolean = false,
    val splitOn: Boolean = false,
    val sustainOn: Boolean = false,
    val showBengaliSargam: Boolean = true,
    val chordRoot: ActiveChord = ActiveChord(0, ChordType.MAJOR),
    val pressedMidiNotes: Set<Int> = emptySet(),
    val activePads: Set<PadSound> = emptySet(),
    val keyCount: Int = 15, // white keys visible in keyboard window
    val keyboardScrollWhiteOffset: Float = 14f, // 0f..27f across 42 white keys (C1..B6), 14f = C3!
    val keyboardPanMode: Boolean = false, // true = drag anywhere on keys to pan left/right
    val toneVariant: Int = 0, // 0 = Classic/Authentic, 1 = Stage/Rich, 2 = Soft/Solo
    val arrangerPowerOn: Boolean = false, // Row 3 right-side ON/OFF toggle (synced with playback)
    val liveLoopOn: Boolean = false, // New Row 1.5 front ON/OFF toggle
    val selectedLiveLoop: LiveBeatLoop = LiveBeatLoop.DHOL_BADYO,
    val liveLoopBeat: Int = 0, // 0..3 beat indicator for live loop bar
    val mixer: MixerState = MixerState(),
    val fx: FxState = FxState(),
    val isRecording: Boolean = false,
    val recordingSeconds: Int = 0,
    val recordings: List<RecordingEntry> = emptyList(),
    val playingRecordingId: String? = null,
    val showRhythmMenu: Boolean = false,
    val statusMessage: String? = null,
)

val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
val SARGAM_NAMES = arrayOf("সা", "র়ে", "রে", "গ়া", "গা", "মা", "ম়া", "পা", "ধ়া", "ধা", "ন়ি", "নি")

fun midiToNoteName(midi: Int): String {
    val note = NOTE_NAMES[((midi % 12) + 12) % 12]
    val octave = (midi / 12) - 1
    return "$note$octave"
}

fun midiToSargam(midi: Int, rootSemitone: Int = 0): String {
    val rel = ((midi - rootSemitone) % 12 + 12) % 12
    return SARGAM_NAMES[rel]
}

fun midiToFreq(midi: Int): Float {
    return (440.0 * Math.pow(2.0, (midi - 69) / 12.0)).toFloat()
}
