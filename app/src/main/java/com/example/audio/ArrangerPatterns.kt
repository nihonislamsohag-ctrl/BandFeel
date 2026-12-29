package com.example.audio

import com.example.model.PadSound
import com.example.model.RhythmStyle
import com.example.model.StyleSection

/**
 * Defines authentic drum/tabla/dhol hits and bass/chord hits for each step in a bar.
 */
object ArrangerPatterns {

    data class StepEvent(
        val pads: List<PadSound> = emptyList(),
        val bassInterval: Int? = null, // semitones above chord root (null = rest)
        val chordHit: Boolean = false,
        val fluteAccent: Boolean = false,
        val velocity: Float = 0.85f,
    )

    fun getStepEvent(
        style: RhythmStyle,
        section: StyleSection,
        step: Int,
        barCount: Int,
    ): StepEvent {
        val len = style.stepsPerBar
        val s = ((step % len) + len) % len

        // Handle special BREAK section (sharp stop on beat 1 then fill tail)
        if (section == StyleSection.BREAK) {
            return when {
                s == 0 -> StepEvent(pads = listOf(PadSound.STICK_CRASH, PadSound.DHOL_DHIN), bassInterval = 0, chordHit = true, velocity = 1.0f)
                s >= len - 3 -> StepEvent(pads = listOf(PadSound.TABLA_TIRA, PadSound.DHOL_TA), velocity = 0.78f)
                else -> StepEvent()
            }
        }

        // Handle fills F1-F4
        if (section.isFill) {
            return when (style) {
                RhythmStyle.BAUL_FOLK, RhythmStyle.DADRA -> when (s) {
                    0 -> StepEvent(pads = listOf(PadSound.DHOL_DHOM, PadSound.TABLA_DHA), bassInterval = 0, velocity = 0.9f)
                    2 -> StepEvent(pads = listOf(PadSound.TABLA_TA, PadSound.STICK_MANJIRA), velocity = 0.72f)
                    4 -> StepEvent(pads = listOf(PadSound.DHOL_TA, PadSound.TABLA_TIRA), bassInterval = 7, velocity = 0.85f)
                    6 -> StepEvent(pads = listOf(PadSound.DHOL_ROLL, PadSound.TABLA_DHA), velocity = 0.95f)
                    8 -> StepEvent(pads = listOf(PadSound.TABLA_TIRA, PadSound.DHOL_TA), velocity = 0.82f)
                    10 -> StepEvent(pads = listOf(PadSound.DHOL_DHIN, PadSound.TABLA_KITA), chordHit = true, velocity = 0.96f)
                    else -> StepEvent()
                }
                else -> when (s) {
                    0 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.TABLA_DHA), bassInterval = 0, chordHit = true, velocity = 0.92f)
                    4 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.DHOL_TA), bassInterval = 7, velocity = 0.82f)
                    8 -> StepEvent(pads = listOf(PadSound.STICK_TOM_HI, PadSound.TABLA_TIRA), velocity = 0.88f)
                    10 -> StepEvent(pads = listOf(PadSound.STICK_TOM_HI, PadSound.DHOL_TA), velocity = 0.86f)
                    12 -> StepEvent(pads = listOf(PadSound.STICK_TOM_LO, PadSound.DHOL_ROLL), chordHit = true, velocity = 0.94f)
                    14 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.STICK_CRASH), velocity = 0.98f)
                    else -> StepEvent()
                }
            }
        }

        // Intro & End compact cadences
        if (section == StyleSection.INTRO) {
            return when (s) {
                0 -> StepEvent(pads = listOf(PadSound.STICK_MANJIRA, PadSound.TABLA_GE), bassInterval = 0, chordHit = true, fluteAccent = true, velocity = 0.82f)
                len / 2 -> StepEvent(pads = listOf(PadSound.TABLA_NA, PadSound.STICK_GHUNGROO), bassInterval = 7, velocity = 0.72f)
                len - 2 -> StepEvent(pads = listOf(PadSound.DHOL_TA, PadSound.TABLA_TIRA), velocity = 0.88f)
                else -> StepEvent()
            }
        }
        if (section == StyleSection.END) {
            return when (s) {
                0 -> StepEvent(pads = listOf(PadSound.STICK_CRASH, PadSound.DHOL_DHOM, PadSound.TABLA_DHA), bassInterval = 0, chordHit = true, velocity = 0.95f)
                else -> StepEvent()
            }
        }

        // Variation intensity scaling
        val intensity = when (section) {
            StyleSection.VAR1 -> 1
            StyleSection.VAR2 -> 2
            StyleSection.VAR3 -> 3
            StyleSection.VAR4 -> 4
            else -> 1
        }

        return when (style) {
            RhythmStyle.BAUL_FOLK -> baulPattern(s, intensity, barCount)
            RhythmStyle.DADRA -> dadraPattern(s, intensity)
            RhythmStyle.KEHERWA -> keherwaPattern(s, intensity, barCount)
            RhythmStyle.BHATIALI -> bhatialiPattern(s, intensity)
            RhythmStyle.JHUMUR -> jhumurPattern(s, intensity)
            RhythmStyle.QAWWALI -> qawwaliPattern(s, intensity)
            RhythmStyle.POP_8BEAT -> pop8BeatPattern(s, intensity)
            RhythmStyle.ROCK -> rockPattern(s, intensity)
        }
    }

    private fun baulPattern(s: Int, intensity: Int, barCount: Int): StepEvent {
        // 12-step Baul Dadra groove (Dha Dhin Na | Dha Tin Na) with Ektara/Dotara feel!
        return when (s) {
            0 -> StepEvent(
                pads = buildList {
                    add(PadSound.TABLA_DHA)
                    if (intensity >= 2) add(PadSound.DHOL_DHOM)
                    add(PadSound.STICK_MANJIRA)
                },
                bassInterval = 0,
                chordHit = true,
                fluteAccent = barCount % 2 == 0 && intensity >= 3,
                velocity = 0.92f,
            )
            2 -> StepEvent(
                pads = if (intensity >= 3) listOf(PadSound.STICK_GHUNGROO) else listOf(PadSound.TABLA_DHIN),
                velocity = 0.65f,
            )
            4 -> StepEvent(
                pads = buildList {
                    add(PadSound.TABLA_NA)
                    if (intensity >= 2) add(PadSound.DHOL_TA)
                },
                chordHit = intensity >= 2,
                velocity = 0.78f,
            )
            6 -> StepEvent(
                pads = buildList {
                    add(PadSound.TABLA_GE)
                    if (intensity >= 2) add(PadSound.DHOL_GHA)
                    add(PadSound.STICK_MANJIRA)
                },
                bassInterval = 7,
                velocity = 0.85f,
            )
            8 -> StepEvent(
                pads = buildList {
                    add(PadSound.TABLA_TIN)
                    if (intensity >= 3) add(PadSound.STICK_GHUNGROO)
                },
                chordHit = intensity >= 3,
                velocity = 0.72f,
            )
            10 -> StepEvent(
                pads = buildList {
                    add(PadSound.TABLA_NA)
                    if (intensity >= 4) add(PadSound.DHOL_CHIK)
                },
                bassInterval = if (intensity >= 3) 12 else null,
                velocity = 0.76f,
            )
            else -> if (intensity >= 4 && s % 2 == 1) StepEvent(pads = listOf(PadSound.STICK_SHAKER), velocity = 0.38f) else StepEvent()
        }
    }

    private fun dadraPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = listOf(PadSound.TABLA_DHA, PadSound.STICK_MANJIRA), bassInterval = 0, chordHit = true, velocity = 0.92f)
        2 -> StepEvent(pads = listOf(PadSound.TABLA_DHIN), velocity = 0.74f)
        4 -> StepEvent(pads = listOf(PadSound.TABLA_NA), chordHit = intensity >= 2, velocity = 0.72f)
        6 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.TABLA_DHA, PadSound.DHOL_DHOM) else listOf(PadSound.TABLA_DHA), bassInterval = 7, velocity = 0.84f)
        8 -> StepEvent(pads = listOf(PadSound.TABLA_TIN), velocity = 0.70f)
        10 -> StepEvent(pads = if (intensity >= 2) listOf(PadSound.TABLA_NA, PadSound.STICK_GHUNGROO) else listOf(PadSound.TABLA_NA), velocity = 0.75f)
        else -> StepEvent()
    }

    private fun keherwaPattern(s: Int, intensity: Int, barCount: Int): StepEvent = when (s) {
        // Classic 8-beat Keherwa (Dha Ge Na Ti | Na Ka Dhi Na)
        0 -> StepEvent(pads = buildList { add(PadSound.TABLA_DHA); if (intensity >= 2) add(PadSound.DHOL_DHOM) }, bassInterval = 0, chordHit = true, fluteAccent = barCount % 2 == 0 && intensity >= 4, velocity = 0.94f)
        2 -> StepEvent(pads = listOf(PadSound.TABLA_GE), velocity = 0.72f)
        4 -> StepEvent(pads = buildList { add(PadSound.TABLA_NA); add(PadSound.STICK_MANJIRA) }, chordHit = intensity >= 2, velocity = 0.80f)
        6 -> StepEvent(pads = listOf(PadSound.TABLA_TE), velocity = 0.68f)
        8 -> StepEvent(pads = buildList { add(PadSound.TABLA_NA); if (intensity >= 3) add(PadSound.DHOL_TA) }, bassInterval = 7, chordHit = true, velocity = 0.86f)
        10 -> StepEvent(pads = listOf(PadSound.TABLA_KE), velocity = 0.65f)
        12 -> StepEvent(pads = buildList { add(PadSound.TABLA_DHIN); if (intensity >= 2) add(PadSound.STICK_GHUNGROO) }, velocity = 0.82f)
        14 -> StepEvent(pads = buildList { add(PadSound.TABLA_NA); if (intensity >= 4) add(PadSound.TABLA_TIRA) }, bassInterval = if (intensity >= 3) 5 else null, velocity = 0.78f)
        else -> if (intensity >= 3 && s in listOf(3, 7, 11, 15)) StepEvent(pads = listOf(PadSound.STICK_SHAKER), velocity = 0.36f) else StepEvent()
    }

    private fun bhatialiPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = listOf(PadSound.TABLA_GE, PadSound.STICK_MANJIRA), bassInterval = 0, chordHit = true, fluteAccent = intensity >= 2, velocity = 0.86f)
        4 -> StepEvent(pads = if (intensity >= 2) listOf(PadSound.STICK_GHUNGROO) else emptyList(), velocity = 0.45f)
        8 -> StepEvent(pads = listOf(PadSound.TABLA_DHA), bassInterval = 7, chordHit = intensity >= 3, velocity = 0.74f)
        12 -> StepEvent(pads = listOf(PadSound.TABLA_TIN), velocity = 0.66f)
        14 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.TABLA_KE) else emptyList(), velocity = 0.56f)
        else -> StepEvent()
    }

    private fun jhumurPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = listOf(PadSound.DHOL_DHOM, PadSound.STICK_MANJIRA), bassInterval = 0, chordHit = true, velocity = 0.96f)
        2 -> StepEvent(pads = listOf(PadSound.DHOL_CHIK), velocity = 0.62f)
        4 -> StepEvent(pads = listOf(PadSound.DHOL_TA, PadSound.STICK_GHUNGROO), chordHit = intensity >= 2, velocity = 0.84f)
        6 -> StepEvent(pads = if (intensity >= 2) listOf(PadSound.DHOL_GHA) else listOf(PadSound.DHOL_NA), velocity = 0.78f)
        8 -> StepEvent(pads = listOf(PadSound.DHOL_DHIN, PadSound.STICK_MANJIRA), bassInterval = 7, chordHit = true, velocity = 0.92f)
        10 -> StepEvent(pads = listOf(PadSound.DHOL_TA), velocity = 0.76f)
        12 -> StepEvent(pads = listOf(PadSound.DHOL_THAP, PadSound.STICK_GHUNGROO), bassInterval = if (intensity >= 3) 12 else 0, velocity = 0.86f)
        14 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.DHOL_ROLL) else listOf(PadSound.DHOL_NA), velocity = 0.88f)
        else -> if (intensity >= 4) StepEvent(pads = listOf(PadSound.STICK_SHAKER), velocity = 0.34f) else StepEvent()
    }

    private fun qawwaliPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = listOf(PadSound.DHOL_DHOM, PadSound.TABLA_DHA, PadSound.STICK_CLAP), bassInterval = 0, chordHit = true, velocity = 0.95f)
        3 -> StepEvent(pads = if (intensity >= 2) listOf(PadSound.STICK_CLAP) else emptyList(), velocity = 0.68f)
        4 -> StepEvent(pads = listOf(PadSound.TABLA_NA, PadSound.DHOL_TA), chordHit = intensity >= 2, velocity = 0.82f)
        6 -> StepEvent(pads = listOf(PadSound.TABLA_GE), velocity = 0.76f)
        8 -> StepEvent(pads = listOf(PadSound.TABLA_DHA, PadSound.STICK_CLAP), bassInterval = 7, chordHit = true, velocity = 0.92f)
        10 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.STICK_CLAP, PadSound.TABLA_TIN) else listOf(PadSound.TABLA_TIN), velocity = 0.78f)
        12 -> StepEvent(pads = listOf(PadSound.TABLA_DHA, PadSound.DHOL_THAP), velocity = 0.84f)
        14 -> StepEvent(pads = listOf(PadSound.TABLA_TIRA, PadSound.STICK_CLAP), velocity = 0.86f)
        else -> StepEvent()
    }

    private fun pop8BeatPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C), bassInterval = 0, chordHit = true, velocity = 0.95f)
        2 -> StepEvent(pads = listOf(PadSound.STICK_HIHAT_C), velocity = 0.52f)
        4 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_C), chordHit = intensity >= 2, velocity = 0.84f)
        6 -> StepEvent(pads = listOf(PadSound.STICK_HIHAT_C), bassInterval = if (intensity >= 2) 7 else null, velocity = 0.52f)
        8 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C), bassInterval = 0, chordHit = true, velocity = 0.90f)
        10 -> StepEvent(pads = if (intensity >= 2) listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_O) else listOf(PadSound.STICK_HIHAT_C), velocity = 0.72f)
        12 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_C), bassInterval = 7, chordHit = intensity >= 3, velocity = 0.86f)
        14 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.STICK_CLAP, PadSound.STICK_HIHAT_C) else listOf(PadSound.STICK_HIHAT_C), velocity = 0.64f)
        else -> StepEvent()
    }

    private fun rockPattern(s: Int, intensity: Int): StepEvent = when (s) {
        0 -> StepEvent(pads = buildList { add(PadSound.STICK_KICK); add(PadSound.STICK_HIHAT_O); if (intensity >= 3) add(PadSound.STICK_CRASH) }, bassInterval = 0, chordHit = true, velocity = 0.98f)
        2 -> StepEvent(pads = listOf(PadSound.STICK_HIHAT_C), bassInterval = 0, velocity = 0.60f)
        4 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_O), bassInterval = 0, chordHit = true, velocity = 0.92f)
        6 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C), bassInterval = 7, velocity = 0.74f)
        8 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_O), bassInterval = 0, chordHit = true, velocity = 0.94f)
        10 -> StepEvent(pads = listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C), bassInterval = 7, velocity = 0.82f)
        12 -> StepEvent(pads = listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_O), bassInterval = 10, chordHit = intensity >= 2, velocity = 0.94f)
        14 -> StepEvent(pads = if (intensity >= 3) listOf(PadSound.STICK_SNARE, PadSound.STICK_TOM_LO) else listOf(PadSound.STICK_HIHAT_C), velocity = 0.80f)
        else -> StepEvent()
    }

    /**
     * Authentic continuous percussion patterns for the dedicated Row 1.5 Live Rhythm Loop Bar.
     * Plays 4-bar musical phrases with realistic bar-4 fills so every loop feels like a real live player!
     */
    fun getLiveLoopHits(
        loop: com.example.model.LiveBeatLoop,
        stepInBar: Int,
        barInPhrase: Int,
    ): Pair<List<PadSound>, Float> {
        val isFillBar = (barInPhrase % 4) == 3
        return when (loop) {
            com.example.model.LiveBeatLoop.DHOL_BADYO -> {
                // Authentic booming Bangladeshi folk Dhol with Dagga glides, crisp tilli stick & brass manjira
                when (stepInBar) {
                    0 -> listOf(PadSound.DHOL_DHOM, PadSound.STICK_MANJIRA) to 1.0f
                    2 -> listOf(PadSound.DHOL_CHIK) to 0.62f
                    3 -> listOf(PadSound.DHOL_TA) to 0.58f
                    4 -> listOf(PadSound.DHOL_TA, PadSound.DHOL_THAP) to 0.88f
                    6 -> listOf(PadSound.DHOL_GHA) to 0.82f
                    8 -> listOf(PadSound.DHOL_DHIN, PadSound.STICK_MANJIRA) to 0.96f
                    10 -> listOf(PadSound.DHOL_NA) to 0.72f
                    11 -> if (isFillBar) listOf(PadSound.DHOL_TA) to 0.82f else emptyList<PadSound>() to 0f
                    12 -> if (isFillBar) listOf(PadSound.DHOL_ROLL) to 0.95f else listOf(PadSound.DHOL_THAP, PadSound.DHOL_DHOM) to 0.86f
                    14 -> listOf(PadSound.DHOL_TA, PadSound.STICK_MANJIRA) to 0.88f
                    15 -> if (isFillBar) listOf(PadSound.DHOL_NA) to 0.86f else emptyList<PadSound>() to 0f
                    else -> emptyList<PadSound>() to 0f
                }
            }
            com.example.model.LiveBeatLoop.STICK_PAD_DHOL -> {
                // Live stage fusion: Electronic Octapad Stick/Clap/Hi-Hat + booming folk Dhol!
                when (stepInBar) {
                    0 -> listOf(PadSound.STICK_KICK, PadSound.DHOL_DHOM, PadSound.STICK_HIHAT_C) to 0.98f
                    2 -> listOf(PadSound.STICK_WOOD, PadSound.STICK_HIHAT_C) to 0.68f
                    4 -> listOf(PadSound.STICK_CLAP, PadSound.DHOL_TA, PadSound.STICK_HIHAT_O) to 0.90f
                    6 -> listOf(PadSound.STICK_WOOD, PadSound.DHOL_GHA) to 0.78f
                    8 -> listOf(PadSound.STICK_KICK, PadSound.DHOL_DHIN, PadSound.STICK_GHUNGROO) to 0.95f
                    10 -> listOf(PadSound.STICK_WOOD, PadSound.STICK_HIHAT_C) to 0.70f
                    12 -> if (isFillBar) listOf(PadSound.STICK_TOM_HI, PadSound.DHOL_ROLL) to 0.95f else listOf(PadSound.STICK_SNARE, PadSound.DHOL_TA, PadSound.STICK_CLAP) to 0.88f
                    14 -> if (isFillBar) listOf(PadSound.STICK_WOOD, PadSound.STICK_CRASH) to 0.92f else listOf(PadSound.DHOL_NA, PadSound.STICK_SHAKER) to 0.76f
                    15 -> if (isFillBar) listOf(PadSound.DHOL_TA) to 0.80f else emptyList<PadSound>() to 0f
                    else -> emptyList<PadSound>() to 0f
                }
            }
            com.example.model.LiveBeatLoop.DRUM_SET -> {
                // Full acoustic live band Drum Set (Kick, Snare, Hi-Hat, Crash & bar-4 Tom fill!)
                when (stepInBar) {
                    0 -> (if (barInPhrase % 4 == 0) listOf(PadSound.STICK_KICK, PadSound.STICK_CRASH) else listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C)) to 1.0f
                    2 -> listOf(PadSound.STICK_HIHAT_C) to 0.56f
                    4 -> listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_C) to 0.92f
                    6 -> listOf(PadSound.STICK_HIHAT_O) to 0.64f
                    7 -> listOf(PadSound.STICK_KICK) to 0.62f
                    8 -> listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C) to 0.94f
                    10 -> listOf(PadSound.STICK_KICK, PadSound.STICK_HIHAT_C) to 0.76f
                    12 -> if (isFillBar) listOf(PadSound.STICK_TOM_HI, PadSound.STICK_SNARE) to 0.92f else listOf(PadSound.STICK_SNARE, PadSound.STICK_HIHAT_C) to 0.94f
                    13 -> if (isFillBar) listOf(PadSound.STICK_TOM_HI) to 0.84f else emptyList<PadSound>() to 0f
                    14 -> if (isFillBar) listOf(PadSound.STICK_TOM_LO, PadSound.STICK_SNARE) to 0.96f else listOf(PadSound.STICK_HIHAT_O) to 0.68f
                    15 -> if (isFillBar) listOf(PadSound.STICK_TOM_LO) to 0.90f else emptyList<PadSound>() to 0f
                    else -> emptyList<PadSound>() to 0f
                }
            }
            com.example.model.LiveBeatLoop.TABLA_BADYO -> {
                // Classic Bengali Keherwa Tabla loop (Dha Ge Na Ti | Na Ka Dhi Na)
                when (stepInBar) {
                    0 -> listOf(PadSound.TABLA_DHA, PadSound.STICK_MANJIRA) to 0.96f
                    2 -> listOf(PadSound.TABLA_GE) to 0.78f
                    4 -> listOf(PadSound.TABLA_NA, PadSound.STICK_GHUNGROO) to 0.85f
                    6 -> listOf(PadSound.TABLA_TE) to 0.72f
                    8 -> listOf(PadSound.TABLA_NA, PadSound.STICK_MANJIRA) to 0.90f
                    10 -> listOf(PadSound.TABLA_KE) to 0.68f
                    12 -> if (isFillBar) listOf(PadSound.TABLA_TIRA) to 0.90f else listOf(PadSound.TABLA_DHIN, PadSound.STICK_GHUNGROO) to 0.88f
                    14 -> if (isFillBar) listOf(PadSound.TABLA_KITA, PadSound.TABLA_DHA) to 0.94f else listOf(PadSound.TABLA_NA) to 0.80f
                    else -> emptyList<PadSound>() to 0f
                }
            }
            com.example.model.LiveBeatLoop.BAUL_DHOL -> {
                // 12-step Baul Dadra Dhol + Kartal + Ghungroo groove!
                when (stepInBar) {
                    0 -> listOf(PadSound.DHOL_DHOM, PadSound.TABLA_DHA, PadSound.STICK_MANJIRA) to 0.98f
                    2 -> listOf(PadSound.STICK_GHUNGROO) to 0.64f
                    4 -> listOf(PadSound.DHOL_TA, PadSound.TABLA_NA) to 0.84f
                    6 -> listOf(PadSound.DHOL_GHA, PadSound.STICK_MANJIRA) to 0.88f
                    8 -> listOf(PadSound.TABLA_TIN, PadSound.STICK_GHUNGROO) to 0.76f
                    10 -> if (isFillBar) listOf(PadSound.DHOL_ROLL) to 0.94f else listOf(PadSound.DHOL_NA, PadSound.TABLA_NA) to 0.82f
                    else -> emptyList<PadSound>() to 0f
                }
            }
        }
    }
}
