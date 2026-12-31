package com.alexandersv010.asvtools.feature.device.secondhand

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

private val PIXEL_COLORS = listOf(
    Color(0xFFFF0000),
    Color(0xFF00FF00),
    Color(0xFF0000FF),
    Color(0xFFFFFFFF),
    Color(0xFF000000),
)

private data class DeviceSnapshot(
    val batteryLevel: Int,
    val batteryHealthGood: Boolean,
    val cycleCount: Int?,
    val sensorCount: Int,
    val accelerometerOk: Boolean,
)

/** Chequeo de móvil de segunda mano con puntuación de 0 a 100. */
@Composable
fun SecondHandCheckScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accent = panelAccent(ToolId.DEVICE)
    val scope = rememberCoroutineScope()
    val snapshot = remember(context) { readDeviceSnapshot(context) }
    var writeMbps by remember { mutableDoubleStateOf(0.0) }
    var readMbps by remember { mutableDoubleStateOf(0.0) }
    var storageMeasured by remember { mutableStateOf(false) }
    var storageRunning by remember { mutableStateOf(false) }
    var pixelsTested by remember { mutableStateOf(false) }
    var pixelsOk by remember { mutableStateOf(true) }
    var showPixelDialog by remember { mutableStateOf(false) }

    fun runStorageTest() {
        if (storageRunning) return
        storageRunning = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { measureStorage(context) }
            writeMbps = result.first
            readMbps = result.second
            storageMeasured = true
            storageRunning = false
        }
    }

    LaunchedEffect(Unit) { runStorageTest() }

    val report = SecondHandMath.evaluate(
        SecondHandInput(
            writeMbps = writeMbps,
            readMbps = readMbps,
            pixelsTested = pixelsTested,
            pixelsOk = pixelsOk,
            sensorCount = snapshot.sensorCount,
            accelerometerOk = snapshot.accelerometerOk,
            batteryHealthGood = snapshot.batteryHealthGood,
            batteryLevelPercent = snapshot.batteryLevel,
            cycleCount = snapshot.cycleCount,
        ),
    )

    val gradeText = stringResource(
        id = when (report.grade) {
            SecondHandGrade.EXCELLENT -> R.string.secondhand_grade_excellent
            SecondHandGrade.GOOD -> R.string.secondhand_grade_good
            SecondHandGrade.FAIR -> R.string.secondhand_grade_fair
            SecondHandGrade.CHECK -> R.string.secondhand_grade_check
        },
    )
    val supporting = if (report.pendingPixelTest) {
        stringResource(
            id = R.string.secondhand_result_supporting_pending,
            report.total.toString(),
            gradeText,
        )
    } else {
        stringResource(
            id = R.string.secondhand_result_supporting,
            report.total.toString(),
            gradeText,
        )
    }
    val pixelText = when {
        !pixelsTested -> stringResource(id = R.string.secondhand_pixels_pending)
        pixelsOk -> stringResource(id = R.string.secondhand_pixels_ok)
        else -> stringResource(id = R.string.secondhand_pixels_bad)
    }
    val storageText = if (storageMeasured) {
        stringResource(
            id = R.string.secondhand_storage_value,
            format1(writeMbps),
            format1(readMbps),
        )
    } else {
        stringResource(id = R.string.secondhand_storage_running)
    }
    val sensorsText = stringResource(
        id = R.string.secondhand_sensors_value,
        snapshot.sensorCount,
        stringResource(
            id = if (snapshot.accelerometerOk) R.string.secondhand_sensors_yes else R.string.secondhand_sensors_no,
        ),
    )
    val batteryText = stringResource(
        id = R.string.secondhand_battery_value,
        stringResource(
            id = if (snapshot.batteryHealthGood) R.string.secondhand_battery_good else R.string.secondhand_battery_bad,
        ),
        snapshot.batteryLevel,
        snapshot.cycleCount?.toString() ?: stringResource(id = R.string.secondhand_battery_unknown),
    )
    val copyText = buildString {
        appendLine(stringResource(id = R.string.device_tool_second_hand_title))
        appendLine("${stringResource(id = R.string.secondhand_result_label)}: ${report.total} / 100 · $gradeText")
        appendLine("${stringResource(id = R.string.secondhand_storage)}: $storageText · ${report.storageScore}/30")
        appendLine("${stringResource(id = R.string.secondhand_pixels)}: $pixelText · ${report.pixelScore}/20")
        appendLine("${stringResource(id = R.string.secondhand_sensors)}: $sensorsText · ${report.sensorScore}/20")
        appendLine("${stringResource(id = R.string.secondhand_battery)}: $batteryText · ${report.batteryScore}/30")
    }.trim()

    AsvTaskScaffold(
        toolId = ToolId.DEVICE,
        title = stringResource(id = R.string.device_tool_second_hand_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.DEVICE, R.string.device_tool_second_hand_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.secondhand_result_label),
                value = report.total.toString(),
                unit = stringResource(id = R.string.secondhand_points_unit),
                supporting = supporting,
                accent = accent,
                copyText = copyText,
                primaryLabel = stringResource(id = R.string.secondhand_run),
                onPrimary = { runStorageTest() },
                primaryEnabled = !storageRunning,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.secondhand_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (report.pendingPixelTest) {
                Notice(text = stringResource(id = R.string.secondhand_pending_note))
            }
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.secondhand_storage),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = storageText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.secondhand_points_of, report.storageScore, 30),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.secondhand_pixels),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = pixelText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.secondhand_points_of, report.pixelScore, 20),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
                OutlinedButton(
                    onClick = { showPixelDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.secondhand_pixels_test))
                }
            }
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.secondhand_sensors),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = sensorsText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.secondhand_points_of, report.sensorScore, 20),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.secondhand_battery),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = batteryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.secondhand_points_of, report.batteryScore, 30),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
        }
    }

    if (showPixelDialog) {
        PixelCheckDialog(
            onDismiss = { showPixelDialog = false },
            onResult = { ok ->
                pixelsTested = true
                pixelsOk = ok
                showPixelDialog = false
            },
        )
    }
}

@Composable
private fun PixelCheckDialog(
    onDismiss: () -> Unit,
    onResult: (Boolean) -> Unit,
) {
    var colorIndex by remember { mutableIntStateOf(0) }
    var finishedColors by remember { mutableStateOf(false) }
    val background = PIXEL_COLORS[colorIndex]
    val contentColor = onColor(background)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .clickable(enabled = !finishedColors) {
                    if (colorIndex < PIXEL_COLORS.lastIndex) {
                        colorIndex += 1
                    } else {
                        finishedColors = true
                    }
                },
        ) {
            if (!finishedColors) {
                Text(
                    text = stringResource(id = R.string.secondhand_pixels_dialog_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp, start = 24.dp, end = 24.dp),
                )
                OutlinedButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 40.dp),
                ) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            } else {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Text(
                            text = stringResource(id = R.string.secondhand_pixels_dialog_done),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Button(
                                onClick = { onResult(true) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.secondhand_pixels_ok_button))
                            }
                            OutlinedButton(
                                onClick = { onResult(false) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.secondhand_pixels_bad_button))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun readDeviceSnapshot(context: Context): DeviceSnapshot {
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
    val health = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
    val cycles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        batteryIntent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { value -> value > 0 }
    } else {
        null
    }
    val sensors = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val all = sensors?.getSensorList(Sensor.TYPE_ALL).orEmpty()
    return DeviceSnapshot(
        batteryLevel = percent.coerceIn(0, 100),
        batteryHealthGood = health == BatteryManager.BATTERY_HEALTH_GOOD,
        cycleCount = cycles,
        sensorCount = all.size,
        accelerometerOk = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
    )
}

private fun measureStorage(context: Context): Pair<Double, Double> {
    val sizeBytes = 8 * 1024 * 1024
    val file: File = File(context.cacheDir, "secondhand_speed_test.bin")
    val buffer = ByteArray(64 * 1024) { index -> index.toByte() }
    return try {
        val writeStart = System.nanoTime()
        FileOutputStream(file).use { output ->
            var remaining = sizeBytes
            while (remaining > 0) {
                val chunk = minOf(remaining, buffer.size)
                output.write(buffer, 0, chunk)
                remaining -= chunk
            }
            output.flush()
            runCatching { output.fd.sync() }
        }
        val writeSeconds = ((System.nanoTime() - writeStart) / 1_000_000_000.0).coerceAtLeast(0.0001)
        val readStart = System.nanoTime()
        val readBuffer = ByteArray(64 * 1024)
        var totalRead = 0L
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(readBuffer)
                if (read <= 0) break
                totalRead += read
            }
        }
        val readSeconds = ((System.nanoTime() - readStart) / 1_000_000_000.0).coerceAtLeast(0.0001)
        val writeMbps = (sizeBytes / 1_000_000.0) / writeSeconds
        val readMbps = (totalRead.coerceAtLeast(1L) / 1_000_000.0) / readSeconds
        writeMbps to readMbps
    } catch (_: Exception) {
        0.0 to 0.0
    } finally {
        runCatching { file.delete() }
    }
}

private fun format1(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)
