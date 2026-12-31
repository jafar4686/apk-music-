package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight PCM sound synthesizer for the legendary splash screen:
 * crisp mechanical typing clicks and a lush cinematic startup chime.
 * Runs safely without extra permissions or bundled audio files.
 */
object SplashSoundEffects {

    private const val SAMPLE_RATE = 44100

    private fun canPlaySound(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am == null || am.ringerMode == AudioManager.RINGER_MODE_NORMAL
        } catch (_: Exception) {
            false
        }
    }

    suspend fun playTypeTick(context: Context, charIndex: Int) {
        if (!canPlaySound(context)) return
        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val durationMs = 22
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val samples = ShortArray(numSamples)
                val baseFreq = 980.0 + (charIndex % 5) * 65.0
                val rng = Random(charIndex * 31 + 7)

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 210.0)
                    val tone = sin(2.0 * PI * baseFreq * t) * 0.55
                    val click = (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t * 480.0)
                    val value = ((tone + click) * env * 0.34).coerceIn(-1.0, 1.0)
                    samples[i] = (value * Short.MAX_VALUE).toInt().toShort()
                }

                track = createStaticTrack(samples)
                track.play()
                Thread.sleep(durationMs.toLong() + 18L)
            } catch (_: Exception) {
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    suspend fun playEntryChime(context: Context) {
        if (!canPlaySound(context)) return
        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val durationMs = 920
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val samples = ShortArray(numSamples)

                // Lush major-9th arpeggiated glass chord (C5 - E5 - G5 - B5 - D6)
                val notes = listOf(
                    Triple(523.25, 0.00, 0.22),
                    Triple(659.25, 0.07, 0.19),
                    Triple(783.99, 0.14, 0.18),
                    Triple(987.77, 0.21, 0.15),
                    Triple(1174.66, 0.28, 0.13)
                )

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var mix = 0.0

                    // Warm sub-bass whoosh swell
                    val subEnv = (1.0 - exp(-t * 24.0)) * exp(-t * 3.8)
                    mix += sin(2.0 * PI * 130.81 * t) * subEnv * 0.18

                    for ((freq, startSec, amp) in notes) {
                        val dt = t - startSec
                        if (dt >= 0.0) {
                            val attack = (1.0 - exp(-dt * 110.0))
                            val decay = exp(-dt * 4.1)
                            val env = attack * decay
                            val fundamental = sin(2.0 * PI * freq * dt)
                            val shimmer = sin(2.0 * PI * freq * 2.0 * dt) * 0.18 * exp(-dt * 7.5)
                            mix += (fundamental + shimmer) * env * amp
                        }
                    }

                    val clamped = (mix * 0.82).coerceIn(-1.0, 1.0)
                    samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                track = createStaticTrack(samples)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
            } catch (_: Exception) {
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack {
        val byteSize = samples.size * 2
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        return AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
            .apply {
                write(samples, 0, samples.size)
            }
    }
}
