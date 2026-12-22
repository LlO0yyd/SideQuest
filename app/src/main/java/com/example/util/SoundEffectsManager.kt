package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEvent {
    XP_EARNED,
    XP_DEDUCTED,
    LEVEL_UP,
    LEVEL_DOWN,
    ACHIEVEMENT_UNLOCKED,
    REWARD_UNLOCKED
}

/**
 * Lightweight procedural RPG chime synthesizer.
 * Reserved strictly for meaningful progression events per PRD Section 13.
 */
object SoundEffectsManager {
    private const val SAMPLE_RATE = 44100

    suspend fun play(event: SoundEvent, enabled: Boolean, volume: Float) {
        if (!enabled || volume <= 0.01f) return
        val clampedVol = volume.coerceIn(0f, 1f)
        val notes: List<Pair<Double, Int>> = when (event) {
            SoundEvent.XP_EARNED -> listOf(523.25 to 90, 659.25 to 120) // C5 -> E5
            SoundEvent.XP_DEDUCTED -> listOf(293.66 to 110, 220.0 to 160) // D4 -> A3
            SoundEvent.LEVEL_UP -> listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.5 to 260)
            SoundEvent.LEVEL_DOWN -> listOf(329.63 to 120, 261.63 to 120, 196.0 to 240)
            SoundEvent.ACHIEVEMENT_UNLOCKED -> listOf(587.33 to 100, 739.99 to 100, 880.0 to 120, 1174.66 to 300)
            SoundEvent.REWARD_UNLOCKED -> listOf(440.0 to 80, 659.25 to 100, 880.0 to 220)
        }
        withContext(Dispatchers.Default) {
            try {
                val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durationMs) in notes) {
                    val count = (SAMPLE_RATE * durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-4.0 * i.toDouble() / count.toDouble())
                        val fundamental = sin(2.0 * PI * freq * t)
                        val overtone = 0.25 * sin(4.0 * PI * freq * t)
                        val sample = (fundamental + overtone) * env * clampedVol * 0.55
                        buffer[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
                            Short.MIN_VALUE.toInt(),
                            Short.MAX_VALUE.toInt()
                        ).toShort()
                    }
                    offset += count
                }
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
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                val totalMs = notes.sumOf { it.second }.toLong() + 120L
                kotlinx.coroutines.delay(totalMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Keep silent gracefully on devices without audio output
            }
        }
    }
}
