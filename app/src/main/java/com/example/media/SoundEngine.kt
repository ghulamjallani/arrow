package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes clean, original, commercial-grade puzzle sound effects and an optional
 * relaxing ambient chord pad offline via Android AudioTrack — zero external copyrighted assets.
 */
class SoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22_050

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startMusic() else stopMusic()
        }

    private var musicJob: Job? = null

    fun playTap() {
        if (!sfxEnabled) return
        playToneSequence(listOf(Tone(520.0, 520.0, 0.045, 0.16, Waveform.SINE)))
    }

    fun playArrowEscape() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(330.0, 680.0, 0.13, 0.22, Waveform.SINE),
                Tone(520.0, 920.0, 0.09, 0.12, Waveform.TRIANGLE, delaySec = 0.03)
            )
        )
    }

    fun playBlocked() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(170.0, 110.0, 0.09, 0.26, Waveform.TRIANGLE),
                Tone(135.0, 95.0, 0.11, 0.22, Waveform.TRIANGLE, delaySec = 0.065)
            )
        )
    }

    fun playLifeLost() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(310.0, 220.0, 0.12, 0.24, Waveform.TRIANGLE),
                Tone(215.0, 145.0, 0.18, 0.24, Waveform.SINE, delaySec = 0.09)
            )
        )
    }

    fun playHint() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(587.3, 587.3, 0.12, 0.18, Waveform.SINE),
                Tone(880.0, 880.0, 0.22, 0.18, Waveform.SINE, delaySec = 0.08)
            )
        )
    }

    fun playCoin() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(987.7, 987.7, 0.07, 0.16, Waveform.SINE),
                Tone(1318.5, 1318.5, 0.14, 0.16, Waveform.SINE, delaySec = 0.06)
            )
        )
    }

    fun playLevelComplete() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(523.25, 523.25, 0.14, 0.18, Waveform.SINE, 0.0),
                Tone(659.25, 659.25, 0.14, 0.18, Waveform.SINE, 0.09),
                Tone(783.99, 783.99, 0.16, 0.18, Waveform.SINE, 0.18),
                Tone(1046.50, 1046.50, 0.36, 0.22, Waveform.SINE, 0.28)
            )
        )
    }

    fun playAchievement() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(659.25, 659.25, 0.10, 0.17, Waveform.TRIANGLE, 0.0),
                Tone(783.99, 783.99, 0.10, 0.17, Waveform.TRIANGLE, 0.08),
                Tone(987.77, 987.77, 0.12, 0.17, Waveform.TRIANGLE, 0.16),
                Tone(1318.51, 1318.51, 0.30, 0.20, Waveform.SINE, 0.24)
            )
        )
    }

    fun playGameOver() {
        if (!sfxEnabled) return
        playToneSequence(
            listOf(
                Tone(392.0, 349.2, 0.18, 0.20, Waveform.SINE, 0.0),
                Tone(329.6, 293.7, 0.18, 0.20, Waveform.SINE, 0.16),
                Tone(261.6, 196.0, 0.34, 0.22, Waveform.SINE, 0.32)
            )
        )
    }

    private fun startMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val chords = listOf(
                listOf(220.0, 261.63, 329.63), // Am
                listOf(174.61, 220.0, 261.63), // F
                listOf(261.63, 329.63, 392.0), // C
                listOf(196.0, 246.94, 293.66)  // G
            )
            var idx = 0
            while (isActive && musicEnabled) {
                val chord = chords[idx % chords.size]
                idx++
                playAmbientChord(chord, durationSec = 3.6, volume = 0.045)
                delay(3600L)
            }
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private enum class Waveform { SINE, TRIANGLE }

    private data class Tone(
        val startFreq: Double,
        val endFreq: Double,
        val durationSec: Double,
        val volume: Double,
        val waveform: Waveform,
        val delaySec: Double = 0.0
    )

    private fun playToneSequence(tones: List<Tone>) {
        scope.launch {
            val totalDuration = tones.maxOf { it.delaySec + it.durationSec }
            val numSamples = (totalDuration * sampleRate).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)

            for (tone in tones) {
                val startSample = (tone.delaySec * sampleRate).toInt()
                val toneSamples = (tone.durationSec * sampleRate).toInt().coerceAtLeast(1)
                var phase = 0.0
                for (i in 0 until toneSamples) {
                    val idx = startSample + i
                    if (idx >= numSamples) break
                    val t = i.toDouble() / toneSamples
                    val freq = tone.startFreq + (tone.endFreq - tone.startFreq) * t
                    phase += 2.0 * PI * freq / sampleRate
                    val raw = when (tone.waveform) {
                        Waveform.SINE -> sin(phase)
                        Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                    }
                    val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
                    val decay = exp(-4.2 * t)
                    val sample = raw * tone.volume * attack * decay
                    val mixed = (buffer[idx] / 32767.0) + sample
                    buffer[idx] = (mixed.coerceIn(-0.98, 0.98) * 32767).toInt().toShort()
                }
            }

            playPcm(buffer)
        }
    }

    private fun playAmbientChord(freqs: List<Double>, durationSec: Double, volume: Double) {
        val numSamples = (durationSec * sampleRate).toInt()
        val buffer = ShortArray(numSamples)
        val phases = DoubleArray(freqs.size)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / numSamples
            val env = sin(PI * t).let { it * it }
            var sum = 0.0
            for (fIdx in freqs.indices) {
                phases[fIdx] += 2.0 * PI * freqs[fIdx] / sampleRate
                sum += sin(phases[fIdx])
            }
            val s = (sum / freqs.size) * volume * env
            buffer[i] = (s.coerceIn(-0.95, 0.95) * 32767).toInt().toShort()
        }
        playPcm(buffer)
    }

    private fun playPcm(samples: ShortArray) {
        runCatching {
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteLen = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(minBytes, byteLen))
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val ms = (samples.size * 1000L / sampleRate) + 40L
            Thread.sleep(ms)
            track.stop()
            track.release()
        }
    }

    fun release() {
        stopMusic()
    }
}
