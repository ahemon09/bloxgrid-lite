package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

class SoundSynth {

    private enum class Wave { SINE, TRIANGLE, SAWTOOTH }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    fun click() {
        tone(freq = 600.0, durSec = 0.06, wave = Wave.SINE, vol = 0.08)
    }

    fun place() {
        tone(freq = 320.0, durSec = 0.09, wave = Wave.SINE, vol = 0.16)
        tone(freq = 210.0, durSec = 0.08, wave = Wave.SINE, vol = 0.10, delayMs = 20L)
    }

    fun clear(lineCount: Int) {
        listOf(523.0, 659.0, 784.0).forEachIndexed { idx, freq ->
            tone(freq = freq, durSec = 0.12, wave = Wave.TRIANGLE, vol = 0.14, delayMs = idx * 50L)
        }
        if (lineCount >= 2) {
            tone(freq = 1046.0, durSec = 0.16, wave = Wave.TRIANGLE, vol = 0.15, delayMs = 160L)
        }
    }

    fun invalid() {
        tone(freq = 120.0, durSec = 0.10, wave = Wave.SAWTOOTH, vol = 0.06)
    }

    fun over() {
        listOf(392.0, 330.0, 262.0).forEachIndexed { idx, freq ->
            tone(freq = freq, durSec = 0.18, wave = Wave.SINE, vol = 0.13, delayMs = idx * 130L)
        }
    }

    fun win() {
        listOf(523.0, 659.0, 784.0, 1046.0).forEachIndexed { idx, freq ->
            tone(freq = freq, durSec = 0.16, wave = Wave.TRIANGLE, vol = 0.15, delayMs = idx * 100L)
        }
    }

    private fun tone(
        freq: Double,
        durSec: Double,
        wave: Wave,
        vol: Double,
        delayMs: Long = 0L
    ) {
        if (!enabled) return
        scope.launch {
            if (delayMs > 0L) delay(delayMs)
            if (!enabled) return@launch
            playBuffer(freq, durSec, wave, vol)
        }
    }

    private fun playBuffer(freq: Double, durSec: Double, wave: Wave, vol: Double) {
        val sampleRate = 22050
        val count = (sampleRate * (durSec + 0.02)).toInt().coerceAtLeast(128)
        val pcm = ShortArray(count)
        // Exponential ramp from vol down to 0.001 over durSec
        val decayRate = ln(0.001 / vol) / durSec

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = if (t <= durSec) vol * exp(decayRate * t) else 0.0
            val phase = (t * freq) % 1.0
            val sample = when (wave) {
                Wave.SINE -> sin(2.0 * PI * phase)
                Wave.TRIANGLE -> 4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                Wave.SAWTOOTH -> 2.0 * phase - 1.0
            }
            val value = (sample * env * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = value.toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufBytes = maxOf(minBuf, pcm.size * 2)
        val track = try {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufBytes)
                .build()
        } catch (_: Exception) {
            null
        } ?: return

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((durSec + 0.04) * 1000).toLong())
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
