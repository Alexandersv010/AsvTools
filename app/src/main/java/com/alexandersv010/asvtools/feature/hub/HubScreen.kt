package com.alexandersv010.asvtools.feature.hub

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.RunningTask
import com.alexandersv010.asvtools.core.theme.LocalAppTheme
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.HubFavoritesMath
import com.alexandersv010.asvtools.core.tools.HubIntentGroups
import com.alexandersv010.asvtools.core.tools.HubIntentTarget
import com.alexandersv010.asvtools.core.tools.HubSearch
import com.alexandersv010.asvtools.core.tools.HubTool
import com.alexandersv010.asvtools.core.tools.SearchCandidate
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.IconAction
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagLabel
import com.alexandersv010.asvtools.feature.updates.UpdatePanel
import com.alexandersv010.asvtools.feature.updates.UpdateUiState
import kotlinx.coroutines.launch

/**
 * Inicio de AsvTools («Salto» + «Instrumento»).
 *
 * El buscador es la acción principal y abre una búsqueda a pantalla completa.
 * Debajo van las tareas en curso, «Sigue donde lo dejaste», favoritos y los
 * grupos por intención; «Ver las 20 secciones» despliega el índice completo.
 * Las filas son planas con líneas finas y los iconos monocromos.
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
    tasks: List<RunningTask>,
    onTaskOpen: (String) -> Unit,
    onTaskCancel: (String) -> Unit,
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
    val keyboard = LocalSoftwareKeyboardController.current

    // Al volver del instalador o del ajuste de permisos se relee el estado.
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onUpdateRefreshPermission()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val searchFocus = remember { FocusRequester() }

    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var showAllSections by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = searchOpen || editing) {
        when {
            searchOpen -> {
                searchOpen = false
                query = ""
                focusManager.clearFocus()
                keyboard?.hide()
            }

            editing -> editing = false
        }
    }

    if (searchOpen) {
        LaunchedEffect(Unit) {
            searchFocus.requestFocus()
            keyboard?.show()
        }
        FullScreenSearch(
            query = query,
            onQueryChange = { value -> query = value },
            uiState = uiState,
            focusRequester = searchFocus,
            onBack = {
                searchOpen = false
                query = ""
                focusManager.clearFocus()
                keyboard?.hide()
            },
            onToolClick = { tool ->
                onToolClick(tool)
                searchOpen = false
                query = ""
                keyboard?.hide()
            },
            onSectionClick = { sectionId ->
                onSectionClick(sectionId)
                searchOpen = false
                query = ""
                keyboard?.hide()
            },
            onToggleFavorite = { key ->
                val message = favoriteNoticeText(context, uiState.favorites, key)
                onToggleFavorite(key)
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
            snackbarHostState = snackbarHostState,
            modifier = modifier,
        )
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                title = {
                    if (editing) {
                        Text(
                            text = stringResource(id = R.string.hub_order_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    } else {
                        Column {
                            Text(
                                text = stringResource(id = R.string.hub_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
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
                            Text(
                                text = stringResource(id = R.string.hub_order_done),
                                color = MaterialTheme.colorScheme.primary,
                            )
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
        if (editing) {
            OrderList(
                uiState = uiState,
                onMoveSection = onMoveSection,
                onResetOrder = onResetOrder,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            HomeContent(
                uiState = uiState,
                updateState = updateState,
                tasks = tasks,
                showAllSections = showAllSections,
                onShowAllSectionsChange = { showAllSections = it },
                onSearchClick = { searchOpen = true },
                onTaskOpen = onTaskOpen,
                onTaskCancel = onTaskCancel,
                onSectionClick = onSectionClick,
                onToolClick = onToolClick,
                onRecentClick = onRecentClick,
                onToggleFavorite = onToggleFavorite,
                onUpdateDownload = onUpdateDownload,
                onUpdateCancel = onUpdateCancel,
                onUpdateInstall = onUpdateInstall,
                onUpdateIgnore = onUpdateIgnore,
                onUpdateOpenInstallSettings = onUpdateOpenInstallSettings,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }
}

/** Contenido normal del inicio: buscador, tareas, recientes, favoritos y grupos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeContent(
    uiState: HubUiState,
    updateState: UpdateUiState,
    tasks: List<RunningTask>,
    showAllSections: Boolean,
    onShowAllSectionsChange: (Boolean) -> Unit,
    onSearchClick: () -> Unit,
    onTaskOpen: (String) -> Unit,
    onTaskCancel: (String) -> Unit,
    onSectionClick: (ToolId) -> Unit,
    onToolClick: (HubTool) -> Unit,
    onRecentClick: (HubRecent) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onUpdateDownload: () -> Unit,
    onUpdateCancel: () -> Unit,
    onUpdateInstall: () -> Unit,
    onUpdateIgnore: () -> Unit,
    onUpdateOpenInstallSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.lg,
            end = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "search") {
            HomeSearchAction(onClick = onSearchClick)
        }

        if (tasks.isNotEmpty()) {
            item(key = "tasks") {
                HubTasksBlock(
                    tasks = tasks,
                    onTaskOpen = onTaskOpen,
                    onTaskCancel = onTaskCancel,
                )
            }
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
                ContinueBlock(
                    recent = uiState.recent,
                    onRecentClick = onRecentClick,
                )
            }
        }

        item(key = "favorites") {
            FavoritesBlock(
                favorites = uiState.favorites,
                onToolClick = onToolClick,
                onToggleFavorite = onToggleFavorite,
            )
        }

        item(key = "intents") {
            IntentGroupsBlock(
                onToolClick = onToolClick,
                onSectionClick = onSectionClick,
            )
        }

        item(key = "sections-toggle") {
            TextButton(
                onClick = { onShowAllSectionsChange(!showAllSections) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(
                        id = if (showAllSections) {
                            R.string.hub_hide_all_sections
                        } else {
                            R.string.hub_show_all_sections
                        },
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (showAllSections) {
            item(key = "sections-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.hub_sections_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = uiState.sections.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                items = uiState.sections,
                key = { sectionUi -> sectionUi.section.id.name },
            ) { sectionUi ->
                SectionRow(
                    sectionUi = sectionUi,
                    onClick = { onSectionClick(sectionUi.section.id) },
                )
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

/** Campo grande del inicio: al tocarlo se abre la búsqueda a pantalla completa. */
@Composable
private fun HomeSearchAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val shape = if (theme == ThemeMode.SERENO) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(Radius.large)
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = shape,
            color = if (theme == ThemeMode.SERENO) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = if (theme == ThemeMode.SERENO) {
                null
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Text(
                    text = stringResource(id = R.string.hub_search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (theme == ThemeMode.SERENO) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** «Sigue donde lo dejaste»: hasta tres últimas herramientas abiertas. */
@Composable
private fun ContinueBlock(
    recent: List<HubRecent>,
    onRecentClick: (HubRecent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        BlockTitle(text = stringResource(id = R.string.hub_continue_title))
        recent.forEachIndexed { index, recentItem ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(Radius.small))
                    .clickable { onRecentClick(recentItem) }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = recentItem.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = recentItem.titleRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.hub_continue_subtitle,
                            stringResource(id = recentItem.sectionTitleRes),
                            relativeTimeText(recentItem.openedAt),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (index != recent.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

/** Grupos por intención con chips que abren una herramienta o una sección. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntentGroupsBlock(
    onToolClick: (HubTool) -> Unit,
    onSectionClick: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        HubIntentGroups.groups.forEach { group ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(id = group.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    group.chips.forEach { chip ->
                        IntentChip(
                            label = stringResource(id = chip.labelRes),
                            onClick = {
                                when (val target = chip.target) {
                                    is HubIntentTarget.Tool -> {
                                        HubIntentGroups.resolve(target)?.let { ref ->
                                            onToolClick(ref.tool)
                                        }
                                    }

                                    is HubIntentTarget.Section -> onSectionClick(target.sectionId)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Chip de intención: pastilla plana, sin color de sección y con toque de 48 dp. */
@Composable
private fun IntentChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** Fila de favoritos como pastillas planas, sin tarjetas ni color de sección. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoritesBlock(
    favorites: List<HubFavoriteTool>,
    onToolClick: (HubTool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        BlockTitle(text = stringResource(id = R.string.hub_favorites_title))
        if (favorites.isEmpty()) {
            Text(
                text = stringResource(id = R.string.hub_favorites_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                favorites.forEach { favorite ->
                    Surface(
                        onClick = { onToolClick(favorite.tool) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = Spacing.md,
                                end = Spacing.xs,
                                top = Spacing.xs,
                                bottom = Spacing.xs,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = favorite.tool.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = stringResource(id = favorite.tool.titleRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconAction(
                                icon = Icons.Filled.Star,
                                description = stringResource(id = R.string.hub_favorite_remove),
                                onClick = { onToggleFavorite(favorite.key) },
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Título de bloque del inicio. */
@Composable
private fun BlockTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(bottom = Spacing.xs),
    )
}

/** Tarjeta discreta del inicio con la actualización disponible y sus acciones. */
@Composable
private fun UpdateHubCard(
    state: UpdateUiState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onIgnore: () -> Unit,
    onOpenInstallSettings: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

/** Fila plana de sección: icono monocromo, nombre, contador alineado y chevrón. */
@Composable
private fun SectionRow(
    sectionUi: HubSectionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = stringResource(
        id = R.string.hub_section_count_short,
        sectionUi.section.toolCount,
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(Radius.small))
                .clickable(onClick = onClick)
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = sectionUi.tool.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Text(
                text = stringResource(id = sectionUi.tool.titleRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = count,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(Spacing.xs))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Búsqueda a pantalla completa: campo con cursor, resultados en vivo y secciones. */
@Composable
private fun FullScreenSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    uiState: HubUiState,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onToolClick: (HubTool) -> Unit,
    onSectionClick: (ToolId) -> Unit,
    onToggleFavorite: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val favoriteKeys = remember(uiState.favorites) { uiState.favorites.map { it.key }.toSet() }
    val sectionTitles = remember(uiState.sections) {
        uiState.sections.associate { sectionUi ->
            sectionUi.section.id to sectionUi.tool.titleRes
        }
    }
    val candidates = remember(uiState.allTools, sectionTitles) {
        uiState.allTools.flatMap { (sectionId, tools) ->
            val sectionTitleRes = sectionTitles[sectionId]
            val sectionLabel = sectionTitleRes?.let { id -> context.getString(id) }.orEmpty()
            tools.map { tool ->
                SearchCandidate(
                    key = tool.key,
                    title = context.getString(tool.titleRes),
                    section = sectionLabel,
                    description = context.getString(tool.descriptionRes),
                )
            }
        }
    }
    val ranked = remember(query, candidates) { HubSearch.rank(query, candidates) }
    val hits = remember(ranked, sectionTitles) {
        ranked.mapNotNull { candidate ->
            val ref = HubCatalog.byKey[candidate.key] ?: return@mapNotNull null
            val sectionTitleRes = sectionTitles[ref.sectionId] ?: return@mapNotNull null
            SearchHit(
                sectionId = ref.sectionId,
                tool = ref.tool,
                sectionTitle = context.getString(sectionTitleRes),
            )
        }
    }
    val sectionHits = remember(query, hits, uiState.sections) {
        if (query.isBlank()) {
            emptyList()
        } else {
            val hitSections = hits.map { hit -> hit.sectionId }.toSet()
            uiState.sections.filter { sectionUi ->
                val title = context.getString(sectionUi.tool.titleRes)
                sectionUi.section.id in hitSections ||
                    HubSearch.matches(query, listOf(title))
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = Spacing.xs, end = Spacing.lg, top = Spacing.sm, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconAction(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    description = stringResource(id = R.string.action_back),
                    onClick = onBack,
                )
                AsvSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    onClear = { onQueryChange("") },
                    focusRequester = focusRequester,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
        ) {
            if (query.isBlank()) {
                item(key = "prompt") {
                    Text(
                        text = stringResource(id = R.string.hub_search_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = Spacing.lg),
                    )
                }
            } else {
                item(key = "count") {
                    Text(
                        text = stringResource(id = R.string.hub_search_results, hits.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.sm),
                    )
                }
                if (hits.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            text = stringResource(id = R.string.hub_search_empty),
                            actionLabel = stringResource(id = R.string.hub_search_clear),
                            onAction = { onQueryChange("") },
                        )
                    }
                } else {
                    itemsIndexed(
                        items = hits,
                        key = { _, hit -> hit.tool.key },
                    ) { index, hit ->
                        SearchResultRow(
                            hit = hit,
                            highlighted = index == 0,
                            isFavorite = hit.tool.key in favoriteKeys,
                            onClick = { onToolClick(hit.tool) },
                            onToggleFavorite = { onToggleFavorite(hit.tool.key) },
                        )
                    }
                }
                if (sectionHits.isNotEmpty()) {
                    item(key = "sections-title") {
                        Text(
                            text = stringResource(id = R.string.hub_search_sections_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.xs),
                        )
                    }
                    items(
                        items = sectionHits,
                        key = { sectionUi -> "search-section-${sectionUi.section.id.name}" },
                    ) { sectionUi ->
                        SearchSectionRow(
                            sectionUi = sectionUi,
                            onClick = { onSectionClick(sectionUi.section.id) },
                        )
                    }
                }
            }
        }
    }
}

/** Resultado de búsqueda: icono, nombre, sección, descripción corta y favorito. */
@Composable
private fun SearchResultRow(
    hit: SearchHit,
    highlighted: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val shape = RoundedCornerShape(Radius.medium)
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = shape,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                Color.Transparent
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = hit.tool.icon,
                    contentDescription = null,
                    tint = if (highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = hit.tool.titleRes),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${hit.sectionTitle} · ${stringResource(id = hit.tool.descriptionRes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Sección sugerida debajo de los resultados. */
@Composable
private fun SearchSectionRow(
    sectionUi: HubSectionUi,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(Radius.small))
                .clickable(onClick = onClick)
                .padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = sectionUi.tool.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = sectionUi.tool.titleRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        id = R.string.hub_section_count,
                        sectionUi.section.toolCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Resultado de búsqueda: icono, herramienta y sección debajo. */
private data class SearchHit(
    val sectionId: ToolId,
    val tool: HubTool,
    val sectionTitle: String,
)

/** Lista para ordenar: asa de arrastre y flechas accesibles. */
@Composable
private fun OrderList(
    uiState: HubUiState,
    onMoveSection: (ToolId, Int) -> Unit,
    onResetOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draggingId by remember { mutableStateOf<ToolId?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableFloatStateOf(72f) }

    LazyColumn(
        modifier = modifier,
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
                    Color.Transparent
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
                        .padding(vertical = Spacing.xs, horizontal = Spacing.xs),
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = sectionUi.tool.titleRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (sectionUi.section.isGrouped) {
                                stringResource(
                                    id = R.string.hub_section_count_groups,
                                    sectionUi.section.toolCount,
                                    sectionUi.section.groupCount,
                                )
                            } else {
                                stringResource(
                                    id = R.string.hub_section_count,
                                    sectionUi.section.toolCount,
                                )
                            },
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        item(key = "reset") {
            TextButton(
                onClick = onResetOrder,
                modifier = Modifier.padding(top = Spacing.md),
            ) {
                Text(
                    text = stringResource(id = R.string.hub_order_reset),
                    color = MaterialTheme.colorScheme.primary,
                )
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
