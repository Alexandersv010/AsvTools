package com.alexandersv010.asvtools.feature.bluetooth.tracker

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.feature.bluetooth.BleAdvertisementParser
import com.alexandersv010.asvtools.feature.bluetooth.BleCompanies
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Detector de rastreadores BLE.
 *
 * Vigila en ventanas de 30 s de escaneo y 30 s de descanso, como máximo 60 min.
 * No hay servicio ni escaneo en segundo plano: la pantalla debe estar abierta y
 * desbloqueada. La puntuación es local y se explica con sesiones, minutos y
 * RSSI; las pistas de tipo nunca se usan solas como veredicto.
 */
@HiltViewModel
class BtTrackerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BtRepository,
    private val notifier: TrackerNotifier,
    private val saver: BtWatchSaver,
) : ViewModel() {

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val hasBle = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_BLUETOOTH_LE,
    )

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val mutableUiState = MutableStateFlow(
        TrackerDetectorUiState(
            hasBluetooth = hasBle && adapter != null,
            bluetoothEnabled = isAdapterEnabled(),
            motionSensorAvailable = accelerometer != null,
        ),
    )
    val uiState: StateFlow<TrackerDetectorUiState> = mutableUiState.asStateFlow()

    private val ignoredAddresses = mutableSetOf<String>()
    private val watched = linkedMapOf<String, WatchedDevice>()
    private val alertedAddresses = mutableSetOf<String>()
    private val scanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
        .build()

    private var watchJob: Job? = null
    private var isScanningWindow = false
    private var windowIndex = 0
    private var watchStartedAt = 0L
    private var startRequested = false
    private var lastUiEmission = 0L

    private var motionSum = 0.0
    private var motionSquareSum = 0.0
    private var motionSamples = 0

    private val motionListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val x = event.values[0].toDouble()
            val y = event.values[1].toDouble()
            val z = event.values[2].toDouble()
            val magnitude = sqrt(x * x + y * y + z * z)
            motionSum += magnitude
            motionSquareSum += magnitude * magnitude
            motionSamples += 1
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            handleResult(result)
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach(::handleResult)
        }

        override fun onScanFailed(errorCode: Int) {
            mutableUiState.update { state -> state.copy(error = TrackerError.SCAN_FAILED) }
            stopInternal(WatchStopReason.SCAN_FAILED)
        }
    }

    init {
        viewModelScope.launch {
            repository.observeIgnored()
                .catch { /* El detector puede funcionar sin la lista de ignorados. */ }
                .collect { ignored ->
                    ignoredAddresses.clear()
                    ignoredAddresses.addAll(ignored.map { item -> item.address })
                    watched.keys.removeAll(ignoredAddresses)
                    mutableUiState.update { state ->
                        state.copy(ignoredCount = ignoredAddresses.size)
                    }
                    publish()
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

    fun startWatch() {
        if (mutableUiState.value.isRunning || startRequested) return
        startRequested = true
        viewModelScope.launch {
            ignoredAddresses.addAll(runCatching { repository.getIgnoredAddresses() }.getOrDefault(emptySet()))
            startRequested = false
            startInternal()
        }
    }

    private fun startInternal() {
        if (mutableUiState.value.isRunning) return
        if (!hasBle || adapter == null) {
            mutableUiState.update { it.copy(error = TrackerError.NO_BLUETOOTH) }
            return
        }
        if (!isAdapterEnabled()) {
            mutableUiState.update { it.copy(error = TrackerError.BLUETOOTH_OFF) }
            return
        }
        if (!hasScanPermissions()) {
            mutableUiState.update { it.copy(error = TrackerError.PERMISSION) }
            return
        }

        watched.clear()
        alertedAddresses.clear()
        windowIndex = 0
        lastUiEmission = 0L
        watchStartedAt = System.currentTimeMillis()
        val motionAvailable = registerMotionSensor()
        mutableUiState.update { state ->
            state.copy(
                phase = WatchPhase.SCANNING,
                isRunning = true,
                devices = emptyList(),
                pendingAlerts = emptyList(),
                elapsedSeconds = 0L,
                phaseRemainingSeconds = SCAN_SECONDS,
                ignoredCount = ignoredAddresses.size,
                stopReason = null,
                bluetoothEnabled = true,
                motionSensorAvailable = motionAvailable,
                error = null,
            )
        }
        watchJob = viewModelScope.launch { runWatchLoop() }
    }

    fun stopWatch() {
        mutableUiState.update { it.copy(pendingAlerts = emptyList()) }
        stopInternal(WatchStopReason.USER)
    }

    fun onMovedToBackground() {
        mutableUiState.update { it.copy(pendingAlerts = emptyList()) }
        stopInternal(WatchStopReason.BACKGROUND)
    }

    fun onLeftScreen() {
        stopInternal(WatchStopReason.LEFT_SCREEN)
    }

    fun markAsMine(address: String) {
        val label = watched.remove(address)?.name ?: address
        ignoredAddresses.add(address)
        mutableUiState.update { state ->
            state.copy(
                pendingAlerts = state.pendingAlerts.filterNot { alert -> alert.address == address },
                ignoredCount = ignoredAddresses.size,
            )
        }
        publish()
        viewModelScope.launch {
            repository.addIgnored(address, label)
        }
    }

    fun dismissAlert(address: String) {
        mutableUiState.update { state ->
            state.copy(
                pendingAlerts = state.pendingAlerts.filterNot { alert -> alert.address == address },
            )
        }
    }

    private suspend fun runWatchLoop() {
        var elapsedMs = 0L
        try {
            while (currentCoroutineContext().isActive && elapsedMs < MAX_WATCH_MS) {
                if (!mutableUiState.value.isRunning) return

                mutableUiState.update {
                    it.copy(phase = WatchPhase.SCANNING, phaseRemainingSeconds = SCAN_SECONDS)
                }
                if (!startScanWindow()) {
                    stopInternal(WatchStopReason.SCAN_FAILED)
                    return
                }

                for (second in 0 until SCAN_SECONDS) {
                    delay(1_000L)
                    elapsedMs += 1_000L
                    if (!mutableUiState.value.isRunning) return
                    updateTiming(elapsedMs, SCAN_SECONDS - second - 1)
                    if (elapsedMs >= MAX_WATCH_MS) break
                }
                finishScanWindow()

                if (elapsedMs >= MAX_WATCH_MS) break

                mutableUiState.update {
                    it.copy(phase = WatchPhase.RESTING, phaseRemainingSeconds = REST_SECONDS)
                }
                for (second in 0 until REST_SECONDS) {
                    delay(1_000L)
                    elapsedMs += 1_000L
                    if (!mutableUiState.value.isRunning) return
                    updateTiming(elapsedMs, REST_SECONDS - second - 1)
                    if (elapsedMs >= MAX_WATCH_MS) break
                }
            }

            if (mutableUiState.value.isRunning) {
                stopInternal(WatchStopReason.MAX_DURATION)
            }
        } finally {
            stopScanCallback()
        }
    }

    private fun updateTiming(elapsedMs: Long, remainingSeconds: Int) {
        mutableUiState.update { state ->
            state.copy(
                elapsedSeconds = elapsedMs / 1_000L,
                phaseRemainingSeconds = remainingSeconds.coerceAtLeast(0),
            )
        }
    }

    private fun startScanWindow(): Boolean {
        val scanner = runCatching { adapter?.bluetoothLeScanner }.getOrNull() ?: run {
            mutableUiState.update { it.copy(error = TrackerError.SCAN_FAILED) }
            return false
        }

        windowIndex += 1
        isScanningWindow = true
        resetWindowCounters()
        resetMotionCounters()

        val started = runCatching {
            scanner.startScan(null, scanSettings, scanCallback)
        }.isSuccess
        if (!started) {
            isScanningWindow = false
            mutableUiState.update { it.copy(error = TrackerError.SCAN_FAILED) }
        }
        return started
    }

    private fun finishScanWindow() {
        if (!isScanningWindow) return
        isScanningWindow = false
        stopScanCallback()
        finalizeWindow()
    }

    private fun stopScanCallback() {
        isScanningWindow = false
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
    }

    private fun resetWindowCounters() {
        watched.values.forEach { device ->
            device.windowSamples = 0
            device.windowRssiSum = 0.0
        }
    }

    private fun resetMotionCounters() {
        motionSum = 0.0
        motionSquareSum = 0.0
        motionSamples = 0
    }

    private fun finalizeWindow() {
        val (motionEnergy, _) = motionEnergy()
        watched.values.forEach { device ->
            if (device.windowSamples <= 0) return@forEach

            val windowMean = device.windowRssiSum / device.windowSamples
            device.windowMeans.add(windowMean)
            device.windowMotion.add(motionEnergy)
            if (motionEnergy >= MOTION_THRESHOLD) device.movementWindows += 1

            val previousMean = device.windowMeans.getOrNull(device.windowMeans.size - 2)
            if (previousMean != null && motionEnergy >= MOTION_THRESHOLD) {
                val delta = windowMean - previousMean
                if (abs(delta) >= REVERSAL_DB) {
                    val direction = if (delta > 0) 1 else -1
                    if (device.lastDirection != 0 && direction != device.lastDirection) {
                        device.reversals += 1
                    }
                    device.lastDirection = direction
                }
            }
        }
        publish()
    }

    private fun handleResult(result: ScanResult) {
        if (!isScanningWindow) return
        val address = runCatching { result.device.address }.getOrNull() ?: return
        if (address in ignoredAddresses) return

        val record = result.scanRecord
        val now = System.currentTimeMillis()
        val device = watched.getOrPut(address) { WatchedDevice(address = address, firstSeen = now) }
        if (device.lastSessionIndex != windowIndex) {
            device.sessionsSeen += 1
            device.lastSessionIndex = windowIndex
        }

        val advertisedName = BleAdvertisementParser.nameOf(result)
        device.name = if (advertisedName != UNKNOWN_BLE_NAME) {
            advertisedName
        } else {
            device.name
        }
        val manufacturerId = record?.let(BleAdvertisementParser::manufacturerId)
        if (manufacturerId != null) {
            device.manufacturerId = manufacturerId
            device.manufacturerName = BleCompanies.nameOf(manufacturerId)
        }
        val manufacturerHex = record?.let(BleAdvertisementParser::manufacturerHex)
        if (manufacturerHex != null) device.manufacturerDataHex = manufacturerHex
        device.serviceUuids.addAll(record?.let(BleAdvertisementParser::serviceUuids).orEmpty())
        device.connectable = BleAdvertisementParser.isConnectable(result)
        device.lastSeen = now
        device.lastRssi = result.rssi
        device.maxRssi = maxOf(device.maxRssi, result.rssi)
        device.samples += 1
        device.rssiSum += result.rssi
        device.rssiEma = if (device.samples == 1) {
            result.rssi.toDouble()
        } else {
            device.rssiEma * 0.7 + result.rssi * 0.3
        }
        device.windowSamples += 1
        device.windowRssiSum += result.rssi

        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastUiEmission >= UI_THROTTLE_MS) {
            lastUiEmission = elapsed
            publish()
        }
    }

    private fun publish() {
        val devices = watched.values
            .map(::toUi)
            .sortedWith(
                compareByDescending<TrackerDeviceUi> { it.verdict.ordinal }
                    .thenByDescending { it.score }
                    .thenByDescending { it.rssiEma },
            )
        val newAlerts = devices.filter { device ->
            device.verdict == TrackerVerdict.PROBABLE && device.address !in alertedAddresses
        }
        newAlerts.forEach { device ->
            alertedAddresses.add(device.address)
            notifier.notifyProbable(device.address, device.name)
        }

        mutableUiState.update { state ->
            state.copy(
                devices = devices,
                pendingAlerts = (state.pendingAlerts + newAlerts).distinctBy { it.address },
                ignoredCount = ignoredAddresses.size,
            )
        }
    }

    private fun toUi(device: WatchedDevice): TrackerDeviceUi {
        val evidence = TrackerEvidence(
            sessions = device.sessionsSeen,
            presentMinutes = ((device.lastSeen - device.firstSeen) / 60_000L)
                .toInt()
                .coerceAtLeast(0),
            meanRssi = if (device.samples > 0) {
                device.rssiSum / device.samples
            } else {
                device.rssiEma
            },
            recentRssi = device.windowMeans.lastOrNull() ?: device.lastRssi.toDouble(),
            maxRssi = if (device.maxRssi == Int.MIN_VALUE) device.lastRssi else device.maxRssi,
            movementCorrelation = correlation(device.windowMeans, device.windowMotion),
            movementReversals = device.reversals,
            movementWindows = device.movementWindows,
        )
        return TrackerDeviceUi(
            address = device.address,
            name = device.name,
            verdict = evidence.verdict,
            evidence = evidence,
            hints = TrackerHintDetector.hintsFor(
                name = device.name,
                manufacturerId = device.manufacturerId,
                manufacturerDataHex = device.manufacturerDataHex,
                serviceUuids = device.serviceUuids.toList(),
                connectable = device.connectable,
            ),
            manufacturerName = device.manufacturerName,
            connectable = device.connectable,
            lastSeen = device.lastSeen,
            rssiEma = device.rssiEma,
        )
    }

    private fun stopInternal(reason: WatchStopReason) {
        if (!mutableUiState.value.isRunning) return

        mutableUiState.update { state ->
            state.copy(
                isRunning = false,
                phase = WatchPhase.STOPPED,
                phaseRemainingSeconds = 0,
                stopReason = reason,
            )
        }
        watchJob?.cancel()
        watchJob = null
        finishScanWindow()
        unregisterMotionSensor()
        publish()
        saveSessions()
    }

    private fun saveSessions() {
        val endedAt = System.currentTimeMillis()
        val sessions = watched.values
            .filter { device -> device.sessionsSeen > 0 }
            .map { device ->
                BtWatchSessionEntity(
                    address = device.address,
                    label = device.name,
                    startedAt = watchStartedAt,
                    endedAt = endedAt,
                    scanSessions = device.sessionsSeen,
                    presentMs = (device.lastSeen - device.firstSeen).coerceAtLeast(0L),
                    meanRssi = if (device.samples > 0) device.rssiSum / device.samples else 0.0,
                    maxRssi = if (device.maxRssi == Int.MIN_VALUE) device.lastRssi else device.maxRssi,
                    lastSeen = device.lastSeen,
                    sampleCount = device.samples,
                    movementHits = device.reversals,
                    movementWindows = device.movementWindows,
                )
            }
        saver.save(sessions)
    }

    private fun registerMotionSensor(): Boolean {
        val manager = sensorManager ?: return false
        val sensor = accelerometer ?: return false
        resetMotionCounters()
        return runCatching {
            manager.registerListener(motionListener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }.getOrDefault(false)
    }

    private fun unregisterMotionSensor() {
        runCatching { sensorManager?.unregisterListener(motionListener) }
    }

    /** Desviación estándar del módulo de aceleración; 0 si no hay sensor. */
    private fun motionEnergy(): Pair<Double, Int> {
        if (motionSamples < 2) return 0.0 to motionSamples
        val mean = motionSum / motionSamples
        val variance = (motionSquareSum / motionSamples - mean * mean).coerceAtLeast(0.0)
        return sqrt(variance) to motionSamples
    }

    private fun correlation(xs: List<Double>, ys: List<Double>): Double? {
        if (xs.size < 4 || xs.size != ys.size) return null
        val meanX = xs.average()
        val meanY = ys.average()
        var numerator = 0.0
        var squareX = 0.0
        var squareY = 0.0
        xs.indices.forEach { index ->
            val dx = xs[index] - meanX
            val dy = ys[index] - meanY
            numerator += dx * dy
            squareX += dx * dx
            squareY += dy * dy
        }
        val denominator = sqrt(squareX * squareY)
        if (denominator < 1e-6) return null
        return (numerator / denominator).coerceIn(-1.0, 1.0)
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
        if (mutableUiState.value.isRunning) {
            stopInternal(WatchStopReason.LEFT_SCREEN)
        }
        unregisterMotionSensor()
        super.onCleared()
    }

    private class WatchedDevice(
        val address: String,
        val firstSeen: Long,
    ) {
        var name: String = UNKNOWN_BLE_NAME
        var lastSeen: Long = firstSeen
        var sessionsSeen: Int = 0
        var lastSessionIndex: Int = -1
        var samples: Int = 0
        var rssiSum: Double = 0.0
        var maxRssi: Int = Int.MIN_VALUE
        var lastRssi: Int = -100
        var rssiEma: Double = -100.0
        var manufacturerId: Int? = null
        var manufacturerName: String? = null
        var manufacturerDataHex: String? = null
        val serviceUuids: MutableSet<String> = linkedSetOf()
        var connectable: Boolean = false
        var windowSamples: Int = 0
        var windowRssiSum: Double = 0.0
        val windowMeans: MutableList<Double> = mutableListOf()
        val windowMotion: MutableList<Double> = mutableListOf()
        var movementWindows: Int = 0
        var reversals: Int = 0
        var lastDirection: Int = 0
    }

    private companion object {
        const val SCAN_SECONDS = 30
        const val REST_SECONDS = 30
        const val MAX_WATCH_MS = 60L * 60L * 1_000L
        const val UI_THROTTLE_MS = 500L
        const val REVERSAL_DB = 2.0
        const val MOTION_THRESHOLD = 0.35
    }
}
