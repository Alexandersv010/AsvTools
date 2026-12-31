package com.alexandersv010.asvtools.feature.utilities.heatmap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Pantalla con ViewModel del mapa de calor WiFi. */
@Composable
fun WifiHeatmapRouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WifiHeatmapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WifiHeatmapScreen(
        uiState = uiState,
        onBack = onBack,
        onSelectCell = viewModel::selectCell,
        onLabelChange = viewModel::setLabel,
        onMeasure = viewModel::measureAndSave,
        onDelete = viewModel::delete,
        onClear = viewModel::clear,
        onMessageShown = viewModel::consumeMessage,
        modifier = modifier,
    )
}

/**
 * Mapa de calor WiFi sobre una cuadrícula simple.
 *
 * No hay plano real ni planos importados: se elige una celda, se mide la señal
 * de la WiFi conectada y se pinta una mancha de color. Abajo quedan la
 * leyenda, la media y las zonas flojas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiHeatmapScreen(
    uiState: WifiHeatmapUiState,
    onBack: () -> Unit,
    onSelectCell: (Int, Int) -> Unit,
    onLabelChange: (String) -> Unit,
    onMeasure: () -> Unit,
    onDelete: (HeatPoint) -> Unit,
    onClear: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    var confirmClear by remember { mutableStateOf(false) }

    val message = uiState.message
    val messageText = message?.let { notice ->
        stringResource(
            id = when (notice) {
                HeatmapMessage.NO_WIFI -> R.string.heatmap_error_no_wifi
                HeatmapMessage.SAVED -> R.string.heatmap_saved
                HeatmapMessage.DELETED -> R.string.heatmap_deleted
                HeatmapMessage.INVALID_CELL -> R.string.heatmap_error_cell
            },
        )
    }
    LaunchedEffect(message, messageText) {
        if (message != null && messageText != null) {
            snackbar.showSnackbar(messageText)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.heatmap_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (uiState.points.isNotEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(id = R.string.heatmap_clear),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "heatmap-intro") {
                Notice(text = stringResource(id = R.string.heatmap_intro))
            }

            item(key = "heatmap-grid") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.group),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(modifier = Modifier.padding(Spacing.sm)) {
                        repeat(WifiHeatmapMath.ROWS) { row ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                repeat(WifiHeatmapMath.COLUMNS) { column ->
                                    HeatCell(
                                        point = WifiHeatmapMath.pointAt(
                                            points = uiState.points,
                                            cellX = column,
                                            cellY = row,
                                        ),
                                        selected = uiState.selectedX == column &&
                                            uiState.selectedY == row,
                                        onClick = { onSelectCell(column, row) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "heatmap-measure") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.group),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Text(
                            text = if (uiState.selectedX != null) {
                                stringResource(
                                    id = R.string.heatmap_selected,
                                    uiState.selectedX + 1,
                                    (uiState.selectedY ?: 0) + 1,
                                )
                            } else {
                                stringResource(id = R.string.heatmap_pick_cell)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedTextField(
                            value = uiState.label,
                            onValueChange = onLabelChange,
                            singleLine = true,
                            label = { Text(text = stringResource(id = R.string.heatmap_label)) },
                            placeholder = {
                                Text(text = stringResource(id = R.string.heatmap_label_hint))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = onMeasure,
                            enabled = uiState.selectedX != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.heatmap_measure))
                        }
                    }
                }
            }

            item(key = "heatmap-legend") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = stringResource(id = R.string.heatmap_legend),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        LegendItem(WifiSignalLevel.GOOD, R.string.heatmap_level_good)
                        LegendItem(WifiSignalLevel.FAIR, R.string.heatmap_level_fair)
                        LegendItem(WifiSignalLevel.POOR, R.string.heatmap_level_poor)
                        LegendItem(WifiSignalLevel.VERY_POOR, R.string.heatmap_level_very_poor)
                    }
                }
            }

            item(key = "heatmap-summary") {
                val average = WifiHeatmapMath.average(uiState.points)
                val spread = WifiHeatmapMath.spreadDbm(uiState.points)
                val weak = WifiHeatmapMath.weakPoints(uiState.points)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.group),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = stringResource(id = R.string.heatmap_summary),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (uiState.points.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.heatmap_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            average?.let { value ->
                                Text(
                                    text = stringResource(id = R.string.heatmap_average, value),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            spread?.let { value ->
                                Text(
                                    text = stringResource(id = R.string.heatmap_spread, value),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (weak.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.heatmap_no_weak),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            } else {
                                Text(
                                    text = stringResource(id = R.string.heatmap_weak_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                weak.forEach { point ->
                                    Text(
                                        text = stringResource(
                                            id = R.string.heatmap_weak_line,
                                            point.label,
                                            point.rssiDbm,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.points.isNotEmpty()) {
                item(key = "heatmap-points-title") {
                    Text(
                        text = stringResource(id = R.string.heatmap_points),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                items(items = uiState.points, key = { point -> point.id }) { point ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    color = levelColor(WifiHeatmapMath.levelFor(point.rssiDbm)),
                                    shape = CircleShape,
                                ),
                        )
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = Spacing.sm),
                        )
                        Text(
                            text = stringResource(id = R.string.wifi_signal_short, point.rssiDbm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(onClick = { onDelete(point) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(text = stringResource(id = R.string.heatmap_clear_title)) },
            text = { Text(text = stringResource(id = R.string.heatmap_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClear()
                        confirmClear = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

/** Celda de la cuadrícula: fondo suave, mancha de color si hay medida. */
@Composable
private fun RowScope.HeatCell(
    point: HeatPoint?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(2.dp)
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (point != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .background(
                        color = levelColor(WifiHeatmapMath.levelFor(point.rssiDbm)),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = point.label.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = onColor(levelColor(WifiHeatmapMath.levelFor(point.rssiDbm))),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Leyenda con un punto de color y su texto. */
@Composable
private fun LegendItem(level: WifiSignalLevel, labelRes: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color = levelColor(level), shape = CircleShape),
        )
        Text(
            text = stringResource(id = labelRes),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = Spacing.xs),
        )
    }
}

/** Color de la mancha según la calidad de la señal. */
private fun levelColor(level: WifiSignalLevel): Color = when (level) {
    WifiSignalLevel.GOOD -> Color(0xFF4CAF50)
    WifiSignalLevel.FAIR -> Color(0xFFFFC107)
    WifiSignalLevel.POOR -> Color(0xFFFF9800)
    WifiSignalLevel.VERY_POOR -> Color(0xFFE53935)
}

