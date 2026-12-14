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
import kotlin.math.pow
import kotlin.math.sin

enum class ChessSoundType {
    MOVE, CAPTURE, CHECK, CASTLE, GAME_END, ILLEGAL
}

/**
 * Lightweight zero-asset acoustic chess sound synthesizer using Android AudioTrack,
 * mirroring KnightLab's clean Web Audio board sound effects.
 */
object ChessSoundPlayer {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun play(type: ChessSoundType, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            try {
                val samples = synthesize(type)
                playPcm(samples)
            } catch (_: Exception) {
                // Audio device unavailable (e.g. muted emulator)
            }
        }
    }

    private fun synthesize(type: ChessSoundType): ShortArray = when (type) {
        ChessSoundType.MOVE -> sweepTone(185.0, 75.0, 0.070, 0.35)
        ChessSoundType.CASTLE -> sweepTone(210.0, 78.0, 0.075, 0.35)
        ChessSoundType.CAPTURE -> sweepTone(290.0, 60.0, 0.095, 0.42, harmonics = true)
        ChessSoundType.CHECK -> twoTonePing(520.0, 660.0, 0.18, 0.28)
        ChessSoundType.GAME_END -> chordTriad(doubleArrayOf(392.0, 493.88, 587.33), 0.35, 0.22)
        ChessSoundType.ILLEGAL -> sweepTone(145.0, 92.0, 0.11, 0.28)
    }

    private fun sweepTone(
        startFreq: Double,
        endFreq: Double,
        durationSec: Double,
        volume: Double,
        harmonics: Boolean = false
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq * (endFreq / startFreq).pow(t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 5.2)
            val raw = if (harmonics) {
                sin(phase) * 0.7 + sin(phase * 2.0) * 0.3
            } else {
                sin(phase)
            }
            buf[i] = (raw * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun twoTonePing(f1: Double, f2: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        val split = (SAMPLE_RATE * 0.06).toInt()
        var phase = 0.0
        for (i in 0 until count) {
            val freq = if (i < split) f1 else f2
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-(i.toDouble() / count) * 3.8)
            buf[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun chordTriad(freqs: DoubleArray, durationSec: Double, volume: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buf = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for ((idx, f) in freqs.withIndex()) {
                val start = idx * 0.065
                if (t >= start) {
                    val localT = t - start
                    sum += sin(2.0 * PI * f * localT) * exp(-localT * 6.0)
                }
            }
            buf[i] = (sum * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun playPcm(samples: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val byteLen = maxOf(minBuf, samples.size * 2)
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteLen)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 40L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
    }
}
