package com.alexandersv010.asvtools.feature.utilities.alarm

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvQuickChips
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeCameraPreview
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeFormats
import com.alexandersv010.asvtools.feature.codes.scanner.QrIntents
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ALARM_FILE_NAME = "AsvTools-alarma.png"

/**
 * Alarma o temporizador con reto.
 *
 * Para quitar el sonido hay que escanear el código guardado o escribir la
 * frase larga elegida. Mientras suena se bloquea el botón Atrás y el servicio
 * en primer plano sigue con el sonido hasta cumplir la condición.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun AlarmChallengeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlarmChallengeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = panelAccent(ToolId.UTILITIES)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val stored = state.stored
    val isRinging = stored.ringing

    var label by rememberSaveable { mutableStateOf("") }
    var modeName by rememberSaveable { mutableStateOf(AlarmMode.ALARM.name) }
    var challengeName by rememberSaveable { mutableStateOf(AlarmChallengeType.CODE.name) }
    var formatName by rememberSaveable { mutableStateOf(AlarmCodeFormat.QR.name) }
    var codeText by rememberSaveable { mutableStateOf("") }
    var phrase by rememberSaveable { mutableStateOf("") }
    var hourText by rememberSaveable { mutableStateOf("7") }
    var minuteText by rememberSaveable { mutableStateOf("0") }
    var timerText by rememberSaveable { mutableStateOf("10") }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var scanOpen by rememberSaveable { mutableStateOf(false) }
    var scanFailed by rememberSaveable { mutableStateOf(false) }
    var cameraError by rememberSaveable { mutableStateOf(false) }
    var phraseInput by rememberSaveable { mutableStateOf("") }
    var pendingSave by remember { mutableStateOf<Bitmap?>(null) }

    val mode = runCatching { AlarmMode.valueOf(modeName) }.getOrDefault(AlarmMode.ALARM)
    val challenge = runCatching { AlarmChallengeType.valueOf(challengeName) }
        .getOrDefault(AlarmChallengeType.CODE)
    val format = runCatching { AlarmCodeFormat.valueOf(formatName) }
        .getOrDefault(AlarmCodeFormat.QR)

    LaunchedEffect(state.loaded) {
        if (!state.loaded || initialized) return@LaunchedEffect
        label = stored.label
        modeName = stored.mode.name
        challengeName = stored.challengeType.name
        formatName = stored.codeFormat.name
        codeText = stored.codeText
        phrase = stored.phrase
        hourText = stored.hour.toString()
        minuteText = stored.minute.toString()
        timerText = stored.timerMinutes.toString()
        initialized = true
    }

    val timerRunning = stored.scheduled || stored.ringing
    LaunchedEffect(timerRunning) {
        if (!timerRunning) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val bitmap = pendingSave
        pendingSave = null
        if (granted && bitmap != null) {
            scope.launch { viewModel.saveImage(bitmap, ALARM_FILE_NAME) }
        } else if (!granted) {
            scope.launch {
                snackbar.showSnackbar(context.getString(R.string.alarm_storage_permission_denied))
            }
        }
    }

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        val res = when (notice) {
            AlarmNotice.SCHEDULED -> R.string.alarm_notice_scheduled
            AlarmNotice.CANCELLED -> R.string.alarm_notice_cancelled
            AlarmNotice.STOPPED -> R.string.alarm_notice_stopped
            AlarmNotice.CODE_SAVED -> R.string.alarm_notice_code_saved
            AlarmNotice.CODE_SAVE_ERROR -> R.string.alarm_notice_code_save_error
        }
        viewModel.onNoticeShown()
        snackbar.showSnackbar(context.getString(res))
    }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        codeText,
        format,
    ) {
        value = null
        val trimmed = codeText.trim()
        if (trimmed.isEmpty()) return@produceState
        delay(180L)
        value = withContext(Dispatchers.Default) {
            runCatching { AlarmCodeEncoder.bitmap(trimmed, format) }.getOrNull()
        }
    }

    fun saveBitmap(bitmap: Bitmap) {
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingSave = bitmap
            storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            scope.launch { viewModel.saveImage(bitmap, ALARM_FILE_NAME) }
        }
    }

    fun submitForm() {
        val config = AlarmConfig(
            label = label,
            mode = mode,
            challengeType = challenge,
            codeFormat = format,
            codeText = codeText,
            phrase = phrase,
            hour = hourText.toIntOrNull() ?: -1,
            minute = minuteText.toIntOrNull() ?: -1,
            timerMinutes = timerText.toIntOrNull() ?: -1,
        )
        viewModel.schedule(config)
    }

    val remainingMillis = stored.triggerAtMillis?.let { trigger ->
        (trigger - nowMillis).coerceAtLeast(0L)
    } ?: 0L
    val panelValue = when {
        isRinging -> stored.label.ifBlank { stringResource(id = R.string.tool_alarm_title) }
        stored.scheduled -> AlarmChallengeMath.formatCountdown(remainingMillis)
        else -> label.ifBlank { stringResource(id = R.string.tool_alarm_title) }
    }
    val panelLabel = when {
        isRinging -> stringResource(id = R.string.alarm_result_ringing)
        stored.scheduled -> stringResource(id = R.string.alarm_result_scheduled)
        else -> stringResource(id = R.string.alarm_result_ready)
    }
    val panelSupporting = when {
        isRinging -> stringResource(id = R.string.alarm_supporting_ringing)
        stored.scheduled -> stringResource(
            id = R.string.alarm_supporting_scheduled,
            AlarmChallengeMath.formatCountdown(remainingMillis),
        )
        else -> stringResource(id = R.string.alarm_supporting_ready)
    }
    val panelCopy = when {
        stored.scheduled && stored.triggerAtMillis != null -> stringResource(
            id = R.string.alarm_copy_scheduled,
            stored.label,
            panelLabel,
            AlarmChallengeMath.formatClock(stored.triggerAtMillis),
        )
        isRinging -> stringResource(R.string.alarm_copy_ringing, stored.label)
        else -> null
    }

    BackHandler(enabled = isRinging) {
        // La alarma no se puede cerrar con Atrás sin cumplir la condición.
    }

    AsvTaskScaffold(
        toolId = ToolId.UTILITIES,
        title = stringResource(id = R.string.tool_alarm_title),
        onBack = { if (!isRinging) onBack() },
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.UTILITIES, R.string.tool_alarm_title),
        snackbarHost = { SnackbarHost(hostState = snackbar) },
        bottomPanel = {
            AsvResultPanel(
                label = panelLabel,
                value = panelValue,
                supporting = panelSupporting,
                accent = accent,
                copyText = panelCopy,
                primaryLabel = if (isRinging) {
                    null
                } else if (stored.scheduled) {
                    stringResource(id = R.string.alarm_reschedule)
                } else {
                    stringResource(id = R.string.alarm_schedule)
                },
                onPrimary = { submitForm() },
                primaryEnabled = state.loaded && !isRinging,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (isRinging) {
                RingingContent(
                    config = stored,
                    accent = accent,
                    phraseInput = phraseInput,
                    onPhraseChange = { value ->
                        phraseInput = value
                        viewModel.clearChallengeError()
                    },
                    challengeFailed = state.challengeFailed,
                    scanOpen = scanOpen,
                    onScanOpenChange = { open ->
                        scanOpen = open
                        scanFailed = false
                        cameraError = false
                        viewModel.clearChallengeError()
                    },
                    scanFailed = scanFailed,
                    onScanFailed = { scanFailed = true },
                    cameraError = cameraError,
                    onCameraError = { cameraError = true },
                    onBarcode = { value ->
                        val ok = viewModel.verifyCode(value)
                        if (ok) {
                            scanOpen = false
                            scanFailed = false
                        } else {
                            scanFailed = true
                        }
                    },
                    onVerifyPhrase = {
                        if (viewModel.verifyPhrase(phraseInput)) phraseInput = ""
                    },
                )
            } else {
                if (!state.loaded) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Notice(text = stringResource(id = R.string.alarm_intro))

                AsvPanelCard {
                    Text(
                        text = stringResource(id = R.string.alarm_label_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { value ->
                            label = value.take(AlarmChallengeMath.MAX_LABEL_LENGTH)
                            viewModel.dismissError()
                        },
                        singleLine = true,
                        placeholder = { Text(stringResource(id = R.string.alarm_label_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AsvPanelCard {
                    Text(
                        text = stringResource(id = R.string.alarm_type_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    AsvQuickChips(
                        labels = listOf(
                            stringResource(id = R.string.alarm_mode_alarm),
                            stringResource(id = R.string.alarm_mode_timer),
                        ),
                        selectedIndex = mode.ordinal,
                        accent = accent,
                        onSelected = { index ->
                            modeName = AlarmMode.entries[index].name
                            viewModel.dismissError()
                        },
                    )
                    if (mode == AlarmMode.ALARM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            OutlinedTextField(
                                value = hourText,
                                onValueChange = { value ->
                                    hourText = value.filter { char -> char.isDigit() }.take(2)
                                    viewModel.dismissError()
                                },
                                label = { Text(stringResource(id = R.string.alarm_hour_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = minuteText,
                                onValueChange = { value ->
                                    minuteText = value.filter { char -> char.isDigit() }.take(2)
                                    viewModel.dismissError()
                                },
                                label = { Text(stringResource(id = R.string.alarm_minute_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = timerText,
                            onValueChange = { value ->
                                timerText = value.filter { char -> char.isDigit() }.take(4)
                                viewModel.dismissError()
                            },
                            label = { Text(stringResource(id = R.string.alarm_timer_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                AsvPanelCard {
                    Text(
                        text = stringResource(id = R.string.alarm_challenge_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    AsvQuickChips(
                        labels = listOf(
                            stringResource(id = R.string.alarm_challenge_code),
                            stringResource(id = R.string.alarm_challenge_phrase),
                        ),
                        selectedIndex = challenge.ordinal,
                        accent = accent,
                        onSelected = { index ->
                            challengeName = AlarmChallengeType.entries[index].name
                            viewModel.dismissError()
                        },
                    )
                    if (challenge == AlarmChallengeType.CODE) {
                        AsvQuickChips(
                            labels = listOf(
                                stringResource(id = R.string.alarm_code_format_qr),
                                stringResource(id = R.string.alarm_code_format_barcode),
                            ),
                            selectedIndex = format.ordinal,
                            accent = accent,
                            onSelected = { index ->
                                formatName = AlarmCodeFormat.entries[index].name
                            },
                        )
                        OutlinedTextField(
                            value = codeText,
                            onValueChange = { value ->
                                codeText = value.take(AlarmChallengeMath.MAX_CODE_LENGTH)
                                viewModel.dismissError()
                            },
                            label = { Text(stringResource(id = R.string.alarm_code_title)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = {
                                codeText = viewModel.generateNewCode()
                                viewModel.dismissError()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(id = R.string.alarm_code_renew))
                        }
                        CodePreview(
                            bitmap = previewBitmap,
                            codeText = codeText,
                            onSave = { bitmap -> saveBitmap(bitmap) },
                            onPrint = { bitmap ->
                                val ok = AlarmCodePrinter.print(
                                    context = context,
                                    label = AlarmChallengeMath.normalizeLabel(label),
                                    code = codeText.trim(),
                                    bitmap = bitmap,
                                )
                                if (!ok) {
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            context.getString(R.string.alarm_print_error),
                                        )
                                    }
                                }
                            },
                            onShare = { bitmap ->
                                scope.launch {
                                    val uri = viewModel.shareImage(bitmap, ALARM_FILE_NAME)
                                    if (uri == null) {
                                        snackbar.showSnackbar(
                                            context.getString(R.string.alarm_share_error),
                                        )
                                    } else {
                                        val title = context.getString(
                                            R.string.alarm_code_share_chooser,
                                        )
                                        if (!QrIntents.shareImage(context, uri, title)) {
                                            snackbar.showSnackbar(
                                                context.getString(R.string.alarm_share_error),
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    } else {
                        OutlinedTextField(
                            value = phrase,
                            onValueChange = { value ->
                                phrase = value.take(200)
                                viewModel.dismissError()
                            },
                            label = { Text(stringResource(id = R.string.alarm_phrase_label)) },
                            placeholder = { Text(stringResource(id = R.string.alarm_phrase_hint)) },
                            minLines = 3,
                            supportingText = {
                                Text(
                                    stringResource(
                                        id = R.string.alarm_phrase_supporting,
                                        AlarmChallengeMath.normalizePhrase(phrase).length,
                                        AlarmChallengeMath.MIN_PHRASE_LENGTH,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                state.error?.let { error ->
                    Notice(text = stringResource(id = errorRes(error)))
                }

                if (stored.scheduled) {
                    AsvPanelCard {
                        DataRow(
                            label = stringResource(id = R.string.alarm_result_scheduled),
                            value = stored.label.ifBlank { stringResource(id = R.string.tool_alarm_title) },
                        )
                        stored.triggerAtMillis?.let { trigger ->
                            DataRow(
                                label = stringResource(id = R.string.alarm_next_label),
                                value = AlarmChallengeMath.formatClock(trigger),
                            )
                            DataRow(
                                label = stringResource(id = R.string.alarm_remaining_label),
                                value = AlarmChallengeMath.formatCountdown(remainingMillis),
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::cancel,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(id = R.string.alarm_cancel))
                        }
                    }
                }

                Text(
                    text = stringResource(id = R.string.alarm_edit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.alarm_system_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun RingingContent(
    config: AlarmConfig,
    accent: Color,
    phraseInput: String,
    onPhraseChange: (String) -> Unit,
    challengeFailed: Boolean,
    scanOpen: Boolean,
    onScanOpenChange: (Boolean) -> Unit,
    scanFailed: Boolean,
    onScanFailed: () -> Unit,
    cameraError: Boolean,
    onCameraError: () -> Unit,
    onBarcode: (String) -> Unit,
    onVerifyPhrase: () -> Unit,
) {
    val context = LocalContext.current
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val label = config.label.ifBlank { stringResource(id = R.string.tool_alarm_title) }

    Notice(text = stringResource(id = R.string.alarm_ringing_no_escape))

    AsvPanelCard {
        Text(
            text = stringResource(id = R.string.alarm_ringing_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(
                id = if (config.challengeType == AlarmChallengeType.CODE) {
                    R.string.alarm_ringing_code_instruction
                } else {
                    R.string.alarm_ringing_phrase_instruction
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (config.challengeType == AlarmChallengeType.CODE) {
        Button(
            onClick = { onScanOpenChange(!scanOpen) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(
                    id = if (scanOpen) {
                        R.string.alarm_ringing_scan_stop
                    } else {
                        R.string.alarm_ringing_scan_start
                    },
                ),
            )
        }
        if (scanOpen) {
            if (!cameraPermission.status.isGranted) {
                AsvPanelCard {
                    Text(
                        text = stringResource(id = R.string.alarm_ringing_scan_permission),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = { cameraPermission.launchPermissionRequest() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(id = R.string.alarm_ringing_scan_grant))
                    }
                    OutlinedButton(
                        onClick = { QrIntents.openAppSettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(id = R.string.alarm_ringing_scan_settings))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    BarcodeCameraPreview(
                        torchOn = false,
                        formats = BarcodeFormats.all,
                        onBarcode = { scan -> onBarcode(scan.text) },
                        onError = { onCameraError() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (cameraError) {
                    Text(
                        text = stringResource(id = R.string.alarm_ringing_scan_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        if (scanFailed) {
            Text(
                text = stringResource(id = R.string.alarm_ringing_wrong_code),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    } else {
        OutlinedTextField(
            value = phraseInput,
            onValueChange = onPhraseChange,
            label = { Text(stringResource(id = R.string.alarm_ringing_phrase_label)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onVerifyPhrase,
            enabled = phraseInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(id = R.string.alarm_ringing_verify))
        }
        if (challengeFailed) {
            Text(
                text = stringResource(id = R.string.alarm_ringing_wrong_phrase),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    Text(
        text = stringResource(id = R.string.alarm_ringing_footer),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CodePreview(
    bitmap: Bitmap?,
    codeText: String,
    onSave: (Bitmap) -> Unit,
    onPrint: (Bitmap) -> Unit,
    onShare: (Bitmap) -> Unit,
) {
    val accent = panelAccent(ToolId.UTILITIES)
    if (bitmap == null) {
        Text(
            text = stringResource(
                id = if (codeText.isBlank()) {
                    R.string.alarm_code_invalid
                } else {
                    R.string.alarm_code_generating
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(id = R.string.alarm_code_preview_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .padding(8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            OutlinedButton(
                onClick = { onSave(bitmap) },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(id = R.string.alarm_code_save))
            }
            OutlinedButton(
                onClick = { onPrint(bitmap) },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(id = R.string.alarm_code_print))
            }
        }
        OutlinedButton(
            onClick = { onShare(bitmap) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(id = R.string.alarm_code_share))
        }
    }
}

private fun errorRes(error: AlarmFormError): Int = when (error) {
    AlarmFormError.INVALID_LABEL -> R.string.alarm_error_label
    AlarmFormError.INVALID_CODE -> R.string.alarm_error_code
    AlarmFormError.INVALID_PHRASE -> R.string.alarm_error_phrase
    AlarmFormError.INVALID_TIME -> R.string.alarm_error_time
    AlarmFormError.INVALID_TIMER -> R.string.alarm_error_timer
}
