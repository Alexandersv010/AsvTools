package com.alexandersv010.asvtools.feature.health

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pitidos cortos generados en el móvil, sin archivos de audio.
 *
 * Cada pitido se sintetiza en un hilo propio con [AudioTrack] en modo estático
 * y se libera al terminar. Si el audio falla, no pasa nada: el temporizador
 * sigue funcionando.
 */
@Singleton
class HealthSound @Inject constructor() {

    private val executor = Executors.newSingleThreadExecutor()

    /** Pitido corto a [frequencyHz]; [durationMs] entre 40 y 400 ms. */
    fun beep(frequencyHz: Double = 880.0, durationMs: Int = 120) {
        val duration = durationMs.coerceIn(40, 400)
        executor.execute {
            val samples = synthesize(frequencyHz, duration)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
            }.getOrNull() ?: return@execute

            runCatching {
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(duration.toLong() + 60L)
                track.stop()
            }
            track.release()
        }
    }

    /** Dos pitidos seguidos, para el cambio de fase. */
    fun doubleBeep() {
        beep(1046.0, 100)
        beep(1046.0, 100)
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun synthesize(frequencyHz: Double, durationMs: Int): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
        val samples = ShortArray(count)
        for (index in 0 until count) {
            val progress = index.toDouble() / count
            val envelope = when {
                progress < 0.1 -> progress / 0.1
                progress > 0.8 -> (1 - progress) / 0.2
                else -> 1.0
            }
            val value = sin(2 * PI * frequencyHz * index / SAMPLE_RATE) * envelope * 0.5
            samples[index] = (value * Short.MAX_VALUE).toInt().toShort()
        }
        return samples
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
    }
}
