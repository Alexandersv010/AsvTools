package com.alexandersv010.asvtools.feature.hub

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.HubOrder
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.feature.system.shortcuts.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel del hub.
 *
 * Junta el registro (14 secciones y 70 herramientas), el estado real de Room
 * (último escaneo, última etiqueta y las 5 acciones recientes) y las
 * preferencias de DataStore (orden y secciones plegadas). La búsqueda se hace
 * en la pantalla, porque necesita resolver los textos traducidos.
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    scanRepository: ScanRepository,
    nfcTagRepository: NfcTagRepository,
    private val favoritesRepository: FavoritesRepository,
    private val preferences: HubPreferencesRepository,
    toolHistoryDao: ToolHistoryDao,
) : ViewModel() {

    private val base = combine(
        scanRepository.observeLatestScan(),
        nfcTagRepository.observeLatestTag(),
        favoritesRepository.favorites,
    ) { scan, latestNfcTag, favorites ->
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

        Triple(statuses, favorites, latestNfcTag)
    }

    val uiState: StateFlow<HubUiState> = combine(
        base,
        preferences.sectionOrder,
        preferences.collapsedSections,
        toolHistoryDao.observeRecent(limit = 60),
    ) { (statuses, favorites, _), storedOrder, collapsed, history ->
        val order = HubOrder.sanitize(storedOrder.map { id -> id.name })
        val sections = order.mapNotNull { id ->
            val section = HubCatalog.byId[id] ?: return@mapNotNull null
            val tool = ToolRegistry.tools.firstOrNull { it.id == id } ?: return@mapNotNull null
            HubSectionUi(
                section = section,
                tool = tool,
                expanded = id !in collapsed,
            )
        }

        val recent = history
            .asSequence()
            .mapNotNull { entity ->
                val sectionId = entity.toolId
                    ?.let { name -> ToolId.entries.firstOrNull { id -> id.name == name } }
                    ?: return@mapNotNull null
                if (HubCatalog.byId[sectionId] == null) return@mapNotNull null
                HubRecent(
                    title = entity.title,
                    icon = sectionIcon(sectionId),
                    route = sectionRoute(sectionId),
                )
            }
            .distinctBy { item -> item.title }
            .take(5)
            .toList()

        HubUiState(
            sections = sections,
            statuses = statuses,
            hasAnyData = statuses.values.any { status -> status != HubToolStatus.Empty },
            favorites = favorites.mapNotNull { id ->
                ToolRegistry.tools.firstOrNull { tool -> tool.id == id }
            },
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
                    HubSectionUi(section = section, tool = tool, expanded = true)
                }
            },
            order = HubOrder.defaultOrder(),
            allTools = HubCatalog.sections.associate { it.id to it.tools },
            totalTools = HubCatalog.totalTools,
        ),
    )

    /** Marca o desmarca una sección; los atajos y el widget se actualizan solos. */
    fun onToggleFavorite(id: ToolId) {
        viewModelScope.launch { favoritesRepository.toggle(id) }
    }

    /** Abre o pliega una sección y guarda el estado. */
    fun setExpanded(id: ToolId, expanded: Boolean) {
        viewModelScope.launch { preferences.setCollapsed(id, collapsed = !expanded) }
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

    private fun sectionIcon(id: ToolId) =
        ToolRegistry.tools.firstOrNull { it.id == id }?.icon
            ?: HubCatalog.byId[id]?.tools?.firstOrNull()?.icon
            ?: Icons.Outlined.Settings

    private fun sectionRoute(id: ToolId): Any? =
        ToolRegistry.tools.firstOrNull { it.id == id }?.route
}
