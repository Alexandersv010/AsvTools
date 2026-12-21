package com.alexandersv010.asvtools.feature.hub

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Motion
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.HubFavoritesMath
import com.alexandersv010.asvtools.core.tools.HubSearch
import com.alexandersv010.asvtools.core.tools.HubTool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.IconAction
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.ToolRow
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagLabel
import com.alexandersv010.asvtools.feature.updates.UpdatePanel
import com.alexandersv010.asvtools.feature.updates.UpdateUiState
import kotlinx.coroutines.launch

/**
 * Hub de AsvTools.
 *
 * Cabecera con nombre, subtítulo y accesos al cuadro de mando y a Ajustes.
 * Debajo, buscador, favoritas, recientes y las secciones en tarjetas de dos
 * columnas con su color. Tocar una tarjeta abre la pantalla de la sección. El
 * modo «Ordenar» permite arrastrar o mover con flechas y guarda el orden.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    uiState: HubUiState,
    onToolClick: (HubTool) -> Unit,
    onSectionClick: (ToolId) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecentClick: (HubRecent) -> Unit,
    onMoveSection: (ToolId, Int) -> Unit,
    onResetOrder: () -> Unit,
    onDashboardClick: () -> Unit,
    onSettingsClick: () -> Unit,
    updateState: UpdateUiState,
    onUpdateDownload: () -> Unit,
    onUpdateCancel: () -> Unit,
    onUpdateInstall: () -> Unit,
    onUpdateIgnore: () -> Unit,
    onUpdateOpenInstallSettings: () -> Unit,
    onUpdateRefreshPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // Al volver del instalador o del ajuste de permisos se relee el estado.
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onUpdateRefreshPermission()
    }
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }

    val searching = query.isNotBlank()
    BackHandler(enabled = searching || searchFocused || editing) {
        when {
            searching -> query = ""
            searchFocused -> {
                focusManager.clearFocus()
                searchFocused = false
            }

            editing -> editing = false
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (editing) {
                        Text(
                            text = stringResource(id = R.string.hub_order_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    } else {
                        Column {
                            Text(
                                text = stringResource(id = R.string.hub_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.hub_header_subtitle,
                                    uiState.totalTools,
                                    uiState.sections.size,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (editing) {
                        TextButton(onClick = { editing = false }) {
                            Text(text = stringResource(id = R.string.hub_order_done))
                        }
                    } else {
                        IconAction(
                            icon = Icons.Outlined.DragHandle,
                            description = stringResource(id = R.string.hub_order_action),
                            onClick = { editing = true },
                        )
                        IconAction(
                            icon = Icons.Outlined.Dashboard,
                            description = stringResource(id = R.string.tool_dashboard_title),
                            onClick = onDashboardClick,
                        )
                        IconAction(
                            icon = Icons.Outlined.Settings,
                            description = stringResource(
                                id = R.string.hub_settings_content_description,
                            ),
                            onClick = onSettingsClick,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!editing) {
                AsvSearchField(
                    value = query,
                    onValueChange = { value -> query = value },
                    onClear = { query = "" },
                    modifier = Modifier
                        .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                        .focusRequester(focusRequester)
                        .onFocusChanged { state -> searchFocused = state.isFocused },
                )
            }

            when {
                searching -> SearchResults(
                    query = query,
                    uiState = uiState,
                    onToolClick = onToolClick,
                    onToggleFavorite = { key ->
                        val message = favoriteNoticeText(context, uiState.favorites, key)
                        onToggleFavorite(key)
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    onClear = { query = "" },
                )

                editing -> OrderList(
                    uiState = uiState,
                    onMoveSection = onMoveSection,
                    onResetOrder = onResetOrder,
                )

                else -> HubContent(
                    uiState = uiState,
                    updateState = updateState,
                    onSectionClick = onSectionClick,
                    onToolClick = onToolClick,
                    onRecentClick = onRecentClick,
                    onUpdateDownload = onUpdateDownload,
                    onUpdateCancel = onUpdateCancel,
                    onUpdateInstall = onUpdateInstall,
                    onUpdateIgnore = onUpdateIgnore,
                    onUpdateOpenInstallSettings = onUpdateOpenInstallSettings,
                )
            }
        }
    }
}

/** Contenido normal: favoritas, recientes y secciones en dos columnas. */
@Composable
private fun HubContent(
    uiState: HubUiState,
    updateState: UpdateUiState,
    onSectionClick: (ToolId) -> Unit,
    onToolClick: (HubTool) -> Unit,
    onRecentClick: (HubRecent) -> Unit,
    onUpdateDownload: () -> Unit,
    onUpdateCancel: () -> Unit,
    onUpdateInstall: () -> Unit,
    onUpdateIgnore: () -> Unit,
    onUpdateOpenInstallSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "favorites") {
            FavoritesBlock(
                favorites = uiState.favorites,
                onToolClick = onToolClick,
            )
        }

        if (updateState.available != null) {
            item(key = "update") {
                UpdateHubCard(
                    state = updateState,
                    onDownload = onUpdateDownload,
                    onCancel = onUpdateCancel,
                    onInstall = onUpdateInstall,
                    onIgnore = onUpdateIgnore,
                    onOpenInstallSettings = onUpdateOpenInstallSettings,
                )
            }
        }

        if (uiState.recent.isNotEmpty()) {
            item(key = "recent") {
                CompactRow(title = stringResource(id = R.string.hub_recent_title)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        items(items = uiState.recent, key = { recent -> recent.title }) { recent ->
                            AssistChip(
                                onClick = { onRecentClick(recent) },
                                label = {
                                    Text(
                                        text = recent.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = recent.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "sections-header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.hub_sections_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = uiState.sections.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(
            items = uiState.sections.chunked(2),
            key = { row -> row.joinToString(separator = "|") { item -> item.section.id.name } },
        ) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                row.forEach { sectionUi ->
                    SectionCard(
                        sectionUi = sectionUi,
                        modifier = Modifier.weight(1f),
                        onClick = { onSectionClick(sectionUi.section.id) },
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "footer") {
            HubFooter(
                hasAnyData = uiState.hasAnyData,
                totalTools = uiState.totalTools,
                sectionCount = uiState.sections.size,
            )
        }
    }
}

/** Tarjeta discreta del hub con la actualización disponible y sus acciones. */
@Composable
private fun UpdateHubCard(
    state: UpdateUiState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onIgnore: () -> Unit,
    onOpenInstallSettings: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(id = R.string.hub_update_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(Spacing.xs))
            UpdatePanel(
                state = state,
                onDownload = onDownload,
                onCancel = onCancel,
                onInstall = onInstall,
                onIgnore = onIgnore,
                onOpenInstallSettings = onOpenInstallSettings,
            )
        }
    }
}

/** Fila de hasta cuatro favoritas; si no hay, una pista corta. */
@Composable
private fun FavoritesBlock(
    favorites: List<HubFavoriteTool>,
    onToolClick: (HubTool) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.hub_favorites_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Spacing.xs),
        )
        if (favorites.isEmpty()) {
            Text(
                text = stringResource(id = R.string.hub_favorites_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                favorites.forEach { favorite ->
                    FavoriteTile(
                        favorite = favorite,
                        modifier = Modifier.weight(1f),
                        onClick = { onToolClick(favorite.tool) },
                    )
                }
                repeat(HubFavoritesMath.MAX_FAVORITES - favorites.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Acceso grande con icono teñido y nombre de una herramienta favorita. */
@Composable
private fun FavoriteTile(
    favorite: HubFavoriteTool,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = sectionAccent(favorite.sectionId)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.small))
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(Radius.medium))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = favorite.tool.icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = stringResource(id = favorite.tool.titleRes),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Título de fila compacta con su contenido horizontal. */
@Composable
private fun CompactRow(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Spacing.xs),
        )
        content()
    }
}

/** Tarjeta de sección en dos columnas, con su icono y su color. */
@Composable
private fun SectionCard(
    sectionUi: HubSectionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = sectionAccent(sectionUi.section.id)
    val shape = RoundedCornerShape(Radius.group)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = accent.copy(alpha = 0.12f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .height(104.dp)
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Radius.small))
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = sectionUi.tool.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(
                        id = R.string.hub_section_count_short,
                        sectionUi.section.toolCount,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(id = sectionUi.tool.titleRes),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Resultado de búsqueda: icono, herramienta y sección debajo. */
private data class SearchHit(
    val sectionId: ToolId,
    val tool: HubTool,
    val sectionTitle: String,
)

/** Resultados de búsqueda en las 119 herramientas. */
@Composable
private fun SearchResults(
    query: String,
    uiState: HubUiState,
    onToolClick: (HubTool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onClear: () -> Unit,
) {
    val context = LocalContext.current
    val favoriteKeys = remember(uiState.favorites) { uiState.favorites.map { it.key }.toSet() }
    val hits = uiState.allTools.flatMap { (id, tools) ->
        val sectionTitle = ToolRegistry.tools.firstOrNull { tool -> tool.id == id }
            ?.let { tool -> context.getString(tool.titleRes) }
            ?: id.name
        tools.mapNotNull { tool ->
            val matches = HubSearch.matches(
                query = query,
                fields = listOf(
                    context.getString(tool.titleRes),
                    sectionTitle,
                    context.getString(tool.descriptionRes),
                ),
            )
            if (matches) SearchHit(sectionId = id, tool = tool, sectionTitle = sectionTitle) else null
        }
    }

    if (hits.isEmpty()) {
        EmptyState(
            text = stringResource(id = R.string.hub_search_empty),
            actionLabel = stringResource(id = R.string.hub_search_clear),
            onAction = onClear,
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(items = hits, key = { hit -> hit.tool.key }) { hit ->
            val isFavorite = hit.tool.key in favoriteKeys
            ToolRow(
                title = stringResource(id = hit.tool.titleRes),
                description = hit.sectionTitle,
                icon = hit.tool.icon,
                accent = sectionAccent(hit.sectionId),
                onClick = { onToolClick(hit.tool) },
                trailing = {
                    IconAction(
                        icon = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        description = stringResource(
                            id = if (isFavorite) {
                                R.string.hub_favorite_remove
                            } else {
                                R.string.hub_favorite_add
                            },
                        ),
                        onClick = { onToggleFavorite(hit.tool.key) },
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
            )
        }
    }
}

/** Lista para ordenar: asa de arrastre y flechas accesibles. */
@Composable
private fun OrderList(
    uiState: HubUiState,
    onMoveSection: (ToolId, Int) -> Unit,
    onResetOrder: () -> Unit,
) {
    var draggingId by remember { mutableStateOf<ToolId?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableFloatStateOf(72f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        item(key = "hint") {
            Notice(text = stringResource(id = R.string.hub_order_hint))
        }

        itemsIndexed(
            items = uiState.sections,
            key = { _, section -> section.section.id.name },
        ) { index, sectionUi ->
            val id = sectionUi.section.id
            val isDragging = draggingId == id
            Surface(
                shape = RoundedCornerShape(Radius.group),
                color = if (isDragging) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .onSizeChanged { size -> rowHeight = size.height.toFloat() }
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragging) dragOffset else 0f },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.xs, horizontal = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DragHandle,
                        contentDescription = stringResource(id = R.string.hub_order_handle),
                        modifier = Modifier
                            .size(48.dp)
                            .padding(Spacing.md)
                            .pointerInput(id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = id
                                        dragOffset = 0f
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        if (dragOffset > rowHeight * 0.6f) {
                                            onMoveSection(id, 1)
                                            dragOffset = 0f
                                        } else if (dragOffset < -rowHeight * 0.6f) {
                                            onMoveSection(id, -1)
                                            dragOffset = 0f
                                        }
                                    },
                                )
                            },
                    )
                    Icon(
                        imageVector = sectionUi.tool.icon,
                        contentDescription = null,
                        tint = sectionAccent(id),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = sectionUi.tool.titleRes),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.hub_section_count,
                                sectionUi.section.toolCount,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconAction(
                        icon = Icons.Outlined.ArrowUpward,
                        description = stringResource(id = R.string.hub_order_up),
                        enabled = index > 0,
                        onClick = { onMoveSection(id, -1) },
                    )
                    IconAction(
                        icon = Icons.Outlined.ArrowDownward,
                        description = stringResource(id = R.string.hub_order_down),
                        enabled = index < uiState.sections.lastIndex,
                        onClick = { onMoveSection(id, 1) },
                    )
                }
            }
        }

        item(key = "reset") {
            TextButton(
                onClick = onResetOrder,
                modifier = Modifier.padding(top = Spacing.md),
            ) {
                Text(text = stringResource(id = R.string.hub_order_reset))
            }
        }
    }
}

/** Mensaje del aviso al marcar o desmarcar una favorita. */
internal fun favoriteNoticeText(
    context: Context,
    favorites: List<HubFavoriteTool>,
    key: String,
): String = when {
    favorites.any { favorite -> favorite.key == key } ->
        context.getString(R.string.hub_favorite_removed)

    favorites.size >= HubFavoritesMath.MAX_FAVORITES ->
        context.getString(
            R.string.hub_favorite_full,
            context.getString(favorites.first().tool.titleRes),
        )

    else -> context.getString(R.string.hub_favorite_added)
}

/** Texto localizado del estado de una sección. */
@Composable
internal fun hubStatusText(
    id: ToolId,
    statuses: Map<ToolId, HubToolStatus>,
): String? = when (val status = statuses[id]) {
    null, HubToolStatus.Empty -> null

    is HubToolStatus.LastScan -> stringResource(
        id = R.string.hub_status_last_scan,
        relativeTimeText(status.timestamp),
        status.deviceCount,
    )

    is HubToolStatus.LastNfcTag -> stringResource(
        id = R.string.hub_status_last_nfc,
        nfcTagLabel(type = status.type, summary = status.summary),
        relativeTimeText(status.timestamp),
    )
}

/** Pie discreto: pista cuando no hay datos y versión de la app. */
@Composable
private fun HubFooter(hasAnyData: Boolean, totalTools: Int, sectionCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                id = R.string.hub_tools_count,
                totalTools,
                sectionCount,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!hasAnyData) {
            Text(
                text = stringResource(id = R.string.hub_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = stringResource(
                id = R.string.settings_version_label,
                BuildConfig.VERSION_NAME,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
