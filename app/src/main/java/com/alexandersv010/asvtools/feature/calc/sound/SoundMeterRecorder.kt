package com.alexandersv010.asvtools.feature.calc.sound

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.max

/**
 * Captura del sonómetro con [AudioRecord].
 *
 * PCM 16 bits, mono y 44,1 kHz. [readBlock] bloquea unos 50 ms y devuelve una
 * copia del bloque para que el cálculo pueda hacerse fuera del hilo de audio.
 * La pantalla es la responsable de llamar a [stop] al pausar o salir.
 */
class SoundMeterRecorder {

    private var audioRecord: AudioRecord? = null
    private val buffer = ShortArray(SOUND_BLOCK_SAMPLES)

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (audioRecord != null) return true

        val minBuffer = runCatching {
            AudioRecord.getMinBufferSize(
                SOUND_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) return false

        val bufferSize = max(minBuffer, SOUND_BLOCK_SAMPLES * 2 * 4)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SOUND_SAMPLE_RATE,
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

    /** Siguiente bloque de muestras, o null si la lectura falla o se paró. */
    fun readBlock(): ShortArray? {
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
