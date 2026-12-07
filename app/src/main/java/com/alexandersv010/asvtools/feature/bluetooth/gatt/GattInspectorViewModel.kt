package com.alexandersv010.asvtools.feature.bluetooth.gatt

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.feature.bluetooth.BleAdvertisementParser
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Inspector GATT de un dispositivo BLE.
 *
 * La conexión es estrictamente de primer plano: la pantalla cierra el GATT al
 * salir, al pasar a segundo plano o cuando una operación falla. Hay un solo
 * `BluetoothGatt` abierto; las lecturas y notificaciones se guardan solo en
 * memoria (máximo 500 entradas) y el histórico del escáner es de solo lectura.
 *
 * El estado 133 se trata como un fallo transitorio: se cierra el GATT, se
 * espera 700 ms y se hace un único reintento automático. Si vuelve a aparecer
 * 133, no se insiste más y se muestra el mensaje específico.
 */
@HiltViewModel
class GattInspectorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BtRepository,
) : ViewModel() {

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val hasBle = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_BLUETOOTH_LE,
    )

    private val mutableUiState = MutableStateFlow(
        GattUiState(
            hasBluetooth = hasBle && adapter != null,
            bluetoothEnabled = isAdapterEnabled(),
        ),
    )
    val uiState: StateFlow<GattUiState> = mutableUiState.asStateFlow()

    private val devicesByAddress = linkedMapOf<String, GattDeviceOption>()

    private var scanCallback: ScanCallback? = null
    private var scanTimer: Job? = null
    private var lastScanUiEmission = 0L

    private var currentGatt: BluetoothGatt? = null
    private var selectedAddress: String? = null
    private var connectionTimeout: Job? = null
    private var discoveryTimeout: Job? = null
    private var mtuFallback: Job? = null
    private var retryJob: Job? = null
    private var retryCount = 0
    private var connectGeneration = 0L
    private var discoveryStarted = false

    private val characteristicsByKey = mutableMapOf<String, BluetoothGattCharacteristic>()
    private val characteristicItemsByKey = mutableMapOf<String, GattCharacteristicItem>()
    private val pendingCccd = mutableMapOf<String, PendingCccd>()
    private val pendingWritePayload = mutableMapOf<String, ByteArray>()
    private val lastNotifyHex = mutableMapOf<String, String>()
    private var nextLogId = 0L

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            viewModelScope.launch {
                handleConnectionState(gatt, status, newState)
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            viewModelScope.launch {
                handleServicesDiscovered(gatt, status)
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            viewModelScope.launch {
                handleMtuChanged(gatt, mtu)
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            val value = runCatching { characteristic.value }.getOrNull() ?: ByteArray(0)
            viewModelScope.launch {
                handleCharacteristicRead(gatt, characteristic, value, status)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            viewModelScope.launch {
                handleCharacteristicRead(gatt, characteristic, value, status)
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            val value = runCatching { characteristic.value }.getOrNull() ?: ByteArray(0)
            viewModelScope.launch {
                handleCharacteristicChanged(gatt, characteristic, value)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            viewModelScope.launch {
                handleCharacteristicChanged(gatt, characteristic, value)
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            viewModelScope.launch {
                handleCharacteristicWrite(gatt, characteristic, status)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            viewModelScope.launch {
                handleDescriptorWrite(gatt, descriptor, status)
            }
        }
    }

    init {
        viewModelScope.launch {
            repository.observeDevices()
                .catch { /* El histórico es opcional. */ }
                .collect { devices ->
                    val history = devices.map { device ->
                        GattDeviceOption(
                            address = device.address,
                            name = device.name,
                            rssi = device.avgRssi.roundToInt(),
                            fromHistory = true,
                        )
                    }.sortedByDescending { option -> option.rssi ?: -100 }
                    mutableUiState.update { it.copy(history = history) }
                }
        }
    }

    fun refreshBluetoothState() {
        val enabled = isAdapterEnabled()
        if (!enabled && mutableUiState.value.phase != GattPhase.IDLE) {
            setFailure(GattError.BLUETOOTH_OFF, null)
        } else {
            mutableUiState.update { state ->
                state.copy(
                    hasBluetooth = hasBle && adapter != null,
                    bluetoothEnabled = enabled,
                )
            }
        }
    }

    fun startScan() {
        val state = mutableUiState.value
        if (state.isScanning || state.phase == GattPhase.CONNECTING ||
            state.phase == GattPhase.DISCOVERING || state.phase == GattPhase.CONNECTED
        ) {
            return
        }
        val bluetoothAdapter = adapter
        if (!hasBle || bluetoothAdapter == null) {
            mutableUiState.update { it.copy(error = GattError.NO_BLUETOOTH) }
            return
        }
        if (!isAdapterEnabled()) {
            mutableUiState.update { it.copy(error = GattError.BLUETOOTH_OFF) }
            return
        }
        if (!hasScanPermissions()) {
            mutableUiState.update { it.copy(error = GattError.PERMISSION) }
            return
        }
        val scanner = runCatching { bluetoothAdapter.bluetoothLeScanner }.getOrNull()
        if (scanner == null) {
            mutableUiState.update { it.copy(error = GattError.NO_BLUETOOTH) }
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleScanResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach(::handleScanResult)
            }

            override fun onScanFailed(errorCode: Int) {
                scanTimer?.cancel()
                scanCallback = null
                mutableUiState.update {
                    it.copy(
                        isScanning = false,
                        error = GattError.SCAN_FAILED,
                    )
                }
            }
        }

        devicesByAddress.clear()
        lastScanUiEmission = 0L
        scanCallback = callback
        mutableUiState.update {
            it.copy(
                phase = GattPhase.IDLE,
                isScanning = true,
                discovered = emptyList(),
                error = null,
                errorStatus = null,
                notice = null,
            )
        }
        val started = runCatching {
            scanner.startScan(null, settings, callback)
        }.isSuccess
        if (!started) {
            scanCallback = null
            mutableUiState.update {
                it.copy(isScanning = false, error = GattError.SCAN_FAILED)
            }
            return
        }
        scanTimer?.cancel()
        scanTimer = viewModelScope.launch {
            delay(SCAN_DURATION_MS)
            if (mutableUiState.value.isScanning) stopScanInternal()
        }
    }

    fun stopScan() {
        stopScanInternal()
    }

    fun selectDevice(device: GattDeviceOption) {
        val phase = mutableUiState.value.phase
        if (phase == GattPhase.CONNECTING || phase == GattPhase.DISCOVERING ||
            phase == GattPhase.CONNECTED
        ) {
            return
        }
        mutableUiState.update {
            it.copy(
                phase = if (phase == GattPhase.ERROR) GattPhase.IDLE else phase,
                selected = device,
                error = null,
                errorStatus = null,
                notice = null,
            )
        }
    }

    fun connect() {
        val state = mutableUiState.value
        val selected = state.selected ?: return
        if (state.phase == GattPhase.CONNECTING || state.phase == GattPhase.DISCOVERING ||
            state.phase == GattPhase.CONNECTED
        ) {
            return
        }

        stopScanInternal()
        connectGeneration += 1
        closeGattInternal()
        retryCount = 0
        selectedAddress = selected.address
        mutableUiState.update {
            it.copy(
                phase = GattPhase.CONNECTING,
                selected = selected,
                services = emptyList(),
                mtu = null,
                error = null,
                errorStatus = null,
                notice = null,
                readLog = emptyList(),
                notificationLog = emptyList(),
                notifyingKeys = emptySet(),
                pendingNotificationKeys = emptySet(),
            )
        }
        attemptConnect(connectGeneration)
    }

    fun disconnect() {
        connectGeneration += 1
        closeGattInternal()
        mutableUiState.update {
            it.copy(
                phase = GattPhase.IDLE,
                services = emptyList(),
                mtu = null,
                error = null,
                errorStatus = null,
                notice = GattNotice.DISCONNECTED,
                notifyingKeys = emptySet(),
                pendingNotificationKeys = emptySet(),
            )
        }
    }

    fun retryConnection() {
        if (mutableUiState.value.selected == null) return
        connect()
    }

    fun readCharacteristic(key: String) {
        val gatt = currentGatt ?: return
        val characteristic = characteristicsByKey[key] ?: return
        if (!characteristic.hasProperty(BluetoothGattCharacteristic.PROPERTY_READ)) return
        val started = runCatching {
            gatt.readCharacteristic(characteristic)
        }.getOrDefault(false)
        if (!started) {
            setFailure(GattError.READ_FAILED, null)
        }
    }

    fun writeCharacteristic(key: String, payload: ByteArray, withResponse: Boolean) {
        if (payload.isEmpty()) return
        val gatt = currentGatt ?: return
        val characteristic = characteristicsByKey[key] ?: return
        val property = if (withResponse) {
            BluetoothGattCharacteristic.PROPERTY_WRITE
        } else {
            BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
        }
        if (!characteristic.hasProperty(property)) return

        pendingWritePayload[key] = payload
        val started = writeValue(
            gatt = gatt,
            characteristic = characteristic,
            value = payload,
            withResponse = withResponse,
        )
        if (!started) {
            pendingWritePayload.remove(key)
            setFailure(GattError.WRITE_FAILED, null)
        }
    }

    fun toggleNotifications(key: String) {
        val gatt = currentGatt ?: return
        val characteristic = characteristicsByKey[key] ?: return
        if (!characteristic.hasProperty(BluetoothGattCharacteristic.PROPERTY_NOTIFY) &&
            !characteristic.hasProperty(BluetoothGattCharacteristic.PROPERTY_INDICATE)
        ) {
            return
        }
        if (key in mutableUiState.value.pendingNotificationKeys) return

        val enabling = key !in mutableUiState.value.notifyingKeys
        val cccd = runCatching {
            characteristic.getDescriptor(UUID.fromString(CCCD_UUID))
        }.getOrNull()
        if (cccd == null) {
            setFailure(GattError.NO_CCCD, null)
            return
        }
        if (!runCatching {
                gatt.setCharacteristicNotification(characteristic, enabling)
            }.getOrDefault(false)
        ) {
            setFailure(GattError.NOTIFY_FAILED, null)
            return
        }

        val indicate = !characteristic.hasProperty(BluetoothGattCharacteristic.PROPERTY_NOTIFY) &&
            characteristic.hasProperty(BluetoothGattCharacteristic.PROPERTY_INDICATE)
        val value = if (enabling) {
            byteArrayOf(if (indicate) 0x02 else 0x01, 0x00)
        } else {
            byteArrayOf(0x00, 0x00)
        }

        pendingCccd[key] = PendingCccd(enabling = enabling, characteristic = characteristic)
        mutableUiState.update {
            it.copy(pendingNotificationKeys = it.pendingNotificationKeys + key)
        }
        val started = writeDescriptor(gatt, cccd, value)
        if (!started) {
            pendingCccd.remove(key)
            mutableUiState.update {
                it.copy(pendingNotificationKeys = it.pendingNotificationKeys - key)
            }
            setFailure(GattError.NOTIFY_FAILED, null)
        }
    }

    fun clearNotificationLog() {
        mutableUiState.update { it.copy(notificationLog = emptyList()) }
    }

    fun clearReadLog() {
        mutableUiState.update { it.copy(readLog = emptyList()) }
    }

    fun onNoticeShown() {
        // El aviso de reintento 133 se mantiene mientras siga conectando; los
        // demás avisos son informativos y se retiran tras mostrarse.
        if (mutableUiState.value.notice != GattNotice.RETRYING_133) {
            mutableUiState.update { it.copy(notice = null) }
        }
    }

    fun onMovedToBackground() {
        stopScanInternal()
        if (mutableUiState.value.phase != GattPhase.IDLE) {
            connectGeneration += 1
            closeGattInternal()
            mutableUiState.update {
                it.copy(
                    phase = GattPhase.IDLE,
                    services = emptyList(),
                    mtu = null,
                    error = null,
                    errorStatus = null,
                    notice = GattNotice.BACKGROUND_CLOSED,
                    notifyingKeys = emptySet(),
                    pendingNotificationKeys = emptySet(),
                )
            }
        }
    }

    fun onLeftScreen() {
        connectGeneration += 1
        closeGattInternal()
        stopScanInternal()
        mutableUiState.update {
            it.copy(
                phase = GattPhase.IDLE,
                services = emptyList(),
                mtu = null,
                notifyingKeys = emptySet(),
                pendingNotificationKeys = emptySet(),
            )
        }
    }

    private fun attemptConnect(generation: Long) {
        if (generation != connectGeneration) return
        val bluetoothAdapter = adapter
        val address = selectedAddress
        if (!hasBle || bluetoothAdapter == null) {
            setFailure(GattError.NO_BLUETOOTH, null)
            return
        }
        if (address == null) {
            setFailure(GattError.CONNECT_FAILED, null)
            return
        }
        if (!isAdapterEnabled()) {
            setFailure(GattError.BLUETOOTH_OFF, null)
            return
        }
        if (!hasConnectPermission()) {
            setFailure(GattError.PERMISSION, null)
            return
        }
        val device = runCatching {
            bluetoothAdapter.getRemoteDevice(address)
        }.getOrNull()
        if (device == null) {
            setFailure(GattError.CONNECT_FAILED, null)
            return
        }

        closeGattInternal()
        discoveryStarted = false
        val gatt = runCatching {
            device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE,
            )
        }.getOrNull()
        if (gatt == null) {
            setFailure(GattError.CONNECT_FAILED, null)
            return
        }
        currentGatt = gatt
        scheduleConnectionTimeout(generation)
    }

    private fun scheduleConnectionTimeout(generation: Long) {
        connectionTimeout?.cancel()
        connectionTimeout = viewModelScope.launch {
            delay(CONNECTION_TIMEOUT_MS)
            if (generation == connectGeneration &&
                mutableUiState.value.phase == GattPhase.CONNECTING
            ) {
                setFailure(GattError.CONNECT_TIMEOUT, null)
            }
        }
    }

    private fun handleConnectionState(gatt: BluetoothGatt, status: Int, newState: Int) {
        if (gatt !== currentGatt) {
            runCatching { gatt.close() }
            return
        }
        if (status == GATT_ERROR_133) {
            handleGatt133(gatt)
            return
        }
        if (status != BluetoothGatt.GATT_SUCCESS &&
            newState != BluetoothProfile.STATE_DISCONNECTED
        ) {
            setFailure(GattError.CONNECT_FAILED, status)
            return
        }
        when (newState) {
            BluetoothProfile.STATE_CONNECTED -> {
                connectionTimeout?.cancel()
                connectionTimeout = null
                mutableUiState.update {
                    it.copy(
                        phase = GattPhase.CONNECTING,
                        error = null,
                        errorStatus = null,
                        notice = null,
                    )
                }
                requestMtuAndDiscover(gatt, connectGeneration)
            }

            BluetoothProfile.STATE_DISCONNECTED -> {
                setFailure(GattError.DISCONNECTED, status)
            }
        }
    }

    private fun handleGatt133(gatt: BluetoothGatt) {
        if (gatt !== currentGatt) return
        closeGattInternal()
        val generation = connectGeneration
        if (retryCount < MAX_CONNECT_RETRIES) {
            retryCount += 1
            mutableUiState.update {
                it.copy(
                    phase = GattPhase.CONNECTING,
                    error = null,
                    errorStatus = null,
                    notice = GattNotice.RETRYING_133,
                )
            }
            retryJob?.cancel()
            retryJob = viewModelScope.launch {
                delay(RETRY_DELAY_MS)
                if (generation == connectGeneration) attemptConnect(generation)
            }
        } else {
            setFailure(GattError.GATT_133_FAILED, GATT_ERROR_133)
        }
    }

    private fun requestMtuAndDiscover(gatt: BluetoothGatt, generation: Long) {
        if (gatt !== currentGatt || generation != connectGeneration) return
        discoveryStarted = false
        val requested = runCatching { gatt.requestMtu(MTU_REQUEST) }.getOrDefault(false)
        if (!requested) {
            startServiceDiscovery(gatt, generation)
            return
        }
        mtuFallback?.cancel()
        mtuFallback = viewModelScope.launch {
            delay(MTU_FALLBACK_MS)
            if (generation == connectGeneration &&
                gatt === currentGatt &&
                mutableUiState.value.phase == GattPhase.CONNECTING
            ) {
                startServiceDiscovery(gatt, generation)
            }
        }
    }

    private fun handleMtuChanged(gatt: BluetoothGatt, mtu: Int) {
        if (gatt !== currentGatt) return
        mutableUiState.update { it.copy(mtu = mtu) }
        if (mutableUiState.value.phase == GattPhase.CONNECTING) {
            startServiceDiscovery(gatt, connectGeneration)
        }
    }

    private fun startServiceDiscovery(gatt: BluetoothGatt, generation: Long) {
        if (gatt !== currentGatt || generation != connectGeneration) return
        if (discoveryStarted) return
        discoveryStarted = true
        mtuFallback?.cancel()
        mtuFallback = null
        mutableUiState.update {
            it.copy(
                phase = GattPhase.DISCOVERING,
                error = null,
                errorStatus = null,
            )
        }
        discoveryTimeout?.cancel()
        discoveryTimeout = viewModelScope.launch {
            delay(DISCOVERY_TIMEOUT_MS)
            if (generation == connectGeneration &&
                mutableUiState.value.phase == GattPhase.DISCOVERING
            ) {
                setFailure(GattError.DISCOVERY_TIMEOUT, null)
            }
        }
        val started = runCatching { gatt.discoverServices() }.getOrDefault(false)
        if (!started) {
            setFailure(GattError.DISCOVERY_FAILED, null)
        }
    }

    private fun handleServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        if (gatt !== currentGatt) return
        discoveryTimeout?.cancel()
        discoveryTimeout = null
        if (status != BluetoothGatt.GATT_SUCCESS) {
            setFailure(GattError.DISCOVERY_FAILED, status)
            return
        }
        val services = runCatching { buildServices(gatt) }.getOrNull()
        if (services == null) {
            setFailure(GattError.DISCOVERY_FAILED, status)
            return
        }
        mutableUiState.update {
            it.copy(
                phase = GattPhase.CONNECTED,
                services = services,
                error = null,
                errorStatus = null,
                notice = null,
            )
        }
    }

    private fun buildServices(gatt: BluetoothGatt): List<GattServiceItem> {
        characteristicsByKey.clear()
        characteristicItemsByKey.clear()
        return gatt.services.mapIndexed { serviceIndex, service ->
            val serviceUuid = service.uuid.toString()
            val serviceKey = "$serviceUuid#$serviceIndex"
            val characteristics = service.characteristics.mapIndexed { charIndex, characteristic ->
                val uuid = characteristic.uuid.toString()
                val key = "$serviceKey/$uuid#$charIndex"
                val properties = characteristic.properties
                val item = GattCharacteristicItem(
                    key = key,
                    uuid = uuid,
                    name = GattUuids.characteristicName(uuid),
                    readable = properties and BluetoothGattCharacteristic.PROPERTY_READ != 0,
                    writable = properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0,
                    writeNoResponse = properties and
                        BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0,
                    notifiable = properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0,
                    indicatable = properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0,
                    descriptors = characteristic.descriptors.map { descriptor ->
                        val descriptorUuid = descriptor.uuid.toString()
                        GattDescriptorItem(
                            uuid = descriptorUuid,
                            name = GattUuids.descriptorName(descriptorUuid),
                        )
                    },
                )
                characteristicsByKey[key] = characteristic
                characteristicItemsByKey[key] = item
                item
            }
            GattServiceItem(
                key = serviceKey,
                uuid = serviceUuid,
                name = GattUuids.serviceName(serviceUuid),
                characteristics = characteristics,
            )
        }
    }

    private fun handleCharacteristicRead(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        status: Int,
    ) {
        if (gatt !== currentGatt) return
        val uuid = characteristic.uuid.toString()
        val key = findKey(characteristic)
        addReadLog(
            kind = if (status == BluetoothGatt.GATT_SUCCESS) {
                GattLogKind.READ
            } else {
                GattLogKind.ERROR
            },
            key = key,
            uuid = uuid,
            bytes = value,
            status = if (status == BluetoothGatt.GATT_SUCCESS) null else status,
        )
        if (status != BluetoothGatt.GATT_SUCCESS) {
            setFailure(GattError.READ_FAILED, status)
        }
    }

    private fun handleCharacteristicWrite(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        status: Int,
    ) {
        if (gatt !== currentGatt) return
        val key = findKey(characteristic)
        val value = pendingWritePayload.remove(key)
            ?: runCatching { characteristic.value }.getOrNull()
            ?: ByteArray(0)
        addReadLog(
            kind = if (status == BluetoothGatt.GATT_SUCCESS) {
                GattLogKind.WRITE
            } else {
                GattLogKind.ERROR
            },
            key = key,
            uuid = characteristic.uuid.toString(),
            bytes = value,
            status = if (status == BluetoothGatt.GATT_SUCCESS) null else status,
        )
        if (status != BluetoothGatt.GATT_SUCCESS) {
            setFailure(GattError.WRITE_FAILED, status)
        }
    }

    private fun handleCharacteristicChanged(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
    ) {
        if (gatt !== currentGatt) return
        val key = findKey(characteristic)
        val uuid = characteristic.uuid.toString()
        val hex = GattValueCodec.hex(value)
        val previous = lastNotifyHex.put(uuid, hex)
        addNotificationLog(
            key = key,
            uuid = uuid,
            bytes = value,
            changed = previous != null && previous != hex,
        )
    }

    private fun handleDescriptorWrite(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        status: Int,
    ) {
        if (gatt !== currentGatt) return
        val characteristic = runCatching { descriptor.characteristic }.getOrNull()
        val key = characteristic?.let(::findKey)
            ?: pendingCccd.keys.firstOrNull()
            ?: return
        val pending = pendingCccd.remove(key) ?: return
        if (status != BluetoothGatt.GATT_SUCCESS) {
            mutableUiState.update {
                it.copy(pendingNotificationKeys = it.pendingNotificationKeys - key)
            }
            setFailure(GattError.NOTIFY_FAILED, status)
            return
        }
        mutableUiState.update { state ->
            state.copy(
                pendingNotificationKeys = state.pendingNotificationKeys - key,
                notifyingKeys = if (pending.enabling) {
                    state.notifyingKeys + key
                } else {
                    state.notifyingKeys - key
                },
            )
        }
    }

    private fun addReadLog(
        kind: GattLogKind,
        key: String,
        uuid: String,
        bytes: ByteArray,
        status: Int?,
    ) {
        val entry = buildLogEntry(kind, key, uuid, bytes, false, status)
        mutableUiState.update { state ->
            state.copy(readLog = (state.readLog + entry).takeLast(MAX_LOG_ENTRIES))
        }
    }

    private fun addNotificationLog(
        key: String,
        uuid: String,
        bytes: ByteArray,
        changed: Boolean,
    ) {
        val entry = buildLogEntry(GattLogKind.NOTIFY, key, uuid, bytes, changed, null)
        mutableUiState.update { state ->
            state.copy(
                notificationLog = (state.notificationLog + entry)
                    .takeLast(MAX_LOG_ENTRIES),
            )
        }
    }

    private fun buildLogEntry(
        kind: GattLogKind,
        key: String,
        uuid: String,
        bytes: ByteArray,
        changed: Boolean,
        status: Int?,
    ): GattLogEntry {
        nextLogId += 1
        return GattLogEntry(
            id = nextLogId,
            at = System.currentTimeMillis(),
            kind = kind,
            characteristicUuid = uuid,
            characteristicName = characteristicItemsByKey[key]?.name
                ?: GattUuids.characteristicName(uuid),
            hex = GattValueCodec.hex(bytes),
            ascii = GattValueCodec.ascii(bytes),
            interpretation = GattValueCodec.interpret(uuid, bytes),
            changed = changed,
            status = status,
        )
    }

    private fun findKey(characteristic: BluetoothGattCharacteristic): String =
        characteristicsByKey.entries
            .firstOrNull { (_, value) -> value === characteristic }
            ?.key
            ?: characteristicsByKey.entries
                .firstOrNull { (_, value) -> value.uuid == characteristic.uuid }
                ?.key
            ?: characteristic.uuid.toString()

    private fun writeValue(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        withResponse: Boolean,
    ): Boolean {
        val writeType = if (withResponse) {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, value, writeType) ==
                BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = value
            characteristic.writeType = writeType
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun writeDescriptor(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray,
    ): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        gatt.writeDescriptor(descriptor, value) == BluetoothGatt.GATT_SUCCESS
    } else {
        @Suppress("DEPRECATION")
        descriptor.value = value
        gatt.writeDescriptor(descriptor)
    }

    private fun stopScanInternal() {
        scanTimer?.cancel()
        scanTimer = null
        scanCallback?.let { callback ->
            runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }
        }
        scanCallback = null
        publishDiscovered()
        mutableUiState.update { it.copy(isScanning = false) }
    }

    private fun handleScanResult(result: ScanResult) {
        val address = runCatching { result.device.address }.getOrNull() ?: return
        val name = BleAdvertisementParser.nameOf(result)
        val previous = devicesByAddress[address]
        devicesByAddress[address] = GattDeviceOption(
            address = address,
            name = if (name != UNKNOWN_BLE_NAME) name else previous?.name ?: name,
            rssi = result.rssi,
            fromHistory = false,
        )
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastScanUiEmission >= SCAN_UI_THROTTLE_MS) {
            lastScanUiEmission = elapsed
            publishDiscovered()
        }
    }

    private fun publishDiscovered() {
        val discovered = devicesByAddress.values
            .sortedByDescending { option -> option.rssi ?: -100 }
        mutableUiState.update { it.copy(discovered = discovered) }
    }

    private fun closeGattInternal() {
        connectionTimeout?.cancel()
        connectionTimeout = null
        discoveryTimeout?.cancel()
        discoveryTimeout = null
        mtuFallback?.cancel()
        mtuFallback = null
        retryJob?.cancel()
        retryJob = null
        val gatt = currentGatt
        currentGatt = null
        runCatching { gatt?.disconnect() }
        runCatching { gatt?.close() }
        characteristicsByKey.clear()
        characteristicItemsByKey.clear()
        pendingCccd.clear()
        pendingWritePayload.clear()
        lastNotifyHex.clear()
        discoveryStarted = false
    }

    private fun setFailure(error: GattError, status: Int?) {
        closeGattInternal()
        mutableUiState.update {
            it.copy(
                phase = GattPhase.ERROR,
                services = emptyList(),
                mtu = null,
                error = error,
                errorStatus = status,
                notice = null,
                notifyingKeys = emptySet(),
                pendingNotificationKeys = emptySet(),
            )
        }
    }

    private fun isAdapterEnabled(): Boolean =
        runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    private fun hasConnectPermission(): Boolean = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        true
    }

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
        connectGeneration += 1
        closeGattInternal()
        stopScanInternal()
        super.onCleared()
    }

    private data class PendingCccd(
        val enabling: Boolean,
        val characteristic: BluetoothGattCharacteristic,
    )

    private fun BluetoothGattCharacteristic.hasProperty(property: Int): Boolean =
        properties and property != 0

    private companion object {
        const val SCAN_DURATION_MS = 15_000L
        const val SCAN_UI_THROTTLE_MS = 300L
        const val CONNECTION_TIMEOUT_MS = 15_000L
        const val DISCOVERY_TIMEOUT_MS = 15_000L
        const val MTU_FALLBACK_MS = 2_000L
        const val RETRY_DELAY_MS = 700L
        const val MAX_CONNECT_RETRIES = 1
        const val MTU_REQUEST = 247
        const val MAX_LOG_ENTRIES = 500
        const val GATT_ERROR_133 = 133
    }
}
