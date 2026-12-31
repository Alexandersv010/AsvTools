package com.alexandersv010.asvtools.feature.calc.ruler

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.AsvChip
import com.alexandersv010.asvtools.core.ui.components.AsvSettingsSheet
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Regla calibrada y transportador en pantalla.
 *
 * La regla dibuja cm y pulgadas con el DPI real del móvil o con la escala
 * ajustada con una tarjeta de crédito. El transportador tiene una aguja que
 * se arrastra o se toca y lee de 0° a 180°. No usa sensores: el nivel de
 * burbuja es otra herramienta de la app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulerScreen(
    uiState: RulerUiState,
    onBack: () -> Unit,
    onTabSelected: (RulerTab) -> Unit,
    onProtractorAngleChanged: (Float) -> Unit,
    onCalibrationModeChanged: (RulerCalibrationMode) -> Unit,
    onCalibrationScaleChanged: (Float) -> Unit,
    onResetCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.ruler_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.ruler_settings_title),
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ruler-intro") {
                Text(
                    text = stringResource(id = R.string.ruler_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "ruler-tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsvChip(
                        label = stringResource(id = R.string.ruler_tab_ruler),
                        selected = uiState.tab == RulerTab.RULER,
                        onClick = { onTabSelected(RulerTab.RULER) },
                    )
                    AsvChip(
                        label = stringResource(id = R.string.ruler_tab_protractor),
                        selected = uiState.tab == RulerTab.PROTRACTOR,
                        onClick = { onTabSelected(RulerTab.PROTRACTOR) },
                    )
                }
            }

            when (uiState.tab) {
                RulerTab.RULER -> {
                    item(key = "ruler-card") {
                        RulerCard(uiState = uiState)
                    }
                    item(key = "ruler-calibration-note") {
                        Text(
                            text = stringResource(
                                id = R.string.ruler_dpi_value,
                                uiState.effectiveDpi.toInt(),
                                RulerMath.formatScalePercent(uiState.calibrationScale),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                RulerTab.PROTRACTOR -> {
                    item(key = "protractor-card") {
                        ProtractorCard(
                            angle = uiState.protractorAngle,
                            onAngleChanged = onProtractorAngleChanged,
                        )
                    }
                    item(key = "protractor-note") {
                        Text(
                            text = stringResource(id = R.string.ruler_protractor_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        RulerSettingsSheet(
            uiState = uiState,
            onDismiss = { showSettings = false },
            onCalibrationModeChanged = onCalibrationModeChanged,
            onCalibrationScaleChanged = onCalibrationScaleChanged,
            onResetCalibration = onResetCalibration,
        )
    }
}

@Composable
private fun RulerCard(
    uiState: RulerUiState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val dpi = uiState.effectiveDpi
    val lengthCm = 20
    val widthDp = with(density) {
        RulerMath.pxFromCm(lengthCm.toFloat(), dpi).toDp()
    }
    val heightDp = 150.dp
    val lineColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = stringResource(id = R.string.ruler_ruler_card_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .width(widthDp)
                        .height(heightDp),
                ) {
                    val pxPerCm = dpi / RulerMath.CM_PER_INCH
                    val pxPerInch = dpi
                    val baselineY = size.height - 34.dp.toPx()
                    val labelSize = 11.sp.toPx()
                    val labelPaint = Paint().apply {
                        color = labelColor.toArgb()
                        textSize = labelSize
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                    }

                    // Media regla superior: pulgadas con octavos.
                    val totalInches = lengthCm / RulerMath.CM_PER_INCH
                    var eighth = 0
                    while (eighth <= (totalInches * 8).toInt()) {
                        val x = (eighth / 8f) * pxPerInch
                        if (x > size.width) break
                        val isInch = eighth % 8 == 0
                        val isHalf = eighth % 4 == 0
                        val isQuarter = eighth % 2 == 0
                        val tick = when {
                            isInch -> 30.dp.toPx()
                            isHalf -> 22.dp.toPx()
                            isQuarter -> 16.dp.toPx()
                            else -> 11.dp.toPx()
                        }
                        drawLine(
                            color = if (isInch) accent else lineColor,
                            start = Offset(x, baselineY - tick),
                            end = Offset(x, baselineY),
                            strokeWidth = if (isInch) 2.dp.toPx() else 1.dp.toPx(),
                        )
                        if (isInch) {
                            val inch = eighth / 8
                            drawContext.canvas.nativeCanvas.drawText(
                                "$inch",
                                x,
                                baselineY - tick - 4.dp.toPx(),
                                labelPaint,
                            )
                        }
                        eighth += 1
                    }

                    // Base de la regla.
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 2.dp.toPx(),
                    )

                    // Mitad inferior: centímetros y milímetros.
                    val totalMm = lengthCm * 10
                    for (mm in 0..totalMm) {
                        val x = (mm / 10f) * pxPerCm
                        if (x > size.width) break
                        val isCm = mm % 10 == 0
                        val isHalfCm = mm % 5 == 0
                        val tick = when {
                            isCm -> 30.dp.toPx()
                            isHalfCm -> 20.dp.toPx()
                            else -> 11.dp.toPx()
                        }
                        drawLine(
                            color = if (isCm) accent else lineColor,
                            start = Offset(x, baselineY),
                            end = Offset(x, baselineY + tick),
                            strokeWidth = if (isCm) 2.dp.toPx() else 1.dp.toPx(),
                        )
                        if (isCm) {
                            val cm = mm / 10
                            drawContext.canvas.nativeCanvas.drawText(
                                "$cm",
                                x,
                                baselineY + tick + labelSize + 4.dp.toPx(),
                                labelPaint,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.ruler_ruler_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun ProtractorCard(
    angle: Float,
    onAngleChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val bottomPadPx = with(density) { 24.dp.toPx() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val lineColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    fun angleFromTouch(touchX: Float, touchY: Float) {
        val width = canvasSize.width.toFloat()
        val height = canvasSize.height.toFloat()
        if (width <= 0f || height <= 0f) return
        val centerX = width / 2f
        val centerY = height - bottomPadPx
        val radius = min(width / 2f, height - bottomPadPx) * 0.88f
        var dx = touchX - centerX
        var dy = touchY - centerY
        val distance = kotlin.math.hypot(dx, dy)
        if (distance > radius && distance > 0f) {
            val factor = radius / distance
            dx *= factor
            dy *= factor
        }
        onAngleChanged(RulerMath.protractorReading(centerX, centerY, centerX + dx, centerY + dy))
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = RulerMath.formatDegrees(angle),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .onSizeChanged { size -> canvasSize = size }
                    .pointerInput(Unit) {
                        detectTapGestures { position ->
                            angleFromTouch(position.x, position.y)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            angleFromTouch(change.position.x, change.position.y)
                        }
                    },
            ) {
                val centerX = size.width / 2f
                val centerY = size.height - bottomPadPx
                val radius = min(size.width / 2f, size.height - bottomPadPx) * 0.88f
                val labelPaint = Paint().apply {
                    color = labelColor.toArgb()
                    textSize = 11.sp.toPx()
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
                val topLeft = Offset(centerX - radius, centerY - radius)
                drawArc(
                    color = lineColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.dp.toPx()),
                )

                for (degree in 0..180 step 5) {
                    val radians = degree * PI / 180.0
                    val cosValue = cos(radians).toFloat()
                    val sinValue = sin(radians).toFloat()
                    val isMajor = degree % 10 == 0
                    val isLabel = degree % 30 == 0
                    val inner = radius - when {
                        isMajor -> 18.dp.toPx()
                        else -> 9.dp.toPx()
                    }
                    val startX = centerX - inner * cosValue
                    val startY = centerY - inner * sinValue
                    val endX = centerX - radius * cosValue
                    val endY = centerY - radius * sinValue
                    drawLine(
                        color = if (isMajor) lineColor else labelColor,
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    )
                    if (isLabel) {
                        val labelRadius = radius + 14.dp.toPx()
                        val labelX = centerX - labelRadius * cosValue
                        val labelY = centerY - labelRadius * sinValue + 4.dp.toPx()
                        drawContext.canvas.nativeCanvas.drawText(
                            "$degree",
                            labelX,
                            labelY,
                            labelPaint,
                        )
                    }
                }

                // Línea base.
                drawLine(
                    color = lineColor,
                    start = Offset(centerX - radius, centerY),
                    end = Offset(centerX + radius, centerY),
                    strokeWidth = 2.dp.toPx(),
                )

                // Aguja.
                val radians = angle * PI / 180.0
                val needleEndX = centerX - (radius * 0.96f) * cos(radians).toFloat()
                val needleEndY = centerY - (radius * 0.96f) * sin(radians).toFloat()
                drawLine(
                    color = accent,
                    start = Offset(centerX, centerY),
                    end = Offset(needleEndX, needleEndY),
                    strokeWidth = 3.dp.toPx(),
                )
                drawCircle(color = accent, radius = 6.dp.toPx(), center = Offset(centerX, centerY))
            }
            Text(
                text = stringResource(
                    id = R.string.ruler_protractor_value,
                    RulerMath.formatDegrees(RulerMath.snapDegrees(angle, 1f)),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RulerSettingsSheet(
    uiState: RulerUiState,
    onDismiss: () -> Unit,
    onCalibrationModeChanged: (RulerCalibrationMode) -> Unit,
    onCalibrationScaleChanged: (Float) -> Unit,
    onResetCalibration: () -> Unit,
) {
    val density = LocalDensity.current
    AsvSettingsSheet(
        title = stringResource(id = R.string.ruler_settings_title),
        onDismiss = onDismiss,
    ) {
        Text(
            text = stringResource(id = R.string.ruler_calibration_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AsvChip(
                label = stringResource(id = R.string.ruler_calibration_system),
                selected = uiState.calibrationMode == RulerCalibrationMode.SYSTEM_DPI,
                onClick = { onCalibrationModeChanged(RulerCalibrationMode.SYSTEM_DPI) },
            )
            AsvChip(
                label = stringResource(id = R.string.ruler_calibration_card),
                selected = uiState.calibrationMode == RulerCalibrationMode.CARD,
                onClick = { onCalibrationModeChanged(RulerCalibrationMode.CARD) },
            )
        }

        if (uiState.calibrationMode == RulerCalibrationMode.CARD) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.ruler_card_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val cardWidthPx = RulerMath.pxFromCm(RulerMath.CARD_WIDTH_CM, uiState.effectiveDpi)
            val cardHeightPx = RulerMath.pxFromCm(RulerMath.CARD_HEIGHT_CM, uiState.effectiveDpi)
            val cardWidthDp = with(density) { cardWidthPx.toDp() }
            val cardHeightDp = with(density) { cardHeightPx.toDp() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(modifier = Modifier.size(cardWidthDp, cardHeightDp)) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.ruler_card_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text(
                text = stringResource(
                    id = R.string.ruler_scale_value,
                    RulerMath.formatScalePercent(uiState.calibrationScale),
                    uiState.effectiveDpi.toInt(),
                ),
                style = MaterialTheme.typography.labelMedium,
            )
            Slider(
                value = uiState.calibrationScale,
                onValueChange = onCalibrationScaleChanged,
                valueRange = 0.8f..1.2f,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                text = stringResource(
                    id = R.string.ruler_dpi_value,
                    uiState.effectiveDpi.toInt(),
                    RulerMath.formatScalePercent(uiState.calibrationScale),
                ),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        SettingsHint(text = stringResource(id = R.string.ruler_settings_hint))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onResetCalibration,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.ruler_reset))
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.ruler_settings_done))
            }
        }
    }
}
