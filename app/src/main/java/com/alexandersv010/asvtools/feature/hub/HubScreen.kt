package com.alexandersv010.asvtools.feature.hub

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Motion
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.HubTool
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.HubSectionHeader
import com.alexandersv010.asvtools.core.ui.components.IconAction
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.ToolRow
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagLabel
import com.alexandersv010.asvtools.feature.system.history.normalizeSearch
import kotlinx.coroutines.launch

/**
 * Hub de AsvTools.
 *
 * Cabecera compacta con buscador y botón de ordenar. Debajo, favoritas,
 * recientes y las 14 secciones plegables, cada una con sus herramientas.
 * El modo «Ordenar» permite arrastrar o mover con flechas y guarda el orden.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    uiState: HubUiState,
    onToolClick: (HubTool) -> Unit,
    onSectionClick: (Tool) -> Unit,
    onToggleFavorite: (ToolId) -> Unit,
    onRecentClick: (HubRecent) -> Unit,
    onExpandedChange: (ToolId, Boolean) -> Unit,
    onMoveSection: (ToolId, Int) -> Unit,
    onResetOrder: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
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

    val favoriteIds = remember(uiState.favorites) {
        uiState.favorites.map { tool -> tool.id }.toSet()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (editing) R.string.hub_order_title else R.string.hub_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    if (editing) {
                        TextButton(onClick = { editing = false }) {
                            Text(text = stringResource(id = R.string.hub_order_done))
                        }
                    } else {
                        IconAction(
                            icon = Icons.Outlined.Search,
                            description = stringResource(id = R.string.hub_search_action),
                            onClick = {
                                focusRequester.requestFocus()
                                searchFocused = true
                            },
                        )
                        IconAction(
                            icon = Icons.Outlined.DragHandle,
                            description = stringResource(id = R.string.hub_order_action),
                            onClick = { editing = true },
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
                    onClear = { query = "" },
                )

                editing -> OrderList(
                    uiState = uiState,
                    onMoveSection = onMoveSection,
                    onResetOrder = onResetOrder,
                )

                else -> HubContent(
                    uiState = uiState,
                    favoriteIds = favoriteIds,
                    onSectionClick = onSectionClick,
                    onToolClick = onToolClick,
                    onRecentClick = onRecentClick,
                    onExpandedChange = onExpandedChange,
                    onToggleFavorite = onToggleFavorite,
                    onLongPressFavorite = { sectionId ->
                        val wasFavorite = sectionId in favoriteIds
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleFavorite(sectionId)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    if (wasFavorite) {
                                        R.string.hub_favorite_removed
                                    } else {
                                        R.string.hub_favorite_added
                                    },
                                ),
                            )
                        }
                    },
                )
            }
        }
    }
}

/** Contenido normal: favoritas, recientes y secciones plegables. */
@Composable
private fun HubContent(
    uiState: HubUiState,
    favoriteIds: Set<ToolId>,
    onSectionClick: (Tool) -> Unit,
    onToolClick: (HubTool) -> Unit,
    onRecentClick: (HubRecent) -> Unit,
    onExpandedChange: (ToolId, Boolean) -> Unit,
    onToggleFavorite: (ToolId) -> Unit,
    onLongPressFavorite: (ToolId) -> Unit,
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
        if (uiState.favorites.isNotEmpty()) {
            item(key = "favorites") {
                CompactRow(
                    title = stringResource(id = R.string.hub_favorites_title),
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        items(
                            items = uiState.favorites,
                            key = { tool -> tool.id.name },
                        ) { tool ->
                            AssistChip(
                                onClick = { onSectionClick(tool) },
                                label = { Text(text = stringResource(id = tool.titleRes)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = sectionAccent(tool.id),
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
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

        items(
            items = uiState.sections,
            key = { section -> section.section.id.name },
        ) { sectionUi ->
            SectionCard(
                sectionUi = sectionUi,
                status = hubStatusText(sectionUi.section.id, uiState.statuses),
                isFavorite = sectionUi.section.id in favoriteIds,
                onSectionClick = { onSectionClick(sectionUi.tool) },
                onToggleFavorite = { onToggleFavorite(sectionUi.section.id) },
                onExpandedChange = { expanded ->
                    onExpandedChange(sectionUi.section.id, expanded)
                },
                onToolClick = onToolClick,
                onToolLongPress = { onLongPressFavorite(sectionUi.section.id) },
            )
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

/** Tarjeta ligera de una sección, plegable y con sus herramientas. */
@Composable
private fun SectionCard(
    sectionUi: HubSectionUi,
    status: String?,
    isFavorite: Boolean,
    onSectionClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onToolClick: (HubTool) -> Unit,
    onToolLongPress: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(Radius.medium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
            HubSectionHeader(
                title = stringResource(id = sectionUi.tool.titleRes),
                count = sectionUi.section.toolCount,
                expanded = sectionUi.expanded,
                accent = sectionAccent(sectionUi.section.id),
                onToggle = { onExpandedChange(!sectionUi.expanded) },
                icon = sectionUi.tool.icon,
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
                        onClick = onToggleFavorite,
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
            )

            if (status != null) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 34.dp, bottom = Spacing.xs),
                )
            }

            AnimatedVisibility(
                visible = sectionUi.expanded,
                enter = expandVertically(animationSpec = tween(Motion.SLOW)),
                exit = shrinkVertically(animationSpec = tween(Motion.FAST)),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    sectionUi.section.tools.forEach { tool ->
                        ToolRow(
                            title = stringResource(id = tool.titleRes),
                            icon = tool.icon,
                            accent = sectionAccent(sectionUi.section.id),
                            onClick = {
                                if (tool.route != null) onToolClick(tool) else onSectionClick()
                            },
                            onLongClick = onToolLongPress,
                        )
                    }
                }
            }
        }
    }
}

/** Resultados de búsqueda agrupados por sección. */
@Composable
private fun SearchResults(
    query: String,
    uiState: HubUiState,
    onToolClick: (HubTool) -> Unit,
    onClear: () -> Unit,
) {
    val context = LocalContext.current
    val normalized = normalizeSearch(query)
    val groups = uiState.allTools.entries.mapNotNull { (id, tools) ->
        val matches = tools.filter { tool ->
            normalizeSearch(context.getString(tool.titleRes)).contains(normalized) ||
                normalizeSearch(context.getString(tool.descriptionRes)).contains(normalized)
        }
        if (matches.isEmpty()) null else id to matches
    }

    if (groups.isEmpty()) {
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
        groups.forEach { (id, tools) ->
            item(key = "search-${id.name}") {
                val tool = uiState.sections.firstOrNull { it.section.id == id }?.tool
                Text(
                    text = tool?.let { section -> stringResource(id = section.titleRes) }
                        ?: id.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = sectionAccent(id),
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            items(items = tools, key = { tool -> tool.key }) { tool ->
                ToolRow(
                    title = stringResource(id = tool.titleRes),
                    description = stringResource(id = tool.descriptionRes),
                    icon = tool.icon,
                    accent = sectionAccent(id),
                    onClick = { onToolClick(tool) },
                )
            }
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
                shape = RoundedCornerShape(Radius.small),
                color = if (isDragging) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.surface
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
                        .padding(vertical = Spacing.xs, horizontal = Spacing.sm),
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

/** Texto localizado del estado de una sección. */
@Composable
private fun hubStatusText(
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
