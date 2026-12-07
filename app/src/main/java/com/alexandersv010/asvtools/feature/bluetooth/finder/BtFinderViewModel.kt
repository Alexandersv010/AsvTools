package com.alexandersv010.asvtools.feature.bluetooth.finder

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.feature.bluetooth.BleAdvertisementParser
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceKind
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.BleServices
import com.alexandersv010.asvtools.feature.bluetooth.SignalTrend
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import com.alexandersv010.asvtools.feature.bluetooth.kind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Buscador de un dispositivo BLE cercano.
 *
 * Primero descubre dispositivos; después fija uno y escanea solo su dirección.
 * La barra y el pitido usan el RSSI suavizado. La tendencia compara la media de
 * los últimos 5 s con la de los 5 s anteriores y aplica histéresis para no
 * parpadear. No guarda la última búsqueda: no hay cambios de Room.
 */
@HiltViewModel
class BtFinderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BtRepository,
) : ViewModel() {

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val hasBle = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_BLUETOOTH_LE,
    )

    private val mutableUiState = MutableStateFlow(
        FinderUiState(
            hasBluetooth = hasBle && adapter != null,
            bluetoothEnabled = isAdapterEnabled(),
        ),
    )
    val uiState: StateFlow<FinderUiState> = mutableUiState.asStateFlow()

    private val devicesByAddress = linkedMapOf<String, BleDeviceSnapshot>()
    private val rawBuffer = ArrayDeque<Int>()
    private val samples = ArrayDeque<SignalSample>()

    private val scanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
        .build()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            when (scanMode) {
                ScanMode.DISCOVERY -> handleDiscoveryResult(result)
                ScanMode.TARGET -> handleTargetResult(result)
                ScanMode.NONE -> Unit
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { result ->
                when (scanMode) {
                    ScanMode.DISCOVERY -> handleDiscoveryResult(result)
                    ScanMode.TARGET -> handleTargetResult(result)
                    ScanMode.NONE -> Unit
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            when (scanMode) {
                ScanMode.TARGET -> {
                    mutableUiState.update { it.copy(error = FinderError.SCAN_FAILED) }
                    stopSession(FinderStopReason.SCAN_FAILED)
                }

                ScanMode.DISCOVERY -> {
                    stopDiscoveryInternal()
                    mutableUiState.update { it.copy(error = FinderError.SCAN_FAILED) }
                }

                ScanMode.NONE -> Unit
            }
        }
    }

    private var scanMode = ScanMode.NONE
    private var discoveryTimer: Job? = null
    private var sessionTicker: Job? = null
    private var feedbackJob: Job? = null
    private var targetAddress: String? = null
    private var sessionStartedElapsed = 0L
    private var lastSeenElapsed: Long? = null
    private var lastSampleElapsed = 0L
    private var lastDiscoveryUiEmission = 0L
    private var lastTargetUiEmission = 0L
    private var smoothedRssi: Double? = null
    private var sessionMaxRssi: Int? = null
    private var sessionMinRssi: Int? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null

    init {
        viewModelScope.launch {
            repository.observeDevices()
                .catch { /* El historial es opcional para buscar. */ }
                .collect { devices ->
                    val history = devices.map { device ->
                        FinderDeviceOption(
                            address = device.address,
                            name = device.name,
                            rssi = device.avgRssi.roundToInt(),
                            rssiEma = device.avgRssi,
                            kind = device.kind(),
                            lastSeen = device.lastSeen,
                            fromHistory = true,
                        )
                    }.sortedByDescending { option -> option.lastSeen ?: 0L }
                    mutableUiState.update { it.copy(history = history) }
                }
        }
    }

    fun refreshBluetoothState() {
        mutableUiState.update { state ->
            state.copy(
                hasBluetooth = hasBle && adapter != null,
                bluetoothEnabled = isAdapterEnabled(),
            )
        }
    }

    fun startDiscovery() {
        if (mutableUiState.value.isSearching || mutableUiState.value.isDiscovering) return
        devicesByAddress.clear()
        mutableUiState.update { state ->
            state.copy(
                phase = FinderPhase.SELECTING,
                isDiscovering = true,
                discovered = emptyList(),
                error = null,
                stopReason = null,
            )
        }
        if (!startScan(target = false)) {
            mutableUiState.update { it.copy(isDiscovering = false) }
            return
        }
        discoveryTimer?.cancel()
        discoveryTimer = viewModelScope.launch {
            delay(DISCOVERY_DURATION_MS)
            if (mutableUiState.value.isDiscovering) stopDiscoveryInternal()
        }
    }

    fun stopDiscovery() {
        stopDiscoveryInternal()
    }

    fun selectDevice(device: FinderDeviceOption) {
        if (mutableUiState.value.isSearching) return
        mutableUiState.update { it.copy(selected = device) }
    }

    fun startSearch() {
        val selected = mutableUiState.value.selected ?: return
        if (mutableUiState.value.isSearching) return
        stopDiscoveryInternal()

        targetAddress = selected.address
        rawBuffer.clear()
        samples.clear()
        smoothedRssi = null
        sessionMaxRssi = null
        sessionMinRssi = null
        lastSeenElapsed = null
        lastSampleElapsed = 0L
        lastTargetUiEmission = 0L
        sessionStartedElapsed = SystemClock.elapsedRealtime()

        mutableUiState.update { state ->
            state.copy(
                phase = FinderPhase.SEARCHING,
                isSearching = true,
                selected = selected,
                smoothedRssi = null,
                trend = FinderTrend.UNKNOWN,
                maxRssi = null,
                minRssi = null,
                elapsedSeconds = 0L,
                staleSeconds = 0,
                lastSeenAt = null,
                stopReason = null,
                error = null,
            )
        }

        if (!startScan(target = true)) {
            stopSession(FinderStopReason.SCAN_FAILED)
            return
        }
        startSessionTicker()
        startFeedback()
    }

    fun stopSearch() {
        stopSession(FinderStopReason.USER)
    }

    fun chooseAnother() {
        if (mutableUiState.value.isSearching) stopSession(FinderStopReason.USER)
        mutableUiState.update { state ->
            state.copy(
                phase = FinderPhase.SELECTING,
                selected = null,
                stopReason = null,
                error = null,
                smoothedRssi = null,
                trend = FinderTrend.UNKNOWN,
                maxRssi = null,
                minRssi = null,
                elapsedSeconds = 0L,
                staleSeconds = 0,
                lastSeenAt = null,
            )
        }
        startDiscovery()
    }

    fun setSoundEnabled(enabled: Boolean) {
        mutableUiState.update { it.copy(soundEnabled = enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        mutableUiState.update { it.copy(vibrationEnabled = enabled) }
        if (!enabled) vibrator?.cancel()
    }

    fun onMovedToBackground() {
        stopDiscoveryInternal()
        if (mutableUiState.value.isSearching) {
            stopSession(FinderStopReason.BACKGROUND)
        }
    }

    fun onLeftScreen() {
        stopDiscoveryInternal()
        if (mutableUiState.value.isSearching) {
            stopSession(FinderStopReason.LEFT_SCREEN)
        }
    }

    private fun startScan(target: Boolean): Boolean {
        val bluetoothAdapter = adapter
        if (!hasBle || bluetoothAdapter == null) {
            mutableUiState.update { it.copy(error = FinderError.NO_BLUETOOTH) }
            return false
        }
        if (!isAdapterEnabled()) {
            mutableUiState.update { it.copy(error = FinderError.BLUETOOTH_OFF) }
            return false
        }
        if (!hasScanPermissions()) {
            mutableUiState.update { it.copy(error = FinderError.PERMISSION) }
            return false
        }
        val scanner = runCatching { bluetoothAdapter.bluetoothLeScanner }.getOrNull()
        if (scanner == null) {
            mutableUiState.update { it.copy(error = FinderError.NO_SCANNER) }
            return false
        }

        stopScanCallback()
        val filters = if (target) {
            val address = targetAddress
            if (address == null) return false
            listOf(ScanFilter.Builder().setDeviceAddress(address).build())
        } else {
            null
        }
        scanMode = if (target) ScanMode.TARGET else ScanMode.DISCOVERY
        val started = runCatching {
            scanner.startScan(filters, scanSettings, scanCallback)
        }.isSuccess
        if (!started) {
            scanMode = ScanMode.NONE
            mutableUiState.update { it.copy(error = FinderError.SCAN_FAILED) }
        }
        return started
    }

    private fun stopScanCallback() {
        scanMode = ScanMode.NONE
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
    }

    private fun stopDiscoveryInternal() {
        discoveryTimer?.cancel()
        discoveryTimer = null
        if (scanMode == ScanMode.DISCOVERY) stopScanCallback()
        mutableUiState.update { it.copy(isDiscovering = false) }
    }

    private fun handleDiscoveryResult(result: ScanResult) {
        val address = runCatching { result.device.address }.getOrNull() ?: return
        val record = result.scanRecord
        val now = System.currentTimeMillis()
        val previous = devicesByAddress[address]
        val addressName = BleAdvertisementParser.nameOf(result)
        val manufacturerId = record?.let(BleAdvertisementParser::manufacturerId)
        val services = record?.let(BleAdvertisementParser::serviceUuids).orEmpty()
        val rssi = result.rssi
        val rssiEma = previous?.let { old -> old.rssiEma * 0.7 + rssi * 0.3 }
            ?: rssi.toDouble()
        val trend = when {
            previous == null -> SignalTrend.STABLE
            rssi > previous.rssi + 2 -> SignalTrend.UP
            rssi < previous.rssi - 2 -> SignalTrend.DOWN
            else -> SignalTrend.STABLE
        }
        devicesByAddress[address] = BleDeviceSnapshot(
            address = address,
            name = if (addressName != UNKNOWN_BLE_NAME) addressName else previous?.name ?: addressName,
            rssi = rssi,
            rssiEma = rssiEma,
            rssiMax = maxOf(previous?.rssiMax ?: Int.MIN_VALUE, rssi),
            firstSeen = previous?.firstSeen ?: now,
            lastSeen = now,
            trend = trend,
            manufacturerId = manufacturerId ?: previous?.manufacturerId,
            manufacturerName = previous?.manufacturerName,
            manufacturerDataHex = previous?.manufacturerDataHex,
            serviceUuids = (previous?.serviceUuids.orEmpty() + services).distinct(),
            connectable = BleAdvertisementParser.isConnectable(result),
            rawAdvertisementHex = previous?.rawAdvertisementHex,
            kind = BleServices.inferKind(services, manufacturerId, addressName)
                .takeUnless { it == BleDeviceKind.UNKNOWN }
                ?: previous?.kind
                ?: BleDeviceKind.UNKNOWN,
            seenCount = (previous?.seenCount ?: 0) + 1,
        )

        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastDiscoveryUiEmission >= DISCOVERY_UI_THROTTLE_MS) {
            lastDiscoveryUiEmission = elapsed
            publishDiscovery()
        }
    }

    private fun publishDiscovery() {
        val discovered = devicesByAddress.values
            .map { device ->
                FinderDeviceOption(
                    address = device.address,
                    name = device.name,
                    rssi = device.rssiEma.roundToInt(),
                    rssiEma = device.rssiEma,
                    kind = device.kind,
                    lastSeen = device.lastSeen,
                    fromHistory = false,
                )
            }
            .sortedByDescending { option -> option.rssiEma ?: -100.0 }
        mutableUiState.update { it.copy(discovered = discovered) }
    }

    private fun handleTargetResult(result: ScanResult) {
        val address = runCatching { result.device.address }.getOrNull() ?: return
        if (address != targetAddress) return

        val nowElapsed = SystemClock.elapsedRealtime()
        lastSeenElapsed = nowElapsed
        rawBuffer.addLast(result.rssi)
        while (rawBuffer.size > RAW_MEDIAN_SIZE) rawBuffer.removeFirst()
        val sortedRaw = rawBuffer.toList().sorted()
        val filtered = sortedRaw[sortedRaw.size / 2].toDouble()
        val smoothed = smoothedRssi?.let { old -> old * 0.7 + filtered * 0.3 } ?: filtered
        smoothedRssi = smoothed
        sessionMaxRssi = maxOf(sessionMaxRssi ?: Int.MIN_VALUE, smoothed.roundToInt())
        sessionMinRssi = minOf(sessionMinRssi ?: Int.MAX_VALUE, smoothed.roundToInt())

        if (nowElapsed - lastSampleElapsed >= SAMPLE_INTERVAL_MS) {
            lastSampleElapsed = nowElapsed
            samples.addLast(SignalSample(nowElapsed, smoothed))
            while (samples.isNotEmpty() && samples.first().at < nowElapsed - SAMPLE_WINDOW_MS) {
                samples.removeFirst()
            }
        }

        if (nowElapsed - lastTargetUiEmission >= TARGET_UI_THROTTLE_MS) {
            lastTargetUiEmission = nowElapsed
            publishTarget()
        }
    }

    private fun publishTarget() {
        mutableUiState.update { state ->
            state.copy(
                smoothedRssi = smoothedRssi,
                maxRssi = sessionMaxRssi,
                minRssi = sessionMinRssi,
                staleSeconds = 0,
                lastSeenAt = System.currentTimeMillis(),
            )
        }
    }

    private fun startSessionTicker() {
        sessionTicker?.cancel()
        sessionTicker = viewModelScope.launch {
            while (isActive && mutableUiState.value.isSearching) {
                delay(1_000L)
                if (!mutableUiState.value.isSearching) break
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - sessionStartedElapsed) / 1_000L
                val silent = lastSeenElapsed?.let { (now - it) / 1_000L } ?: elapsed
                val staleSeconds = if (silent > STALE_AFTER_SECONDS) silent.toInt() else 0
                val trend = calculateTrend(now)
                mutableUiState.update { state ->
                    state.copy(
                        elapsedSeconds = elapsed,
                        staleSeconds = staleSeconds,
                        trend = trend,
                    )
                }
                if (!isAdapterEnabled()) {
                    stopSession(FinderStopReason.BLUETOOTH_OFF)
                    break
                }
            }
        }
    }

    private fun calculateTrend(now: Long): FinderTrend {
        while (samples.isNotEmpty() && samples.first().at < now - SAMPLE_WINDOW_MS) {
            samples.removeFirst()
        }
        val recent = samples.filter { sample -> sample.at >= now - 5_000L }
        val previous = samples.filter { sample ->
            sample.at >= now - 10_000L && sample.at < now - 5_000L
        }
        if (recent.size < 3 || previous.size < 3) return FinderTrend.UNKNOWN

        val difference = recent.map { it.value }.average() -
            previous.map { it.value }.average()
        val current = mutableUiState.value.trend
        return when {
            difference >= TREND_ENTER_DB -> FinderTrend.CLOSER
            difference <= -TREND_ENTER_DB -> FinderTrend.FARTHER
            abs(difference) <= TREND_EXIT_DB -> FinderTrend.STABLE
            current == FinderTrend.UNKNOWN -> FinderTrend.STABLE
            else -> current
        }
    }

    private fun startFeedback() {
        feedbackJob?.cancel()
        feedbackJob = viewModelScope.launch {
            while (isActive && mutableUiState.value.isSearching) {
                val state = mutableUiState.value
                val rssi = state.smoothedRssi
                if (rssi == null || state.stale) {
                    delay(500L)
                    continue
                }
                if (!state.soundEnabled && !state.vibrationEnabled) {
                    delay(500L)
                    continue
                }
                if (state.soundEnabled && !isSilentMode()) {
                    runCatching {
                        ensureTone()?.startTone(ToneGenerator.TONE_CDMA_PIP, TONE_DURATION_MS)
                    }
                }
                if (state.vibrationEnabled) vibrate()
                delay(beepIntervalMs(rssi))
            }
        }
    }

    private fun beepIntervalMs(rssi: Double): Long {
        val fraction = signalFraction(rssi).toDouble()
        return (2_000.0 - fraction * 1_800.0).roundToLong().coerceIn(200L, 2_000L)
    }

    private fun ensureTone(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
            }.getOrNull()
        }
        return toneGenerator
    }

    private fun ensureVibrator(): Vibrator? {
        if (vibrator == null) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }?.takeIf { it.hasVibrator() }
        }
        return vibrator
    }

    private fun vibrate() {
        val device = ensureVibrator() ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createOneShot(
                        VIBRATION_DURATION_MS,
                        VibrationEffect.DEFAULT_AMPLITUDE,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(VIBRATION_DURATION_MS)
            }
        }
    }

    private fun isSilentMode(): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        return audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }

    private fun releaseFeedback() {
        feedbackJob?.cancel()
        feedbackJob = null
        toneGenerator?.release()
        toneGenerator = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun stopSession(reason: FinderStopReason) {
        if (!mutableUiState.value.isSearching) return
        mutableUiState.update { it.copy(isSearching = false) }
        sessionTicker?.cancel()
        sessionTicker = null
        stopScanCallback()
        releaseFeedback()
        val elapsed = (SystemClock.elapsedRealtime() - sessionStartedElapsed) / 1_000L
        mutableUiState.update { state ->
            state.copy(
                phase = FinderPhase.STOPPED,
                isSearching = false,
                elapsedSeconds = elapsed,
                staleSeconds = 0,
                stopReason = reason,
            )
        }
    }

    private fun isAdapterEnabled(): Boolean =
        runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    private fun hasScanPermissions(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        hasPermission(Manifest.permission.BLUETOOTH_SCAN) &&
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT) &&
            hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    } else {
        hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    override fun onCleared() {
        if (mutableUiState.value.isSearching) {
            stopSession(FinderStopReason.LEFT_SCREEN)
        } else {
            stopDiscoveryInternal()
        }
        releaseFeedback()
        super.onCleared()
    }

    private enum class ScanMode {
        NONE,
        DISCOVERY,
        TARGET,
    }

    private data class SignalSample(
        val at: Long,
        val value: Double,
    )

    private companion object {
        const val DISCOVERY_DURATION_MS = 15_000L
        const val DISCOVERY_UI_THROTTLE_MS = 300L
        const val TARGET_UI_THROTTLE_MS = 200L
        const val SAMPLE_INTERVAL_MS = 200L
        const val SAMPLE_WINDOW_MS = 15_000L
        const val STALE_AFTER_SECONDS = 10L
        const val TREND_ENTER_DB = 3.0
        const val TREND_EXIT_DB = 1.0
        const val RAW_MEDIAN_SIZE = 3
        const val TONE_VOLUME = 80
        const val TONE_DURATION_MS = 90
        const val VIBRATION_DURATION_MS = 35L
    }
}
