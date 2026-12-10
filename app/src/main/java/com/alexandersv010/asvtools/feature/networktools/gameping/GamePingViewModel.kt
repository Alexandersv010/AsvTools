package com.alexandersv010.asvtools.feature.networktools.gameping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Errores del formulario de servidor propio. */
enum class GamePingFormError { NAME, HOST, PORT, DUPLICATE }

/** Estado de la pantalla de ping a juegos. */
data class GamePingUiState(
    val attemptsText: String = GamePingMath.DEFAULT_ATTEMPTS.toString(),
    val isRunning: Boolean = false,
    val completedSamples: Int = 0,
    val totalSamples: Int = 0,
    val results: List<GamePingResult> = emptyList(),
    val cancelled: Boolean = false,
    val showAddDialog: Boolean = false,
    val formError: GamePingFormError? = null,
)

/**
 * ViewModel del ping a juegos.
 *
 * Mide los servidores en serie, guarda los servidores propios en DataStore y
 * cancela el recorrido al salir de la pantalla. Los resultados no se guardan.
 */
@HiltViewModel
class GamePingViewModel @Inject constructor(
    private val client: GamePingClient,
    private val customStore: CustomGameServerStore,
) : ViewModel() {

    private val local = MutableStateFlow(GamePingUiState())

    private val customServers = customStore.servers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val uiState: StateFlow<GamePingUiState> = local.asStateFlow()

    /** Todos los servidores: el catálogo y los propios. */
    val servers: StateFlow<List<GameServer>> = combine(
        MutableStateFlow(GameServerCatalog.servers),
        customServers,
    ) { catalog, custom ->
        catalog + custom
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GameServerCatalog.servers,
    )

    private var job: Job? = null

    val attempts: Int get() = GamePingMath.clampAttempts(local.value.attemptsText.toIntOrNull() ?: 5)

    fun onAttemptsChange(value: String) {
        if (local.value.isRunning) return
        local.update { state -> state.copy(attemptsText = value.filter { char -> char.isDigit() }) }
    }

    fun start() {
        if (local.value.isRunning) return
        val total = attempts
        val targets = servers.value
        if (targets.isEmpty()) return

        local.update { state ->
            state.copy(
                isRunning = true,
                completedSamples = 0,
                totalSamples = targets.size * total,
                results = emptyList(),
                cancelled = false,
            )
        }

        job = viewModelScope.launch {
            val collected = mutableListOf<GamePingResult>()
            try {
                targets.forEach { server ->
                    val result = client.measure(server, total) {
                        local.update { state ->
                            state.copy(completedSamples = state.completedSamples + 1)
                        }
                    }
                    collected.add(result)
                    local.update { state ->
                        state.copy(results = GamePingMath.rank(collected.toList()))
                    }
                }
                local.update { state -> state.copy(isRunning = false, results = GamePingMath.rank(collected)) }
            } catch (cancelled: CancellationException) {
                local.update { state -> state.copy(isRunning = false, cancelled = true) }
                throw cancelled
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        local.update { state ->
            if (state.isRunning) state.copy(isRunning = false, cancelled = true) else state
        }
    }

    fun onScreenHidden() {
        cancel()
    }

    fun openAddDialog() {
        if (local.value.isRunning) return
        local.update { state -> state.copy(showAddDialog = true, formError = null) }
    }

    fun dismissAddDialog() {
        local.update { state -> state.copy(showAddDialog = false, formError = null) }
    }

    /** Añade un servidor propio tras validarlo. */
    fun addCustomServer(name: String, host: String, portText: String) {
        val port = portText.trim().toIntOrNull()
        val cleanName = name.trim()
        val cleanHost = host.trim()

        val error = when {
            cleanName.isEmpty() -> GamePingFormError.NAME
            !GamePingMath.isValidHost(cleanHost) -> GamePingFormError.HOST
            !GamePingMath.isValidPort(port) -> GamePingFormError.PORT
            servers.value.any { server -> server.host.equals(cleanHost, ignoreCase = true) } ->
                GamePingFormError.DUPLICATE
            else -> null
        }
        if (error != null) {
            local.update { state -> state.copy(formError = error) }
            return
        }

        viewModelScope.launch {
            customStore.save(
                GameServer(
                    id = GamePingMath.customId(cleanName, cleanHost),
                    name = cleanName,
                    host = cleanHost,
                    port = port!!,
                    zone = "Propio",
                    isCustom = true,
                ),
            )
            local.update { state -> state.copy(showAddDialog = false, formError = null) }
        }
    }

    fun removeCustomServer(server: GameServer) {
        if (!server.isCustom || local.value.isRunning) return
        viewModelScope.launch { customStore.remove(server.id) }
    }
}
