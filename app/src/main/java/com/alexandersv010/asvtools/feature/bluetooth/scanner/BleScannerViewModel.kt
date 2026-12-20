package com.alexandersv010.asvtools.feature.bluetooth.scanner

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.bluetooth.BleAdvertisementParser
import com.alexandersv010.asvtools.feature.bluetooth.BleCompanies
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceKind
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.BleScanStore
import com.alexandersv010.asvtools.feature.bluetooth.BleServices
import com.alexandersv010.asvtools.feature.bluetooth.SignalTrend
import com.alexandersv010.asvtools.feature.bluetooth.sortBleDevices
import com.alexandersv010.asvtools.feature.networkscan.OuiLookup
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BleScannerError {
    BLUETOOTH_OFF,
    NO_BLUETOOTH,
    NO_SCANNER,
    PERMISSION,
    SCAN_FAILED,
}

enum class BleScannerNotice {
    AUTO_STOPPED,
    SAVE_FAILED,
}

data class BleScannerUiState(
    val isScanning: Boolean = false,
    val devices: List<BleDeviceSnapshot> = emptyList(),
    val notice: BleScannerNotice? = null,
    val error: BleScannerError? = null,
    val bluetoothEnabled: Boolean = true,
    val hasBluetooth: Boolean = true,
)

/**
 * Escaneo BLE de primer plano.
 *
 * El callback acumula por dirección, actualiza la UI como mucho cada 500 ms y
 * el escaneo se corta a los 60 s. Al parar se guarda una instantánea en Room.
 * La pantalla llama a [stopScan] en `onPause` y al salir: nunca se escanea en
 * segundo plano.
 */
@HiltViewModel
class BleScannerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: BleScanStore,
    private val scanSaver: BleScanSaver,
    private val ouiLookup: OuiLookup,
) : ViewModel() {

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val hasBle = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_BLUETOOTH_LE,
    )

    private val mutableUiState = MutableStateFlow(
        BleScannerUiState(
            hasBluetooth = hasBle && adapter != null,
            bluetoothEnabled = isAdapterEnabled(),
        ),
    )
    val uiState: StateFlow<BleScannerUiState> = mutableUiState.asStateFlow()

    private val devicesByAddress = linkedMapOf<String, BleDeviceSnapshot>()
    private var scanCallback: ScanCallback? = null
    private var scanTimer: Job? = null
    private var lastUiEmission = 0L
    private var bondedAddresses: Set<String> = emptySet()

    fun refreshBluetoothState() {
        mutableUiState.update { state ->
            state.copy(
                hasBluetooth = hasBle && adapter != null,
                bluetoothEnabled = isAdapterEnabled(),
            )
        }
    }

    fun startScan() {
        if (mutableUiState.value.isScanning) return
        val bluetoothAdapter = adapter
        if (!hasBle || bluetoothAdapter == null) {
            mutableUiState.update { it.copy(error = BleScannerError.NO_BLUETOOTH) }
            return
        }
        if (!isAdapterEnabled()) {
            mutableUiState.update { it.copy(error = BleScannerError.BLUETOOTH_OFF) }
            return
        }
        if (!hasScanPermissions()) {
            mutableUiState.update { it.copy(error = BleScannerError.PERMISSION) }
            return
        }

        bondedAddresses = runCatching {
            bluetoothAdapter.bondedDevices
                .map { device -> device.address.uppercase(Locale.ROOT) }
                .toSet()
        }.getOrDefault(emptySet())

        val scanner = runCatching { bluetoothAdapter.bluetoothLeScanner }.getOrNull()
        if (scanner == null) {
            mutableUiState.update { it.copy(error = BleScannerError.NO_SCANNER) }
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            // Sin reportDelay: los resultados se acumulan y se publican aparte.
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach(::handleResult)
            }

            override fun onScanFailed(errorCode: Int) {
                scanTimer?.cancel()
                scanCallback = null
                mutableUiState.update { state ->
                    state.copy(
                        isScanning = false,
                        error = BleScannerError.SCAN_FAILED,
                    )
                }
            }
        }

        devicesByAddress.clear()
        store.replace(emptyList())
        lastUiEmission = 0L
        scanCallback = callback
        mutableUiState.update {
            it.copy(
                isScanning = true,
                devices = emptyList(),
                notice = null,
                error = null,
                bluetoothEnabled = true,
            )
        }

        val started = runCatching {
            scanner.startScan(null, settings, callback)
        }.isSuccess
        if (!started) {
            scanCallback = null
            mutableUiState.update { state ->
                state.copy(
                    isScanning = false,
                    error = BleScannerError.SCAN_FAILED,
                )
            }
            return
        }

        startCountdown()
    }

    fun stopScan() {
        stopScanInternal(autoStopped = false)
    }

    fun onNoticeShown() {
        mutableUiState.update { it.copy(notice = null) }
    }

    private fun startCountdown() {
        scanTimer?.cancel()
        scanTimer = viewModelScope.launch {
            // Sin tics cada segundo: la UI solo cambia con los resultados
            // (limitados a 2 por segundo) y con el aviso de parada.
            delay(SCAN_DURATION_SECONDS * 1_000L)
            if (mutableUiState.value.isScanning) {
                stopScanInternal(autoStopped = true)
            }
        }
    }

    private fun stopScanInternal(autoStopped: Boolean) {
        if (!mutableUiState.value.isScanning) return

        scanTimer?.cancel()
        scanTimer = null
        scanCallback?.let { callback ->
            runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
        }
        scanCallback = null

        publishDevices()
        val devices = devicesByAddress.values.toList()
        mutableUiState.update { state ->
            state.copy(
                isScanning = false,
                notice = if (autoStopped) BleScannerNotice.AUTO_STOPPED else state.notice,
            )
        }

        scanSaver.save(devices) { saved ->
            if (!saved) {
                mutableUiState.update { state ->
                    state.copy(notice = BleScannerNotice.SAVE_FAILED)
                }
            }
        }
    }

    private fun handleResult(result: ScanResult) {
        val address = runCatching { result.device.address }.getOrNull() ?: return
        val record = result.scanRecord
        val now = System.currentTimeMillis()
        val previous = devicesByAddress[address]

        val name = BleAdvertisementParser.nameOf(result)
        val manufacturerId = record?.let(BleAdvertisementParser::manufacturerId)
        val manufacturerData = record?.let(BleAdvertisementParser::manufacturerHex)
        val rawAdvertisement = BleAdvertisementParser.rawHex(record?.bytes)
        val services = record?.let(BleAdvertisementParser::serviceUuids).orEmpty()
        val kind = BleServices.inferKind(services, manufacturerId, name)
        val rssi = result.rssi
        val rssiEma = previous?.let { old -> old.rssiEma * 0.7 + rssi * 0.3 } ?: rssi.toDouble()
        val trend = when {
            previous == null -> SignalTrend.STABLE
            rssi > previous.rssi + TREND_THRESHOLD_DB -> SignalTrend.UP
            rssi < previous.rssi - TREND_THRESHOLD_DB -> SignalTrend.DOWN
            else -> SignalTrend.STABLE
        }

        val snapshot = BleDeviceSnapshot(
            address = address,
            name = if (name != "Desconocido") name else previous?.name ?: name,
            rssi = rssi,
            rssiEma = rssiEma,
            rssiMax = maxOf(previous?.rssiMax ?: Int.MIN_VALUE, rssi),
            firstSeen = previous?.firstSeen ?: now,
            lastSeen = now,
            trend = trend,
            manufacturerId = manufacturerId ?: previous?.manufacturerId,
            manufacturerName = manufacturerId?.let(BleCompanies::nameOf)
                ?: previous?.manufacturerName,
            manufacturerDataHex = manufacturerData ?: previous?.manufacturerDataHex,
            vendor = manufacturerId?.let(BleCompanies::nameOf)
                ?: previous?.vendor
                ?: ouiLookup.lookup(address),
            bonded = address.uppercase(Locale.ROOT) in bondedAddresses,
            serviceUuids = (previous?.serviceUuids.orEmpty() + services).distinct(),
            connectable = BleAdvertisementParser.isConnectable(result),
            rawAdvertisementHex = rawAdvertisement ?: previous?.rawAdvertisementHex,
            kind = if (kind != BleDeviceKind.UNKNOWN) kind else previous?.kind ?: kind,
            seenCount = (previous?.seenCount ?: 0) + 1,
        )
        devicesByAddress[address] = snapshot

        val elapsed = android.os.SystemClock.elapsedRealtime()
        if (elapsed - lastUiEmission >= UI_THROTTLE_MS) {
            lastUiEmission = elapsed
            publishDevices()
        }
    }

    private fun publishDevices() {
        val sorted = sortBleDevices(devicesByAddress.values.toList())
        store.replace(sorted)
        mutableUiState.update { state -> state.copy(devices = sorted) }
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
        scanTimer?.cancel()
        scanCallback?.let { callback ->
            runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
        }
        scanCallback = null
        super.onCleared()
    }

    companion object {
        const val SCAN_DURATION_SECONDS = 60
        private const val UI_THROTTLE_MS = 500L
        private const val TREND_THRESHOLD_DB = 2
    }
}
