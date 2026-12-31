package com.alexandersv010.asvtools.feature.networktools.wifidirect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.aware.AttachCallback
import android.net.wifi.aware.DiscoverySession
import android.net.wifi.aware.DiscoverySessionCallback
import android.net.wifi.aware.PeerHandle
import android.net.wifi.aware.PublishConfig
import android.net.wifi.aware.PublishDiscoverySession
import android.net.wifi.aware.SubscribeConfig
import android.net.wifi.aware.SubscribeDiscoverySession
import android.net.wifi.aware.WifiAwareManager
import android.net.wifi.aware.WifiAwareSession
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.wifi.data.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de Wi-Fi Direct y Wi-Fi Aware.
 *
 * Wi-Fi Direct descubre dispositivos con `WifiP2pManager.discoverPeers` y lee
 * la lista con `requestPeers`. Wi-Fi Aware adjunta una sesión, publica el
 * servicio de AsvTools y se suscribe a él para ver otros móviles cercanos. No
 * se conecta a ningún dispositivo ni se envía nada a internet; todo se apaga
 * al salir de la pantalla.
 */
@HiltViewModel
class NearbyWifiViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: WifiScanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyWifiUiState())
    val uiState: StateFlow<NearbyWifiUiState> = _uiState.asStateFlow()

    private val p2pManager: WifiP2pManager? by lazy {
        runCatching { context.getSystemService(WifiP2pManager::class.java) }.getOrNull()
    }

    private val awareManager: WifiAwareManager? by lazy {
        runCatching { context.getSystemService(WifiAwareManager::class.java) }.getOrNull()
    }

    private var p2pChannel: WifiP2pManager.Channel? = null
    private var receiverRegistered = false
    private var awareSession: WifiAwareSession? = null
    private var publishSession: PublishDiscoverySession? = null
    private var subscribeSession: SubscribeDiscoverySession? = null
    private var active = false

    private val p2pReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> requestPeers()
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val enabled = intent.getIntExtra(
                        WifiP2pManager.EXTRA_WIFI_STATE,
                        WifiP2pManager.WIFI_P2P_STATE_DISABLED,
                    ) == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    _uiState.update { state ->
                        state.copy(
                            directAvailable = state.directAvailable && enabled,
                            isDiscovering = if (enabled) state.isDiscovering else false,
                        )
                    }
                }
            }
        }
    }

    init {
        refreshSupport()
    }

    /** Revisa hardware, permiso y el estado de Wi-Fi Direct/Aware. */
    fun refreshSupport() {
        val features = context.packageManager
        val direct = features.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) &&
            p2pManager != null
        val aware = features.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE) &&
            awareManager?.isAvailable == true
        _uiState.update { state ->
            state.copy(
                directAvailable = direct,
                awareAvailable = aware,
                permissionMissing = !scanner.hasScanPermission(),
            )
        }
    }

    fun setMode(mode: NearbyWifiMode) {
        _uiState.update { state -> state.copy(mode = mode, settingsOpen = false) }
        if (active) {
            stopDiscovery()
            start()
        }
    }

    fun openSettings() {
        _uiState.update { state -> state.copy(settingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { state -> state.copy(settingsOpen = false) }
    }

    /** Empieza la búsqueda según el modo elegido. */
    fun start() {
        refreshSupport()
        val state = _uiState.value
        if (!scanner.hasScanPermission() || !state.hasAnyHardware) return

        active = true
        _uiState.update { current ->
            current.copy(
                p2pPeers = emptyList(),
                awarePeers = emptyList(),
                message = null,
                hasSearched = true,
                awareStatus = AwareStatus.IDLE,
            )
        }

        val useDirect = state.mode != NearbyWifiMode.AWARE && state.directAvailable
        val useAware = state.mode != NearbyWifiMode.DIRECT && state.awareAvailable

        if (useDirect) startP2pDiscovery()
        if (useAware) startAwareDiscovery()
    }

    /** Repite la búsqueda con los mismos ajustes. */
    fun restart() {
        if (!active) {
            start()
            return
        }
        stopDiscovery()
        active = true
        start()
    }

    /** Para todo al salir de la pantalla o pasar a segundo plano. */
    fun stop() {
        active = false
        stopDiscovery()
    }

    private fun startP2pDiscovery() {
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: runCatching {
            manager.initialize(context.applicationContext, Looper.getMainLooper()) {
                p2pChannel = null
            }
        }.getOrNull()?.also { p2pChannel = it } ?: return

        registerP2pReceiver()
        _uiState.update { state -> state.copy(isDiscovering = true) }
        val listener = object : WifiP2pManager.ActionListener {
            override fun onSuccess() = Unit
            override fun onFailure(reason: Int) {
                _uiState.update { state ->
                    state.copy(
                        isDiscovering = false,
                        message = if (reason == WifiP2pManager.BUSY) {
                            NearbyWifiMessage.DIRECT_BUSY
                        } else {
                            NearbyWifiMessage.DIRECT_FAILED
                        },
                    )
                }
            }
        }
        runCatching { manager.discoverPeers(channel, listener) }.onFailure {
            _uiState.update { state ->
                state.copy(isDiscovering = false, message = NearbyWifiMessage.DIRECT_FAILED)
            }
        }
    }

    private fun registerP2pReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                p2pReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.isSuccess
        receiverRegistered = registered
    }

    private fun requestPeers() {
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        runCatching {
            manager.requestPeers(channel) { deviceList ->
                val peers = deviceList.deviceList.map { device -> device.toPeer() }
                _uiState.update { state -> state.copy(p2pPeers = peers) }
            }
        }
    }

    private fun startAwareDiscovery() {
        val manager = awareManager ?: return
        if (!manager.isAvailable) return

        if (awareSession != null) {
            startAwareSessions()
            return
        }

        _uiState.update { state -> state.copy(awareStatus = AwareStatus.ATTACHING) }
        val callback = object : AttachCallback() {
            override fun onAttached(session: WifiAwareSession) {
                awareSession = session
                if (!active) {
                    runCatching { session.close() }
                    awareSession = null
                    return
                }
                startAwareSessions()
            }

            override fun onAttachFailed() {
                _uiState.update { state ->
                    state.copy(
                        awareStatus = AwareStatus.FAILED,
                        message = NearbyWifiMessage.AWARE_FAILED,
                    )
                }
            }

            override fun onAwareSessionTerminated() {
                awareSession = null
                _uiState.update { state -> state.copy(awareStatus = AwareStatus.ENDED) }
            }
        }

        runCatching { manager.attach(callback, Handler(Looper.getMainLooper())) }.onFailure {
            _uiState.update { state ->
                state.copy(
                    awareStatus = AwareStatus.FAILED,
                    message = NearbyWifiMessage.AWARE_FAILED,
                )
            }
        }
    }

    private fun startAwareSessions() {
        val session = awareSession ?: return
        val handler = Handler(Looper.getMainLooper())
        val serviceName = NearbyWifiMath.DEFAULT_SERVICE_NAME
        val serviceInfo = NearbyWifiMath.DEFAULT_SERVICE_INFO.toByteArray(Charsets.UTF_8)

        val publishConfig = PublishConfig.Builder()
            .setServiceName(serviceName)
            .setServiceSpecificInfo(serviceInfo)
            .build()
        val subscribeConfig = SubscribeConfig.Builder()
            .setServiceName(serviceName)
            .setServiceSpecificInfo(serviceInfo)
            .build()

        val publishCallback = object : DiscoverySessionCallback() {
            override fun onPublishStarted(session: PublishDiscoverySession) {
                publishSession = session
                _uiState.update { state -> state.copy(awareStatus = AwareStatus.PUBLISHED) }
            }

            override fun onSessionConfigFailed() {
                _uiState.update { state ->
                    state.copy(
                        awareStatus = AwareStatus.FAILED,
                        message = NearbyWifiMessage.AWARE_FAILED,
                    )
                }
            }
        }

        val subscribeCallback = object : DiscoverySessionCallback() {
            override fun onSubscribeStarted(session: SubscribeDiscoverySession) {
                subscribeSession = session
                _uiState.update { state ->
                    state.copy(
                        awareStatus = if (state.awareStatus == AwareStatus.PUBLISHED) {
                            AwareStatus.PUBLISHED
                        } else {
                            AwareStatus.SEARCHING
                        },
                    )
                }
            }

            override fun onServiceDiscovered(
                peerHandle: PeerHandle,
                serviceSpecificInfo: ByteArray?,
                matchFilters: MutableList<ByteArray>?,
            ) {
                val info = serviceSpecificInfo
                    ?.decodeToString()
                    ?.trim()
                    ?.takeIf { text -> text.isNotEmpty() }
                val peer = AwarePeer(id = peerHandle.hashCode(), serviceInfo = info)
                _uiState.update { state ->
                    val merged = state.awarePeers.filterNot { item -> item.id == peer.id } + peer
                    state.copy(awarePeers = merged)
                }
            }

            override fun onServiceLost(peerHandle: PeerHandle, reason: Int) {
                val id = peerHandle.hashCode()
                _uiState.update { state ->
                    state.copy(awarePeers = state.awarePeers.filterNot { item -> item.id == id })
                }
            }

            override fun onSessionConfigFailed() {
                _uiState.update { state ->
                    state.copy(
                        awareStatus = AwareStatus.FAILED,
                        message = NearbyWifiMessage.AWARE_FAILED,
                    )
                }
            }
        }

        runCatching {
            session.publish(publishConfig, publishCallback, handler)
            session.subscribe(subscribeConfig, subscribeCallback, handler)
        }.onFailure {
            _uiState.update { state ->
                state.copy(
                    awareStatus = AwareStatus.FAILED,
                    message = NearbyWifiMessage.AWARE_FAILED,
                )
            }
        }
    }

    private fun stopDiscovery() {
        val manager = p2pManager
        if (manager != null && p2pChannel != null) {
            val listener = object : WifiP2pManager.ActionListener {
                override fun onSuccess() = Unit
                override fun onFailure(reason: Int) = Unit
            }
            runCatching { manager.stopPeerDiscovery(p2pChannel, listener) }
        }
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(p2pReceiver) }
            receiverRegistered = false
        }
        runCatching { publishSession?.close() }
        runCatching { subscribeSession?.close() }
        runCatching { awareSession?.close() }
        publishSession = null
        subscribeSession = null
        awareSession = null
        _uiState.update { state ->
            state.copy(isDiscovering = false, awareStatus = AwareStatus.IDLE)
        }
    }

    @Suppress("DEPRECATION")
    private fun WifiP2pDevice.toPeer(): P2pPeer = P2pPeer(
        name = NearbyWifiMath.cleanDeviceName(deviceName),
        address = NearbyWifiMath.formatAddress(deviceAddress),
        status = status,
        isGroupOwner = isGroupOwner,
        wpsPbc = wpsPbcSupported(),
        wpsKeypad = wpsKeypadSupported(),
        wpsDisplay = wpsDisplaySupported(),
        serviceDiscovery = isServiceDiscoveryCapable,
    )

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
