package com.alexandersv010.asvtools.feature.calc.tone

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.max

/**
 * Salida de audio en streaming con [AudioTrack].
 *
 * PCM 16 bits, mono y 48 kHz, atributos de música. [write] bloquea hasta que
 * el bloque entra en el búfer; el hilo lo controla el ViewModel y [release]
 * libera la pista siempre, también cuando la reproducción se cancela.
 */
class ToneEngine {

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

    /** Escribe el bloque completo; false si la pista ya no acepta audio. */
    fun write(block: ShortArray): Boolean {
        val audioTrack = track ?: return false
        var offset = 0
        while (offset < block.size) {
            val written = runCatching {
                audioTrack.write(block, offset, block.size - offset)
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
