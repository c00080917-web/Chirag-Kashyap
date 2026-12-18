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

class SantosSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    var isEnabled: Boolean = true

    fun playGunshot(isHeavy: Boolean = false, isShotgun: Boolean = false) {
        if (!isEnabled) return
        val durationMs = if (isShotgun) 180 else if (isHeavy) 120 else 85
        playSynthesized(durationMs) { t, _ ->
            val decay = exp(-t * (if (isShotgun) 18.0 else 28.0))
            val noise = (Random.nextDouble() * 2.0 - 1.0)
            val punch = sin(2.0 * PI * (if (isHeavy) 110.0 else 170.0) * t * exp(-t * 10.0))
            ((noise * 0.65 + punch * 0.55) * decay * 0.45).toFloat()
        }
    }

    fun playExplosion() {
        if (!isEnabled) return
        playSynthesized(420) { t, _ ->
            val decay = exp(-t * 6.5)
            val rumble = sin(2.0 * PI * 52.0 * t)
            val crackle = (Random.nextDouble() * 2.0 - 1.0)
            ((rumble * 0.6 + crackle * 0.5) * decay * 0.6).toFloat()
        }
    }

    fun playCashPickup() {
        if (!isEnabled) return
        playSynthesized(160) { t, _ ->
            val freq = if (t < 0.07) 880.0 else 1318.5
            val decay = exp(-t * 14.0)
            (sin(2.0 * PI * freq * t) * decay * 0.32).toFloat()
        }
    }

    fun playHorn() {
        if (!isEnabled) return
        playSynthesized(220) { t, _ ->
            val env = if (t < 0.02) t / 0.02 else 1.0
            val tone = sin(2.0 * PI * 370.0 * t) * 0.5 + sin(2.0 * PI * 466.0 * t) * 0.5
            (tone * env * 0.25).toFloat()
        }
    }

    fun playSirenChirp() {
        if (!isEnabled) return
        playSynthesized(260) { t, dur ->
            val p = t / dur
            val freq = 680.0 + 420.0 * sin(PI * p)
            (sin(2.0 * PI * freq * t) * 0.22).toFloat()
        }
    }

    fun playWastedStinger() {
        if (!isEnabled) return
        playSynthesized(520) { t, _ ->
            val freq = 220.0 - 110.0 * t
            val decay = exp(-t * 3.5)
            (sin(2.0 * PI * freq * t) * decay * 0.4).toFloat()
        }
    }

    fun playMissionComplete() {
        if (!isEnabled) return
        playSynthesized(420) { t, _ ->
            val freq = when {
                t < 0.12 -> 523.25
                t < 0.24 -> 659.25
                else -> 783.99
            }
            val decay = exp(-t * 4.5)
            (sin(2.0 * PI * freq * t) * decay * 0.35).toFloat()
        }
    }

    private fun playSynthesized(durationMs: Int, generator: (t: Double, durSec: Double) -> Float) {
        scope.launch {
            try {
                val sampleRate = 22050
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val durSec = durationMs / 1000.0
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val sample = generator(t, durSec).coerceIn(-1f, 1f)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 60L)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore audio hardware unavailability on headless/test devices
            }
        }
    }
}
