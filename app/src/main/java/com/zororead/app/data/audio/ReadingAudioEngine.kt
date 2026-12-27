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
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientTrack(val id: String, val label: String, val subtitle: String) {
    RAIN("rain", "Soft Rain", "Gentle filtered rainfall"),
    FIREPLACE("fire", "Fireplace", "Warm crackle & ember hum"),
    OCEAN("ocean", "Ocean Waves", "Slow rolling tide"),
    FOREST("forest", "Night Forest", "Calm breeze & shimmer"),
    PAD("pad", "Warm Drone", "Soft major-7th ambient pad"),
    BOWL("bowl", "Singing Bowl", "Meditative harmonic bell"),
    VINYL("vinyl", "Cozy Vinyl", "Soft tape hiss & crackle"),
    WHITE("white", "Focus Mask", "Smooth pink/white focus sound")
}

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val activeAmbient: AmbientTrack? = null,
    val localTrackName: String? = null,
    val volume: Float = 0.65f
)

/**
 * Dual-mode background reading audio engine:
 * 1) 8 procedural ambient soundscapes synthesized live via AudioTrack (0 KB assets, 100% offline).
 * 2) Local MP3 / M4A / WAV / OGG playback via MediaPlayer while reading.
 */
class ReadingAudioEngine {
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    @Volatile private var keepRunning = false
    private var synthThread: Thread? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    fun playAmbient(track: AmbientTrack) {
        if (_state.value.activeAmbient == track && _state.value.isPlaying) {
            stop()
            return
        }
        stop()
        keepRunning = true
        _state.value = _state.value.copy(
            isPlaying = true,
            activeAmbient = track,
            localTrackName = null
        )

        synthThread = thread(isDaemon = true, name = "zororead-ambient") {
            val sampleRate = 22_050
            val bufSamples = 2_048
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBytes, bufSamples * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            audioTrack = trackOut
            trackOut.play()

            val pcm = ShortArray(bufSamples)
            var t = 0.0
            var lp1 = 0.0
            var lp2 = 0.0
            val rng = Random(42)

            while (keepRunning) {
                val vol = _state.value.volume
                for (i in 0 until bufSamples) {
                    val white = rng.nextDouble(-1.0, 1.0)
                    val sample = when (track) {
                        AmbientTrack.RAIN -> {
                            lp1 = lp1 * 0.92 + white * 0.08
                            lp2 = lp2 * 0.72 + white * 0.28
                            val drop = if (rng.nextInt(9000) == 0) rng.nextDouble(-0.35, 0.35) else 0.0
                            (lp1 * 0.9 + lp2 * 0.35 + drop) * 0.55
                        }
                        AmbientTrack.FIREPLACE -> {
                            lp1 = lp1 * 0.97 + white * 0.03
                            val crackle = if (rng.nextInt(3200) == 0) rng.nextDouble(-0.65, 0.65) else 0.0
                            (lp1 * 1.15 + crackle * 0.35) * 0.6
                        }
                        AmbientTrack.OCEAN -> {
                            lp1 = lp1 * 0.96 + white * 0.04
                            val swell = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t))
                            lp1 * swell * 1.3
                        }
                        AmbientTrack.FOREST -> {
                            lp1 = lp1 * 0.95 + white * 0.05
                            val breeze = 0.5 + 0.5 * sin(2.0 * PI * 0.07 * t)
                            val shimmer = sin(2.0 * PI * 528.0 * t) * 0.025 * (0.5 + 0.5 * sin(2.0 * PI * 0.25 * t))
                            lp1 * breeze * 0.9 + shimmer
                        }
                        AmbientTrack.PAD -> {
                            val chord =
                                sin(2.0 * PI * 130.81 * t) * 0.26 + // C3
                                sin(2.0 * PI * 164.81 * t) * 0.18 + // E3
                                sin(2.0 * PI * 196.00 * t) * 0.16 + // G3
                                sin(2.0 * PI * 246.94 * t) * 0.10   // B3
                            val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.09 * t)
                            chord * lfo * 0.55
                        }
                        AmbientTrack.BOWL -> {
                            val env = 0.35 + 0.65 * kotlin.math.exp(-(t % 6.0) * 0.55)
                            val tone =
                                sin(2.0 * PI * 216.0 * t) * 0.35 +
                                sin(2.0 * PI * 432.0 * t) * 0.16 +
                                sin(2.0 * PI * 648.0 * t) * 0.07
                            tone * env * 0.55
                        }
                        AmbientTrack.VINYL -> {
                            lp1 = lp1 * 0.85 + white * 0.15
                            val pop = if (rng.nextInt(4800) == 0) rng.nextDouble(-0.5, 0.5) else 0.0
                            (lp1 * 0.28 + pop * 0.35) * 0.7
                        }
                        AmbientTrack.WHITE -> {
                            lp1 = lp1 * 0.65 + white * 0.35
                            lp1 * 0.35
                        }
                    }
                    val scaled = (sample * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i] = scaled.toShort()
                    t += 1.0 / sampleRate
                }
                runCatching { trackOut.write(pcm, 0, bufSamples) }
            }
            runCatching {
                trackOut.stop()
                trackOut.release()
            }
            audioTrack = null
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
                val v = _state.value.volume
                setVolume(v, v)
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(
                isPlaying = true,
                activeAmbient = null,
                localTrackName = displayName
            )
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped)
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
    }

    fun stop() {
        keepRunning = false
        runCatching { synthThread?.interrupt() }
        synthThread = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.value = _state.value.copy(
            isPlaying = false,
            activeAmbient = null,
            localTrackName = null
        )
    }
}
