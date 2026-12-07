package com.alexandersv010.asvtools.feature.bluetooth.beacon

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Emulador de beacon de primer plano.
 *
 * Solo mantiene un `BluetoothLeAdvertiser` activo mientras la pantalla está
 * delante. La pantalla llama a [stop] en `onPause`, al salir y al destruirse;
 * [onCleared] repite la parada como última garantía. El formulario se guarda
 * en DataStore, no en Room.
 */
@HiltViewModel
class BeaconEmulatorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: BeaconEmulatorPreferences,
) : ViewModel() {

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val hasBle = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_BLUETOOTH_LE,
    )

    private val initialSupported = if (isAdapterEnabled()) {
        adapter?.let(::supportsAdvertising) ?: false
    } else {
        true
    }

    private val mutableUiState = MutableStateFlow(
        BeaconUiState(
            hasBluetooth = hasBle && adapter != null,
            bluetoothEnabled = isAdapterEnabled(),
            advertisingSupported = initialSupported,
        ),
    )
    val uiState: StateFlow<BeaconUiState> = mutableUiState.asStateFlow()

    private var advertiser: BluetoothLeAdvertiser? = null
    private var advertiseCallback: AdvertiseCallback? = null
    private var advertiseGeneration = 0L
    private var timerJob: Job? = null
    private var saveJob: Job? = null
    private var startedAtElapsed = 0L

    init {
        viewModelScope.launch {
            val saved = preferences.lastDraft.firstOrNull() ?: return@launch
            mutableUiState.update { state ->
                if (state.draft == BeaconDraft()) state.copy(draft = saved) else state
            }
        }
        refreshEnvironment()
    }

    fun updateDraft(draft: BeaconDraft) {
        val state = mutableUiState.value
        if (state.isAdvertising || state.isStarting) return
        mutableUiState.update {
            it.copy(draft = draft, validation = null, error = null)
        }
        scheduleSave(draft)
    }

    fun generateNamespace() {
        updateDraft(mutableUiState.value.draft.copy(namespace = BeaconCodec.randomNamespace()))
    }

    fun generateInstance() {
        updateDraft(mutableUiState.value.draft.copy(instance = BeaconCodec.randomInstance()))
    }

    fun dismissError() {
        mutableUiState.update { it.copy(error = null) }
    }

    fun refreshEnvironment() {
        val enabled = isAdapterEnabled()
        val state = mutableUiState.value
        if (!enabled && (state.isAdvertising || state.isStarting)) {
            stopInternal()
            mutableUiState.update { it.copy(error = BeaconError.BLUETOOTH_OFF) }
        } else {
            mutableUiState.update {
                it.copy(
                    hasBluetooth = hasBle && adapter != null,
                    bluetoothEnabled = enabled,
                    advertisingSupported = if (enabled) {
                        adapter?.let(::supportsAdvertising) ?: false
                    } else {
                        it.advertisingSupported
                    },
                )
            }
        }
    }

    fun start() {
        val state = mutableUiState.value
        if (state.isAdvertising || state.isStarting) return

        val draft = state.draft
        val validation = BeaconCodec.validate(draft)
        if (validation != null) {
            mutableUiState.update { it.copy(validation = validation, error = null) }
            return
        }
        val bluetoothAdapter = adapter
        if (!hasBle || bluetoothAdapter == null) {
            mutableUiState.update { it.copy(error = BeaconError.NO_BLUETOOTH) }
            return
        }
        if (!isAdapterEnabled()) {
            mutableUiState.update { it.copy(error = BeaconError.BLUETOOTH_OFF) }
            return
        }
        if (!hasAdvertisePermission()) {
            mutableUiState.update { it.copy(error = BeaconError.PERMISSION) }
            return
        }
        if (!supportsAdvertising(bluetoothAdapter)) {
            mutableUiState.update {
                it.copy(
                    advertisingSupported = false,
                    error = BeaconError.NOT_SUPPORTED,
                )
            }
            return
        }
        val payload = BeaconCodec.build(draft)
        if (payload == null) {
            mutableUiState.update {
                it.copy(
                    validation = BeaconCodec.validate(draft)
                        ?: BeaconValidation(BeaconField.URL, BeaconFieldError.INVALID_URL),
                    error = null,
                )
            }
            return
        }
        val data = runCatching { buildAdvertiseData(payload) }.getOrNull()
        if (data == null) {
            mutableUiState.update { it.copy(error = BeaconError.DATA_TOO_LARGE) }
            return
        }
        val leAdvertiser = runCatching { bluetoothAdapter.bluetoothLeAdvertiser }.getOrNull()
        if (leAdvertiser == null) {
            mutableUiState.update { it.copy(error = BeaconError.NOT_SUPPORTED) }
            return
        }
        if (payload.totalBytes > BeaconCodec.MAX_ADVERTISE_BYTES) {
            mutableUiState.update { it.copy(error = BeaconError.DATA_TOO_LARGE) }
            return
        }

        val generation = ++advertiseGeneration
        val callback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                viewModelScope.launch {
                    handleStartSuccess(generation, payload)
                }
            }

            override fun onStartFailure(errorCode: Int) {
                viewModelScope.launch {
                    handleStartFailure(generation, errorCode)
                }
            }
        }
        advertiser = leAdvertiser
        advertiseCallback = callback

        mutableUiState.update {
            it.copy(
                isStarting = true,
                error = null,
                validation = null,
                active = null,
                elapsedSeconds = 0,
            )
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .setTimeout(0)
            .build()

        val started = runCatching {
            leAdvertiser.startAdvertising(settings, data, callback)
        }.isSuccess
        if (!started) {
            stopInternal()
            mutableUiState.update { it.copy(error = BeaconError.START_FAILED) }
        }
    }

    fun stop() {
        stopInternal()
    }

    /** Debe llamarse desde `ON_PAUSE`; no se anuncia en segundo plano. */
    fun onPause() {
        val state = mutableUiState.value
        if (state.isAdvertising || state.isStarting) stopInternal()
    }

    private fun handleStartSuccess(generation: Long, payload: BeaconCodec.BeaconPayload) {
        if (generation != advertiseGeneration) return
        if (!mutableUiState.value.isStarting) return
        startedAtElapsed = SystemClock.elapsedRealtime()
        val active = BeaconActive(
            type = payload.type,
            values = payload.values,
            copyText = payload.copyText,
            bytes = payload.totalBytes,
        )
        mutableUiState.update {
            it.copy(
                isStarting = false,
                isAdvertising = true,
                active = active,
                elapsedSeconds = 0,
                error = null,
                validation = null,
            )
        }
        startTimer(generation)
        viewModelScope.launch { preferences.save(mutableUiState.value.draft) }
    }

    private fun handleStartFailure(generation: Long, errorCode: Int) {
        if (generation != advertiseGeneration) return
        advertiseGeneration += 1
        stopTimer()
        stopAdvertisingInternal()
        mutableUiState.update {
            it.copy(
                isStarting = false,
                isAdvertising = false,
                active = null,
                elapsedSeconds = 0,
                error = errorForAdvertiseCode(errorCode),
            )
        }
    }

    private fun startTimer(generation: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                if (generation != advertiseGeneration) break
                if (!mutableUiState.value.isAdvertising) break
                val elapsed = (SystemClock.elapsedRealtime() - startedAtElapsed) / 1_000L
                mutableUiState.update { it.copy(elapsedSeconds = elapsed) }
                delay(1_000L)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun stopInternal() {
        advertiseGeneration += 1
        stopTimer()
        stopAdvertisingInternal()
        mutableUiState.update {
            it.copy(
                isStarting = false,
                isAdvertising = false,
                active = null,
                elapsedSeconds = 0,
            )
        }
    }

    private fun stopAdvertisingInternal() {
        val currentAdvertiser = advertiser
        val currentCallback = advertiseCallback
        advertiser = null
        advertiseCallback = null
        if (currentAdvertiser != null && currentCallback != null) {
            runCatching { currentAdvertiser.stopAdvertising(currentCallback) }
        }
    }

    private fun buildAdvertiseData(payload: BeaconCodec.BeaconPayload): AdvertiseData? {
        val builder = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
        when {
            payload.manufacturerId != null && payload.manufacturerData != null -> {
                builder.addManufacturerData(payload.manufacturerId, payload.manufacturerData)
            }

            payload.serviceUuid != null && payload.serviceData != null -> {
                builder.addServiceData(ParcelUuid(payload.serviceUuid), payload.serviceData)
            }

            else -> return null
        }
        return builder.build()
    }

    private fun errorForAdvertiseCode(code: Int): BeaconError = when (code) {
        AdvertiseCallback.ADVERTISE_FAILED_DATA_TOO_LARGE -> BeaconError.DATA_TOO_LARGE
        AdvertiseCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> BeaconError.TOO_MANY_ADVERTISERS
        AdvertiseCallback.ADVERTISE_FAILED_ALREADY_STARTED -> BeaconError.ALREADY_STARTED
        AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR -> BeaconError.INTERNAL_ERROR
        AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> BeaconError.FEATURE_UNSUPPORTED
        else -> BeaconError.UNKNOWN
    }

    private fun scheduleSave(draft: BeaconDraft) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            preferences.save(draft)
        }
    }

    private fun isAdapterEnabled(): Boolean =
        runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    private fun supportsAdvertising(adapter: BluetoothAdapter): Boolean =
        runCatching { adapter.isMultipleAdvertisementSupported }.getOrDefault(false)

    private fun hasAdvertisePermission(): Boolean = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_ADVERTISE,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    override fun onCleared() {
        stopInternal()
        saveJob?.cancel()
        saveJob = null
        super.onCleared()
    }
}
