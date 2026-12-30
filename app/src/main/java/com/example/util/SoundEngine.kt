package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class SoundEffect {
    TAP,
    EXPENSE,
    DEPOSIT,
    TRANSFER,
    GOAL,
    SETTLE,
    ERROR,
}

/**
 * Pure offline synthesized sound engine matching TakaTrack's tactile feedback cues
 * without bundling any external audio files.
 */
object SoundEngine {
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    private data class ToneSpec(
        val freqStart: Double,
        val freqEnd: Double = freqStart,
        val startOffsetSec: Double,
        val durationSec: Double,
        val gainPeak: Double,
        val triangle: Boolean = false,
    )

    fun play(effect: SoundEffect) {
        if (!enabled) return
        val specs = when (effect) {
            SoundEffect.TAP -> listOf(
                ToneSpec(560.0, 460.0, 0.0, 0.055, 0.16, triangle = true),
            )
            SoundEffect.EXPENSE -> listOf(
                ToneSpec(390.0, 220.0, 0.0, 0.09, 0.22, triangle = true),
                ToneSpec(210.0, 145.0, 0.06, 0.14, 0.18),
            )
            SoundEffect.DEPOSIT -> listOf(
                ToneSpec(440.0, 520.0, 0.0, 0.11, 0.20),
                ToneSpec(659.25, 698.46, 0.075, 0.18, 0.22),
            )
            SoundEffect.TRANSFER -> listOf(
                ToneSpec(380.0, 540.0, 0.0, 0.11, 0.19),
                ToneSpec(520.0, 430.0, 0.09, 0.13, 0.19, triangle = true),
            )
            SoundEffect.GOAL -> listOf(
                ToneSpec(523.25, 523.25, 0.0, 0.24, 0.18),
                ToneSpec(659.25, 659.25, 0.08, 0.26, 0.18),
                ToneSpec(783.99, 783.99, 0.16, 0.30, 0.20),
                ToneSpec(1046.5, 1046.5, 0.24, 0.36, 0.16),
            )
            SoundEffect.SETTLE -> listOf(
                ToneSpec(587.33, 587.33, 0.0, 0.12, 0.19),
                ToneSpec(880.0, 880.0, 0.08, 0.22, 0.20),
            )
            SoundEffect.ERROR -> listOf(
                ToneSpec(220.0, 180.0, 0.0, 0.12, 0.22, triangle = true),
                ToneSpec(180.0, 140.0, 0.09, 0.14, 0.20, triangle = true),
            )
        }
        scope.launch {
            playSpecs(specs)
        }
    }

    private fun playSpecs(specs: List<ToneSpec>) {
        try {
            val totalSec = specs.maxOf { it.startOffsetSec + it.durationSec } + 0.02
            val totalSamples = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val mix = DoubleArray(totalSamples)

            for (spec in specs) {
                val startIdx = (spec.startOffsetSec * SAMPLE_RATE).toInt()
                val count = (spec.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
                var phase = 0.0
                for (i in 0 until count) {
                    val idx = startIdx + i
                    if (idx >= totalSamples) break
                    val t = i.toDouble() / count
                    val freq = if (spec.freqStart == spec.freqEnd) {
                        spec.freqStart
                    } else {
                        spec.freqStart * (max(40.0, spec.freqEnd) / spec.freqStart).pow(t)
                    }
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val wave = if (spec.triangle) {
                        val norm = (phase / (2.0 * PI)) % 1.0
                        1.0 - 4.0 * abs(norm - 0.5)
                    } else {
                        sin(phase)
                    }
                    // Smooth attack and exponential-ish decay envelope
                    val attack = min(1.0, (i.toDouble() / (0.01 * SAMPLE_RATE)).coerceAtLeast(0.0))
                    val decay = (1.0 - t).pow(1.6)
                    mix[idx] += wave * spec.gainPeak * attack * decay
                }
            }

            val pcm = ShortArray(totalSamples) { idx ->
                val clamped = mix[idx].coerceIn(-0.98, 0.98)
                (clamped * Short.MAX_VALUE).toInt().toShort()
            }

            val byteSize = pcm.size * 2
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((totalSec * 1000).toLong() + 30L)
            track.release()
        } catch (_: Throwable) {
            // Audio hardware unavailable (e.g., headless preview/test environment)
        }
    }
}
