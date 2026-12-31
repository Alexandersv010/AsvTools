package com.alexandersv010.asvtools.feature.networktools.wol

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Avisos breves de la pantalla. */
enum class WolNotice { SENT, SEND_FAILED, SAVED, DELETED, SAVE_FAILED }

/** Estado de la pantalla Wake-on-LAN. */
data class WolUiState(
    val devices: List<WolDevice> = emptyList(),
    val suggestedBroadcast: String = "255.255.255.255",
    val notice: WolNotice? = null,
    val editing: WolDevice? = null,
    val showEditor: Boolean = false,
    val deleting: WolDevice? = null,
    val wakingId: Long? = null,
)

/**
 * ViewModel de Wake-on-LAN.
 *
 * Lee los equipos de Room, propone la difusión de la red WiFi actual y envía
 * el paquete mágico. No guarda nada fuera de la tabla `wol_devices`.
 */
@HiltViewModel
class WolViewModel @Inject constructor(
    private val repository: WolRepository,
    private val sender: WolSender,
    private val networkInfoProvider: NetworkInfoProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val prefillName: String = savedStateHandle.get<String>("name").orEmpty().trim()
    private val prefillMac: String? = WolMath.normalizeMac(savedStateHandle.get<String>("mac"))
    private var prefillHandled = false

    private val local = MutableStateFlow(WolUiState())

    val uiState: StateFlow<WolUiState> = combine(
        repository.observeDevices(),
        local,
    ) { devices, state ->
        state.copy(devices = devices)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WolUiState(),
    )

    init {
        refreshBroadcast()
    }

    /** Calcula la difusión de la red WiFi actual (o 255.255.255.255). */
    fun refreshBroadcast() {
        viewModelScope.launch {
            val broadcast = withContext(Dispatchers.IO) {
                when (val result = networkInfoProvider.lookup()) {
                    is NetworkLookupResult.Available -> WolMath.broadcastOrDefault(
                        ip = result.snapshot.localIp,
                        prefixLength = result.snapshot.prefixLength,
                    )

                    else -> WolMath.broadcastOrDefault(null, null)
                }
            }
            local.update { state -> state.copy(suggestedBroadcast = broadcast) }
            openPrefillIfNeeded()
        }
    }

    /** Abre el editor con el equipo del mapa de topología una sola vez. */
    private fun openPrefillIfNeeded() {
        if (prefillHandled) return
        val mac = prefillMac ?: return
        prefillHandled = true
        local.update { state ->
            state.copy(
                showEditor = true,
                editing = WolDevice(
                    id = 0L,
                    name = prefillName.ifBlank { mac },
                    mac = mac,
                    broadcast = state.suggestedBroadcast,
                    port = WolMath.DEFAULT_PORT,
                ),
            )
        }
    }

    fun openNewDevice() {
        local.update { state ->
            state.copy(
                showEditor = true,
                editing = WolDevice(
                    id = 0L,
                    name = "",
                    mac = "",
                    broadcast = state.suggestedBroadcast,
                    port = WolMath.DEFAULT_PORT,
                ),
            )
        }
    }

    fun openEditor(device: WolDevice) {
        local.update { state -> state.copy(showEditor = true, editing = device) }
    }

    fun dismissEditor() {
        local.update { state -> state.copy(showEditor = false, editing = null) }
    }

    /** Guarda un equipo ya validado por la pantalla. */
    fun save(device: WolDevice) {
        viewModelScope.launch {
            val saved = runCatching { repository.save(device) }.isSuccess
            local.update { state ->
                state.copy(
                    showEditor = false,
                    editing = null,
                    notice = if (saved) WolNotice.SAVED else WolNotice.SAVE_FAILED,
                )
            }
        }
    }

    fun requestDelete(device: WolDevice) {
        local.update { state -> state.copy(deleting = device) }
    }

    fun cancelDelete() {
        local.update { state -> state.copy(deleting = null) }
    }

    fun confirmDelete() {
        val device = local.value.deleting ?: return
        viewModelScope.launch {
            val deleted = runCatching { repository.delete(device.id) }.isSuccess
            local.update { state ->
                state.copy(
                    deleting = null,
                    notice = if (deleted) WolNotice.DELETED else WolNotice.SAVE_FAILED,
                )
            }
        }
    }

    /** Envía el paquete mágico; [alsoPort7] añade el puerto clásico 7. */
    fun wake(device: WolDevice, alsoPort7: Boolean) {
        if (local.value.wakingId != null) return
        local.update { state -> state.copy(wakingId = device.id, notice = null) }

        viewModelScope.launch {
            val sent = sender.send(
                mac = device.mac,
                broadcast = device.broadcast,
                port = device.port,
                alsoPort7 = alsoPort7,
            )
            local.update { state ->
                state.copy(
                    wakingId = null,
                    notice = if (sent) WolNotice.SENT else WolNotice.SEND_FAILED,
                )
            }
        }
    }

    fun dismissNotice() {
        local.update { state -> state.copy(notice = null) }
    }
}
