package com.alexandersv010.asvtools.feature.system.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.SettingsEmpty
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsRow

/**
 * Configuración de un widget.
 *
 * Se elige el modo (una herramienta o una lista) y las herramientas, con
 * buscador. Al guardar se repinta ese widget y se cierra con el id, como pide
 * el lanzador. Cancelar deja el widget sin colocar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    initialMode: WidgetMode,
    initialTools: List<ToolId>,
    onCancel: () -> Unit,
    onSave: (WidgetMode, List<ToolId>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var selected by rememberSaveable { mutableStateOf(limitWidgetTools(initialMode, initialTools)) }
    var query by rememberSaveable { mutableStateOf("") }

    val tools = ToolRegistry.tools.filter { tool ->
        if (query.isBlank()) return@filter true
        val title = stringResource(id = tool.titleRes)
        title.contains(query, ignoreCase = true)
    }
    val maxTools = if (mode == WidgetMode.SINGLE) 1 else MAX_WIDGET_TOOLS
    val canSave = when (mode) {
        WidgetMode.SINGLE -> selected.size == 1
        WidgetMode.LIST -> selected.size in MIN_WIDGET_TOOLS..MAX_WIDGET_TOOLS
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.widget_config_title)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_cancel),
                        )
                    }
                },
            )
        },
        bottomBar = {
            Column(modifier = Modifier.padding(Spacing.lg)) {
                Text(
                    text = stringResource(
                        id = R.string.widget_config_count,
                        selected.size,
                        maxTools,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onSave(mode, limitWidgetTools(mode, selected)) },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.sm),
                ) {
                    Text(text = stringResource(id = R.string.widget_config_save))
                }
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
                bottom = Spacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "mode") {
                SettingsGroupTitle(text = stringResource(id = R.string.widget_config_mode))
            }
            item(key = "mode-chips") {
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = mode == WidgetMode.SINGLE,
                            onClick = {
                                mode = WidgetMode.SINGLE
                                selected = selected.take(1)
                            },
                            label = { Text(text = stringResource(R.string.widget_config_mode_single)) },
                        )
                        FilterChip(
                            selected = mode == WidgetMode.LIST,
                            onClick = { mode = WidgetMode.LIST },
                            label = { Text(text = stringResource(R.string.widget_config_mode_list)) },
                        )
                    }
                    SettingsHint(
                        text = stringResource(
                            id = if (mode == WidgetMode.SINGLE) {
                                R.string.widget_config_hint_single
                            } else {
                                R.string.widget_config_hint_list
                            },
                        ),
                    )
                }
            }

            item(key = "search") {
                AsvSearchField(
                    value = query,
                    onValueChange = { query = it },
                    onClear = { query = "" },
                )
            }

            if (tools.isEmpty()) {
                item(key = "empty") {
                    SettingsGroupCard {
                        SettingsEmpty(text = stringResource(id = R.string.widget_config_empty))
                    }
                }
            }

            items(items = tools, key = { tool -> tool.id.name }) { tool ->
                val checked = tool.id in selected
                SettingsGroupCard {
                    SettingsRow(
                        title = stringResource(id = tool.titleRes),
                        subtitle = stringResource(id = tool.descriptionRes),
                        onClick = {
                            selected = when {
                                checked -> selected - tool.id
                                selected.size >= maxTools -> selected
                                else -> selected + tool.id
                            }
                        },
                        trailing = {
                            if (mode == WidgetMode.SINGLE) {
                                RadioButton(selected = checked, onClick = null)
                            } else {
                                Checkbox(checked = checked, onCheckedChange = null)
                            }
                        },
                    )
                }
            }
        }
    }
}
