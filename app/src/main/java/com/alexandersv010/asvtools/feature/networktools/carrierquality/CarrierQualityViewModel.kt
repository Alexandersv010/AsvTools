package com.alexandersv010.asvtools.feature.networktools.carrierquality

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networktools.gameping.GamePingClient
import com.alexandersv010.asvtools.feature.networktools.gameping.GameServer
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestEngine
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestError
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestException
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Avisos de la pantalla de calidad por operador. */
enum class CarrierNotice { SAVED, FAILED, NO_NETWORK, DELETED }

/** Estado de la pantalla de calidad por operador. */
data class CarrierQualityUiState(
    val carrier: CarrierInfo = CarrierInfo("Operador desconocido", false, "Desconocida"),
    val hasPhonePermission: Boolean = false,
    val includeDownload: Boolean = false,
    val isMeasuring: Boolean = false,
    val phase: String = "",
    val groups: List<CarrierGroup> = emptyList(),
    val samples: List<CarrierSample> = emptyList(),
    val notice: CarrierNotice? = null,
    val deletingGroup: CarrierGroup? = null,
)

/**
 * ViewModel de la calidad por operador.
 *
 * Mide latencia y pérdida con el cliente de ping a juegos (TCP) contra un
 * destino público, añade la descarga si el dueño lo pide y guarda la muestra.
 * El historial se agrupa por operador y roaming.
 */
@HiltViewModel
class CarrierQualityViewModel @Inject constructor(
    private val repository: CarrierQualityRepository,
    private val carrierInfoProvider: CarrierInfoProvider,
    private val pingClient: GamePingClient,
    private val speedTestEngine: SpeedTestEngine,
) : ViewModel() {

    private val local = MutableStateFlow(
        CarrierQualityUiState(
            carrier = carrierInfoProvider.current(),
            hasPhonePermission = carrierInfoProvider.hasPhonePermission(),
        ),
    )

    val uiState: StateFlow<CarrierQualityUiState> = combine(
        repository.observeSamples(),
        local,
    ) { samples, state ->
        state.copy(
            samples = samples,
            groups = CarrierQualityMath.aggregate(samples),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = local.value,
    )

    private var job: Job? = null

    fun refreshCarrier() {
        local.update { state ->
            state.copy(
                carrier = carrierInfoProvider.current(),
                hasPhonePermission = carrierInfoProvider.hasPhonePermission(),
            )
        }
    }

    fun setIncludeDownload(value: Boolean) {
        if (local.value.isMeasuring) return
        local.update { state -> state.copy(includeDownload = value) }
    }

    fun measure() {
        if (local.value.isMeasuring) return
        val carrier = carrierInfoProvider.current()
        val includeDownload = local.value.includeDownload

        local.update { state ->
            state.copy(
                carrier = carrier,
                isMeasuring = true,
                phase = "Latencia",
                notice = null,
            )
        }

        job = viewModelScope.launch {
            try {
                val target = GameServer(
                    id = "carrier-target",
                    name = "Destino de medida",
                    host = TARGET_HOST,
                    port = TARGET_PORT,
                    zone = "Público",
                )
                val ping = pingClient.measure(target, ATTEMPTS) { }
                val stats = ping.stats ?: throw SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)

                val download = if (includeDownload) {
                    local.update { state -> state.copy(phase = "Descarga") }
                    withContext(Dispatchers.IO) {
                        runCatching {
                            speedTestEngine.measureDownload(SpeedTestTargets()) { }
                        }.getOrNull()
                    }
                } else {
                    null
                }

                repository.save(
                    CarrierSample(
                        id = 0L,
                        operator = carrier.operator,
                        roaming = carrier.roaming,
                        networkType = carrier.networkType,
                        latencyMs = stats.medianMs,
                        jitterMs = stats.jitterMs,
                        lossPercent = stats.lossPercent,
                        downMbps = download?.averageMbps,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                local.update { state ->
                    state.copy(isMeasuring = false, phase = "", notice = CarrierNotice.SAVED)
                }
            } catch (cancelled: CancellationException) {
                local.update { state -> state.copy(isMeasuring = false, phase = "") }
                throw cancelled
            } catch (_: Exception) {
                local.update { state ->
                    state.copy(
                        isMeasuring = false,
                        phase = "",
                        notice = CarrierNotice.NO_NETWORK,
                    )
                }
            }
        }
    }

    fun cancelMeasure() {
        job?.cancel()
        job = null
        speedTestEngine.cancelActiveTransfer()
        local.update { state ->
            if (state.isMeasuring) state.copy(isMeasuring = false, phase = "") else state
        }
    }

    fun requestDeleteGroup(group: CarrierGroup) {
        local.update { state -> state.copy(deletingGroup = group) }
    }

    fun cancelDelete() {
        local.update { state -> state.copy(deletingGroup = null) }
    }

    fun confirmDeleteGroup() {
        val group = local.value.deletingGroup ?: return
        viewModelScope.launch {
            runCatching { repository.deleteGroup(group.operator, group.roaming) }
            local.update { state ->
                state.copy(deletingGroup = null, notice = CarrierNotice.DELETED)
            }
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            runCatching { repository.deleteAll() }
            local.update { state -> state.copy(notice = CarrierNotice.DELETED) }
        }
    }

    fun dismissNotice() {
        local.update { state -> state.copy(notice = null) }
    }

    private companion object {
        const val TARGET_HOST = "1.1.1.1"
        const val TARGET_PORT = 443
        const val ATTEMPTS = 5
    }
}
