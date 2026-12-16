package com.alexandersv010.asvtools.feature.stl

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import com.alexandersv010.asvtools.feature.printers.PrinterFormat
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.PrinterVolume
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StlToolScreen(
    tool: StlTool,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StlViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val pickFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.loadFromUri(uri)
    }
    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        viewModel.onSaveResult(uri)
    }
    val pending = uiState.exportQueue.firstOrNull()
    LaunchedEffect(pending?.id) {
        if (pending != null) createDocument.launch(pending.fileName)
    }
    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        viewModel.clearNotice()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = tool.titleRes)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.showSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.stl_settings_title),
                        )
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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "stl-intro") {
                Notice(text = stringResource(id = tool.introRes))
            }
            item(key = "stl-pick") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Button(
                        onClick = { pickFile.launch(arrayOf("*/*")) },
                        enabled = !uiState.loading && !uiState.saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (uiState.mesh == null) R.string.stl_pick_file else R.string.stl_pick_other,
                            ),
                        )
                    }
                    if (uiState.loading) {
                        LinearProgressIndicator(
                            progress = { uiState.loadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.stl_loading_percent,
                                (uiState.loadProgress * 100f).toInt().coerceIn(0, 100),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    uiState.fileName?.let { fileName ->
                        val parts = buildList {
                            add(fileName)
                            uiState.sourceLabel?.let { label -> add(label) }
                            uiState.fileSizeBytes?.let { size -> add(PrinterFormat.bytes(size)) }
                        }
                        SettingsHint(text = parts.joinToString(" · "))
                    }
                }
            }
            uiState.error?.let { error ->
                item(key = "stl-error") {
                    Notice(text = stringResource(id = errorTextRes(error)))
                }
            }
            if (uiState.saving) {
                item(key = "stl-saving") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(id = R.string.stl_saving),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val mesh = uiState.mesh
            if (mesh != null) {
                val displayPreview = when (tool) {
                    StlTool.VIEWER, StlTool.CONVERT -> uiState.preview
                    StlTool.REPAIR -> uiState.repairPreview ?: uiState.preview
                    StlTool.TRANSFORM -> if (uiState.transformError == null && uiState.transformPreview != null) {
                        uiState.transformPreview
                    } else {
                        uiState.preview
                    }

                    StlTool.CUT -> if (uiState.cutError == null && uiState.cutPreview != null) {
                        uiState.cutPreview
                    } else {
                        uiState.preview
                    }
                }
                val displayBounds = when (tool) {
                    StlTool.VIEWER, StlTool.CONVERT -> uiState.stats?.bounds
                    StlTool.REPAIR -> uiState.repairStats?.bounds ?: uiState.stats?.bounds
                    StlTool.TRANSFORM -> uiState.transformBounds ?: uiState.stats?.bounds
                    StlTool.CUT -> uiState.cutPreview?.let { preview -> TriangleMesh(preview.positions).bounds() }
                        ?: uiState.stats?.bounds
                } ?: mesh.bounds()

                item(key = "stl-viewer") {
                    MeshViewerCard(
                        preview = displayPreview,
                        bounds = displayBounds,
                        viewMode = uiState.viewMode,
                        showGrid = uiState.showGrid,
                        showAxes = uiState.showAxes,
                        material = uiState.material,
                        frameRequest = uiState.frameRequest,
                        onChangeMode = viewModel::setViewMode,
                        onFrame = viewModel::resetView,
                    )
                }

                when (tool) {
                    StlTool.VIEWER -> {
                        val stats = uiState.stats
                        if (stats != null) {
                            item(key = "stl-viewer-stats") {
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    StatsCard(
                                        stats = stats,
                                        material = uiState.material,
                                        diameterMm = uiState.diameterMm,
                                        fileName = uiState.fileName,
                                        fileSizeBytes = uiState.fileSizeBytes,
                                        sourceLabel = uiState.sourceLabel,
                                    )
                                    StatsNotices(stats = stats, volume = uiState.volume)
                                }
                            }
                        }
                    }

                    StlTool.REPAIR -> {
                        item(key = "stl-repair-run") {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Button(
                                    onClick = viewModel::runRepair,
                                    enabled = !uiState.repairing && !uiState.saving && uiState.exportQueue.isEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = if (uiState.repairing) R.string.stl_repair_running else R.string.stl_repair_run,
                                        ),
                                    )
                                }
                                if (uiState.repairing) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                        uiState.repairReport?.let { report ->
                            item(key = "stl-repair-report") {
                                RepairReportCard(report = report)
                            }
                            item(key = "stl-repair-notes") {
                                RepairRemainingNotices(report = report)
                            }
                        }
                        if (uiState.repairReport == null && !uiState.repairing) {
                            item(key = "stl-repair-hint") {
                                SettingsHint(text = stringResource(id = R.string.stl_repair_need_run))
                            }
                        }
                        uiState.repairStats?.let { repairedStats ->
                            item(key = "stl-repair-stats") {
                                StatsCard(
                                    stats = repairedStats,
                                    material = uiState.material,
                                    diameterMm = uiState.diameterMm,
                                )
                            }
                        }
                        if (uiState.repairMesh != null) {
                            item(key = "stl-repair-save") {
                                SaveBlock(
                                    label = stringResource(id = R.string.stl_repair_save),
                                    enabled = uiState.repairReport != null && !uiState.saving && uiState.exportQueue.isEmpty(),
                                    onClick = viewModel::saveRepaired,
                                )
                            }
                        }
                    }

                    StlTool.TRANSFORM -> {
                        item(key = "stl-transform-form") {
                            TransformForm(
                                state = uiState,
                                onScaleMode = viewModel::setScaleMode,
                                onScalePercent = viewModel::setScalePercent,
                                onScaleDimension = viewModel::setScaleDimension,
                                onScaleTarget = viewModel::setScaleTarget,
                                onLock = viewModel::setLockProportions,
                                onRotX = viewModel::setRotX,
                                onRotY = viewModel::setRotY,
                                onRotZ = viewModel::setRotZ,
                                onDropToBed = viewModel::setDropToBed,
                                onCenterXY = viewModel::setCenterXY,
                            )
                        }
                        item(key = "stl-transform-result") {
                            val error = uiState.transformError
                            val bounds = uiState.transformBounds
                            val original = uiState.stats?.bounds
                            when {
                                error != null -> Notice(text = stringResource(id = R.string.stl_transform_error))
                                bounds != null && original != null -> TransformPreviewCard(
                                    original = original,
                                    transformed = bounds,
                                    volumeCm3 = uiState.transformVolumeCm3,
                                    material = uiState.material,
                                    diameterMm = uiState.diameterMm,
                                )
                            }
                        }
                        item(key = "stl-transform-save") {
                            SaveBlock(
                                label = stringResource(id = R.string.stl_transform_save),
                                enabled = uiState.transformPreview != null &&
                                    uiState.transformError == null &&
                                    !uiState.saving &&
                                    uiState.exportQueue.isEmpty(),
                                onClick = viewModel::saveTransformed,
                            )
                        }
                    }

                    StlTool.CUT -> {
                        item(key = "stl-cut-form") {
                            CutForm(
                                state = uiState,
                                onAxis = viewModel::setCutAxis,
                                onValue = viewModel::setCutValue,
                                onCap = viewModel::setCutCap,
                                onChoice = viewModel::setCutChoice,
                            )
                        }
                        val cutError = uiState.cutError
                        val cutResult = uiState.cutResult
                        if (cutError != null) {
                            item(key = "stl-cut-error") {
                                Notice(
                                    text = stringResource(
                                        id = when (cutError) {
                                            StlCutError.INVALID_VALUE -> R.string.stl_cut_error_value
                                            StlCutError.OUTSIDE_MODEL -> R.string.stl_cut_error_outside
                                        },
                                    ),
                                )
                            }
                        } else if (cutResult != null) {
                            item(key = "stl-cut-preview") {
                                CutPreviewCard(
                                    result = cutResult,
                                    choice = uiState.cutChoice,
                                    negativeStats = uiState.cutNegStats,
                                    positiveStats = uiState.cutPosStats,
                                    material = uiState.material,
                                    diameterMm = uiState.diameterMm,
                                )
                            }
                        }
                        val canSave = cutResult != null &&
                            cutError == null &&
                            when (uiState.cutChoice) {
                                StlCutChoice.NEGATIVE -> cutResult.negative != null
                                StlCutChoice.POSITIVE -> cutResult.positive != null
                                StlCutChoice.BOTH -> cutResult.negative != null && cutResult.positive != null
                            } &&
                            !uiState.saving &&
                            uiState.exportQueue.isEmpty()
                        item(key = "stl-cut-save") {
                            SaveBlock(
                                label = stringResource(
                                    id = when (uiState.cutChoice) {
                                        StlCutChoice.NEGATIVE -> R.string.stl_cut_save_negative
                                        StlCutChoice.POSITIVE -> R.string.stl_cut_save_positive
                                        StlCutChoice.BOTH -> R.string.stl_cut_save_both
                                    },
                                ),
                                enabled = canSave,
                                onClick = viewModel::saveCut,
                            )
                        }
                    }

                    StlTool.CONVERT -> {
                        item(key = "stl-convert-form") {
                            ConvertForm(
                                state = uiState,
                                onFormat = viewModel::setConvertFormat,
                                onJoinParts = viewModel::setJoinParts,
                            )
                        }
                        item(key = "stl-convert-save") {
                            SaveBlock(
                                label = stringResource(id = R.string.stl_convert_action),
                                enabled = uiState.mesh != null &&
                                    !(uiState.is3mf && uiState.convertFormat == ConvertFormat.THREE_MF) &&
                                    !uiState.saving &&
                                    uiState.exportQueue.isEmpty(),
                                onClick = viewModel::saveConverted,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.showSettings) {
            StlSettingsSheet(
                material = uiState.material,
                diameterMm = uiState.diameterMm,
                volume = uiState.volume,
                onMaterial = viewModel::setMaterial,
                onDiameter = viewModel::setDiameter,
                onSaveVolume = viewModel::saveVolume,
                onDismiss = { viewModel.showSettings(false) },
            )
        }
    }
}

private fun errorTextRes(error: MeshError): Int = when (error) {
    MeshError.UNREADABLE -> R.string.stl_error_unreadable
    MeshError.NOT_MODEL -> R.string.stl_error_not_model
    MeshError.CORRUPTED -> R.string.stl_error_corrupted
}

@Composable
internal fun SaveBlock(label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = label)
        }
        SettingsHint(text = stringResource(id = R.string.stl_save_hint))
    }
}

@Composable
internal fun StatsCard(
    stats: MeshStats,
    material: FilamentMaterial,
    diameterMm: Double,
    fileName: String? = null,
    fileSizeBytes: Long? = null,
    sourceLabel: String? = null,
) {
    val weight = remember(stats.volumeCm3, material, diameterMm) {
        MeshAnalysis.estimatedWeightGrams(stats.volumeCm3, material, diameterMm)
    }
    val meshText = if (stats.watertight) {
        stringResource(id = R.string.stl_mesh_closed)
    } else {
        buildString {
            append(stringResource(id = R.string.stl_mesh_open, stats.boundaryEdges))
            if (stats.nonManifoldEdges > 0) {
                append(" · ")
                append(stringResource(id = R.string.stl_mesh_nonmanifold, stats.nonManifoldEdges))
            }
            if (stats.inconsistentEdges > 0) {
                append(" · ")
                append(stringResource(id = R.string.stl_mesh_inconsistent, stats.inconsistentEdges))
            }
        }
    }
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.stl_stats_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            fileName?.let { name ->
                DataRow(
                    label = stringResource(id = R.string.stl_stats_file),
                    value = name,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
            sourceLabel?.let { label ->
                DataRow(
                    label = stringResource(id = R.string.stl_stats_source),
                    value = label,
                )
            }
            fileSizeBytes?.let { size ->
                DataRow(
                    label = stringResource(id = R.string.stl_stats_size),
                    value = PrinterFormat.bytes(size),
                )
            }
            DataRow(
                label = stringResource(id = R.string.stl_stats_dimensions),
                value = StlFormat.size(stats.bounds),
                modifier = if (fileName == null) Modifier.padding(top = Spacing.xs) else Modifier,
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_triangles),
                value = stats.triangleCount.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_vertices),
                value = stats.vertexCount.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_volume),
                value = stringResource(
                    id = R.string.stl_value_cm3,
                    StlFormat.number(stats.volumeCm3, 2),
                ),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_area),
                value = stringResource(
                    id = R.string.stl_value_cm2,
                    StlFormat.number(stats.surfaceAreaCm2, 2),
                ),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_weight),
                value = stringResource(
                    id = R.string.stl_value_grams,
                    StlFormat.number(weight, 2),
                ),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_mesh),
                value = meshText,
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_normals),
                value = stringResource(
                    id = if (stats.invertedNormals) R.string.stl_normals_inverted else R.string.stl_normals_ok,
                ),
            )
            DataRow(
                label = stringResource(id = R.string.stl_stats_degenerate),
                value = stats.degenerateTriangles.toString(),
            )
        }
    }
}

@Composable
internal fun StatsNotices(stats: MeshStats, volume: PrinterVolume) {
    val bounds = stats.bounds
    val exceeds = bounds.sizeX > volume.xMm + 0.5 ||
        bounds.sizeY > volume.yMm + 0.5 ||
        bounds.sizeZ > volume.zMm + 0.5
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (exceeds) {
            Notice(
                text = stringResource(
                    id = R.string.stl_fit_warning,
                    volumeText(volume),
                    StlFormat.size(bounds),
                ),
            )
        }
        if (!stats.watertight) {
            Notice(text = stringResource(id = R.string.stl_warning_open, stats.boundaryEdges))
            if (stats.nonManifoldEdges > 0) {
                Notice(text = stringResource(id = R.string.stl_warning_nonmanifold, stats.nonManifoldEdges))
            }
            if (stats.inconsistentEdges > 0) {
                Notice(text = stringResource(id = R.string.stl_warning_inconsistent, stats.inconsistentEdges))
            }
        }
        if (stats.invertedNormals) {
            Notice(text = stringResource(id = R.string.stl_warning_inverted))
        }
        if (stats.degenerateTriangles > 0) {
            Notice(text = stringResource(id = R.string.stl_warning_degenerate, stats.degenerateTriangles))
        }
        if (!exceeds && stats.watertight && !stats.invertedNormals && stats.degenerateTriangles == 0) {
            Notice(text = stringResource(id = R.string.stl_mesh_ok))
        }
        SettingsHint(
            text = stringResource(
                id = R.string.stl_weight_hint,
                volumeText(volume),
            ),
        )
    }
}

@Composable
private fun volumeText(volume: PrinterVolume): String = stringResource(
    id = R.string.stl_volume_value,
    GcodeNumber.format(volume.xMm),
    GcodeNumber.format(volume.yMm),
    GcodeNumber.format(volume.zMm),
)

@Composable
private fun RepairReportCard(report: RepairReport) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.stl_repair_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_triangles),
                value = stringResource(id = R.string.stl_value_range, report.trianglesBefore, report.trianglesAfter),
                modifier = Modifier.padding(top = Spacing.xs),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_vertices),
                value = stringResource(id = R.string.stl_value_range, report.verticesBefore, report.verticesAfter),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_welded),
                value = report.weldedVerticesRemoved.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_removed_degenerate),
                value = report.removedDegenerate.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_removed_duplicates),
                value = report.removedDuplicates.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_filled_holes),
                value = report.filledHoles.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_added_triangles),
                value = report.addedCapTriangles.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_flipped),
                value = stringResource(id = if (report.flippedNormals) R.string.stl_repair_yes else R.string.stl_repair_no),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_boundary_before),
                value = report.boundaryEdgesBefore.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_boundary_after),
                value = report.boundaryEdgesAfter.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_nonmanifold_after),
                value = report.nonManifoldEdgesAfter.toString(),
            )
            DataRow(
                label = stringResource(id = R.string.stl_repair_inconsistent_after),
                value = report.inconsistentEdgesAfter.toString(),
            )
        }
    }
}

@Composable
private fun RepairRemainingNotices(report: RepairReport) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (report.watertightAfter) {
            Notice(text = stringResource(id = R.string.stl_repair_after_ok))
        } else {
            if (report.boundaryEdgesAfter > 0) {
                Notice(text = stringResource(id = R.string.stl_repair_after_open, report.boundaryEdgesAfter))
            }
            if (report.nonManifoldEdgesAfter > 0) {
                Notice(
                    text = stringResource(
                        id = R.string.stl_repair_after_nonmanifold,
                        report.nonManifoldEdgesAfter,
                    ),
                )
            }
            if (report.inconsistentEdgesAfter > 0) {
                Notice(
                    text = stringResource(
                        id = R.string.stl_repair_after_inconsistent,
                        report.inconsistentEdgesAfter,
                    ),
                )
            }
        }
        if (report.failedHoleLoops > 0) {
            Notice(text = stringResource(id = R.string.stl_repair_failed_loops, report.failedHoleLoops))
        }
        SettingsHint(text = stringResource(id = R.string.stl_repair_remaining_note))
    }
}

@Composable
private fun TransformForm(
    state: StlUiState,
    onScaleMode: (StlScaleMode) -> Unit,
    onScalePercent: (String) -> Unit,
    onScaleDimension: (StlDimension) -> Unit,
    onScaleTarget: (String) -> Unit,
    onLock: (Boolean) -> Unit,
    onRotX: (String) -> Unit,
    onRotY: (String) -> Unit,
    onRotZ: (String) -> Unit,
    onDropToBed: (Boolean) -> Unit,
    onCenterXY: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SettingsGroupCard {
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_transform_percent),
                selected = state.scaleMode == StlScaleMode.PERCENT,
                onClick = { onScaleMode(StlScaleMode.PERCENT) },
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_transform_dimension),
                selected = state.scaleMode == StlScaleMode.DIMENSION,
                onClick = { onScaleMode(StlScaleMode.DIMENSION) },
            )
            if (state.scaleMode == StlScaleMode.PERCENT) {
                OutlinedTextField(
                    value = state.scalePercent,
                    onValueChange = onScalePercent,
                    label = { Text(text = stringResource(id = R.string.stl_transform_percent_field)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                )
            } else {
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_transform_dimension_x),
                    selected = state.scaleDimension == StlDimension.X,
                    onClick = { onScaleDimension(StlDimension.X) },
                )
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_transform_dimension_y),
                    selected = state.scaleDimension == StlDimension.Y,
                    onClick = { onScaleDimension(StlDimension.Y) },
                )
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_transform_dimension_z),
                    selected = state.scaleDimension == StlDimension.Z,
                    onClick = { onScaleDimension(StlDimension.Z) },
                )
                OutlinedTextField(
                    value = state.scaleTarget,
                    onValueChange = onScaleTarget,
                    label = { Text(text = stringResource(id = R.string.stl_transform_target_field)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                )
            }
            SettingsSwitchRow(
                title = stringResource(id = R.string.stl_transform_lock),
                checked = state.lockProportions,
                onCheckedChange = onLock,
                enabled = state.scaleMode == StlScaleMode.DIMENSION,
            )
        }
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = stringResource(id = R.string.stl_transform_rotation),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    OutlinedTextField(
                        value = state.rotX,
                        onValueChange = onRotX,
                        label = { Text(text = stringResource(id = R.string.stl_transform_rot_x)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.rotY,
                        onValueChange = onRotY,
                        label = { Text(text = stringResource(id = R.string.stl_transform_rot_y)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.rotZ,
                        onValueChange = onRotZ,
                        label = { Text(text = stringResource(id = R.string.stl_transform_rot_z)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SettingsSwitchRow(
                title = stringResource(id = R.string.stl_transform_drop),
                checked = state.dropToBed,
                onCheckedChange = onDropToBed,
            )
            SettingsSwitchRow(
                title = stringResource(id = R.string.stl_transform_center),
                checked = state.centerXY,
                onCheckedChange = onCenterXY,
            )
        }
    }
}

@Composable
private fun TransformPreviewCard(
    original: MeshBounds,
    transformed: MeshBounds,
    volumeCm3: Double,
    material: FilamentMaterial,
    diameterMm: Double,
) {
    val weight = remember(volumeCm3, material, diameterMm) {
        MeshAnalysis.estimatedWeightGrams(volumeCm3, material, diameterMm)
    }
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.stl_transform_preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DataRow(
                label = stringResource(id = R.string.stl_transform_original),
                value = StlFormat.size(original),
                modifier = Modifier.padding(top = Spacing.xs),
            )
            DataRow(
                label = stringResource(id = R.string.stl_transform_new),
                value = StlFormat.size(transformed),
            )
            DataRow(
                label = stringResource(id = R.string.stl_transform_volume),
                value = stringResource(id = R.string.stl_value_cm3, StlFormat.number(volumeCm3, 2)),
            )
            DataRow(
                label = stringResource(id = R.string.stl_transform_weight),
                value = stringResource(id = R.string.stl_value_grams, StlFormat.number(weight, 2)),
            )
        }
    }
}

@Composable
private fun CutForm(
    state: StlUiState,
    onAxis: (CutAxis) -> Unit,
    onValue: (String) -> Unit,
    onCap: (Boolean) -> Unit,
    onChoice: (StlCutChoice) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SettingsGroupCard {
            Text(
                text = stringResource(id = R.string.stl_cut_axis),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.lg, top = Spacing.xs),
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_axis_x),
                selected = state.cutAxis == CutAxis.X,
                onClick = { onAxis(CutAxis.X) },
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_axis_y),
                selected = state.cutAxis == CutAxis.Y,
                onClick = { onAxis(CutAxis.Y) },
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_axis_z),
                selected = state.cutAxis == CutAxis.Z,
                onClick = { onAxis(CutAxis.Z) },
            )
            OutlinedTextField(
                value = state.cutValue,
                onValueChange = onValue,
                label = { Text(text = stringResource(id = R.string.stl_cut_height)) },
                singleLine = true,
                isError = state.cutError == StlCutError.INVALID_VALUE,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.xs),
            )
            SettingsSwitchRow(
                title = stringResource(id = R.string.stl_cut_cap),
                checked = state.cutCap,
                onCheckedChange = onCap,
            )
            Text(
                text = stringResource(id = R.string.stl_cut_choice),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.lg, top = Spacing.xs),
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_both),
                selected = state.cutChoice == StlCutChoice.BOTH,
                onClick = { onChoice(StlCutChoice.BOTH) },
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_negative),
                selected = state.cutChoice == StlCutChoice.NEGATIVE,
                onClick = { onChoice(StlCutChoice.NEGATIVE) },
            )
            SettingsChoiceRow(
                title = stringResource(id = R.string.stl_cut_positive),
                selected = state.cutChoice == StlCutChoice.POSITIVE,
                onClick = { onChoice(StlCutChoice.POSITIVE) },
            )
        }
    }
}

@Composable
private fun CutPreviewCard(
    result: CutResult,
    choice: StlCutChoice,
    negativeStats: MeshStats?,
    positiveStats: MeshStats?,
    material: FilamentMaterial,
    diameterMm: Double,
) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.stl_cut_preview_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DataRow(
                label = stringResource(id = R.string.stl_cut_plane),
                value = stringResource(
                    id = R.string.stl_cut_plane_value,
                    axisLabel(result.axis),
                    StlFormat.number(result.value, 2),
                ),
            )
            DataRow(
                label = stringResource(id = R.string.stl_cut_cap),
                value = stringResource(id = if (result.cap) R.string.stl_cut_cap_yes else R.string.stl_cut_cap_no),
            )
            if (choice == StlCutChoice.NEGATIVE || choice == StlCutChoice.BOTH) {
                negativeStats?.let { stats ->
                    HalfStats(
                        title = stringResource(id = R.string.stl_cut_negative_title),
                        stats = stats,
                        material = material,
                        diameterMm = diameterMm,
                    )
                }
            }
            if (choice == StlCutChoice.POSITIVE || choice == StlCutChoice.BOTH) {
                positiveStats?.let { stats ->
                    HalfStats(
                        title = stringResource(id = R.string.stl_cut_positive_title),
                        stats = stats,
                        material = material,
                        diameterMm = diameterMm,
                    )
                }
            }
            if (!result.cap) {
                Notice(text = stringResource(id = R.string.stl_cut_open_warning))
            }
        }
    }
}

private fun axisLabel(axis: CutAxis): String = when (axis) {
    CutAxis.X -> "X"
    CutAxis.Y -> "Y"
    CutAxis.Z -> "Z"
}

@Composable
private fun HalfStats(
    title: String,
    stats: MeshStats,
    material: FilamentMaterial,
    diameterMm: Double,
) {
    val weight = remember(stats.volumeCm3, material, diameterMm) {
        MeshAnalysis.estimatedWeightGrams(stats.volumeCm3, material, diameterMm)
    }
    Column(
        modifier = Modifier.padding(top = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
        )
        DataRow(
            label = stringResource(id = R.string.stl_cut_half_size),
            value = StlFormat.size(stats.bounds),
        )
        DataRow(
            label = stringResource(id = R.string.stl_cut_half_volume),
            value = stringResource(id = R.string.stl_value_cm3, StlFormat.number(stats.volumeCm3, 2)),
        )
        DataRow(
            label = stringResource(id = R.string.stl_cut_half_weight),
            value = stringResource(id = R.string.stl_value_grams, StlFormat.number(weight, 2)),
        )
        DataRow(
            label = stringResource(id = R.string.stl_cut_half_mesh),
            value = if (stats.watertight) {
                stringResource(id = R.string.stl_mesh_closed)
            } else {
                stringResource(id = R.string.stl_cut_half_open, stats.boundaryEdges)
            },
        )
    }
}

@Composable
private fun ConvertForm(
    state: StlUiState,
    onFormat: (ConvertFormat) -> Unit,
    onJoinParts: (Boolean) -> Unit,
) {
    val formats = buildList {
        add(ConvertFormat.THREE_MF)
        add(ConvertFormat.STL_BINARY)
        add(ConvertFormat.STL_ASCII)
        add(ConvertFormat.OBJ)
    }.filter { format -> !(state.is3mf && format == ConvertFormat.THREE_MF) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (state.is3mf && state.partCount > 1) {
            Notice(text = stringResource(id = R.string.stl_convert_multi_warning, state.partCount))
            SettingsGroupCard {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.stl_convert_join),
                    subtitle = stringResource(id = R.string.stl_convert_join_hint),
                    checked = state.joinParts,
                    onCheckedChange = onJoinParts,
                )
            }
        }
        SettingsGroupCard {
            Text(
                text = stringResource(id = R.string.stl_convert_format),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.lg, top = Spacing.xs),
            )
            formats.forEach { format ->
                SettingsChoiceRow(
                    title = stringResource(id = formatLabelRes(format)),
                    selected = state.convertFormat == format,
                    onClick = { onFormat(format) },
                )
            }
        }
        if (state.is3mf && state.partCount > 1 && !state.joinParts) {
            SettingsHint(
                text = stringResource(id = R.string.stl_convert_separate_note, state.partCount),
            )
        }
    }
}

private fun formatLabelRes(format: ConvertFormat): Int = when (format) {
    ConvertFormat.STL_BINARY -> R.string.stl_convert_stl_binary
    ConvertFormat.STL_ASCII -> R.string.stl_convert_stl_ascii
    ConvertFormat.THREE_MF -> R.string.stl_convert_3mf
    ConvertFormat.OBJ -> R.string.stl_convert_obj
}
