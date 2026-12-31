package com.alexandersv010.asvtools.feature.hub

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.LocalAppTheme
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.core.theme.accentSurface
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.HubGroup
import com.alexandersv010.asvtools.core.tools.HubSearch
import com.alexandersv010.asvtools.core.tools.HubTool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.tools.sectionIntroRes
import com.alexandersv010.asvtools.core.ui.components.AsvIconBadge
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.IconAction
import kotlinx.coroutines.launch

/**
 * Pantalla de una sección del hub.
 *
 * Cabecera con volver, nombre y buscador propio. Debajo, una tarjeta teñida
 * con el icono grande, el total y una frase corta. Las secciones con grupos
 * muestran filas plegables: al abrir una se despliega su cuadrícula de
 * herramientas y las demás quedan como filas finas. El buscador siempre
 * recorre todas las herramientas y enseña los resultados en plano.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubSectionScreen(
    sectionId: String,
    uiState: HubUiState,
    onBack: () -> Unit,
    onToolClick: (HubTool) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = ToolId.entries.firstOrNull { tool -> tool.name == sectionId }
    val section = id?.let { tool -> HubCatalog.byId[tool] }
    val sectionTool = id?.let { tool -> ToolRegistry.tools.firstOrNull { it.id == tool } }
    val context = LocalContext.current

    if (id == null || section == null || sectionTool == null) {
        Scaffold(
            modifier = modifier,
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    title = { Text(text = stringResource(id = R.string.hub_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back),
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            EmptyState(
                text = stringResource(id = R.string.hub_search_empty),
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    val accent = sectionAccent(id)
    val sectionTitle = stringResource(id = sectionTool.titleRes)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val favoriteKeys = remember(uiState.favorites) { uiState.favorites.map { it.key }.toSet() }
    var query by rememberSaveable { mutableStateOf("") }
    val countLabel = if (section.isGrouped) {
        stringResource(
            id = R.string.hub_section_count_groups,
            section.toolCount,
            section.groupCount,
        )
    } else {
        stringResource(id = R.string.hub_section_count, section.toolCount)
    }
    var openGroup by remember(section.id) {
        mutableIntStateOf(HubGroupMemory.openIndex(section.id, section.groupCount))
    }

    val tools = remember(query, section.tools, sectionTitle) {
        if (query.isBlank()) {
            section.tools
        } else {
            section.tools.filter { tool ->
                HubSearch.matches(
                    query = query,
                    fields = listOf(
                        context.getString(tool.titleRes),
                        context.getString(tool.descriptionRes),
                        sectionTitle,
                    ),
                )
            }
        }
    }

    val toolCard: @Composable (HubTool) -> Unit = { tool ->
        val isFavorite = tool.key in favoriteKeys
        ToolCard(
            tool = tool,
            accent = accent,
            isFavorite = isFavorite,
            onClick = { onToolClick(tool) },
            onToggleFavorite = {
                val message = favoriteNoticeText(
                    context = context,
                    favorites = uiState.favorites,
                    key = tool.key,
                )
                onToggleFavorite(tool.key)
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
        )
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
                title = { Text(text = sectionTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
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
            AsvSearchField(
                value = query,
                onValueChange = { value -> query = value },
                onClear = { query = "" },
                placeholder = stringResource(id = R.string.hub_section_search_hint),
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            )

            if (tools.isEmpty()) {
                EmptyState(
                    text = stringResource(id = R.string.hub_section_search_empty),
                    actionLabel = stringResource(id = R.string.hub_search_clear),
                    onAction = { query = "" },
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        bottom = Spacing.xl,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    item(
                        key = "section-header",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        SectionHeaderCard(
                            icon = sectionTool.icon,
                            intro = stringResource(id = sectionIntroRes(id)),
                            count = countLabel,
                            status = hubStatusText(id, uiState.statuses),
                            accent = accent,
                        )
                    }
                    if (query.isBlank() && section.isGrouped) {
                        section.groups.forEachIndexed { index, group ->
                            val expanded = index == openGroup
                            item(
                                key = "group-${group.key}",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                GroupHeaderCard(
                                    group = group,
                                    expanded = expanded,
                                    accent = accent,
                                    onClick = {
                                        val next = if (expanded) -1 else index
                                        openGroup = next
                                        HubGroupMemory.remember(section.id, next)
                                    },
                                )
                            }
                            if (expanded) {
                                items(
                                    items = group.tools,
                                    key = { tool -> tool.key },
                                ) { tool -> toolCard(tool) }
                            }
                        }
                    } else {
                        items(
                            items = tools,
                            key = { tool -> tool.key },
                        ) { tool -> toolCard(tool) }
                    }
                }
            }
        }
    }
}

/** Cabecera con el icono grande, el total y la frase corta de la sección. */
@Composable
private fun SectionHeaderCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    intro: String,
    count: String,
    status: String?,
    accent: androidx.compose.ui.graphics.Color,
) {
    val theme = LocalAppTheme.current
    val body: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (theme == ThemeMode.SERENO) Spacing.xs else Spacing.lg,
                    vertical = if (theme == ThemeMode.SERENO) Spacing.sm else Spacing.lg,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsvIconBadge(
                icon = icon,
                accent = accent,
                size = 54.dp,
                iconSize = 29.dp,
            )
            Spacer(modifier = Modifier.size(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = count,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (status != null) {
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    if (theme == ThemeMode.SERENO) {
        Column(modifier = Modifier.fillMaxWidth()) {
            body()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius.group),
        ) {
            body()
        }
    }
}

/** Fila de grupo: icono, nombre, número de herramientas y chevrón. */
@Composable
private fun GroupHeaderCard(
    group: HubGroup,
    expanded: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val sereno = theme == ThemeMode.SERENO
    val base = MaterialTheme.colorScheme.surfaceContainerLow
    val container = when {
        sereno -> Color.Transparent
        expanded -> accentSurface(accent, if (theme == ThemeMode.LUZ) 0.07f else 0.12f)
        else -> base
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius.medium),
            colors = CardDefaults.cardColors(
                containerColor = container,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (sereno) Spacing.xs else Spacing.md,
                        vertical = Spacing.md,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsvIconBadge(
                    icon = group.icon,
                    accent = accent,
                    size = 36.dp,
                    iconSize = 20.dp,
                )
                Spacer(modifier = Modifier.size(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = group.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(id = R.string.hub_section_count, group.toolCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = stringResource(
                        id = if (expanded) R.string.hub_collapse else R.string.hub_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (sereno) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Tarjeta de una herramienta con su estrella de favorita. */
@Composable
private fun ToolCard(
    tool: HubTool,
    accent: androidx.compose.ui.graphics.Color,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val sereno = theme == ThemeMode.SERENO
    val star: @Composable () -> Unit = {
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
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (sereno) 108.dp else 112.dp),
        shape = RoundedCornerShape(Radius.medium),
    ) {
        if (sereno) {
            Box(modifier = Modifier.fillMaxWidth().padding(Spacing.sm)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm, bottom = Spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsvIconBadge(
                        icon = tool.icon,
                        accent = accent,
                        size = 48.dp,
                        iconSize = 24.dp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = tool.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    star()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsvIconBadge(
                        icon = tool.icon,
                        accent = accent,
                        size = 40.dp,
                        iconSize = 22.dp,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    star()
                }
                Text(
                    text = stringResource(id = tool.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = Spacing.xs),
                )
            }
        }
    }
}
