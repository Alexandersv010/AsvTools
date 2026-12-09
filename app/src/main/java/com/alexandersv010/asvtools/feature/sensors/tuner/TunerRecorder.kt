package com.alexandersv010.asvtools.feature.sensors.tuner

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.max

/**
 * Captura del afinador con [AudioRecord].
 *
 * PCM 16 bits, mono y 44,1 kHz. Cada lectura devuelve una ventana corta para
 * detectar el tono. La pantalla llama a [stop] al pausar o salir: el micrófono
 * nunca queda abierto en segundo plano.
 */
class TunerRecorder {

    private var audioRecord: AudioRecord? = null
    private val buffer = ShortArray(TunerMath.WINDOW_SAMPLES)

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (audioRecord != null) return true

        val minBuffer = runCatching {
            AudioRecord.getMinBufferSize(
                TunerMath.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) return false

        val bufferSize = max(minBuffer, TunerMath.WINDOW_SAMPLES * 2 * 4)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                TunerMath.SAMPLE_RATE,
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

    /** Siguiente ventana de muestras, o null si la lectura falla. */
    fun readWindow(): ShortArray? {
        val record = audioRecord ?: return null
        val read = runCatching { record.read(buffer, 0, buffer.size) }.getOrDefault(0)
        if (read <= 0) return null
        return if (read == buffer.size) buffer.copyOf() else buffer.copyOf(read)
    }

    fun stop() {
        val record = audioRecord ?: return
        audioRecord = null
        runCatching { record.stop() }
        record.release()
    }
}
