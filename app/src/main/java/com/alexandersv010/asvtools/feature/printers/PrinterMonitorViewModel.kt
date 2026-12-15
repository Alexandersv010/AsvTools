package com.alexandersv010.asvtools.feature.printers

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.PrinterKeyResult
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrinterCameraState(
    val hasWebcam: Boolean = false,
    val loading: Boolean = false,
    val isStream: Boolean = false,
    val frame: Bitmap? = null,
    val error: Boolean = false,
)

data class PrinterMonitorUiState(
    val loadingPrinter: Boolean = true,
    val printer: PrinterProfile? = null,
    val missing: Boolean = false,
    val snapshot: PrinterSnapshot? = null,
    val error: PrinterFailure? = null,
    val refreshing: Boolean = false,
    val lastUpdatedAt: Long? = null,
    val autoRefresh: Boolean = true,
    val pollIntervalSeconds: Int = PrinterPreferences.DEFAULT_INTERVAL,
    val commandInFlight: PrinterCommand? = null,
    val commandNotice: PrinterCommand? = null,
    val commandError: Boolean = false,
    val isWatching: Boolean = false,
    val watchError: Boolean = false,
    val camera: PrinterCameraState = PrinterCameraState(),
    val showCancelDialog: Boolean = false,
)

@HiltViewModel
class PrinterMonitorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PrinterRepository,
    private val apiClient: PrinterApiClient,
    private val preferences: PrinterPreferences,
    private val webcamClient: PrinterWebcamClient,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val printerId: Long = savedStateHandle.get<Long>("printerId") ?: -1L

    private val _uiState = MutableStateFlow(PrinterMonitorUiState())
    val uiState = _uiState.asStateFlow()

    private var profile: PrinterProfile? = null
    private var apiKey: String? = null
    private var pollingJob: Job? = null
    private var cameraJob: Job? = null
    private var activeStream: PrinterHttpStream? = null
    private var screenActive = false
    private var fetchInFlight = false

    init {
        viewModelScope.launch {
            preferences.pollIntervalSeconds.collect { seconds ->
                _uiState.update { state -> state.copy(pollIntervalSeconds = seconds) }
            }
        }
        viewModelScope.launch {
            preferences.watchedPrinterId.collect { watched ->
                _uiState.update { state -> state.copy(isWatching = watched == printerId) }
            }
        }
    }

    fun onScreenStarted() {
        screenActive = true
        viewModelScope.launch {
            val loaded = ensureProfile() ?: return@launch
            if (_uiState.value.autoRefresh) {
                startPolling()
            } else if (_uiState.value.snapshot == null && _uiState.value.error == null) {
                refreshOnce()
            }
            if (loaded.hasWebcam) startCamera(loaded)
        }
    }

    fun onScreenStopped() {
        screenActive = false
        stopPolling()
        stopCamera()
    }

    fun setAutoRefresh(enabled: Boolean) {
        _uiState.update { state -> state.copy(autoRefresh = enabled) }
        if (enabled && screenActive) {
            startPolling()
        } else {
            stopPolling()
        }
    }

    fun refreshNow() {
        viewModelScope.launch { refreshOnce() }
    }

    fun clearCommandNotice() {
        _uiState.update { state -> state.copy(commandNotice = null) }
    }

    fun requestCancel() {
        _uiState.update { state -> state.copy(showCancelDialog = true) }
    }

    fun dismissCancel() {
        _uiState.update { state -> state.copy(showCancelDialog = false) }
    }

    fun confirmCancel() {
        _uiState.update { state -> state.copy(showCancelDialog = false) }
        sendCommand(PrinterCommand.CANCEL)
    }

    fun pause() = sendCommand(PrinterCommand.PAUSE)

    fun resume() = sendCommand(PrinterCommand.RESUME)

    fun setWatching(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val loaded = ensureProfile() ?: return@launch
                preferences.setWatchedPrinterId(loaded.id)
                val started = runCatching {
                    ContextCompat.startForegroundService(
                        appContext,
                        PrinterWatchService.startIntent(appContext, loaded.id),
                    )
                }.isSuccess
                if (!started) {
                    preferences.setWatchedPrinterId(null)
                    _uiState.update { state -> state.copy(watchError = true) }
                } else {
                    _uiState.update { state -> state.copy(watchError = false) }
                }
            } else {
                _uiState.update { state -> state.copy(watchError = false) }
                preferences.setWatchedPrinterId(null)
                runCatching {
                    appContext.stopService(Intent(appContext, PrinterWatchService::class.java))
                }
            }
        }
    }

    fun refreshCamera() {
        viewModelScope.launch {
            val loaded = ensureProfile() ?: return@launch
            startCamera(loaded, force = true)
        }
    }

    private suspend fun ensureProfile(): PrinterProfile? {
        profile?.let { return it }
        val loaded = repository.getPrinter(printerId)
        if (loaded == null) {
            _uiState.update { state ->
                state.copy(loadingPrinter = false, missing = true)
            }
            return null
        }
        profile = loaded
        _uiState.update { state ->
            state.copy(
                loadingPrinter = false,
                printer = loaded,
                missing = false,
                camera = state.camera.copy(hasWebcam = loaded.hasWebcam),
            )
        }
        return loaded
    }

    private suspend fun ensureKey(): String? {
        apiKey?.let { return it }
        return when (val result = repository.loadApiKey(printerId)) {
            is PrinterKeyResult.Available -> result.apiKey.also { apiKey = it }
            PrinterKeyResult.Missing -> {
                _uiState.update { state ->
                    state.copy(error = PrinterFailure.KEY_MISSING, refreshing = false)
                }
                null
            }

            PrinterKeyResult.Unreadable -> {
                _uiState.update { state ->
                    state.copy(error = PrinterFailure.KEY_UNREADABLE, refreshing = false)
                }
                null
            }
        }
    }

    private fun startPolling() {
        if (!screenActive || !_uiState.value.autoRefresh) return
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val interval = preferences.pollIntervalSeconds.first()
                refreshOnce()
                delay(interval * 1000L)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private suspend fun refreshOnce() {
        if (fetchInFlight) return
        ensureProfile() ?: return
        fetchInFlight = true
        _uiState.update { state -> state.copy(refreshing = true) }
        try {
            val key = ensureKey() ?: return
            val currentProfile = profile ?: return
            val snapshot = apiClient.fetchSnapshot(currentProfile, key)
            _uiState.update { state ->
                state.copy(
                    snapshot = snapshot,
                    error = null,
                    refreshing = false,
                    lastUpdatedAt = System.currentTimeMillis(),
                )
            }
        } catch (e: CancellationException) {
            _uiState.update { state -> state.copy(refreshing = false) }
            throw e
        } catch (e: PrinterApiException) {
            _uiState.update { state ->
                state.copy(error = e.failure, refreshing = false)
            }
        } catch (_: Exception) {
            _uiState.update { state ->
                state.copy(error = PrinterFailure.UNREACHABLE, refreshing = false)
            }
        } finally {
            fetchInFlight = false
        }
    }

    private fun sendCommand(command: PrinterCommand) {
        if (_uiState.value.commandInFlight != null) return
        viewModelScope.launch {
            val currentProfile = ensureProfile() ?: return@launch
            _uiState.update { state ->
                state.copy(commandInFlight = command, commandError = false, commandNotice = null)
            }
            val key = ensureKey()
            if (key == null) {
                _uiState.update { state -> state.copy(commandInFlight = null, commandError = true) }
                return@launch
            }
            try {
                apiClient.sendCommand(currentProfile, key, command)
                _uiState.update { state ->
                    state.copy(commandInFlight = null, commandNotice = command)
                }
            } catch (e: CancellationException) {
                _uiState.update { state -> state.copy(commandInFlight = null) }
                throw e
            } catch (e: PrinterApiException) {
                _uiState.update { state ->
                    state.copy(
                        commandInFlight = null,
                        commandError = true,
                        error = if (e.failure == PrinterFailure.UNAUTHORIZED) e.failure else state.error,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(commandInFlight = null, commandError = true)
                }
            }
            refreshOnce()
        }
    }

    private fun startCamera(profile: PrinterProfile, force: Boolean = false) {
        if (!profile.hasWebcam) {
            _uiState.update { state ->
                state.copy(camera = PrinterCameraState(hasWebcam = false))
            }
            return
        }
        if (!force && cameraJob?.isActive == true) return
        cameraJob?.cancel()
        closeActiveStream()
        cameraJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    camera = state.camera.copy(
                        hasWebcam = true,
                        loading = true,
                        error = false,
                    ),
                )
            }
            try {
                val stream = webcamClient.openStream(profile.webcamUrl)
                activeStream = stream
                try {
                    if (stream.status !in 200..299) {
                        throw PrinterApiException(PrinterFailure.UNREACHABLE)
                    }
                    val multipart = PrinterWebcamUrls.isMultipartStream(stream.contentType) ||
                        (stream.contentType == null && PrinterWebcamUrls.looksLikeStream(profile.webcamUrl))
                    if (multipart) {
                        _uiState.update { state ->
                            state.copy(
                                camera = state.camera.copy(
                                    loading = false,
                                    isStream = true,
                                    error = false,
                                ),
                            )
                        }
                        while (isActive) {
                            val frameBytes = withContext(Dispatchers.IO) {
                                MjpegFrameReader.readFrame(stream.input)
                            } ?: break
                            val bitmap = withContext(Dispatchers.IO) {
                                BitmapFactory.decodeByteArray(frameBytes, 0, frameBytes.size)
                            } ?: continue
                            _uiState.update { state ->
                                state.copy(
                                    camera = state.camera.copy(
                                        frame = bitmap,
                                        loading = false,
                                        isStream = true,
                                        error = false,
                                    ),
                                )
                            }
                        }
                    } else {
                        val bytes = withContext(Dispatchers.IO) {
                            readSnapshotBytes(stream.input, PrinterHttpClient.MAX_SNAPSHOT_BYTES)
                        }
                        val bitmap = withContext(Dispatchers.IO) {
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } ?: throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
                        _uiState.update { state ->
                            state.copy(
                                camera = state.camera.copy(
                                    frame = bitmap,
                                    loading = false,
                                    isStream = false,
                                    error = false,
                                ),
                            )
                        }
                    }
                } finally {
                    if (activeStream === stream) activeStream = null
                    stream.close()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(camera = state.camera.copy(loading = false, error = true))
                }
            }
        }
    }

    private fun stopCamera() {
        cameraJob?.cancel()
        cameraJob = null
        closeActiveStream()
        _uiState.update { state ->
            state.copy(camera = state.camera.copy(loading = false))
        }
    }

    private fun closeActiveStream() {
        val stream = activeStream ?: return
        activeStream = null
        stream.close()
    }

    private fun readSnapshotBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    override fun onCleared() {
        screenActive = false
        stopPolling()
        stopCamera()
        super.onCleared()
    }
}
