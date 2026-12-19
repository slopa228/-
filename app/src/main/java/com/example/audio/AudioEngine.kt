package com.example.audio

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

class AudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    private val jumpPcm by lazy { synthSweep(260.0, 620.0, 0.16, 0.35) }
    private val catchPcm by lazy { synthChord(listOf(523.25, 659.25, 783.99, 1046.5), 0.32, 0.36) }
    private val coinPcm by lazy { synthTwoTone(880.0, 1318.5, 0.18, 0.30) }
    private val clickPcm by lazy { synthTone(640.0, 0.055, 0.22) }
    private val hidePcm by lazy { synthSweep(420.0, 210.0, 0.14, 0.24) }
    private val tickPcm by lazy { synthTone(760.0, 0.08, 0.25) }
    private val hornPcm by lazy { synthChord(listOf(220.0, 329.63, 440.0), 0.55, 0.34) }
    private val stepPcm by lazy { synthTone(135.0, 0.045, 0.10) }
    private val winPcm by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 0.11, 0.32) }
    private val losePcm by lazy { synthArpeggio(listOf(392.0, 349.23, 311.13, 261.63), 0.14, 0.28) }

    fun playJump() = playPcm(jumpPcm)
    fun playCatch() = playPcm(catchPcm)
    fun playCoin() = playPcm(coinPcm)
    fun playClick() = playPcm(clickPcm)
    fun playHide() = playPcm(hidePcm)
    fun playTick() = playPcm(tickPcm)
    fun playHorn() = playPcm(hornPcm)
    fun playStep() = playPcm(stepPcm)
    fun playWin() = playPcm(winPcm)
    fun playLose() = playPcm(losePcm)

    fun startMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val melody = doubleArrayOf(
                261.63, 329.63, 392.0, 329.63,
                293.66, 349.23, 440.0, 349.23,
                246.94, 329.63, 392.0, 493.88,
                261.63, 392.0, 523.25, 392.0
            )
            var idx = 0
            while (isActive && musicEnabled) {
                val freq = melody[idx % melody.size]
                val bass = if (idx % 4 == 0) freq * 0.5 else 0.0
                val note = synthMarimba(freq, bass, 0.34, 0.075)
                try {
                    playRawBlocking(note)
                } catch (_: Exception) {
                    break
                }
                idx++
                delay(40)
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Exception) {}
        musicTrack = null
    }

    fun updateMusicState(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) startMusic() else stopMusic()
    }

    fun release() {
        stopMusic()
    }

    private fun playPcm(pcm: ShortArray) {
        if (!sfxEnabled) return
        scope.launch {
            try {
                playRawBlocking(pcm)
            } catch (_: Exception) {}
        }
    }

    private fun playRawBlocking(pcm: ShortArray) {
        val bytesLen = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bytesLen)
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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        val durationMs = (pcm.size * 1000L / sampleRate) + 30L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
    }

    private fun synthTone(freq: Double, durationSec: Double, volume: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 14.0)
            (sin(2.0 * PI * freq * t) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSweep(f0: Double, f1: Double, durationSec: Double, volume: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        var phase = 0.0
        return ShortArray(n) { i ->
            val p = i.toDouble() / n
            val freq = f0 + (f1 - f0) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - p) * (if (p < 0.08) p / 0.08 else 1.0)
            (sin(phase) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthTwoTone(f0: Double, f1: Double, durationSec: Double, volume: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val half = n / 2
        return ShortArray(n) { i ->
            val f = if (i < half) f0 else f1
            val localT = (if (i < half) i else i - half).toDouble() / sampleRate
            val env = exp(-localT * 10.0)
            (sin(2.0 * PI * f * localT) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthChord(freqs: List<Double>, durationSec: Double, volume: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 4.5)
            val sum = freqs.sumOf { f -> sin(2.0 * PI * f * t) } / freqs.size
            (sum * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthArpeggio(freqs: List<Double>, noteSec: Double, volume: Double): ShortArray {
        val perNote = (sampleRate * noteSec).toInt()
        val total = perNote * freqs.size
        return ShortArray(total) { i ->
            val noteIdx = (i / perNote).coerceAtMost(freqs.lastIndex)
            val localT = (i % perNote).toDouble() / sampleRate
            val env = exp(-localT * 7.0)
            (sin(2.0 * PI * freqs[noteIdx] * localT) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthMarimba(freq: Double, bass: Double, durationSec: Double, volume: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 7.5) * (if (t < 0.01) t / 0.01 else 1.0)
            val main = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
            val low = if (bass > 0.0) 0.55 * sin(2.0 * PI * bass * t) else 0.0
            ((main * 0.7 + low) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
