package com.alexandersv010.asvtools.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.HubOrder
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.data.local.DashboardDao
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import com.alexandersv010.asvtools.feature.hub.HubPreferencesRepository
import com.alexandersv010.asvtools.feature.system.shortcuts.FavoritesRepository
import com.alexandersv010.asvtools.feature.wifi.NetworkTransport
import com.alexandersv010.asvtools.feature.wifi.data.WifiInfoProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado de la red en el cuadro de mando. */
data class DashboardNetwork(
    val connected: Boolean,
    val ssid: String?,
    val transport: NetworkTransport?,
    val rssiDbm: Int?,
)

/** Estado del cuadro de mando. */
data class DashboardUiState(
    val loading: Boolean = true,
    val favorites: List<Tool> = emptyList(),
    val mostUsed: List<Tool> = emptyList(),
    val quickTools: List<Tool> = emptyList(),
    val sections: List<Tool> = emptyList(),
    val network: DashboardNetwork? = null,
    val lastSpeed: SpeedTestRecordEntity? = null,
    val streakDays: Int = 0,
    val bestStreak: Int = 0,
)

/**
 * ViewModel del cuadro de mando.
 *
 * Junta lo que la app ya guarda: favoritas, orden de secciones, historial de
 * velocidad, días con actividad de salud y la red conectada. Los datos de Room
 * llegan como flujos; la racha y el uso se cargan aparte. Mientras no hay
 * datos se marca [DashboardUiState.loading] y la pantalla enseña la parrilla
 * del hub, sin bloquear el arranque.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val hubPreferences: HubPreferencesRepository,
    private val speedHistoryRepository: SpeedHistoryRepository,
    private val dashboardDao: DashboardDao,
    private val toolHistoryDao: ToolHistoryDao,
    private val wifiInfoProvider: WifiInfoProvider,
) : ViewModel() {

    private val healthDays = MutableStateFlow<List<String>?>(null)
    private val mostUsedIds = MutableStateFlow<List<ToolId>>(emptyList())
    private val network = MutableStateFlow<DashboardNetwork?>(null)

    private data class Base(
        val favorites: List<ToolId>,
        val order: List<ToolId>,
        val lastSpeed: SpeedTestRecordEntity?,
        val days: List<String>?,
    )

    private val base = combine(
        favoritesRepository.favorites,
        hubPreferences.sectionOrder,
        speedHistoryRepository.observeAll(),
        healthDays,
    ) { favorites, storedOrder, speedTests, days ->
        Base(
            favorites = favorites,
            order = storedOrder,
            lastSpeed = speedTests.firstOrNull(),
            days = days,
        )
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        base,
        mostUsedIds,
        network,
    ) { combined, usedIds, networkState ->
        val favorites = combined.favorites
        val days = combined.days
        val order = HubOrder.sanitize(combined.order.map { id -> id.name })
        val sections = order.mapNotNull { id -> sectionTool(id) }
        val favoriteTools = favorites.mapNotNull { id -> sectionTool(id) }
        val usedTools = usedIds.mapNotNull { id -> sectionTool(id) }
        val quick = (favoriteTools + usedTools)
            .distinctBy { tool -> tool.id }
            .take(MAX_QUICK_ACCESS)
        val visibleDays = days
        DashboardUiState(
            loading = visibleDays == null,
            favorites = favoriteTools,
            mostUsed = usedTools,
            quickTools = quick,
            sections = sections,
            network = networkState,
            lastSpeed = combined.lastSpeed,
            streakDays = visibleDays?.let { dates ->
                DashboardMath.currentStreak(dates, LocalDate.now())
            } ?: 0,
            bestStreak = visibleDays?.let { dates ->
                DashboardMath.bestStreak(dates)
            } ?: 0,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            loading = true,
            sections = HubOrder.defaultOrder().mapNotNull { id -> sectionTool(id) },
        ),
    )

    init {
        refresh()
    }

    /** Vuelve a leer la red, la racha y las secciones más usadas. */
    fun refresh() {
        viewModelScope.launch {
            val days = runCatching {
                withContext(Dispatchers.IO) { dashboardDao.healthDays() }
            }.getOrDefault(emptyList())
            healthDays.value = days
        }
        viewModelScope.launch {
            val used = runCatching {
                withContext(Dispatchers.IO) { toolHistoryDao.mostUsedSections(limit = MAX_MOST_USED) }
            }.getOrDefault(emptyList())
            mostUsedIds.value = used.mapNotNull { usage ->
                usage.toolId?.let { name -> ToolId.entries.firstOrNull { id -> id.name == name } }
            }
        }
        viewModelScope.launch {
            network.value = withContext(Dispatchers.IO) {
                val info = runCatching { wifiInfoProvider.lookup() }.getOrNull()
                    ?: return@withContext DashboardNetwork(
                        connected = false,
                        ssid = null,
                        transport = null,
                        rssiDbm = null,
                    )
                DashboardNetwork(
                    connected = true,
                    ssid = info.ssid,
                    transport = info.transport,
                    rssiDbm = info.rssiDbm,
                )
            }
        }
    }

    private fun sectionTool(id: ToolId): Tool? =
        ToolRegistry.tools.firstOrNull { tool -> tool.id == id }

    private companion object {
        const val MAX_QUICK_ACCESS = 8
        const val MAX_MOST_USED = 4
    }
}
