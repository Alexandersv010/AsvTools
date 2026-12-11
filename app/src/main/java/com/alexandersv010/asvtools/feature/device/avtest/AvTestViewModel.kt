package com.alexandersv010.asvtools.feature.device.avtest

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado del test de altavoz y micrófono. */
data class AvTestUiState(
    val channel: SpeakerChannel = SpeakerChannel.STEREO,
    val speakerPlaying: Boolean = false,
    val speakerError: String? = null,
    val recording: Boolean = false,
    val recordProgress: Float = 0f,
    val levelDb: Float = MIN_LEVEL_DB,
    val peakDb: Float = MIN_LEVEL_DB,
    val levels: List<Float> = emptyList(),
    val hasRecording: Boolean = false,
    val playingRecording: Boolean = false,
    val permissionDenied: Boolean = false,
)

/**
 * Prueba de altavoz y micrófono.
 *
 * El altavoz reproduce un barrido estéreo con [AudioTrack] y pan duro; el
 * micrófono graba en la caché con [AudioRecord] y mide el nivel en dBFS. No se
 * guarda nada fuera de `cacheDir` y todo se libera al salir.
 */
@HiltViewModel
class AvTestViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(AvTestUiState())
    val uiState: StateFlow<AvTestUiState> = mutableUiState.asStateFlow()

    private var track: AudioTrack? = null
    private var speakerJob: Job? = null
    private var recorder: AudioRecord? = null
    private var recordJob: Job? = null
    private var player: MediaPlayer? = null

    private val recordingFile: File
        get() = File(context.cacheDir, "mic_test.wav")

    fun setChannel(channel: SpeakerChannel) {
        mutableUiState.update { state -> state.copy(channel = channel) }
        if (mutableUiState.value.speakerPlaying) {
            stopSpeaker()
            startSpeaker()
        }
    }

    fun toggleSpeaker() {
        if (mutableUiState.value.speakerPlaying) stopSpeaker() else startSpeaker()
    }

    fun startSpeaker() {
        if (speakerJob?.isActive == true) return
        val minBuffer = runCatching {
            AudioTrack.getMinBufferSize(
                AV_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) {
            mutableUiState.update { state ->
                state.copy(speakerError = "Este móvil no puede abrir la salida estéreo.")
            }
            return
        }

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(AV_SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()

        val newTrack = runCatching {
            AudioTrack(
                attributes,
                format,
                maxOf(minBuffer, BLOCK_FRAMES * 4),
                AudioTrack.MODE_STREAM,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            )
        }.getOrNull()

        if (newTrack == null || newTrack.state != AudioTrack.STATE_INITIALIZED) {
            newTrack?.release()
            mutableUiState.update { state ->
                state.copy(speakerError = "No se pudo iniciar el altavoz.")
            }
            return
        }

        if (!runCatching { newTrack.play() }.isSuccess) {
            newTrack.release()
            mutableUiState.update { state ->
                state.copy(speakerError = "No se pudo iniciar el altavoz.")
            }
            return
        }

        track = newTrack
        mutableUiState.update { state ->
            state.copy(speakerPlaying = true, speakerError = null)
        }

        speakerJob = viewModelScope.launch(Dispatchers.IO) {
            val buffer = ShortArray(BLOCK_FRAMES * 2)
            val channel = mutableUiState.value.channel
            val gains = channelGain(channel)
            var phase = 0.0
            var sampleIndex = 0L
            while (isActive) {
                var frame = 0
                while (frame < BLOCK_FRAMES) {
                    val progress = (
                        (sampleIndex / AV_SAMPLE_RATE.toDouble()) % SWEEP_DURATION_SECONDS
                        ) / SWEEP_DURATION_SECONDS
                    val frequency = sweepFrequency(progress.toFloat())
                    phase += 2.0 * PI * frequency / AV_SAMPLE_RATE
                    val value = sin(phase) * AMPLITUDE
                    buffer[frame * 2] = toPcm16(value * gains.first)
                    buffer[frame * 2 + 1] = toPcm16(value * gains.second)
                    frame++
                    sampleIndex++
                }
                val audioTrack = track ?: break
                val written = runCatching {
                    audioTrack.write(buffer, 0, buffer.size)
                }.getOrDefault(0)
                if (written <= 0) break
            }
        }
    }

    fun stopSpeaker() {
        speakerJob?.cancel()
        speakerJob = null
        track?.let { audioTrack ->
            runCatching { audioTrack.pause() }
            runCatching { audioTrack.flush() }
            runCatching { audioTrack.release() }
        }
        track = null
        mutableUiState.update { state -> state.copy(speakerPlaying = false) }
    }

    fun startRecording() {
        if (recordJob?.isActive == true) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            mutableUiState.update { state -> state.copy(permissionDenied = true) }
            return
        }

        val minBuffer = runCatching {
            AudioRecord.getMinBufferSize(
                RECORD_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) {
            mutableUiState.update { state ->
                state.copy(permissionDenied = false, speakerError = "No se pudo abrir el micrófono.")
            }
            return
        }

        val newRecorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                RECORD_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, RECORD_BLOCK * 4),
            )
        }.getOrNull()

        if (newRecorder == null || newRecorder.state != AudioRecord.STATE_INITIALIZED) {
            newRecorder?.release()
            mutableUiState.update { state ->
                state.copy(permissionDenied = false, speakerError = "No se pudo abrir el micrófono.")
            }
            return
        }

        recorder = newRecorder
        mutableUiState.update { state ->
            state.copy(
                recording = true,
                permissionDenied = false,
                levelDb = MIN_LEVEL_DB,
                peakDb = MIN_LEVEL_DB,
                levels = emptyList(),
                recordProgress = 0f,
            )
        }

        recordJob = viewModelScope.launch(Dispatchers.IO) {
            val pcm = ByteArrayOutputStream()
            val block = ShortArray(RECORD_BLOCK)
            val levels = ArrayDeque<Float>()
            var totalFrames = 0L
            val maxFrames = RECORD_SAMPLE_RATE * MAX_RECORD_SECONDS
            var peak = MIN_LEVEL_DB

            runCatching { newRecorder.startRecording() }
            try {
                while (isActive && totalFrames < maxFrames) {
                    val read = newRecorder.read(block, 0, block.size)
                    if (read <= 0) break
                    for (index in 0 until read) {
                        val value = block[index].toInt()
                        pcm.write(value and 0xFF)
                        pcm.write((value shr 8) and 0xFF)
                    }
                    val level = levelDbFs(block, read)
                    peak = maxOf(peak, level)
                    levels.addLast(level)
                    while (levels.size > MAX_LEVEL_POINTS) levels.removeFirst()
                    totalFrames += read

                    val levelsCopy = levels.toList()
                    val progress = (totalFrames.toFloat() / maxFrames).coerceIn(0f, 1f)
                    mutableUiState.update { state ->
                        state.copy(
                            levelDb = level,
                            peakDb = peak,
                            levels = levelsCopy,
                            recordProgress = progress,
                        )
                    }
                }
            } finally {
                runCatching { newRecorder.stop() }
                runCatching { newRecorder.release() }
                recorder = null
                val bytes = pcm.toByteArray()
                // NonCancellable: al parar a mano la corrutina ya está cancelada
                // y aun así hay que cerrar el WAV.
                val saved = withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                    writeWav(bytes)
                }
                mutableUiState.update { state ->
                    state.copy(
                        recording = false,
                        recordProgress = if (saved) 1f else state.recordProgress,
                        hasRecording = saved,
                    )
                }
            }
        }
    }

    fun stopRecording() {
        recordJob?.cancel()
        recordJob = null
        runCatching { recorder?.stop() }
        recorder?.let { audioRecord -> runCatching { audioRecord.release() } }
        recorder = null
        mutableUiState.update { state ->
            state.copy(recording = false, hasRecording = recordingFile.isFile)
        }
    }

    fun toggleRecordingPlayback() {
        if (mutableUiState.value.playingRecording) {
            stopRecordingPlayback()
            return
        }
        if (!recordingFile.isFile) return
        val newPlayer = runCatching { MediaPlayer() }.getOrNull() ?: return
        runCatching {
            newPlayer.setDataSource(recordingFile.absolutePath)
            newPlayer.setOnCompletionListener {
                stopRecordingPlayback()
            }
            newPlayer.prepare()
            newPlayer.start()
        }.onFailure {
            newPlayer.release()
            return
        }
        player = newPlayer
        mutableUiState.update { state -> state.copy(playingRecording = true) }
    }

    fun stopRecordingPlayback() {
        player?.let { mediaPlayer ->
            runCatching { mediaPlayer.stop() }
            mediaPlayer.release()
        }
        player = null
        mutableUiState.update { state -> state.copy(playingRecording = false) }
    }

    fun onPermissionDenied() {
        mutableUiState.update { state -> state.copy(permissionDenied = true) }
    }

    /** Al salir de la pantalla se corta todo. */
    fun onScreenHidden() {
        stopSpeaker()
        stopRecording()
        stopRecordingPlayback()
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private fun writeWav(pcm: ByteArray): Boolean = runCatching {
        val file = recordingFile
        val header = wavHeader(pcm.size)
        file.outputStream().use { output ->
            output.write(header)
            output.write(pcm)
        }
        file.isFile && file.length() > header.size
    }.getOrDefault(false)

    private fun wavHeader(dataSize: Int): ByteArray {
        val totalSize = dataSize + 36
        val header = ByteArray(44)
        fun putAscii(offset: Int, text: String) {
            text.toByteArray(Charsets.US_ASCII).copyInto(header, offset)
        }
        fun putInt(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = (value shr 8 and 0xFF).toByte()
            header[offset + 2] = (value shr 16 and 0xFF).toByte()
            header[offset + 3] = (value shr 24 and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = (value shr 8 and 0xFF).toByte()
        }
        putAscii(0, "RIFF")
        putInt(4, totalSize)
        putAscii(8, "WAVE")
        putAscii(12, "fmt ")
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, RECORD_SAMPLE_RATE)
        putInt(28, RECORD_SAMPLE_RATE * 2)
        putShort(32, 2)
        putShort(34, 16)
        putAscii(36, "data")
        putInt(40, dataSize)
        return header
    }

    private companion object {
        const val BLOCK_FRAMES = AV_SAMPLE_RATE / 50
        const val AMPLITUDE = 0.25
        const val RECORD_SAMPLE_RATE = 44_100
        const val RECORD_BLOCK = 2_048
        const val MAX_RECORD_SECONDS = 8
        const val MAX_LEVEL_POINTS = 80
    }
}
