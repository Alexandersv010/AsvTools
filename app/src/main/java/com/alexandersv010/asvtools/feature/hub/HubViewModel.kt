package com.alexandersv010.asvtools.feature.hub

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tasks.RunningTask
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.HubOrder
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.feature.updates.UpdateManager
import com.alexandersv010.asvtools.feature.updates.UpdateUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel del hub y de la pantalla de sección.
 *
 * Junta el catálogo (20 secciones y 119 herramientas), el estado real de Room
 * (último escaneo, última etiqueta y las acciones recientes) y las
 * preferencias de DataStore (orden de secciones y favoritas). La búsqueda se
 * hace en la pantalla, porque necesita resolver los textos traducidos.
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    scanRepository: ScanRepository,
    nfcTagRepository: NfcTagRepository,
    private val preferences: HubPreferencesRepository,
    private val updateManager: UpdateManager,
    private val taskManager: TaskManager,
) : ViewModel() {

    /** Estado de la actualización disponible, compartido con Ajustes. */
    val updateState: StateFlow<UpdateUiState> = updateManager.uiState

    /** Tareas largas en curso, visibles como tarjetas arriba del hub. */
    val tasks: StateFlow<List<RunningTask>> = taskManager.tasks

    init {
        // Comprobación en segundo plano: no bloquea el arranque y como mucho
        // se hace una vez al día.
        updateManager.checkOnLaunch()
        updateManager.refreshInstallPermission()
    }

    private val base = combine(
        scanRepository.observeLatestScan(),
        nfcTagRepository.observeLatestTag(),
    ) { scan, latestNfcTag ->
        val statuses = mapOf(
            ToolId.NETWORK_TOOLS to (
                scan?.let { entity ->
                    HubToolStatus.LastScan(
                        timestamp = entity.timestamp,
                        deviceCount = entity.deviceCount,
                    )
                } ?: HubToolStatus.Empty
                ),
            ToolId.NFC to (
                latestNfcTag?.let { tag ->
                    HubToolStatus.LastNfcTag(
                        type = tag.type,
                        summary = tag.summary,
                        timestamp = tag.timestamp,
                    )
                } ?: HubToolStatus.Empty
                ),
        )
        statuses
    }

    val uiState: StateFlow<HubUiState> = combine(
        base,
        preferences.sectionOrder,
        preferences.favoriteTools,
        preferences.recentTools,
    ) { statuses, storedOrder, favoriteKeys, recentTools ->
        val order = HubOrder.sanitize(storedOrder.map { id -> id.name })
        val sections = order.mapNotNull { id ->
            val section = HubCatalog.byId[id] ?: return@mapNotNull null
            val tool = ToolRegistry.tools.firstOrNull { it.id == id } ?: return@mapNotNull null
            HubSectionUi(section = section, tool = tool)
        }

        val recent = recentTools.mapNotNull { entry ->
            val ref = HubCatalog.byKey[entry.key] ?: return@mapNotNull null
            val sectionTitleRes = ToolRegistry.tools
                .firstOrNull { tool -> tool.id == ref.sectionId }
                ?.titleRes
                ?: return@mapNotNull null
            HubRecent(
                key = entry.key,
                titleRes = ref.tool.titleRes,
                sectionTitleRes = sectionTitleRes,
                icon = ref.tool.icon,
                route = ref.tool.route,
                openedAt = entry.openedAt,
            )
        }

        val favorites = favoriteKeys.mapNotNull { key ->
            HubCatalog.byKey[key]?.let { ref ->
                HubFavoriteTool(key = key, tool = ref.tool, sectionId = ref.sectionId)
            }
        }

        HubUiState(
            sections = sections,
            statuses = statuses,
            hasAnyData = statuses.values.any { status -> status != HubToolStatus.Empty },
            favorites = favorites,
            recent = recent,
            order = order,
            allTools = HubCatalog.sections.associate { section -> section.id to section.tools },
            totalTools = HubCatalog.totalTools,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HubUiState(
            sections = HubCatalog.sections.mapNotNull { section ->
                ToolRegistry.tools.firstOrNull { it.id == section.id }?.let { tool ->
                    HubSectionUi(section = section, tool = tool)
                }
            },
            order = HubOrder.defaultOrder(),
            allTools = HubCatalog.sections.associate { it.id to it.tools },
            totalTools = HubCatalog.totalTools,
        ),
    )

    /** Marca o desmarca una herramienta; al llegar a 4 sale la más antigua. */
    fun toggleFavorite(key: String) {
        viewModelScope.launch { preferences.toggleFavoriteTool(key) }
    }

    /** Guarda una herramienta como última abierta para «Sigue donde lo dejaste». */
    fun recordToolOpen(key: String) {
        viewModelScope.launch { preferences.recordRecentTool(key) }
    }

    /** Mueve una sección una posición y guarda el orden. */
    fun moveSection(id: ToolId, offset: Int) {
        viewModelScope.launch {
            preferences.saveOrder(HubOrder.move(uiState.value.order, id, offset))
        }
    }

    /** Vuelve al orden de fábrica. */
    fun resetOrder() {
        viewModelScope.launch { preferences.resetOrder() }
    }

    fun downloadUpdate() = updateManager.download()

    fun cancelUpdateDownload() = updateManager.cancelDownload()

    fun installUpdate() = updateManager.install()

    fun ignoreUpdate() = updateManager.ignoreAvailable()

    fun openUpdateInstallSettings() = updateManager.openInstallSettings()

    fun refreshUpdatePermission() = updateManager.refreshInstallPermission()

    fun cancelTask(taskId: String) {
        taskManager.cancel(taskId)
    }

}
