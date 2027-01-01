package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.ActiveChord
import com.example.model.AmbientPadLoop
import com.example.model.FxState
import com.example.model.InstrumentType
import com.example.model.MixerChannel
import com.example.model.MixerState
import com.example.model.PadSound
import com.example.model.RecordingEntry
import com.example.model.RhythmStyle
import com.example.model.StyleSection
import com.example.model.midiToFreq
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time low-latency STEREO PCM audio engine with polyphonic synth voices, Karplus-Strong plucked strings,
 * stereo-panned Tabla/Dhol percussion, built-in arranger step sequencer, stereo reverb/delay FX, and WAV recorder.
 */
class AudioEngine(private val context: Context) {

    private val sampleRate = SoundSynthesizer.SAMPLE_RATE
    private val melodicVoices = Array(24) { SoundSynthesizer.MelodicVoice() }
    private val percussionVoices = Array(18) { SoundSynthesizer.PercussionVoice() }
    private val voiceLock = Any()

    // Stereo FX delay/reverb circular buffers
    private val delayBufSize = (sampleRate * 0.7f).toInt()
    private val delayBufL = FloatArray(delayBufSize)
    private val delayBufR = FloatArray(delayBufSize)
    private var delayWritePos = 0

    private val revBufL = FloatArray((sampleRate * 0.137f).toInt())
    private val revBufR = FloatArray((sampleRate * 0.113f).toInt())
    private val revBufC = FloatArray((sampleRate * 0.089f).toInt())
    private var revPosL = 0
    private var revPosR = 0
    private var revPosC = 0
    private var revLpL = 0f
    private var revLpR = 0f
    private var revLpC = 0f

    // State read from audio thread
    @Volatile var fxState: FxState = FxState()
    @Volatile var mixerState: MixerState = MixerState()
    @Volatile var sustainEnabled: Boolean = false
    @Volatile var metronomeEnabled: Boolean = false
    @Volatile var toneVariant: Int = 0

    // Arranger state
    @Volatile var isPlayingStyle: Boolean = false
    @Volatile var currentStyle: RhythmStyle = RhythmStyle.BAUL_FOLK
    @Volatile var currentSection: StyleSection = StyleSection.VAR1
    @Volatile var currentBpm: Int = 104
    @Volatile var currentTranspose: Int = 0
    @Volatile var currentChord: ActiveChord = ActiveChord()
    @Volatile var activeAmbientPad: AmbientPadLoop? = null

    // Dedicated continuous Live Rhythm Loop Bar (Row 1.5: ঢোলের বাদ্য, স্টিক প্যাড ঢোল, ড্রাম সেট, etc.)
    @Volatile var liveLoopOn: Boolean = false
    @Volatile var selectedLiveLoop: com.example.model.LiveBeatLoop = com.example.model.LiveBeatLoop.DHOL_BADYO

    private val seqLock = Any()
    @Volatile private var samplesUntilNextStep = 0
    @Volatile private var stepIndex = 0
    @Volatile private var barCount = 0
    @Volatile private var liveLoopStep = 0
    @Volatile private var liveLoopBar = 0
    private var padStepCounter = 0
    private var metroClickAge = Int.MAX_VALUE
    private var metroAccent = false

    // Callback for UI beat indicator & auto-fill return
    var onBeatStep: ((stepInBar: Int, returnedFromFill: Boolean) -> Unit)? = null
    var onLiveLoopBeat: ((beatInBar: Int) -> Unit)? = null

    // WAV recording state (stereo 16-bit PCM)
    @Volatile private var isRecording = false
    private val recLock = Any()
    private var recBuffer = ByteArrayOutputStream()
    private var recStartMs = 0L

    // Audio playback thread
    @Volatile private var running = false
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null
    private var seedCounter = 1

    // Drone phase for Tanpura ambient pad P1 & Flute pad P3
    private var tanpuraPhase1 = 0f
    private var tanpuraPhase2 = 0f
    private var tanpuraPhase3 = 0f

    fun start() {
        if (running) return
        running = true
        audioThread = Thread(::audioLoop, "BandFeelStereoAudio").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun release() {
        running = false
        try {
            audioThread?.join(500)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun audioLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Exception) {
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        // Generous buffer prevents "ger-ger" underrun crackling across all Android phones
        val safeBufSize = (minBuf * 3).coerceAtLeast(16384)
        val framesPerChunk = 256
        val pcmChunk = ShortArray(framesPerChunk * 2)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(safeBufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_NONE)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (_: Exception) {
            running = false
            return
        }

        val recByteTemp = ByteArray(framesPerChunk * 4)
        val leadStereo = FloatArray(2)
        val bgStereo = FloatArray(2)
        val loopStereo = FloatArray(2)

        while (running) {
            val fx = fxState
            val mix = mixerState
            val master = mix.masterVolume

            val delaySamples = ((fx.delayTimeMs / 1000f) * sampleRate).toInt().coerceIn(500, delayBufSize - 1)
            val delayMix = fx.delayAmount * 0.42f
            val revMix = fx.reverbAmount * 0.34f

            for (i in 0 until framesPerChunk) {
                if (isPlayingStyle || metronomeEnabled || activeAmbientPad != null || liveLoopOn) {
                    var shouldStep = false
                    synchronized(seqLock) {
                        if (samplesUntilNextStep <= 0) {
                            shouldStep = true
                            val stepsPerBeat = 4.0
                            val secPerStep = (60.0 / currentBpm.coerceIn(45, 220)) / stepsPerBeat
                            samplesUntilNextStep = (secPerStep * sampleRate).toInt().coerceAtLeast(1000)
                        }
                        samplesUntilNextStep--
                    }
                    if (shouldStep) {
                        triggerSequencerStep()
                    }
                }

                leadStereo[0] = 0f; leadStereo[1] = 0f
                bgStereo[0] = 0f; bgStereo[1] = 0f
                loopStereo[0] = 0f; loopStereo[1] = 0f

                synchronized(voiceLock) {
                    for (v in melodicVoices) {
                        if (v.active) {
                            SoundSynthesizer.renderMelodicStereo(
                                v,
                                fx.vibratoDepth,
                                fx.brightness,
                                if (v.isBackground) bgStereo else leadStereo,
                            )
                        }
                    }
                    for (p in percussionVoices) {
                        if (p.active) {
                            val targetBus = when (p.busType) {
                                2 -> loopStereo
                                1 -> bgStereo
                                else -> leadStereo
                            }
                            SoundSynthesizer.renderPercussionStereo(p, targetBus)
                        }
                    }
                }

                // Ambient Tanpura Drone (P1) or Flute Pad (P3)
                val pad = activeAmbientPad
                if (pad != null && MixerChannel.PAD !in mix.mutedChannels) {
                    val padGain = mix.padVolume * 0.17f
                    val dt = (2.0 * Math.PI / sampleRate).toFloat()
                    when (pad) {
                        AmbientPadLoop.P1 -> {
                            val root = midiToFreq(48 + currentChord.rootSemitone + currentTranspose)
                            val fifth = midiToFreq(55 + currentChord.rootSemitone + currentTranspose)
                            val oct = midiToFreq(60 + currentChord.rootSemitone + currentTranspose)
                            tanpuraPhase1 += root * dt
                            tanpuraPhase2 += fifth * dt
                            tanpuraPhase3 += oct * dt
                            if (tanpuraPhase1 > 6.283185f) tanpuraPhase1 -= 6.283185f
                            if (tanpuraPhase2 > 6.283185f) tanpuraPhase2 -= 6.283185f
                            if (tanpuraPhase3 > 6.283185f) tanpuraPhase3 -= 6.283185f
                            val lfo = 0.62f + 0.38f * sin(stepIndex * 0.55f + tanpuraPhase1 * 0.002f)
                            val dL = (sin(tanpuraPhase1) * 0.58f + sin(tanpuraPhase2) * 0.38f + sin(tanpuraPhase3) * 0.25f) * padGain * lfo
                            val dR = (sin(tanpuraPhase1) * 0.52f + sin(tanpuraPhase2) * 0.32f + sin(tanpuraPhase3) * 0.35f) * padGain * lfo
                            bgStereo[0] += dL
                            bgStereo[1] += dR
                        }
                        AmbientPadLoop.P3 -> {
                            val root = midiToFreq(60 + currentChord.rootSemitone + currentTranspose)
                            val third = midiToFreq(60 + currentChord.rootSemitone + currentChord.type.intervals[1] + currentTranspose)
                            tanpuraPhase1 += root * dt
                            tanpuraPhase2 += third * dt
                            if (tanpuraPhase1 > 6.283185f) tanpuraPhase1 -= 6.283185f
                            if (tanpuraPhase2 > 6.283185f) tanpuraPhase2 -= 6.283185f
                            val d = (sin(tanpuraPhase1) * 0.52f + sin(tanpuraPhase2) * 0.42f) * padGain * 0.85f
                            bgStereo[0] += d * 0.94f
                            bgStereo[1] += d * 1.06f
                        }
                        else -> Unit
                    }
                }

                // Metronome click
                var metro = 0f
                if (metroClickAge < 2200) {
                    metro = SoundSynthesizer.renderMetronomeClick(metroAccent, metroClickAge)
                    metroClickAge++
                }

                val dryL = leadStereo[0] * mix.leadVolume * 0.78f +
                    bgStereo[0] * mix.styleVolume * 0.55f +
                    loopStereo[0] * mix.liveLoopVolume * 0.78f +
                    metro
                val dryR = leadStereo[1] * mix.leadVolume * 0.78f +
                    bgStereo[1] * mix.styleVolume * 0.55f +
                    loopStereo[1] * mix.liveLoopVolume * 0.78f +
                    metro

                // Damped cross-coupled warm Stereo Reverb (prevents harsh metallic buildup)
                revLpL += (revBufL[revPosL] - revLpL) * 0.34f
                revLpR += (revBufR[revPosR] - revLpR) * 0.34f
                revLpC += (revBufC[revPosC] - revLpC) * 0.30f
                val rl = revLpL
                val rr = revLpR
                val rc = revLpC
                revBufL[revPosL] = (dryL * 0.55f + rr * 0.24f + rc * 0.12f).coerceIn(-1.2f, 1.2f)
                revBufR[revPosR] = (dryR * 0.55f + rl * 0.24f + rc * 0.12f).coerceIn(-1.2f, 1.2f)
                revBufC[revPosC] = ((dryL + dryR) * 0.28f + rc * 0.22f).coerceIn(-1.2f, 1.2f)
                revPosL = (revPosL + 1) % revBufL.size
                revPosR = (revPosR + 1) % revBufR.size
                revPosC = (revPosC + 1) % revBufC.size

                // Ping-pong stereo Echo/Delay (cleanly damped)
                val readIdx = (delayWritePos - delaySamples + delayBufSize) % delayBufSize
                val dOutL = delayBufL[readIdx]
                val dOutR = delayBufR[readIdx]
                delayBufL[delayWritePos] = (dryL * 0.72f + dOutR * 0.30f).coerceIn(-1.2f, 1.2f)
                delayBufR[delayWritePos] = (dryR * 0.72f + dOutL * 0.30f).coerceIn(-1.2f, 1.2f)
                delayWritePos = (delayWritePos + 1) % delayBufSize

                // Clean linear mix + transparent soft-knee limiter (zero buzzing on adjacent chords!)
                val mixL = (dryL + (rl + rc * 0.35f) * revMix * 0.78f + dOutL * delayMix * 0.75f) * master
                val mixR = (dryR + (rr + rc * 0.35f) * revMix * 0.78f + dOutR * delayMix * 0.75f) * master
                val outL = softLimitClean(mixL)
                val outR = softLimitClean(mixR)

                pcmChunk[i * 2] = (outL * 32767f).toInt().toShort()
                pcmChunk[i * 2 + 1] = (outR * 32767f).toInt().toShort()
            }

            if (isRecording) {
                var bi = 0
                for (sample in pcmChunk) {
                    val v = sample.toInt()
                    recByteTemp[bi++] = (v and 0xFF).toByte()
                    recByteTemp[bi++] = ((v shr 8) and 0xFF).toByte()
                }
                synchronized(recLock) {
                    if (recBuffer.size() < sampleRate * 4 * 180) { // max 3 minutes stereo
                        recBuffer.write(recByteTemp, 0, recByteTemp.size)
                    }
                }
            }

            try {
                track.write(pcmChunk, 0, pcmChunk.size)
            } catch (_: Exception) {
                break
            }
        }
    }

    private fun triggerSequencerStep() {
        val style = currentStyle
        val mix = mixerState

        val stepInBar = stepIndex % style.stepsPerBar
        val pad = activeAmbientPad
        if (pad == AmbientPadLoop.P2 && MixerChannel.PAD !in mix.mutedChannels) {
            if (padStepCounter % 2 == 0) {
                playPercussionInternal(PadSound.STICK_GHUNGROO, 0.50f, mix.padVolume * 0.68f, true)
            }
        } else if (pad == AmbientPadLoop.P4 && MixerChannel.PAD !in mix.mutedChannels) {
            if (padStepCounter % 2 == 0) {
                playPercussionInternal(PadSound.STICK_SHAKER, 0.54f, mix.padVolume * 0.68f, true)
            }
        }
        padStepCounter++

        // Play dedicated continuous Live Rhythm Loop Bar (authentic loud Dhol, Stick-Pad Dhol, Drum Set, Tabla, Baul)
        if (liveLoopOn) {
            val loop = selectedLiveLoop
            val loopStepInBar = liveLoopStep % loop.stepsPerBar
            val (pads, vel) = ArrangerPatterns.getLiveLoopHits(loop, loopStepInBar, liveLoopBar)
            if (pads.isNotEmpty() && MixerChannel.DRUM !in mix.mutedChannels) {
                for (p in pads) {
                    playPercussionInternal(p, vel, 1.0f, isBg = false, busType = 2)
                }
            }
            if (loopStepInBar % 4 == 0) {
                onLiveLoopBeat?.invoke(loopStepInBar / 4)
            }
            if (loopStepInBar == loop.stepsPerBar - 1) {
                liveLoopBar++
            }
            liveLoopStep++
        }

        var returnedFromFill = false
        if (isPlayingStyle) {
            if (metronomeEnabled && stepInBar % 4 == 0) {
                metroAccent = stepInBar == 0
                metroClickAge = 0
            }

            val ev = ArrangerPatterns.getStepEvent(style, currentSection, stepInBar, barCount)

            if (MixerChannel.DRUM !in mix.mutedChannels && ev.pads.isNotEmpty()) {
                for (p in ev.pads) {
                    playPercussionInternal(p, ev.velocity, mix.drumVolume * 0.88f, true)
                }
            }

            if (MixerChannel.BASS !in mix.mutedChannels && ev.bassInterval != null) {
                val bassMidi = 36 + currentChord.rootSemitone + ev.bassInterval + currentTranspose
                playAutoMelodic(bassMidi, InstrumentType.BASS_GUITAR, 0.76f, mix.bassVolume * 0.78f, 0.44f)
            }

            if (MixerChannel.ACC1 !in mix.mutedChannels && ev.chordHit) {
                val accInstrument = if (style.isFolk) InstrumentType.DOTARA else InstrumentType.CASIO
                for (interval in currentChord.type.intervals) {
                    val m = 48 + currentChord.rootSemitone + interval + currentTranspose
                    playAutoMelodic(m, accInstrument, 0.44f, mix.acc1Volume * 0.48f, 0.30f)
                }
            }

            if (MixerChannel.ACC2 !in mix.mutedChannels && ev.fluteAccent) {
                val m = 72 + currentChord.rootSemitone + (if (barCount % 4 == 0) 7 else 0) + currentTranspose
                playAutoMelodic(m, InstrumentType.FLUTE, 0.52f, mix.acc2Volume * 0.55f, 0.58f)
            }

            if (stepInBar == style.stepsPerBar - 1) {
                barCount++
                if (currentSection.isFill) {
                    currentSection = StyleSection.VAR1
                    returnedFromFill = true
                } else if (currentSection == StyleSection.END) {
                    isPlayingStyle = false
                    returnedFromFill = true
                } else if (currentSection == StyleSection.INTRO) {
                    currentSection = StyleSection.VAR1
                    returnedFromFill = true
                }
            }

            stepIndex++
            onBeatStep?.invoke(stepInBar, returnedFromFill)
        } else if (metronomeEnabled) {
            if (stepIndex % 4 == 0) {
                metroAccent = (stepIndex % 16) == 0
                metroClickAge = 0
            }
            stepIndex++
        }
    }

    fun noteOn(midiNote: Int, instrument: InstrumentType, velocity: Float = 0.90f, layerInstrument: InstrumentType? = null) {
        val shifted = (midiNote + currentTranspose).coerceIn(24, 108)
        triggerVoice(shifted, instrument, velocity, isBg = false, gain = 1f)
        if (layerInstrument != null && layerInstrument != instrument && layerInstrument.surfaceMode == com.example.model.InstrumentMode.KEYBOARD) {
            triggerVoice(shifted, layerInstrument, velocity * 0.65f, isBg = false, gain = 0.72f)
        }
    }

    fun noteOff(midiNote: Int) {
        if (sustainEnabled) return
        val shifted = (midiNote + currentTranspose).coerceIn(24, 108)
        synchronized(voiceLock) {
            for (v in melodicVoices) {
                if (v.active && !v.isBackground && v.midiNote == shifted && !v.released) {
                    v.released = true
                }
            }
        }
    }

    fun releaseAllSustained() {
        synchronized(voiceLock) {
            for (v in melodicVoices) {
                if (v.active && !v.isBackground) {
                    v.released = true
                }
            }
        }
    }

    private fun triggerVoice(midi: Int, instrument: InstrumentType, velocity: Float, isBg: Boolean, gain: Float) {
        synchronized(voiceLock) {
            var target = melodicVoices.firstOrNull { !it.active }
            if (target == null) {
                // Prefer stealing a releasing voice first so active held chords never click
                target = melodicVoices.filter { it.released }.maxByOrNull { it.releaseSamples }
                    ?: melodicVoices.maxByOrNull { it.ageSamples }
            }
            if (target != null) {
                resetVoice(target, midi, instrument, velocity, isBg, gain, sampleRate * 7)
            }
        }
    }

    /** Completely transparent below 0.72, smoothly compresses peaks above to prevent hard clipping! */
    private fun softLimitClean(x: Float): Float {
        val ax = if (x < 0f) -x else x
        if (ax <= 0.72f) return x
        val excess = ax - 0.72f
        val compressed = 0.72f + 0.26f * tanh((excess / 0.26f).toDouble()).toFloat()
        return if (x < 0f) -compressed else compressed
    }

    private fun playAutoMelodic(midi: Int, instrument: InstrumentType, velocity: Float, gain: Float, durSec: Float) {
        synchronized(voiceLock) {
            var target = melodicVoices.firstOrNull { !it.active }
            if (target == null) {
                target = melodicVoices.filter { it.isBackground }.maxByOrNull { it.ageSamples } ?: return
            }
            resetVoice(target, midi, instrument, velocity, isBg = true, gain = gain, maxDur = (durSec * sampleRate).toInt())
        }
    }

    private fun resetVoice(
        target: SoundSynthesizer.MelodicVoice,
        midi: Int,
        instrument: InstrumentType,
        velocity: Float,
        isBg: Boolean,
        gain: Float,
        maxDur: Int,
    ) {
        target.midiNote = midi
        target.baseFreq = midiToFreq(midi)
        target.instrument = instrument
        target.toneVariant = toneVariant
        target.velocity = velocity
        target.phase = 0f
        target.phase2 = 0f
        target.phase3 = 0f
        target.phase4 = 0f
        target.ageSamples = 0
        target.released = false
        target.releaseSamples = 0
        target.envLevel = 0f
        target.vibratoPhase = 0f
        target.isBackground = isBg
        target.gain = gain
        target.lp1 = 0f
        target.lp2 = 0f
        target.hp1 = 0f
        target.bpLow = 0f
        target.bpBand = 0f
        target.bpLow2 = 0f
        target.bpBand2 = 0f
        target.prevNoise = 0f
        target.ksInitialized = false
        target.seed = (seedCounter++ * 7919) + midi * 31
        target.maxDurationSamples = maxDur
        target.active = true
    }

    fun playPercussion(pad: PadSound, velocity: Float = 0.96f) {
        playPercussionInternal(pad, velocity, 1.0f, false, busType = 0)
    }

    private fun playPercussionInternal(
        pad: PadSound,
        velocity: Float,
        gain: Float,
        isBg: Boolean,
        busType: Int = if (isBg) 1 else 0,
    ) {
        synchronized(voiceLock) {
            var target = percussionVoices.firstOrNull { !it.active }
            if (target == null) {
                target = percussionVoices.maxByOrNull { it.ageSamples }
            }
            if (target != null) {
                target.pad = pad
                target.ageSamples = 0
                target.totalSamples = SoundSynthesizer.getPercussionDurationSamples(pad)
                target.phase = 0f
                target.phase2 = 0f
                target.phase3 = 0f
                target.phase4 = 0f
                target.velocity = velocity
                target.gain = gain
                target.isBackground = isBg
                target.busType = busType
                target.lp = 0f
                target.hp = 0f
                target.seed = (seedCounter++ * 4219) + pad.ordinal * 97
                target.active = true
            }
        }
    }

    fun resetArrangerClock() {
        if (!running) start()
        synchronized(seqLock) {
            stepIndex = 0
            barCount = 0
            samplesUntilNextStep = 0
        }
    }

    fun resetLiveLoopClock() {
        if (!running) start()
        synchronized(seqLock) {
            liveLoopStep = 0
            liveLoopBar = 0
            samplesUntilNextStep = 0
        }
    }

    /** Immediately halts the Row 2 Live Rhythm Loop and cuts lingering loop percussion voices. */
    fun stopLiveLoopImmediate() {
        liveLoopOn = false
        synchronized(voiceLock) {
            for (p in percussionVoices) {
                if (p.active && p.busType == 2) {
                    p.active = false
                }
            }
        }
    }

    /** Immediately halts the Row 3 Arranger Style, ambient pad, and background voices. */
    fun stopArrangerImmediate() {
        isPlayingStyle = false
        activeAmbientPad = null
        synchronized(voiceLock) {
            for (p in percussionVoices) {
                if (p.active && p.busType == 1) {
                    p.active = false
                }
            }
            for (v in melodicVoices) {
                if (v.active) {
                    if (v.isBackground) {
                        v.active = false
                    } else {
                        v.released = true
                    }
                }
            }
        }
    }

    fun startRecording() {
        synchronized(recLock) {
            recBuffer = ByteArrayOutputStream()
            recStartMs = System.currentTimeMillis()
            isRecording = true
        }
    }

    fun stopRecording(namePrefix: String): RecordingEntry? {
        val pcmBytes: ByteArray
        val durationSec: Int
        synchronized(recLock) {
            if (!isRecording) return null
            isRecording = false
            pcmBytes = recBuffer.toByteArray()
            recBuffer.reset()
            durationSec = ((System.currentTimeMillis() - recStartMs) / 1000L).toInt().coerceAtLeast(1)
        }
        if (pcmBytes.isEmpty()) return null

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val ts = System.currentTimeMillis()
        val safeName = namePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "BandFeel_${safeName}_$ts.wav")
        writeWavFile(file, pcmBytes, sampleRate, 2, 16)
        return RecordingEntry(
            id = ts.toString(),
            name = "$namePrefix • ${durationSec}s",
            filePath = file.absolutePath,
            durationSec = durationSec,
            timestampMs = ts,
        )
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmData)
        }
    }
}
