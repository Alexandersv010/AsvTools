package com.alexandersv010.asvtools.feature.stl.generators

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.stl.MeshViewerCard
import com.alexandersv010.asvtools.feature.stl.SaveBlock
import com.alexandersv010.asvtools.feature.stl.StatsCard
import com.alexandersv010.asvtools.feature.stl.StatsNotices
import com.alexandersv010.asvtools.feature.stl.StlSettingsSheet
import com.alexandersv010.asvtools.feature.stl.StlViewMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StlGeneratorScreen(
    tool: StlGeneratorTool,
    onBack: () -> Unit,
    onOpenRepair: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StlGeneratorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(tool) { viewModel.start(tool) }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.loadImage(uri)
    }
    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        viewModel.onSaveResult(uri)
    }
    val pending = uiState.pendingExport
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
                title = { Text(text = stringResource(id = titleFor(tool))) },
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
            item(key = "gen-intro") {
                Notice(text = stringResource(id = introFor(tool)))
            }
            if (uiState.saving) {
                item(key = "gen-saving") {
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
            if (uiState.computing) {
                item(key = "gen-progress") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        LinearProgressIndicator(
                            progress = { uiState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.stl_gen_progress,
                                (uiState.progress * 100f).toInt().coerceIn(0, 100),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (uiState.parametricBusy) {
                item(key = "gen-param-busy") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            when (tool) {
                StlGeneratorTool.IMAGE -> imageItems(
                    state = uiState,
                    viewModel = viewModel,
                    onPickImage = { pickImage.launch(arrayOf("image/*")) },
                )

                StlGeneratorTool.TEXT -> textItems(state = uiState, viewModel = viewModel)
                StlGeneratorTool.QR -> qrItems(state = uiState, viewModel = viewModel)
                StlGeneratorTool.PARAMETRIC -> parametricItems(state = uiState, viewModel = viewModel)
            }

            item(key = "gen-result") {
                val mesh = uiState.mesh
                val stats = uiState.stats
                if (mesh != null && stats != null) {
                    var viewMode by remember { mutableStateOf(StlViewMode.SOLID) }
                    var showGrid by remember { mutableStateOf(true) }
                    var showAxes by remember { mutableStateOf(true) }
                    var frameRequest by remember { mutableIntStateOf(0) }
                    LaunchedEffect(mesh) { frameRequest++ }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MeshViewerCard(
                            preview = uiState.preview,
                            bounds = stats.bounds,
                            viewMode = viewMode,
                            showGrid = showGrid,
                            showAxes = showAxes,
                            material = uiState.material,
                            frameRequest = frameRequest,
                            onChangeMode = { viewMode = it },
                            onFrame = { frameRequest++ },
                        )
                        if (uiState.limited) {
                            Notice(text = stringResource(id = R.string.stl_gen_limited))
                        }
                        if (tool == StlGeneratorTool.IMAGE && uiState.imageMode == ImageStlMode.SILHOUETTE && uiState.imageAlphaMissing) {
                            Notice(text = stringResource(id = R.string.stl_image_alpha_missing))
                        }
                        StatsCard(
                            stats = stats,
                            material = uiState.material,
                            diameterMm = uiState.diameterMm,
                            fileName = uiState.suggestedFileName,
                            sourceLabel = uiState.resultLabel,
                        )
                        StatsNotices(stats = stats, volume = uiState.volume)
                        if (tool == StlGeneratorTool.TEXT) {
                            Notice(text = stringResource(id = R.string.stl_text_repair_warning))
                            OutlinedButton(
                                onClick = { if (viewModel.prepareRepairHandoff()) onOpenRepair() },
                                enabled = !uiState.saving,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.stl_text_open_repair))
                            }
                        }
                        SaveBlock(
                            label = stringResource(id = R.string.stl_gen_save),
                            enabled = !uiState.computing && !uiState.saving && !uiState.parametricBusy &&
                                uiState.pendingExport == null && uiState.parametricErrors.isEmpty(),
                            onClick = viewModel::saveCurrent,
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

@StringRes
private fun titleFor(tool: StlGeneratorTool): Int = when (tool) {
    StlGeneratorTool.IMAGE -> R.string.tool_stl_image_title
    StlGeneratorTool.TEXT -> R.string.tool_stl_text_title
    StlGeneratorTool.QR -> R.string.tool_stl_qr_title
    StlGeneratorTool.PARAMETRIC -> R.string.tool_stl_parametric_title
}

@StringRes
private fun introFor(tool: StlGeneratorTool): Int = when (tool) {
    StlGeneratorTool.IMAGE -> R.string.stl_intro_image
    StlGeneratorTool.TEXT -> R.string.stl_intro_text
    StlGeneratorTool.QR -> R.string.stl_intro_qr
    StlGeneratorTool.PARAMETRIC -> R.string.stl_intro_parametric
}

private fun androidx.compose.foundation.lazy.LazyListScope.imageItems(
    state: StlGeneratorUiState,
    viewModel: StlGeneratorViewModel,
    onPickImage: () -> Unit,
) {
    item(key = "image-pick") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Button(
                onClick = onPickImage,
                enabled = !state.computing && !state.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = if (state.imageName == null) R.string.stl_image_pick else R.string.stl_image_pick_other,
                    ),
                )
            }
            state.imageName?.let { name ->
                val alphaText = if (state.imageHasAlpha) {
                    stringResource(id = R.string.stl_image_with_alpha)
                } else {
                    stringResource(id = R.string.stl_image_without_alpha)
                }
                SettingsHint(
                    text = stringResource(
                        id = R.string.stl_image_selected,
                        name,
                        state.imageWidth,
                        state.imageHeight,
                        alphaText,
                    ),
                )
            }
            if (state.imageLoadError) {
                Notice(text = stringResource(id = R.string.stl_image_load_error))
            }
        }
    }
    item(key = "image-mode") {
        SettingsGroupCard {
            Column(modifier = Modifier.padding(vertical = Spacing.xs)) {
                Text(
                    text = stringResource(id = R.string.stl_image_mode_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                )
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_image_mode_lithophany),
                    subtitle = stringResource(id = R.string.stl_image_mode_lithophany_hint),
                    selected = state.imageMode == ImageStlMode.LITHOPHANY,
                    onClick = { viewModel.setImageMode(ImageStlMode.LITHOPHANY) },
                    enabled = !state.computing,
                )
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_image_mode_heightmap),
                    subtitle = stringResource(id = R.string.stl_image_mode_heightmap_hint),
                    selected = state.imageMode == ImageStlMode.HEIGHTMAP,
                    onClick = { viewModel.setImageMode(ImageStlMode.HEIGHTMAP) },
                    enabled = !state.computing,
                )
                SettingsChoiceRow(
                    title = stringResource(id = R.string.stl_image_mode_silhouette),
                    subtitle = stringResource(id = R.string.stl_image_mode_silhouette_hint),
                    selected = state.imageMode == ImageStlMode.SILHOUETTE,
                    onClick = { viewModel.setImageMode(ImageStlMode.SILHOUETTE) },
                    enabled = !state.computing,
                )
            }
        }
    }
    item(key = "image-options") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            when (state.imageMode) {
                ImageStlMode.LITHOPHANY -> {
                    SettingsGroupCard {
                        Column(
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            NumberField(stringResource(id = R.string.stl_image_width), state.lithoWidth, viewModel::setLithoWidth)
                            NumberField(stringResource(id = R.string.stl_image_base), state.lithoBase, viewModel::setLithoBase)
                            NumberField(stringResource(id = R.string.stl_image_max_height), state.lithoMaxHeight, viewModel::setLithoMaxHeight)
                            NumberField(stringResource(id = R.string.stl_image_smooth), state.lithoSmooth, viewModel::setLithoSmooth)
                            NumberField(stringResource(id = R.string.stl_image_contrast), state.lithoContrast, viewModel::setLithoContrast)
                            SettingsHint(text = stringResource(id = R.string.stl_image_litho_hint))
                        }
                    }
                    SettingsGroupCard {
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.stl_image_invert),
                            subtitle = stringResource(id = R.string.stl_image_invert_hint),
                            checked = state.lithoInverted,
                            onCheckedChange = viewModel::setLithoInverted,
                        )
                    }
                }

                ImageStlMode.HEIGHTMAP -> {
                    SettingsGroupCard {
                        Column(
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            NumberField(stringResource(id = R.string.stl_image_width), state.heightWidth, viewModel::setHeightWidth)
                            NumberField(stringResource(id = R.string.stl_image_base), state.heightBase, viewModel::setHeightBase)
                            NumberField(stringResource(id = R.string.stl_image_max_height), state.heightMaxHeight, viewModel::setHeightMaxHeight)
                            NumberField(stringResource(id = R.string.stl_image_pixel_step), state.heightStep, viewModel::setHeightStep)
                            SettingsHint(text = stringResource(id = R.string.stl_image_heightmap_hint))
                        }
                    }
                }

                ImageStlMode.SILHOUETTE -> {
                    SettingsGroupCard {
                        Column(
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            NumberField(stringResource(id = R.string.stl_image_width), state.silWidth, viewModel::setSilWidth)
                            NumberField(stringResource(id = R.string.stl_image_height), state.silHeight, viewModel::setSilHeight)
                            NumberField(stringResource(id = R.string.stl_image_thickness), state.silThickness, viewModel::setSilThickness)
                            NumberField(stringResource(id = R.string.stl_image_threshold), state.silThreshold, viewModel::setSilThreshold)
                            SettingsHint(text = stringResource(id = R.string.stl_image_silhouette_hint))
                        }
                    }
                    SettingsGroupCard {
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.stl_image_use_alpha),
                            subtitle = stringResource(id = R.string.stl_image_use_alpha_hint),
                            checked = state.silUseAlpha,
                            onCheckedChange = viewModel::setSilUseAlpha,
                        )
                    }
                }
            }
            if (state.imageFormInvalid) {
                Notice(text = stringResource(id = R.string.stl_gen_invalid_values))
            }
            if (state.imageNoMask) {
                Notice(text = stringResource(id = R.string.stl_image_no_mask))
            }
            GenerateControls(
                computing = state.computing,
                enabled = state.imageName != null && !state.saving,
                onGenerate = viewModel::generateImage,
                onCancel = viewModel::cancelGeneration,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.textItems(
    state: StlGeneratorUiState,
    viewModel: StlGeneratorViewModel,
) {
    item(key = "text-options") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    OutlinedTextField(
                        value = state.text,
                        onValueChange = viewModel::setText,
                        label = { Text(text = stringResource(id = R.string.stl_text_field)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NumberField(stringResource(id = R.string.stl_text_size), state.textSize, viewModel::setTextSize)
                    NumberField(stringResource(id = R.string.stl_text_extrusion), state.textExtrusion, viewModel::setTextExtrusion)
                }
            }
            SettingsGroupCard {
                Column(modifier = Modifier.padding(vertical = Spacing.xs)) {
                    Text(
                        text = stringResource(id = R.string.stl_text_font),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    )
                    TextStlGenerator.systemFonts.forEach { font ->
                        SettingsChoiceRow(
                            title = fontLabel(font),
                            selected = state.textFont == font,
                            onClick = { viewModel.setTextFont(font) },
                        )
                    }
                }
            }
            SettingsGroupCard {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.stl_text_center),
                    checked = state.textCenter,
                    onCheckedChange = viewModel::setTextCenter,
                )
                SettingsSwitchRow(
                    title = stringResource(id = R.string.stl_text_drop),
                    checked = state.textDrop,
                    onCheckedChange = viewModel::setTextDrop,
                )
            }
            Notice(text = stringResource(id = R.string.stl_text_font_warning))
            if (state.textFormInvalid) {
                Notice(text = stringResource(id = R.string.stl_text_invalid))
            }
            if (state.textFailed) {
                Notice(text = stringResource(id = R.string.stl_text_failed))
            }
            GenerateControls(
                computing = state.computing,
                enabled = !state.saving && state.text.isNotBlank(),
                onGenerate = viewModel::generateText,
                onCancel = viewModel::cancelGeneration,
            )
        }
    }
}

@Composable
private fun fontLabel(font: String): String = stringResource(
    id = when (font) {
        "sans-serif-condensed" -> R.string.stl_font_condensed
        "serif" -> R.string.stl_font_serif
        "monospace" -> R.string.stl_font_mono
        "sans-serif-medium" -> R.string.stl_font_medium
        else -> R.string.stl_font_sans
    },
)

private fun androidx.compose.foundation.lazy.LazyListScope.qrItems(
    state: StlGeneratorUiState,
    viewModel: StlGeneratorViewModel,
) {
    item(key = "qr-options") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    OutlinedTextField(
                        value = state.qrContent,
                        onValueChange = viewModel::setQrContent,
                        label = { Text(text = stringResource(id = R.string.stl_qr_content)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.qrRecommendedMm?.let { minMm ->
                        SettingsHint(
                            text = stringResource(
                                id = R.string.stl_qr_recommended,
                                StlFormatNumber(minMm),
                                state.qrModules ?: 0,
                            ),
                        )
                    }
                    NumberField(stringResource(id = R.string.stl_qr_size), state.qrSize, viewModel::setQrSize)
                    NumberField(stringResource(id = R.string.stl_qr_base_height), state.qrBaseHeight, viewModel::setQrBaseHeight)
                    NumberField(stringResource(id = R.string.stl_qr_relief), state.qrRelief, viewModel::setQrRelief)
                }
            }
            SettingsGroupCard {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.stl_qr_with_plate),
                    subtitle = stringResource(id = R.string.stl_qr_with_plate_hint),
                    checked = state.qrWithPlate,
                    onCheckedChange = viewModel::setQrWithPlate,
                )
            }
            if (state.qrWithPlate) {
                SettingsGroupCard {
                    Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
                        OutlinedTextField(
                            value = state.qrCaption,
                            onValueChange = viewModel::setQrCaption,
                            label = { Text(text = stringResource(id = R.string.stl_qr_caption)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (state.qrBelowRecommended && state.qrContent.isNotBlank()) {
                Notice(text = stringResource(id = R.string.stl_qr_below_recommended))
            }
            when (state.qrError) {
                QrFormError.EMPTY -> Notice(text = stringResource(id = R.string.stl_qr_error_empty))
                QrFormError.TOO_LONG -> Notice(text = stringResource(id = R.string.stl_qr_error_too_long))
                QrFormError.INVALID_VALUES -> Notice(text = stringResource(id = R.string.stl_gen_invalid_values))
                null -> Unit
            }
            GenerateControls(
                computing = state.computing,
                enabled = !state.saving && state.qrContent.isNotBlank(),
                onGenerate = viewModel::generateQr,
                onCancel = viewModel::cancelGeneration,
            )
        }
    }
}

private fun StlFormatNumber(value: Double): String = String.format(java.util.Locale.getDefault(), "%.1f", value)

private fun androidx.compose.foundation.lazy.LazyListScope.parametricItems(
    state: StlGeneratorUiState,
    viewModel: StlGeneratorViewModel,
) {
    item(key = "param-piece") {
        SettingsGroupCard {
            Column(modifier = Modifier.padding(vertical = Spacing.xs)) {
                Text(
                    text = stringResource(id = R.string.stl_param_piece),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                )
                ParametricPiece.values().forEach { piece ->
                    SettingsChoiceRow(
                        title = stringResource(id = pieceLabelRes(piece)),
                        selected = state.parametricPiece == piece,
                        onClick = { viewModel.setParametricPiece(piece) },
                    )
                }
            }
        }
    }
    item(key = "param-fields") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    ParametricForm.fields(state.parametricPiece).forEach { spec ->
                        val error = state.parametricErrors.firstOrNull { it.key == spec.key }
                        NumberField(
                            label = stringResource(id = spec.labelRes),
                            value = state.parametricValues[spec.key] ?: "",
                            onChange = { value -> viewModel.setParametricField(spec.key, value) },
                            error = error?.let { stringResource(id = issueLabelRes(it.issue)) },
                        )
                    }
                    SettingsHint(text = stringResource(id = R.string.stl_param_hint))
                }
            }
            if (state.parametricErrors.isNotEmpty()) {
                Notice(text = stringResource(id = R.string.stl_param_fix_errors))
            }
        }
    }
}

@StringRes
private fun pieceLabelRes(piece: ParametricPiece): Int = when (piece) {
    ParametricPiece.BOX -> R.string.stl_param_piece_box
    ParametricPiece.CYLINDER -> R.string.stl_param_piece_cylinder
    ParametricPiece.WASHER -> R.string.stl_param_piece_washer
    ParametricPiece.L_BRACKET -> R.string.stl_param_piece_bracket
    ParametricPiece.ORGANIZER -> R.string.stl_param_piece_organizer
    ParametricPiece.DIVIDER -> R.string.stl_param_piece_divider
    ParametricPiece.KEYCHAIN -> R.string.stl_param_piece_keychain
    ParametricPiece.TOLERANCE -> R.string.stl_param_piece_tolerance
}

@StringRes
private fun issueLabelRes(issue: ParametricIssue): Int = when (issue) {
    ParametricIssue.MUST_BE_POSITIVE -> R.string.stl_param_issue_positive
    ParametricIssue.MUST_BE_NON_NEGATIVE -> R.string.stl_param_issue_non_negative
    ParametricIssue.TOO_LARGE -> R.string.stl_param_issue_too_large
    ParametricIssue.TOO_SMALL -> R.string.stl_param_issue_too_small
    ParametricIssue.OUT_OF_RANGE -> R.string.stl_param_issue_range
}

@Composable
private fun GenerateControls(
    computing: Boolean,
    enabled: Boolean,
    onGenerate: () -> Unit,
    onCancel: () -> Unit,
) {
    if (computing) {
        Button(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.stl_gen_cancel))
        }
    } else {
        Button(
            onClick = onGenerate,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.stl_gen_generate))
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(text = label) },
        singleLine = true,
        isError = error != null,
        supportingText = if (error != null) {
            { Text(text = error) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
