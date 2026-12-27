package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline synthesized mechanical typewriter audio engine using AudioTrack PCM buffers.
 * Zero external audio files, zero permissions, instant tactile feedback.
 */
class TypewriterSoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val keyBuffers: List<ShortArray> by lazy {
        List(4) { idx -> synthesizeKeyClack(pitchShift = 0.92f + idx * 0.055f) }
    }
    private val spaceBuffer: ShortArray by lazy { synthesizeSpaceThump() }
    private val backspaceBuffer: ShortArray by lazy { synthesizeBackspaceClick() }
    private val bellBuffer: ShortArray by lazy { synthesizeCarriageReturnBell() }

    private fun synthesizeKeyClack(pitchShift: Float): ShortArray {
        val durationSec = 0.048
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val rng = Random((pitchShift * 1000).toInt())
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Sharp metallic transient click
            val clickEnv = exp(-t * 280.0)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * clickEnv * 0.62
            // Warm wooden body thud
            val bodyEnv = exp(-t * 95.0)
            val body = sin(2.0 * PI * (185.0 * pitchShift) * t) * bodyEnv * 0.34
            // Subtle high keycap strike ring
            val ringEnv = exp(-t * 160.0)
            val ring = sin(2.0 * PI * (2450.0 * pitchShift) * t) * ringEnv * 0.14
            val v = (noise + body + ring).coerceIn(-1.0, 1.0)
            samples[i] = (v * 26000.0).toInt().toShort()
        }
        return samples
    }

    private fun synthesizeSpaceThump(): ShortArray {
        val durationSec = 0.068
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 68.0)
            val thump = sin(2.0 * PI * 115.0 * t) * env * 0.56
            val rattle = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 180.0) * 0.35
            val v = (thump + rattle).coerceIn(-1.0, 1.0)
            samples[i] = (v * 27000.0).toInt().toShort()
        }
        return samples
    }

    private fun synthesizeBackspaceClick(): ShortArray {
        val durationSec = 0.036
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val rng = Random(99)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 210.0)
            val tick = sin(2.0 * PI * 680.0 * t) * env * 0.32
            val scratch = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 320.0) * 0.42
            val v = (tick + scratch).coerceIn(-1.0, 1.0)
            samples[i] = (v * 22000.0).toInt().toShort()
        }
        return samples
    }

    private fun synthesizeCarriageReturnBell(): ShortArray {
        val durationSec = 0.42
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val rng = Random(77)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Mechanical slide click at start
            val slide = if (t < 0.045) {
                (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 90.0) * 0.25
            } else 0.0
            // Crisp vintage desk bell harmonic ring
            val bellEnv = exp(-t * 6.8)
            val bellFundamental = sin(2.0 * PI * 2180.0 * t) * 0.32
            val bellHarmonic = sin(2.0 * PI * 4368.0 * t) * 0.14 * exp(-t * 10.5)
            val bellShimmer = sin(2.0 * PI * 6540.0 * t) * 0.05 * exp(-t * 15.0)
            val v = (slide + (bellFundamental + bellHarmonic + bellShimmer) * bellEnv)
                .coerceIn(-1.0, 1.0)
            samples[i] = (v * 25000.0).toInt().toShort()
        }
        return samples
    }

    fun playKey() {
        val buffer = keyBuffers[Random.nextInt(keyBuffers.size)]
        playPcm(buffer)
    }

    fun playSpace() = playPcm(spaceBuffer)

    fun playBackspace() = playPcm(backspaceBuffer)

    fun playReturnBell() = playPcm(bellBuffer)

    private fun playPcm(buffer: ShortArray) {
        scope.launch {
            runCatching {
                val byteSize = buffer.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                val durationMs = (buffer.size * 1000L / sampleRate) + 30L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }
}
