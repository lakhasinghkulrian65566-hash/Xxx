package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEffectsManager {

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    private val slicePcm: ShortArray by lazy { generateSliceSound(1.0) }
    private val sliceHighPcm: ShortArray by lazy { generateSliceSound(1.25) }
    private val swooshPcm: ShortArray by lazy { generateSwooshSound() }
    private val explosionPcm: ShortArray by lazy { generateExplosionSound() }
    private val missPcm: ShortArray by lazy { generateMissSound() }

    fun playSwipe() {
        if (!enabled) return
        playPcmAsync(swooshPcm, 0.35f)
    }

    fun playFruitSlice(highPitch: Boolean = false) {
        if (!enabled) return
        playPcmAsync(if (highPitch) sliceHighPcm else slicePcm, 0.85f)
    }

    fun playCombo(comboSize: Int) {
        if (!enabled) return
        val baseFreq = when {
            comboSize >= 5 -> 784.0
            comboSize == 4 -> 659.25
            else -> 587.33
        }
        val pcm = generateChimeSound(baseFreq)
        playPcmAsync(pcm, 0.75f)
    }

    fun playBombExplosion() {
        if (!enabled) return
        playPcmAsync(explosionPcm, 0.95f)
    }

    fun playMiss() {
        if (!enabled) return
        playPcmAsync(missPcm, 0.55f)
    }

    fun playGameStart() {
        if (!enabled) return
        playPcmAsync(generateChimeSound(523.25), 0.65f)
    }

    fun playGameOver() {
        if (!enabled) return
        playPcmAsync(generateChimeSound(261.63), 0.70f)
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun playPcmAsync(samples: ShortArray, volume: Float) {
        if (executor.isShutdown) return
        executor.execute {
            runCatching {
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
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(volume)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 30L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun generateSliceSound(pitchMult: Double): ShortArray {
        val durationSec = 0.14
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 28.0)
            val freq = (950.0 - t * 3200.0).coerceAtLeast(220.0) * pitchMult
            val tone = sin(2.0 * PI * freq * t) * 0.55
            val crunch = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 40.0) * 0.45
            val sample = ((tone + crunch) * env * 28000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun generateSwooshSound(): ShortArray {
        val durationSec = 0.11
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(11)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * (t / durationSec)) * exp(-t * 8.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            val hp = noise - prev * 0.7
            prev = noise
            val sample = (hp * env * 14000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun generateChimeSound(freq: Double): ShortArray {
        val durationSec = 0.30
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 10.0)
            val wave = sin(2.0 * PI * freq * t) * 0.65 +
                sin(2.0 * PI * (freq * 1.5) * t) * 0.25 +
                cos(2.0 * PI * (freq * 2.0) * t) * 0.10
            val sample = (wave * env * 24000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun generateExplosionSound(): ShortArray {
        val durationSec = 0.55
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 5.2)
            val sub = sin(2.0 * PI * (110.0 - t * 90.0).coerceAtLeast(35.0) * t) * 0.65
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.78 + noise * 0.22
            val crackle = if (t < 0.12) noise * 0.35 else 0.0
            val sample = ((sub + lp * 0.8 + crackle) * env * 30000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun generateMissSound(): ShortArray {
        val durationSec = 0.18
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 16.0)
            val freq = 150.0 - t * 320.0
            val wave = sin(2.0 * PI * freq.coerceAtLeast(65.0) * t)
            val sample = (wave * env * 22000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }
}
