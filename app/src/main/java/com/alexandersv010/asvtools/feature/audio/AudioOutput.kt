package com.alexandersv010.asvtools.feature.audio


import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.alexandersv010.asvtools.feature.audio.tonegen.TONE_SAMPLE_RATE
import kotlin.math.max

/**
 * Salida de audio en streaming con [AudioTrack].
 *
 * PCM 16 bits, mono y 48 kHz, atributos de música. [write] bloquea hasta que
 * el bloque entra en el búfer; el hilo lo controla el ViewModel y [release]
 * libera la pista siempre, también cuando la reproducción se cancela.
 */
class AudioOutput {

    private var track: AudioTrack? = null

    fun open(): Boolean {
        val minBuffer = runCatching {
            AudioTrack.getMinBufferSize(
                TONE_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) return false

        val bufferSize = max(minBuffer, BLOCK_FRAMES * 2 * 4)
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(TONE_SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val newTrack = runCatching {
            AudioTrack(
                attributes,
                format,
                bufferSize,
                AudioTrack.MODE_STREAM,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            )
        }.getOrNull() ?: return false

        if (newTrack.state != AudioTrack.STATE_INITIALIZED) {
            newTrack.release()
            return false
        }

        val started = runCatching {
            newTrack.play()
            newTrack.playState == AudioTrack.PLAYSTATE_PLAYING
        }.getOrDefault(false)

        if (!started) {
            newTrack.release()
            return false
        }

        track = newTrack
        return true
    }

    /** Escribe las primeras [length] muestras; false si la pista ya no acepta audio. */
    fun write(block: ShortArray, length: Int = block.size): Boolean {
        val audioTrack = track ?: return false
        val total = length.coerceIn(0, block.size)
        var offset = 0
        while (offset < total) {
            val written = runCatching {
                audioTrack.write(block, offset, total - offset)
            }.getOrDefault(0)
            if (written <= 0) return false
            offset += written
        }
        return true
    }

    fun release() {
        val audioTrack = track ?: return
        track = null
        runCatching { audioTrack.stop() }
        audioTrack.release()
    }

    companion object {
        /** 20 ms por bloque: suficiente para escribir sin cortes y sin latencia alta. */
        const val BLOCK_FRAMES = TONE_SAMPLE_RATE / 50
    }
}
