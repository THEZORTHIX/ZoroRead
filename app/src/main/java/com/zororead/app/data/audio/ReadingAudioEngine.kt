package com.zororead.app.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientTrack(val id: String, val label: String, val subtitle: String) {
    PIANO("piano", "Midnight Piano", "Soft electric piano chords"),
    LOFI("lofi", "Cozy Lo-Fi", "Mellow jazz chords & plucks"),
    HARP("harp", "Celestial Harp", "Gentle drifting pentatonic notes"),
    STRINGS("strings", "Warm Strings", "Slow breathing ambient pad"),
    BOWL("bowl", "Singing Bowl", "Deep meditative bell tones"),
    MUSIC_BOX("box", "Music Box", "Delicate twinkling lullaby"),
    DRONE("drone", "Sleep Drone", "Ultra-warm calm fifths"),
    RAIN_PIANO("rain_piano", "Window Rain", "Muted rain + soft piano")
}

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val activeAmbient: AmbientTrack? = null,
    val localTrackName: String? = null,
    val volume: Float = 0.70f,
    val sleepSecondsLeft: Int? = null
) {
    val hasActiveTrack: Boolean
        get() = activeAmbient != null || localTrackName != null
}

/**
 * Polyphonic musical ambient soundscape synthesizer + local MP3/audio player.
 * Uses clean 32kHz PCM synthesis (no harsh TV-static noise) for lush, warm reading music.
 */
class ReadingAudioEngine {
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    @Volatile private var keepRunning = false
    @Volatile private var ambientPaused = false
    @Volatile private var duckFactor = 1.0f
    @Volatile private var sleepTimerGen = 0
    private var synthThread: Thread? = null
    private var sleepThread: Thread? = null
    private var mediaPlayer: MediaPlayer? = null

    fun playAmbient(track: AmbientTrack) {
        if (_state.value.activeAmbient == track) {
            if (_state.value.isPlaying) {
                togglePauseResume()
            } else {
                togglePauseResume()
            }
            return
        }
        stop()
        keepRunning = true
        ambientPaused = false
        _state.value = _state.value.copy(
            isPlaying = true,
            isPaused = false,
            activeAmbient = track,
            localTrackName = null
        )

        synthThread = thread(isDaemon = true, name = "zororead-music") {
            val sr = 32_000
            val bufSamples = 2_048
            val minBytes = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val trackOut = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBytes, bufSamples * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            trackOut.play()
            val pcm = ShortArray(bufSamples)
            var t = 0.0
            var rainLp1 = 0.0
            var rainLp2 = 0.0
            var rainLp3 = 0.0
            val rng = Random(1337)

            // Warm chord progressions (Hz)
            val pianoChords = arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
                doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)  // G7
            )
            val stringChords = arrayOf(
                doubleArrayOf(146.83, 220.00, 293.66, 369.99), // Dmaj
                doubleArrayOf(123.47, 185.00, 246.94, 293.66), // Bm
                doubleArrayOf(196.00, 246.94, 293.66, 369.99), // Gmaj7
                doubleArrayOf(110.00, 164.81, 220.00, 277.18)  // A
            )
            val lofiBass = doubleArrayOf(130.81, 110.00, 87.31, 98.00)
            val lofiMelody = doubleArrayOf(523.25, 493.88, 392.00, 440.00, 329.63, 392.00, 440.00, 523.25)
            val harpNotes = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25)
            val boxNotes = doubleArrayOf(698.46, 880.00, 1046.50, 783.99, 659.25, 880.00, 523.25, 698.46)
            val bowlNotes = doubleArrayOf(174.61, 261.63, 220.00, 329.63)

            // Pre-computed gentle deterministic melodic order
            val harpOrder = intArrayOf(0, 2, 3, 5, 4, 2, 6, 3, 1, 4, 5, 7)

            while (keepRunning) {
                if (ambientPaused) {
                    try { Thread.sleep(60) } catch (_: InterruptedException) { break }
                    continue
                }
                val vol = _state.value.volume * duckFactor
                for (i in 0 until bufSamples) {
                    val s = when (track) {
                        AmbientTrack.PIANO -> {
                            val chordDur = 4.0
                            val chordIdx = ((t / chordDur).toInt()) % pianoChords.size
                            val localT = t % chordDur
                            val env = softAttackDecay(localT, 0.08, 0.65)
                            val ch = pianoChords[chordIdx]
                            var sum = 0.0
                            for (n in ch) {
                                sum += rhodesNote(n, t) * 0.23
                            }
                            sum * env
                        }

                        AmbientTrack.LOFI -> {
                            val chordDur = 3.2
                            val chordIdx = ((t / chordDur).toInt()) % pianoChords.size
                            val localT = t % chordDur
                            val chordEnv = softAttackDecay(localT, 0.05, 0.55)
                            val ch = pianoChords[chordIdx]
                            var sum = sin(2.0 * PI * lofiBass[chordIdx] * t) * 0.24 * softAttackDecay(localT, 0.04, 0.7)
                            for (n in ch) {
                                sum += rhodesNote(n * 0.5, t) * 0.14 * chordEnv
                            }
                            // Gentle melody pluck every 0.8s
                            val pluckDur = 0.8
                            val pIdx = ((t / pluckDur).toInt()) % lofiMelody.size
                            val pLocal = t % pluckDur
                            sum += rhodesNote(lofiMelody[pIdx], t) * 0.14 * softAttackDecay(pLocal, 0.015, 3.2)
                            sum * 0.9
                        }

                        AmbientTrack.HARP -> {
                            val step = 0.85
                            val idx1 = ((t / step).toInt()) % harpOrder.size
                            val lt1 = t % step
                            val idx2 = (((t + step * 0.5) / step).toInt() + 5) % harpOrder.size
                            val lt2 = (t + step * 0.5) % step
                            val n1 = harpNotes[harpOrder[idx1]]
                            val n2 = harpNotes[harpOrder[idx2]] * 0.5
                            val v1 = (sin(2.0 * PI * n1 * t) + 0.22 * sin(4.0 * PI * n1 * t)) * softAttackDecay(lt1, 0.02, 1.8) * 0.28
                            val v2 = sin(2.0 * PI * n2 * t) * softAttackDecay(lt2, 0.04, 1.2) * 0.22
                            val pad = sin(2.0 * PI * 130.81 * t) * 0.12 * (0.65 + 0.35 * sin(2.0 * PI * 0.08 * t))
                            v1 + v2 + pad
                        }

                        AmbientTrack.STRINGS -> {
                            val chordDur = 6.0
                            val chordIdx = ((t / chordDur).toInt()) % stringChords.size
                            val localT = t % chordDur
                            // Smooth breathing swell across each chord
                            val env = sin(PI * (localT / chordDur)).coerceAtLeast(0.0)
                            val slowEnv = env * env * 0.75 + 0.25
                            val ch = stringChords[chordIdx]
                            var sum = 0.0
                            for (n in ch) {
                                // Subtle warm detuned chorus for lush string feel
                                sum += (sin(2.0 * PI * n * t) + 0.45 * sin(2.0 * PI * (n * 1.003) * t) + 0.2 * sin(4.0 * PI * n * t)) * 0.11
                            }
                            sum * slowEnv
                        }

                        AmbientTrack.BOWL -> {
                            val strikeDur = 6.5
                            val idx = ((t / strikeDur).toInt()) % bowlNotes.size
                            val lt = t % strikeDur
                            val f = bowlNotes[idx]
                            val env = softAttackDecay(lt, 0.12, 0.42)
                            val bowl =
                                sin(2.0 * PI * f * t) * 0.36 +
                                sin(2.0 * PI * (f * 2.004) * t) * 0.14 +
                                sin(2.0 * PI * (f * 3.01) * t) * 0.05
                            val sub = sin(2.0 * PI * (f * 0.5) * t) * 0.14
                            (bowl + sub) * env
                        }

                        AmbientTrack.MUSIC_BOX -> {
                            val step = 0.95
                            val idx = ((t / step).toInt()) % boxNotes.size
                            val lt = t % step
                            val f = boxNotes[idx]
                            val env = softAttackDecay(lt, 0.008, 2.3)
                            val chime =
                                sin(2.0 * PI * f * t) * 0.22 +
                                sin(2.0 * PI * (f * 2.0) * t) * 0.09 +
                                sin(2.0 * PI * (f * 3.0) * t) * 0.03
                            val warmBass = sin(2.0 * PI * 174.61 * t) * 0.10 * (0.6 + 0.4 * sin(2.0 * PI * 0.12 * t))
                            chime * env + warmBass
                        }

                        AmbientTrack.DRONE -> {
                            val breath = 0.65 + 0.35 * sin(2.0 * PI * 0.06 * t)
                            val d =
                                sin(2.0 * PI * 110.00 * t) * 0.28 + // A2
                                sin(2.0 * PI * 164.81 * t) * 0.20 + // E3
                                sin(2.0 * PI * 220.00 * t) * 0.14 + // A3
                                sin(2.0 * PI * 277.18 * t) * 0.07   // C#4 warm major shimmer
                            d * breath * 0.72
                        }

                        AmbientTrack.RAIN_PIANO -> {
                            // 3-stage deeply smoothed low-pass noise -> cozy muted window rain, NO harsh static!
                            val white = rng.nextDouble(-1.0, 1.0)
                            rainLp1 = rainLp1 * 0.96 + white * 0.04
                            rainLp2 = rainLp2 * 0.94 + rainLp1 * 0.06
                            rainLp3 = rainLp3 * 0.90 + rainLp2 * 0.10
                            val softRain = rainLp3 * 0.55

                            // Very soft distant piano chord underneath
                            val chordDur = 5.0
                            val chordIdx = ((t / chordDur).toInt()) % pianoChords.size
                            val lt = t % chordDur
                            val env = softAttackDecay(lt, 0.18, 0.48)
                            var pSum = 0.0
                            for (n in pianoChords[chordIdx]) {
                                pSum += sin(2.0 * PI * n * t) * 0.14
                            }
                            softRain + pSum * env
                        }
                    }

                    // Gentle soft-clip limiting so audio never crackles or distorts
                    val limited = (s * vol).coerceIn(-0.92, 0.92)
                    pcm[i] = (limited * Short.MAX_VALUE).toInt().toShort()
                    t += 1.0 / sr
                }
                runCatching { trackOut.write(pcm, 0, bufSamples) }
            }
            runCatching {
                trackOut.stop()
                trackOut.release()
            }
        }
    }

    private fun rhodesNote(freq: Double, t: Double): Double =
        sin(2.0 * PI * freq * t) * 0.75 +
            sin(2.0 * PI * freq * 2.0 * t) * 0.18 +
            sin(2.0 * PI * freq * 3.0 * t) * 0.05

    private fun softAttackDecay(localT: Double, attack: Double, decayRate: Double): Double {
        return if (localT < attack) {
            (localT / attack).coerceIn(0.0, 1.0)
        } else {
            exp(-(localT - attack) * decayRate)
        }
    }

    fun playLocalMp3(context: Context, uri: Uri, displayName: String) {
        stop()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                val v = _state.value.volume * duckFactor
                setVolume(v, v)
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(
                isPlaying = true,
                isPaused = false,
                activeAmbient = null,
                localTrackName = displayName
            )
        }
    }

    fun togglePauseResume() {
        val st = _state.value
        val mp = mediaPlayer
        if (mp != null && st.localTrackName != null) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    _state.value = st.copy(isPlaying = false, isPaused = true)
                } else {
                    mp.start()
                    _state.value = st.copy(isPlaying = true, isPaused = false)
                }
            }
            return
        }
        if (st.activeAmbient != null) {
            ambientPaused = !ambientPaused
            _state.value = st.copy(isPlaying = !ambientPaused, isPaused = ambientPaused)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped)
        val eff = clamped * duckFactor
        runCatching { mediaPlayer?.setVolume(eff, eff) }
    }

    fun setDucked(ducked: Boolean) {
        duckFactor = if (ducked) 0.22f else 1.0f
        val eff = _state.value.volume * duckFactor
        runCatching { mediaPlayer?.setVolume(eff, eff) }
    }

    fun setSleepTimer(minutes: Int?) {
        val gen = ++sleepTimerGen
        runCatching { sleepThread?.interrupt() }
        sleepThread = null
        if (minutes == null || minutes <= 0) {
            _state.value = _state.value.copy(sleepSecondsLeft = null)
            return
        }
        val totalSec = minutes * 60
        _state.value = _state.value.copy(sleepSecondsLeft = totalSec)
        sleepThread = thread(isDaemon = true, name = "zororead-sleep") {
            var remaining = totalSec
            while (remaining > 0 && sleepTimerGen == gen) {
                try {
                    Thread.sleep(1_000L)
                } catch (_: InterruptedException) {
                    return@thread
                }
                if (sleepTimerGen != gen) return@thread
                if (_state.value.isPlaying) {
                    remaining -= 1
                    _state.value = _state.value.copy(sleepSecondsLeft = remaining)
                }
            }
            if (sleepTimerGen == gen && remaining <= 0) {
                stop()
            }
        }
    }

    fun stop() {
        sleepTimerGen++
        runCatching { sleepThread?.interrupt() }
        sleepThread = null
        keepRunning = false
        ambientPaused = false
        val oldThread = synthThread
        synthThread = null
        runCatching { oldThread?.interrupt() }
        val mp = mediaPlayer
        mediaPlayer = null
        runCatching {
            if (mp?.isPlaying == true) mp.stop()
            mp?.release()
        }
        _state.value = _state.value.copy(
            isPlaying = false,
            isPaused = false,
            activeAmbient = null,
            localTrackName = null,
            sleepSecondsLeft = null
        )
    }
}
