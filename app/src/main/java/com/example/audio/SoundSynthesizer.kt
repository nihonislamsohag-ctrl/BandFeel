package com.example.audio

import com.example.model.InstrumentType
import com.example.model.PadSound
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * High-realism real-time DSP synthesizer for BandFeel:
 * - Harmonium: Authentic Indian/Bengali triple-reed (Bass+Male+Female coupler) with wooden chamber formant & bellows swell
 * - Casio: Authentic classic Casio CTK/SA arranger dual-oscillator brass-organ tone with chorus shimmer & chime transient
 * - Piano: Acoustic Grand Piano with 3 detuned unison strings, stretched inharmonic partials, felt hammer & soundboard warmth
 * - Bass Guitar, Ektara, Banjo, Dotara: Real Karplus-Strong waveguide plucked-string physical modeling + body resonator!
 * - Bamboo Flute (Bansuri): Expressive meend attack scoop, breathy air-jet chiff, bamboo tube resonance & natural vibrato
 * - Tabla & Dhol: Circular membrane modal synthesis with syahi harmonic lock, wet Bayan heel-glide & barrel cavity boom
 *
 * Outputs stereo float pairs (stored into outStereo[0]=L, outStereo[1]=R) to avoid GC allocation in the audio loop.
 */
object SoundSynthesizer {

    const val SAMPLE_RATE = 44100
    const val KS_MAX_BUF = 1024 // Supports down to ~43 Hz (F1)

    class MelodicVoice {
        @Volatile var active: Boolean = false
        var midiNote: Int = 60
        var baseFreq: Float = 261.63f
        var instrument: InstrumentType = InstrumentType.HARMONIUM
        var toneVariant: Int = 0 // 0 = classic/authentic, 1 = stage/bright, 2 = deep/folk
        var velocity: Float = 0.88f
        var phase: Float = 0f
        var phase2: Float = 0f
        var phase3: Float = 0f
        var phase4: Float = 0f
        var ageSamples: Int = 0
        var released: Boolean = false
        var releaseSamples: Int = 0
        var envLevel: Float = 0f
        var vibratoPhase: Float = 0f
        var isBackground: Boolean = false
        var gain: Float = 1f
        var pan: Float = 0f // -1f left .. +1f right
        var seed: Int = 12345
        var maxDurationSamples: Int = SAMPLE_RATE * 6

        // Per-voice one-pole/biquad-like filter states (body resonance & warmth)
        var lp1: Float = 0f
        var lp2: Float = 0f
        var hp1: Float = 0f
        var bpLow: Float = 0f
        var bpBand: Float = 0f
        var bpLow2: Float = 0f
        var bpBand2: Float = 0f
        var prevNoise: Float = 0f

        // Real Karplus-Strong plucked-string delay line for Dotara, Banjo, Ektara, Bass Guitar
        val ksBuf = FloatArray(KS_MAX_BUF)
        val ksBuf2 = FloatArray(KS_MAX_BUF) // Secondary paired course string for Dotara chorus!
        var ksLength: Int = 100
        var ksLength2: Int = 100
        var ksPos: Int = 0
        var ksPos2: Int = 0
        var ksLastSample: Float = 0f
        var ksLastSample2: Float = 0f
        var ksInitialized: Boolean = false
    }

    class PercussionVoice {
        @Volatile var active: Boolean = false
        var pad: PadSound = PadSound.TABLA_DHA
        var ageSamples: Int = 0
        var totalSamples: Int = SAMPLE_RATE
        var phase: Float = 0f
        var phase2: Float = 0f
        var phase3: Float = 0f
        var phase4: Float = 0f
        var velocity: Float = 0.9f
        var gain: Float = 1f
        var pan: Float = 0f // Tabla Bayan left, Dayan right; Dhol Dagga left, Tilli right
        var seed: Int = 67891
        var isBackground: Boolean = false
        var busType: Int = 0 // 0 = lead/pads, 1 = arranger style, 2 = live loop bar (full punch!)
        var lp: Float = 0f
        var hp: Float = 0f
    }

    private fun nextRand(v: MelodicVoice): Float {
        v.seed = v.seed * 1664525 + 1013904223
        return ((v.seed ushr 16) and 0x7FFF) / 16384f - 1f
    }

    private fun nextRandP(p: PercussionVoice): Float {
        p.seed = p.seed * 1664525 + 1013904223
        return ((p.seed ushr 16) and 0x7FFF) / 16384f - 1f
    }

    /** Initialize Karplus-Strong plucked-string buffers for realistic Dotara, Banjo, Ektara & Bass! */
    fun initPluckedString(v: MelodicVoice) {
        val sr = SAMPLE_RATE.toFloat()
        val f = v.baseFreq.coerceIn(46f, 1800f)
        val len1 = (sr / f).toInt().coerceIn(24, KS_MAX_BUF - 1)
        val detuneRatio = when (v.instrument) {
            InstrumentType.DOTARA -> 1.0038f // Authentic paired folk double-string beat!
            InstrumentType.BANJO -> 1.0018f
            else -> 1.002f
        }
        val len2 = (sr / (f * detuneRatio)).toInt().coerceIn(24, KS_MAX_BUF - 1)

        v.ksLength = len1
        v.ksLength2 = len2
        v.ksPos = 0
        v.ksPos2 = 0
        v.ksLastSample = 0f
        v.ksLastSample2 = 0f

        val pickPos = when (v.instrument) {
            InstrumentType.BANJO -> 0.14f // Plucked close to the bridge for crisp metallic twang
            InstrumentType.DOTARA -> 0.24f // Mid-bridge punchy folk bite
            InstrumentType.EKTARA -> 0.18f // Bright buzzing single-string pluck
            InstrumentType.BASS_GUITAR -> 0.35f // Warm finger pluck near neck pickup
            else -> 0.25f
        }

        val pickDelay = (len1 * pickPos).toInt().coerceIn(2, len1 - 1)
        val temp = FloatArray(len1)
        var prev = 0f
        for (i in 0 until len1) {
            val n = nextRand(v)
            // Soften initial excitation for bass, keep crisp bright for banjo/dotara
            val smooth = when (v.instrument) {
                InstrumentType.BASS_GUITAR -> prev * 0.72f + n * 0.28f
                InstrumentType.DOTARA -> prev * 0.32f + n * 0.68f
                InstrumentType.BANJO -> prev * 0.14f + n * 0.86f
                else -> prev * 0.24f + n * 0.76f
            }
            temp[i] = smooth
            prev = smooth
        }
        // Apply comb pick-position filter for authentic string harmonic spectrum
        for (i in 0 until len1) {
            val comb = temp[i] - temp[(i - pickDelay + len1) % len1] * 0.68f
            v.ksBuf[i] = comb.coerceIn(-1f, 1f)
        }
        // Second course string slightly different phase/pick for natural Dotara/Banjo stereo width
        prev = 0f
        for (i in 0 until len2) {
            val n = nextRand(v)
            val smooth = prev * 0.30f + n * 0.70f
            v.ksBuf2[i] = smooth
            prev = smooth
        }
        v.ksInitialized = true
    }

    /** Soft reed / sawtooth approximation with limited harmonics so reeds never buzz harshly. */
    private fun warmReedWave(phase: Float): Float {
        return sin(phase) * 0.50f +
            sin(phase * 2f) * 0.27f +
            sin(phase * 3f) * 0.21f +
            sin(phase * 4f) * 0.12f +
            sin(phase * 5f) * 0.09f +
            sin(phase * 6f) * 0.05f +
            sin(phase * 7f) * 0.035f
    }

    /** Renders one melodic voice sample into stereo pair [outStereo] (accumulated +=). */
    fun renderMelodicStereo(
        v: MelodicVoice,
        vibratoDepth: Float,
        brightness: Float,
        outStereo: FloatArray,
    ) {
        val sr = SAMPLE_RATE.toFloat()
        val t = v.ageSamples / sr
        val dt = 1f / sr

        // Envelope timing per instrument
        val attackSec: Float
        val decayRate: Float
        val sustainLevel: Float
        val releaseSec: Float

        when (v.instrument) {
            InstrumentType.HARMONIUM -> {
                attackSec = 0.042f; decayRate = 0.45f; sustainLevel = 0.90f; releaseSec = 0.22f
            }
            InstrumentType.CASIO -> {
                attackSec = if (v.toneVariant == 1) 0.005f else 0.009f
                decayRate = if (v.toneVariant == 2) 1.6f else 1.25f
                sustainLevel = if (v.toneVariant == 2) 0.58f else 0.76f
                releaseSec = 0.16f
            }
            InstrumentType.PIANO -> {
                attackSec = 0.0035f; decayRate = 1.95f; sustainLevel = 0.09f; releaseSec = 0.26f
            }
            InstrumentType.BASS_GUITAR -> {
                attackSec = 0.004f; decayRate = 2.6f; sustainLevel = 0.18f; releaseSec = 0.14f
            }
            InstrumentType.FLUTE -> {
                attackSec = 0.072f; decayRate = 0.25f; sustainLevel = 0.92f; releaseSec = 0.28f
            }
            InstrumentType.EKTARA -> {
                attackSec = 0.002f; decayRate = 1.85f; sustainLevel = 0.06f; releaseSec = 0.34f
            }
            InstrumentType.BANJO -> {
                attackSec = 0.002f; decayRate = 4.2f; sustainLevel = 0.02f; releaseSec = 0.13f
            }
            InstrumentType.DOTARA -> {
                attackSec = 0.0025f; decayRate = 3.2f; sustainLevel = 0.04f; releaseSec = 0.16f
            }
            else -> {
                attackSec = 0.008f; decayRate = 2.0f; sustainLevel = 0.5f; releaseSec = 0.15f
            }
        }

        val env: Float
        if (!v.released) {
            env = if (t < attackSec) {
                // Smooth convex attack curve for natural bellows/breath feel
                val x = t / attackSec
                x * (2f - x)
            } else {
                val decayT = t - attackSec
                sustainLevel + (1f - sustainLevel) * exp((-decayT * decayRate).toDouble()).toFloat()
            }
            v.envLevel = env
        } else {
            val relT = v.releaseSamples / sr
            val relEnv = exp((-relT * (5.2f / releaseSec)).toDouble()).toFloat()
            env = v.envLevel * relEnv
            v.releaseSamples++
            if (env < 0.0012f || relT > releaseSec * 1.45f) {
                v.active = false
                return
            }
        }

        if (v.ageSamples > v.maxDurationSamples) {
            v.active = false
            return
        }

        val noise = nextRand(v)
        val bright = (0.38f + brightness * 0.62f).coerceIn(0.3f, 1.0f)

        // Subtle natural vibrato / bellows tremor phase
        v.vibratoPhase += TWO_PI * when (v.instrument) {
            InstrumentType.FLUTE -> 5.3f
            InstrumentType.HARMONIUM -> 3.6f
            InstrumentType.CASIO -> 5.8f
            else -> 4.9f
        } * dt
        if (v.vibratoPhase > TWO_PI) v.vibratoPhase -= TWO_PI

        var sampleL = 0f
        var sampleR = 0f

        when (v.instrument) {
            InstrumentType.HARMONIUM -> {
                // AUTHENTIC TRIPLE-REED INDIAN/BENGALI STAGE HARMONIUM
                // Coupler: Bass (-12st subtle) + Male (0st, dual slightly detuned reeds ±3.8 cents) + slight bellows air
                val bellowsDrift = 1f + sin(v.vibratoPhase) * 0.0016f
                val fMain = v.baseFreq * bellowsDrift
                v.phase += TWO_PI * fMain * dt
                v.phase2 += TWO_PI * fMain * 1.0036f * dt // classic beat-chorus double reed!
                v.phase3 += TWO_PI * fMain * 0.9968f * dt // triple-reed warmth
                v.phase4 += TWO_PI * (fMain * 0.5f) * dt // Bass octave coupler reed
                if (v.phase > TWO_PI) v.phase -= TWO_PI
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI
                if (v.phase4 > TWO_PI) v.phase4 -= TWO_PI

                val reedA = warmReedWave(v.phase)
                val reedB = warmReedWave(v.phase2)
                val reedC = warmReedWave(v.phase3)
                val bassReed = (sin(v.phase4) * 0.65f + sin(v.phase4 * 2f) * 0.28f + sin(v.phase4 * 3f) * 0.14f)

                // Soft wooden-box air hiss from hand-pumped bellows
                val airEnv = (t / 0.05f).coerceIn(0f, 1f)
                v.prevNoise = v.prevNoise * 0.85f + noise * 0.15f
                val bellowsAir = v.prevNoise * 0.032f * airEnv

                // Formant shaping: warm woody mid-low resonance mimicking real teakwood harmonium box
                val couplerGain = when (v.toneVariant) {
                    1 -> 0.42f // Rich stage coupler
                    2 -> 0.18f // Soft solo reed
                    else -> 0.30f // Balanced Bengali Baul/classical harmonium
                }
                val rawL = (reedA * 0.48f + reedB * 0.38f + bassReed * couplerGain + bellowsAir)
                val rawR = (reedA * 0.44f + reedC * 0.42f + bassReed * couplerGain + bellowsAir * 0.85f)

                // Two-stage warm low-pass filter to remove digital harshness
                val fc = (0.14f + bright * 0.22f).coerceIn(0.10f, 0.42f)
                v.lp1 += (rawL - v.lp1) * fc
                v.lp2 += (rawR - v.lp2) * fc

                // Subtle wooden body resonance emphasis (around mid frequencies)
                val warmL = tanh((v.lp1 * 1.45f).toDouble()).toFloat() * 0.92f
                val warmR = tanh((v.lp2 * 1.45f).toDouble()).toFloat() * 0.92f
                sampleL = warmL
                sampleR = warmR
            }

            InstrumentType.CASIO -> {
                // AUTHENTIC ORIGINAL CASIO KEYBOARD (CZ Phase-Distortion + CTK/SA ToneBank Lead & Chorus)
                // Signature bright singing clarity that cuts cleanly through live Tabla & Dhol!
                val vibDelay = ((t - 0.16f) / 0.22f).coerceIn(0f, 1f)
                val vib = sin(v.vibratoPhase) * (0.0022f + vibratoDepth * 0.0032f) * vibDelay
                val f = v.baseFreq * (1f + vib)
                v.phase += TWO_PI * f * dt
                v.phase2 += TWO_PI * f * 1.0048f * dt // classic Casio stereo chorus L
                v.phase3 += TWO_PI * f * 0.9954f * dt // classic Casio stereo chorus R
                v.phase4 += TWO_PI * (f * 2f) * dt
                if (v.phase > TWO_PI) v.phase -= TWO_PI
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI
                if (v.phase4 > TWO_PI) v.phase4 -= TWO_PI

                // Classic Casio CZ Phase Distortion warp amount (brighter snap on attack, singing warm sustain)
                val pdEnv = when (v.toneVariant) {
                    1 -> 0.55f * exp((-t * 3.0f).toDouble()).toFloat() + 0.36f // Stage Brass
                    2 -> 0.25f * exp((-t * 4.5f).toDouble()).toFloat() + 0.18f // Electric Harmonica/Tine
                    else -> 0.42f * exp((-t * 3.8f).toDouble()).toFloat() + 0.26f // Classic CTK/SA Band Lead
                } * bright

                val warpedA = sin(v.phase + sin(v.phase) * pdEnv * 1.9f)
                val warpedB = sin(v.phase2 + sin(v.phase2) * pdEnv * 1.85f)
                val warpedC = sin(v.phase3 + sin(v.phase3) * pdEnv * 1.85f)

                // Iconic Casio FM sparkle tine + bright drawbar organ blend
                val tineDecay = exp((-t * 7.2f).toDouble()).toFloat()
                val tine = sin(v.phase4 + sin(v.phase * 3f) * (1.25f * tineDecay + 0.15f)) * (0.28f * tineDecay + 0.08f)
                val octDrawbar = sin(v.phase4) * 0.22f * bright +
                    sin(v.phase * 3f) * 0.15f * bright +
                    sin(v.phase * 4f) * 0.09f * (0.4f + 0.6f * tineDecay) * bright

                // Crisp micro key-contact click characteristic of physical Casio rubber dome switches
                val keyClick = if (t < 0.008f) {
                    (sin(v.phase * 6f) * 0.5f + noise * 0.5f) * (1f - t / 0.008f) * 0.20f
                } else 0f

                val rawL = warpedA * 0.46f + warpedB * 0.30f + octDrawbar + tine * 0.72f + keyClick
                val rawR = warpedA * 0.42f + warpedC * 0.34f + octDrawbar + tine * 0.72f + keyClick * 0.85f

                // Open bright studio presence filter so Casio stays crisp & unmistakable!
                val fc = (0.34f + bright * 0.34f).coerceIn(0.28f, 0.76f)
                v.lp1 += (rawL - v.lp1) * fc
                v.lp2 += (rawR - v.lp2) * fc

                sampleL = tanh((v.lp1 * 1.28f).toDouble()).toFloat() * 0.94f
                sampleR = tanh((v.lp2 * 1.28f).toDouble()).toFloat() * 0.94f
            }

            InstrumentType.PIANO -> {
                // AUTHENTIC ACOUSTIC GRAND PIANO (3-string unison + stretched partials + felt hammer + soundboard)
                val f = v.baseFreq
                // Real piano upper strings stretch slightly sharp
                val inharm = 0.00018f * (f / 261.6f)
                v.phase += TWO_PI * f * dt
                v.phase2 += TWO_PI * f * 1.0014f * dt
                v.phase3 += TWO_PI * f * 0.9987f * dt
                if (v.phase > TWO_PI) v.phase -= TWO_PI
                if (v.phase2 > TWO_PI) v.phase2 -= TWO_PI
                if (v.phase3 > TWO_PI) v.phase3 -= TWO_PI

                val d2 = exp((-t * 2.8f).toDouble()).toFloat()
                val d3 = exp((-t * 4.9f).toDouble()).toFloat()
                val d4 = exp((-t * 7.6f).toDouble()).toFloat()
                val d5 = exp((-t * 11.2f).toDouble()).toFloat()

                val unison = (sin(v.phase) + sin(v.phase2) * 0.52f + sin(v.phase3) * 0.52f) * 0.42f
                val partials = sin(v.phase * (2f + inharm)) * 0.34f * d2 * bright +
                    sin(v.phase * (3f + inharm * 3f)) * 0.19f * d3 * bright +
                    sin(v.phase * (4f + inharm * 6f)) * 0.10f * d4 * bright +
                    sin(v.phase * (5f + inharm * 10f)) * 0.05f * d5 * bright

                // Soft felt-hammer transient thump (band-limited noise)
                val hammerEnv = if (t < 0.022f) exp((-t * 195f).toDouble()).toFloat() else 0f
                v.prevNoise = v.prevNoise * 0.65f + noise * 0.35f
                val hammer = v.prevNoise * hammerEnv * 0.32f * v.velocity

                // Stereo soundboard spread based on pitch (bass left, treble right)
                val keyPan = ((v.midiNote - 60) / 28f).coerceIn(-0.55f, 0.55f)
                val body = (unison + partials + hammer)
                v.lp1 += (body - v.lp1) * (0.28f + bright * 0.35f).coerceIn(0.18f, 0.72f)
                val out = tanh((v.lp1 * 1.35f).toDouble()).toFloat() * 1.02f
                sampleL = out * (1f - keyPan * 0.45f)
                sampleR = out * (1f + keyPan * 0.45f)
            }

            InstrumentType.FLUTE -> {
                // AUTHENTIC ORIGINAL BENGALI BAMBOO FLUTE (BANSURI)
                // Combines vocal meend slide-in + Chamberlin SVF resonant bamboo-tube breath + organic andolan vibrato!
                val meendDepth = when (v.toneVariant) {
                    1 -> 0.068f // Deep expressive Bass Bansuri slide
                    2 -> 0.048f // Soulful Bhatiali/Baul solo slide
                    else -> 0.056f // Classic Bengali G/C Bansuri meend!
                }
                val meend = 1f - meendDepth * exp((-t * 13.5f).toDouble()).toFloat()
                // Slightly evolving organic breath vibrato (blooms after ~150ms)
                val vibBloom = ((t - 0.14f) / 0.28f).coerceIn(0f, 1f)
                val vibRateMod = 0.0068f + vibratoDepth * 0.0095f
                val vib = sin(v.vibratoPhase) * vibRateMod * vibBloom
                val breathAmpMod = 1f + sin(v.vibratoPhase) * 0.08f * vibBloom

                val f = (v.baseFreq * meend * (1f + vib)).coerceIn(80f, 3800f)
                v.phase += TWO_PI * f * dt
                if (v.phase > TWO_PI) v.phase -= TWO_PI

                // Soft bamboo bore harmonics (warm fundamental + hollow 2nd + delicate airy 3rd)
                val h2Amount = when (v.toneVariant) {
                    1 -> 0.20f // Richer chesty Bass Bansuri
                    2 -> 0.12f // Sweet pure solo flute
                    else -> 0.16f + 0.06f * bright
                }
                val f1 = sin(v.phase)
                val f2 = sin(v.phase * 2f) * h2Amount
                val f3 = sin(v.phase * 3f) * (0.048f + 0.025f * bright)
                val f4 = sin(v.phase * 4f) * 0.016f

                // Real State-Variable Bandpass Filter tuning breath air DIRECTLY to bamboo tube f & 2*f!
                val fCut1 = (2f * sin(PI.toFloat() * f / sr)).coerceIn(0.01f, 0.72f)
                val fCut2 = (2f * sin(PI.toFloat() * (f * 2f).coerceAtMost(sr * 0.36f) / sr)).coerceIn(0.02f, 0.80f)
                val q1 = 0.24f // Warm singing air resonance
                val q2 = 0.32f // Crisp lip-edge chiff resonance

                val high1 = noise - v.bpLow - q1 * v.bpBand
                v.bpBand += fCut1 * high1
                v.bpLow += fCut1 * v.bpBand

                val high2 = noise - v.bpLow2 - q2 * v.bpBand2
                v.bpBand2 += fCut2 * high2
                v.bpLow2 += fCut2 * v.bpBand2

                // Expressive blowing lip-edge chiff puff at attack + airy sustained breath bed
                val chiffEnv = exp((-t * 14f).toDouble()).toFloat() * 0.42f
                val sustainedBreath = if (v.toneVariant == 1) 0.14f else 0.10f
                val bambooAir = v.bpBand * (sustainedBreath + chiffEnv * 0.55f) +
                    v.bpBand2 * (0.055f + chiffEnv * 0.85f)

                val body = (f1 * 0.84f + f2 + f3 + f4 + bambooAir) * breathAmpMod

                // Gentle wooden bamboo warmth filter
                v.lp1 += (body - v.lp1) * (0.28f + bright * 0.22f).coerceIn(0.20f, 0.56f)
                val warm = tanh((v.lp1 * 1.32f).toDouble()).toFloat() * 1.12f

                // Subtle stereo air spread (feels like a real live flutist right in front of you)
                sampleL = warm * 0.94f + v.bpBand2 * 0.04f
                sampleR = warm * 1.06f - v.bpBand2 * 0.04f
            }

            InstrumentType.DOTARA, InstrumentType.BANJO, InstrumentType.EKTARA, InstrumentType.BASS_GUITAR -> {
                // REAL KARPLUS-STRONG WAVEGUIDE PLUCKED-STRING PHYSICAL MODEL!
                if (!v.ksInitialized) initPluckedString(v)

                val damp = when (v.instrument) {
                    InstrumentType.BANJO -> 0.986f
                    InstrumentType.DOTARA -> 0.990f
                    InstrumentType.EKTARA -> 0.993f
                    InstrumentType.BASS_GUITAR -> 0.993f
                    else -> 0.990f
                }
                val toneMix = when (v.instrument) {
                    InstrumentType.BANJO -> 0.68f // bright metallic resonator skin
                    InstrumentType.DOTARA -> 0.56f // punchy wooden skin belly
                    InstrumentType.EKTARA -> 0.62f // bright wire twang
                    InstrumentType.BASS_GUITAR -> 0.28f // deep warm finger bass
                    else -> 0.50f
                }

                // Primary string sample
                val cur1 = v.ksBuf[v.ksPos]
                val avg1 = (cur1 * toneMix + v.ksLastSample * (1f - toneMix)) * damp
                v.ksLastSample = cur1
                v.ksBuf[v.ksPos] = avg1
                v.ksPos = (v.ksPos + 1) % v.ksLength

                // Secondary course string (gives authentic double-string Dotara & rich Banjo sheen)
                val cur2 = v.ksBuf2[v.ksPos2]
                val avg2 = (cur2 * toneMix + v.ksLastSample2 * (1f - toneMix)) * damp
                v.ksLastSample2 = cur2
                v.ksBuf2[v.ksPos2] = avg2
                v.ksPos2 = (v.ksPos2 + 1) % v.ksLength2

                when (v.instrument) {
                    InstrumentType.DOTARA -> {
                        // Bengali Dotara: double-string resonance + warm hollow wood-skin belly boost!
                        val bodyL = cur1 * 0.72f + cur2 * 0.42f
                        val bodyR = cur1 * 0.48f + cur2 * 0.66f
                        v.lp1 += (bodyL - v.lp1) * (0.28f + bright * 0.35f)
                        v.lp2 += (bodyR - v.lp2) * (0.28f + bright * 0.35f)
                        val woodKnock = if (t < 0.012f) sin(TWO_PI * 240f * t) * exp((-t * 210f).toDouble()).toFloat() * 0.16f else 0f
                        sampleL = tanh(((v.lp1 + woodKnock) * 2.1f).toDouble()).toFloat() * 0.98f
                        sampleR = tanh(((v.lp2 + woodKnock) * 2.1f).toDouble()).toFloat() * 0.98f
                    }
                    InstrumentType.BANJO -> {
                        // Resonator Banjo: crisp bright mylar head snap + shimmering upper wire
                        val snap = if (t < 0.010f) noise * (1f - t / 0.010f) * 0.16f else 0f
                        val mixL = cur1 * 0.78f + cur2 * 0.36f + snap
                        val mixR = cur1 * 0.44f + cur2 * 0.70f + snap
                        sampleL = tanh((mixL * 2.3f).toDouble()).toFloat() * 0.94f
                        sampleR = tanh((mixR * 2.3f).toDouble()).toFloat() * 0.94f
                    }
                    InstrumentType.EKTARA -> {
                        // Ektara iconic jawari-bridge drone buzz + upward pitch-bend body!
                        v.phase += TWO_PI * v.baseFreq * (1f - 0.055f * exp((-t * 15f).toDouble()).toFloat()) * dt
                        if (v.phase > TWO_PI) v.phase -= TWO_PI
                        val droneBody = sin(v.phase) * 0.42f + sin(v.phase * 2f) * 0.24f * exp((-t * 2.2f).toDouble()).toFloat()
                        val wire = (cur1 * 0.85f + droneBody * 0.75f)
                        // Subtle buzzing bridge nonlinearity authentic to gourd Ektara
                        val jawari = tanh((wire * 2.3f).toDouble()).toFloat() * 0.96f
                        sampleL = jawari
                        sampleR = jawari
                    }
                    else -> {
                        // Electric Bass Guitar: warm fundamental reinforce + punchy pluck
                        v.phase += TWO_PI * v.baseFreq * dt
                        if (v.phase > TWO_PI) v.phase -= TWO_PI
                        val sub = sin(v.phase) * 0.56f * exp((-t * 1.9f).toDouble()).toFloat()
                        val raw = cur1 * 0.85f + sub
                        v.lp1 += (raw - v.lp1) * (0.14f + bright * 0.14f)
                        val bass = tanh((v.lp1 * 2.2f).toDouble()).toFloat() * 1.08f
                        sampleL = bass
                        sampleR = bass
                    }
                }
            }

            else -> {
                v.phase += TWO_PI * v.baseFreq * dt
                val s = sin(v.phase) * 0.5f
                sampleL = s
                sampleR = s
            }
        }

        v.ageSamples++
        val finalGain = env * v.velocity * v.gain
        outStereo[0] += sampleL * finalGain
        outStereo[1] += sampleR * finalGain
    }

    fun getPercussionDurationSamples(pad: PadSound): Int {
        val sec = when (pad) {
            PadSound.TABLA_GE -> 0.65f
            PadSound.TABLA_DHA -> 0.58f
            PadSound.TABLA_DHIN -> 0.56f
            PadSound.TABLA_KE -> 0.13f
            PadSound.TABLA_NA -> 0.38f
            PadSound.TABLA_TIN -> 0.44f
            PadSound.TABLA_TA -> 0.24f
            PadSound.TABLA_TE -> 0.12f
            PadSound.TABLA_TIRA -> 0.30f
            PadSound.TABLA_KITA -> 0.17f

            PadSound.DHOL_DHOM -> 0.68f
            PadSound.DHOL_GHA -> 0.60f
            PadSound.DHOL_TA -> 0.24f
            PadSound.DHOL_DHIN -> 0.52f
            PadSound.DHOL_NA -> 0.28f
            PadSound.DHOL_CHIK -> 0.11f
            PadSound.DHOL_THAP -> 0.20f
            PadSound.DHOL_ROLL -> 0.48f

            PadSound.STICK_KICK -> 0.34f
            PadSound.STICK_SNARE -> 0.26f
            PadSound.STICK_HIHAT_C -> 0.08f
            PadSound.STICK_HIHAT_O -> 0.36f
            PadSound.STICK_CLAP -> 0.22f
            PadSound.STICK_CRASH -> 1.10f
            PadSound.STICK_TOM_HI -> 0.28f
            PadSound.STICK_TOM_LO -> 0.38f
            PadSound.STICK_WOOD -> 0.10f
            PadSound.STICK_MANJIRA -> 0.72f
            PadSound.STICK_GHUNGROO -> 0.34f
            PadSound.STICK_SHAKER -> 0.14f
        }
        return (sec * SAMPLE_RATE).toInt()
    }

    /** Renders stereo percussion with authentic membrane modes & natural Left/Right drum placement! */
    fun renderPercussionStereo(p: PercussionVoice, outStereo: FloatArray) {
        val sr = SAMPLE_RATE.toFloat()
        val t = p.ageSamples / sr
        val dt = 1f / sr
        val noise = nextRandP(p)

        var s = 0f
        var pan = p.pan

        when (p.pad) {
            PadSound.TABLA_GE -> {
                // Authentic Bayan copper bowl bass with expressive wrist-heel pitch glide & speaker-warm punch
                pan = -0.32f
                val pitchBend = 1f + 0.48f * sin((t * 11f).coerceIn(0f, PI.toFloat())) * exp((-t * 3.6f).toDouble()).toFloat()
                val freq = 86f * pitchBend
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 4.0f).toDouble()).toFloat() * (1f - exp((-t * 300f).toDouble()).toFloat())
                val skin = sin(p.phase) * 0.88f +
                    sin(p.phase * 1.98f) * 0.44f * exp((-t * 5.5f).toDouble()).toFloat() + // speaker-audible chest punch!
                    sin(p.phase * 2.95f) * 0.18f * exp((-t * 9f).toDouble()).toFloat()
                val palm = if (t < 0.018f) noise * (1f - t / 0.018f) * 0.38f else 0f
                s = tanh(((skin + palm) * 1.65f).toDouble()).toFloat() * env * 1.15f
            }
            PadSound.TABLA_DHA -> {
                pan = 0.0f
                val bFreq = 92f + 42f * exp((-t * 11f).toDouble()).toFloat()
                val dFreq = 293.66f + 16f * exp((-t * 58f).toDouble()).toFloat()
                p.phase += TWO_PI * bFreq * dt
                p.phase2 += TWO_PI * dFreq * dt
                val bEnv = exp((-t * 4.5f).toDouble()).toFloat()
                val dEnv = exp((-t * 6.5f).toDouble()).toFloat()
                val bayan = (sin(p.phase) * 0.82f + sin(p.phase * 2f) * 0.36f * exp((-t * 6f).toDouble()).toFloat()) * bEnv
                val dayan = (sin(p.phase2) * 0.62f + sin(p.phase2 * 2f) * 0.34f + sin(p.phase2 * 3f) * 0.14f) * dEnv
                val slap = if (t < 0.012f) noise * (1f - t / 0.012f) * 0.36f else 0f
                s = tanh(((bayan * 0.90f + dayan + slap) * 1.48f).toDouble()).toFloat() * 1.12f
            }
            PadSound.TABLA_DHIN -> {
                pan = 0.08f
                val bFreq = 96f + 32f * exp((-t * 9f).toDouble()).toFloat()
                val dFreq = 261.63f + 14f * exp((-t * 48f).toDouble()).toFloat()
                p.phase += TWO_PI * bFreq * dt
                p.phase2 += TWO_PI * dFreq * dt
                val bEnv = exp((-t * 4.7f).toDouble()).toFloat()
                val dEnv = exp((-t * 6.0f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.72f + sin(p.phase * 2f) * 0.32f) * bEnv + (sin(p.phase2) * 0.60f + sin(p.phase2 * 2f) * 0.30f + sin(p.phase2 * 3f) * 0.12f) * dEnv) * 1.48).toFloat() * 1.10f
            }
            PadSound.TABLA_KE -> {
                pan = -0.32f
                val freq = 165f * exp((-t * 30f).toDouble()).toFloat() + 85f
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 32f).toDouble()).toFloat()
                s = (sin(p.phase) * 0.65f + noise * 0.60f) * env * 1.10f
            }
            PadSound.TABLA_NA -> {
                pan = 0.35f
                val freq = 329.63f + 22f * exp((-t * 72f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 8.2f).toDouble()).toFloat()
                val click = if (t < 0.010f) noise * (1f - t / 0.010f) * 0.42f else 0f
                s = tanh(((sin(p.phase) * 0.68f + sin(p.phase * 2.0f) * 0.38f + sin(p.phase * 3.0f) * 0.18f + click) * 1.35f).toDouble()).toFloat() * env * 1.08f
            }
            PadSound.TABLA_TIN -> {
                pan = 0.35f
                val freq = 293.66f + 12f * exp((-t * 58f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 6.5f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.72f + sin(p.phase * 2.0f) * 0.34f + sin(p.phase * 3.01f) * 0.15f) * 1.30f).toDouble()).toFloat() * env * 1.08f
            }
            PadSound.TABLA_TA -> {
                pan = 0.32f
                val freq = 392f + 32f * exp((-t * 90f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 14f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.72f + sin(p.phase * 2f) * 0.28f + noise * 0.34f * exp((-t * 52f).toDouble()).toFloat()) * 1.35f).toDouble()).toFloat() * env * 1.08f
            }
            PadSound.TABLA_TE -> {
                pan = 0.28f
                val freq = 262f + 46f * exp((-t * 82f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 28f).toDouble()).toFloat()
                s = (sin(p.phase) * 0.65f + noise * 0.48f) * env * 1.08f
            }
            PadSound.TABLA_TIRA -> {
                pan = 0.22f
                val localT = if (t < 0.085f) t else (t - 0.085f)
                val freq = if (t < 0.085f) 272f else 348f
                p.phase += TWO_PI * (freq + 34f * exp((-localT * 62f).toDouble()).toFloat()) * dt
                val env = exp((-localT * 24f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.74f + noise * 0.36f * exp((-localT * 68f).toDouble()).toFloat()) * 1.38f).toDouble()).toFloat() * env * 1.10f
            }
            PadSound.TABLA_KITA -> {
                pan = -0.10f
                val localT = if (t < 0.068f) t else (t - 0.068f)
                val freq = if (t < 0.068f) 195f else 302f
                p.phase += TWO_PI * freq * dt
                val env = exp((-localT * 28f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.68f + noise * 0.48f) * 1.35f).toDouble()).toFloat() * env * 1.10f
            }

            // Authentic Bengali Folk Dhol — loud wooden barrel Dagga boom (audible even on phone speakers!) + crisp bamboo tilli crack!
            PadSound.DHOL_DHOM -> {
                pan = -0.28f
                val freq = 72f + 88f * exp((-t * 24f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 3.8f).toDouble()).toFloat() * (1f - exp((-t * 320f).toDouble()).toFloat())
                // 2nd & 3rd wood-barrel harmonics make Dhol boom loud & unmistakable on ANY phone speaker!
                val body = sin(p.phase) * 0.95f +
                    sin(p.phase * 2.0f) * 0.56f * exp((-t * 5.2f).toDouble()).toFloat() +
                    sin(p.phase * 2.94f) * 0.28f * exp((-t * 9.0f).toDouble()).toFloat()
                val stickSlap = if (t < 0.022f) noise * exp((-t * 140f).toDouble()).toFloat() * 0.52f else 0f
                s = tanh(((body + stickSlap) * 1.78f).toDouble()).toFloat() * env * 1.25f
            }
            PadSound.DHOL_GHA -> {
                pan = -0.24f
                val freq = 78f + 64f * sin(t * 11f) * exp((-t * 3.8f).toDouble()).toFloat() + 26f * exp((-t * 15f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 3.9f).toDouble()).toFloat()
                val body = sin(p.phase) * 0.92f + sin(p.phase * 2.0f) * 0.48f * exp((-t * 5.5f).toDouble()).toFloat()
                s = tanh((body * 1.70f).toDouble()).toFloat() * env * 1.20f
            }
            PadSound.DHOL_TA -> {
                // Iconic Bengali bamboo tilli stick crack on stretched high calfskin
                pan = 0.34f
                val freq = 445f + 220f * exp((-t * 72f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 13f).toDouble()).toFloat()
                val snap = noise * exp((-t * 42f).toDouble()).toFloat() * 0.72f
                val ring = sin(p.phase) * 0.85f + sin(p.phase * 1.85f) * 0.36f * exp((-t * 18f).toDouble()).toFloat()
                s = tanh(((ring + snap) * 1.65f).toDouble()).toFloat() * env * 1.18f
            }
            PadSound.DHOL_DHIN -> {
                pan = 0.0f
                val bFreq = 78f + 72f * exp((-t * 22f).toDouble()).toFloat()
                val tFreq = 415f + 165f * exp((-t * 60f).toDouble()).toFloat()
                p.phase += TWO_PI * bFreq * dt
                p.phase2 += TWO_PI * tFreq * dt
                val envB = exp((-t * 4.4f).toDouble()).toFloat()
                val envT = exp((-t * 10.5f).toDouble()).toFloat()
                val bass = (sin(p.phase) * 0.92f + sin(p.phase * 2f) * 0.48f) * envB
                val treble = (sin(p.phase2) * 0.68f + noise * exp((-t * 52f).toDouble()).toFloat() * 0.44f) * envT
                s = tanh(((bass + treble) * 1.68f).toDouble()).toFloat() * 1.22f
            }
            PadSound.DHOL_NA -> {
                pan = 0.38f
                val freq = 520f + 140f * exp((-t * 68f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 12f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.76f + sin(p.phase * 2f) * 0.28f + noise * exp((-t * 48f).toDouble()).toFloat() * 0.42f) * 1.48f).toDouble()).toFloat() * env * 1.12f
            }
            PadSound.DHOL_CHIK -> {
                pan = 0.42f
                val freq = 980f
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 36f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.62f + noise * 0.68f) * 1.45f).toDouble()).toFloat() * env * 1.08f
            }
            PadSound.DHOL_THAP -> {
                pan = 0.14f
                val freq = 210f + 135f * exp((-t * 38f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 17f).toDouble()).toFloat()
                s = tanh(((sin(p.phase) * 0.85f + sin(p.phase * 1.75f) * 0.34f + noise * 0.56f) * 1.55f).toDouble()).toFloat() * env * 1.16f
            }
            PadSound.DHOL_ROLL -> {
                pan = 0.0f
                val slot = (t / 0.062f).toInt()
                val localT = t - slot * 0.062f
                val freq = if (slot % 2 == 0) 440f else 355f
                val bassHit = if (slot == 0 || slot == 4) (sin(p.phase2) + sin(p.phase2 * 2f) * 0.45f) * exp((-localT * 12f).toDouble()).toFloat() * 0.68f else 0f
                p.phase += TWO_PI * (freq + 120f * exp((-localT * 58f).toDouble()).toFloat()) * dt
                p.phase2 += TWO_PI * 82f * dt
                val env = exp((-localT * 22f).toDouble()).toFloat()
                s = tanh((((sin(p.phase) * 0.68f + noise * 0.38f * exp((-localT * 46f).toDouble()).toFloat()) * env + bassHit) * 1.58f).toDouble()).toFloat() * 1.18f
            }

            // Live Stage Drum Kit & Electronic Stick Pad (Octapad) — Punchy Kick, Cracking Snare, Sizzling Hats!
            PadSound.STICK_KICK -> {
                pan = 0f
                val freq = 56f + 165f * exp((-t * 34f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val env = exp((-t * 8.2f).toDouble()).toFloat()
                val subAndPunch = sin(p.phase) * 1.05f + sin(p.phase * 2.0f) * 0.48f * exp((-t * 14f).toDouble()).toFloat()
                val beaterClick = if (t < 0.012f) noise * (1f - t / 0.012f) * 0.56f else 0f
                s = tanh(((subAndPunch + beaterClick) * 1.78f).toDouble()).toFloat() * env * 1.24f
            }
            PadSound.STICK_SNARE -> {
                pan = -0.08f
                val freq = 196f + 95f * exp((-t * 40f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                val body = (sin(p.phase) * 0.78f + sin(p.phase * 1.6f) * 0.28f) * exp((-t * 17f).toDouble()).toFloat()
                val snareWire = noise * exp((-t * 11.5f).toDouble()).toFloat() * 0.92f
                s = tanh(((body + snareWire) * 1.62f).toDouble()).toFloat() * 1.18f
            }
            PadSound.STICK_HIHAT_C -> {
                pan = 0.25f
                val env = exp((-t * 48f).toDouble()).toFloat()
                p.phase += TWO_PI * 6480f * dt
                p.phase2 += TWO_PI * 8320f * dt
                p.phase3 += TWO_PI * 10410f * dt
                s = tanh(((noise * 0.78f + sin(p.phase) * 0.20f + sin(p.phase2) * 0.16f + sin(p.phase3) * 0.12f) * 1.4f).toDouble()).toFloat() * env * 0.96f
            }
            PadSound.STICK_HIHAT_O -> {
                pan = 0.28f
                val env = exp((-t * 7.8f).toDouble()).toFloat()
                p.phase += TWO_PI * 5880f * dt
                p.phase2 += TWO_PI * 7820f * dt
                p.phase3 += TWO_PI * 9840f * dt
                s = tanh(((noise * 0.72f + sin(p.phase) * 0.18f + sin(p.phase2) * 0.15f + sin(p.phase3) * 0.10f) * 1.35f).toDouble()).toFloat() * env * 0.95f
            }
            PadSound.STICK_CLAP -> {
                pan = 0.0f
                val burst = when {
                    t < 0.011f -> 1f
                    t in 0.014f..0.025f -> 0.94f
                    t in 0.029f..0.042f -> 0.86f
                    else -> exp((-(t - 0.042f) * 15f).toDouble()).toFloat().coerceIn(0f, 1f)
                }
                s = tanh((noise * burst * 1.45f).toDouble()).toFloat() * 1.08f
            }
            PadSound.STICK_CRASH -> {
                pan = -0.22f
                val env = exp((-t * 2.5f).toDouble()).toFloat()
                p.phase += TWO_PI * 4120f * dt
                p.phase2 += TWO_PI * 5940f * dt
                p.phase3 += TWO_PI * 7620f * dt
                s = tanh(((noise * 0.68f + sin(p.phase) * 0.18f + sin(p.phase2) * 0.14f + sin(p.phase3) * 0.12f) * 1.30f).toDouble()).toFloat() * env * 0.92f
            }
            PadSound.STICK_TOM_HI -> {
                pan = -0.22f
                val freq = 212f + 102f * exp((-t * 24f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                s = tanh(((sin(p.phase) * 0.96f + sin(p.phase * 1.95f) * 0.34f * exp((-t * 14f).toDouble()).toFloat()) * 1.48f).toDouble()).toFloat() * exp((-t * 9.5f).toDouble()).toFloat() * 1.12f
            }
            PadSound.STICK_TOM_LO -> {
                pan = 0.22f
                val freq = 122f + 78f * exp((-t * 22f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                s = tanh(((sin(p.phase) * 1.02f + sin(p.phase * 1.98f) * 0.42f * exp((-t * 12f).toDouble()).toFloat()) * 1.56f).toDouble()).toFloat() * exp((-t * 7.2f).toDouble()).toFloat() * 1.18f
            }
            PadSound.STICK_WOOD -> {
                pan = 0.30f
                val freq = 1140f + 115f * exp((-t * 90f).toDouble()).toFloat()
                p.phase += TWO_PI * freq * dt
                s = tanh(((sin(p.phase) * 0.88f + sin(p.phase * 1.52f) * 0.34f) * 1.45f).toDouble()).toFloat() * exp((-t * 42f).toDouble()).toFloat() * 1.08f
            }
            PadSound.STICK_MANJIRA -> {
                pan = 0.38f
                p.phase += TWO_PI * 3480f * dt
                p.phase2 += TWO_PI * 5210f * dt
                p.phase3 += TWO_PI * 7460f * dt
                p.phase4 += TWO_PI * 9120f * dt
                val env = exp((-t * 4.5f).toDouble()).toFloat()
                val ring = sin(p.phase) * 0.36f + sin(p.phase2) * 0.28f + sin(p.phase3) * 0.20f + sin(p.phase4) * 0.14f
                s = tanh(((ring + noise * 0.18f * exp((-t * 16f).toDouble()).toFloat()) * 1.35f).toDouble()).toFloat() * env * 0.92f
            }
            PadSound.STICK_GHUNGROO -> {
                pan = -0.32f
                p.phase += TWO_PI * 4620f * dt
                p.phase2 += TWO_PI * 6180f * dt
                p.phase3 += TWO_PI * 8250f * dt
                val env = exp((-t * 12f).toDouble()).toFloat()
                val mod = 0.62f + 0.38f * sin(t * 72f)
                s = tanh(((sin(p.phase) * 0.32f + sin(p.phase2) * 0.26f + sin(p.phase3) * 0.18f + noise * 0.34f) * 1.30f).toDouble()).toFloat() * env * mod * 0.96f
            }
            PadSound.STICK_SHAKER -> {
                pan = 0.35f
                val env = sin((t / 0.13f).coerceIn(0f, 1f) * PI.toFloat())
                s = noise * env * 0.62f
            }
        }

        p.ageSamples++
        if (p.ageSamples >= p.totalSamples) {
            p.active = false
        }

        val gain = s * p.velocity * p.gain
        val panAngle = ((pan + 1f) * 0.25f * PI.toFloat())
        outStereo[0] += gain * cos(panAngle) * 1.414f
        outStereo[1] += gain * sin(panAngle) * 1.414f
    }

    fun renderMetronomeClick(accent: Boolean, ageSamples: Int): Float {
        val sr = SAMPLE_RATE.toFloat()
        val t = ageSamples / sr
        val freq = if (accent) 1320f else 880f
        val env = exp((-t * 65f).toDouble()).toFloat()
        return sin(TWO_PI * freq * t) * env * (if (accent) 0.42f else 0.26f)
    }
}
