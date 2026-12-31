package com.alexandersv010.asvtools.feature.audio.spectrum

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.max

/**
 * Captura PCM 16 bits mono a 44,1 kHz para el analizador de espectro.
 *
 * [readSamples] bloquea hasta llenar la ventana pedida y devuelve una copia.
 * La pantalla y el ViewModel son responsables de llamar a [stop] al pausar o
 * salir; nunca queda captura en segundo plano.
 */
class SpectrumRecorder {

    private var audioRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (audioRecord != null) return true
        val minBuffer = runCatching {
            AudioRecord.getMinBufferSize(
                SpectrumMath.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) return false
        val bufferSize = max(minBuffer, MAX_WINDOW_SAMPLES * 2 * 4)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SpectrumMath.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        }.getOrNull() ?: return false
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return false
        }
        val started = runCatching {
            record.startRecording()
            record.recordingState == AudioRecord.RECORDSTATE_RECORDING
        }.getOrDefault(false)
        if (!started) {
            record.release()
            return false
        }
        audioRecord = record
        return true
    }

    /** Llena una ventana completa de [count] muestras o devuelve null si falla. */
    fun readSamples(count: Int): ShortArray? {
        val record = audioRecord ?: return null
        if (count <= 0 || count > MAX_WINDOW_SAMPLES) return null
        val output = ShortArray(count)
        var offset = 0
        while (offset < count) {
            val read = runCatching { record.read(output, offset, count - offset) }
                .getOrDefault(0)
            if (read <= 0) return null
            offset += read
        }
        return output
    }

    fun stop() {
        val record = audioRecord ?: return
        audioRecord = null
        runCatching { record.stop() }
        record.release()
    }

    private companion object {
        const val MAX_WINDOW_SAMPLES = 2048
    }
}
