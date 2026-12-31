package com.alexandersv010.asvtools.feature.images.eyedropper

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/**
 * Cuentagotas con la cámara.
 *
 * Muestra la vista previa con una mira en el centro, lee el color medio de la
 * mira y permite fijarlo, copiar HEX/RGB/HSL y guardarlo en una lista de la
 * sesión. La cámara se libera al pausar o salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyedropperScreen(
    uiState: EyedropperUiState,
    onBack: () -> Unit,
    onColorSampled: (Int, Int, Int) -> Unit,
    onPinColor: () -> Unit,
    onSavePinned: () -> Unit,
    onRemoveSaved: (RgbColor) -> Unit,
    onClearSaved: () -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val copiedMessage = stringResource(id = R.string.eyedropper_copied)
    val permission = rememberPermissionsRequest(AsvToolsPermissions.camera)
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var askedOnEntry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.allPermissionsGranted && !askedOnEntry) {
            askedOnEntry = true
            showExplanation = true
        }
    }

    fun copyText(value: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }

    if (showExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.eyedropper_permission_explanation_title,
            messageRes = R.string.eyedropper_permission_explanation_body,
            onConfirm = {
                showExplanation = false
                permission.onRequestPermissions()
            },
            onDismiss = { showExplanation = false },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.eyedropper_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "eyedropper-intro") {
                Text(
                    text = stringResource(id = R.string.eyedropper_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasCamera) {
                item(key = "eyedropper-no-camera") {
                    ErrorCard(
                        title = stringResource(id = R.string.eyedropper_no_camera_title),
                        body = stringResource(id = R.string.eyedropper_no_camera_body),
                    )
                }
            } else if (!permission.allPermissionsGranted) {
                item(key = "eyedropper-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.eyedropper_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.eyedropper_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { showExplanation = true }) {
                                Text(text = stringResource(id = R.string.eyedropper_permission_action))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(onClick = { openAppSettings(context) }) {
                                Text(text = stringResource(id = R.string.eyedropper_open_settings))
                            }
                        }
                    }
                }
            } else {
                item(key = "eyedropper-camera") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                EyedropperCameraPreview(
                                    onColor = onColorSampled,
                                    onError = onCameraError,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                ReticleOverlay(
                                    color = onColor(Color.Black),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (uiState.cameraError) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(id = R.string.eyedropper_camera_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.eyedropper_live_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                uiState.liveColor?.let { live ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(
                                                color = live.toComposeColor(),
                                                shape = RoundedCornerShape(6.dp),
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(6.dp),
                                            ),
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = live.hex,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                } ?: Text(
                                    text = stringResource(id = R.string.eyedropper_waiting_color),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item(key = "eyedropper-controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onPinColor,
                            enabled = uiState.liveColor != null,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.eyedropper_pin))
                        }
                        OutlinedButton(
                            onClick = onSavePinned,
                            enabled = uiState.pinned != null,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.eyedropper_save))
                        }
                    }
                }

                item(key = "eyedropper-current") {
                    ColorCard(
                        color = uiState.pinned,
                        emptyText = stringResource(id = R.string.eyedropper_waiting_color),
                        onCopy = { value -> copyText(value) },
                    )
                }

                item(key = "eyedropper-saved-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.eyedropper_saved_title, uiState.saved.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        if (uiState.saved.isNotEmpty()) {
                            TextButton(onClick = onClearSaved) {
                                Text(text = stringResource(id = R.string.eyedropper_clear))
                            }
                        }
                    }
                }

                if (uiState.saved.isEmpty()) {
                    item(key = "eyedropper-saved-empty") {
                        Text(
                            text = stringResource(id = R.string.eyedropper_saved_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(
                        items = uiState.saved,
                        key = { color -> color.hex },
                    ) { color ->
                        SavedColorCard(
                            color = color,
                            onCopy = { value -> copyText(value) },
                            onRemove = { onRemoveSaved(color) },
                        )
                    }
                }

                item(key = "eyedropper-note") {
                    Text(
                        text = stringResource(id = R.string.eyedropper_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReticleOverlay(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val arm = 18.dp.toPx()
        val gap = 6.dp.toPx()
        val stroke = 2.dp.toPx()
        drawLine(color, Offset(center.x - arm, center.y), Offset(center.x - gap, center.y), stroke)
        drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + arm, center.y), stroke)
        drawLine(color, Offset(center.x, center.y - arm), Offset(center.x, center.y - gap), stroke)
        drawLine(color, Offset(center.x, center.y + gap), Offset(center.x, center.y + arm), stroke)
        drawCircle(
            color = color,
            radius = 22.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun ColorCard(
    color: RgbColor?,
    emptyText: String,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.eyedropper_current_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (color == null) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                color = color.toComposeColor(),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp),
                            ),
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        ColorRow(
                            label = stringResource(id = R.string.eyedropper_hex),
                            value = color.hex,
                            onCopy = onCopy,
                        )
                        ColorRow(
                            label = stringResource(id = R.string.eyedropper_rgb),
                            value = ColorMath.formatRgb(color.r, color.g, color.b),
                            onCopy = onCopy,
                        )
                        ColorRow(
                            label = stringResource(id = R.string.eyedropper_hsl),
                            value = ColorMath.formatHsl(color.hsl),
                            onCopy = onCopy,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedColorCard(
    color: RgbColor,
    onCopy: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = color.toComposeColor(),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(8.dp),
                    ),
            )
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = color.hex,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = ColorMath.formatRgb(color.r, color.g, color.b) +
                        " · " + ColorMath.formatHsl(color.hsl),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onCopy(color.hex) }) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(id = R.string.eyedropper_copy),
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.eyedropper_remove),
                )
            }
        }
    }
}

@Composable
private fun ColorRow(
    label: String,
    value: String,
    onCopy: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(width = 38.dp, height = 20.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = { onCopy(value) },
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(id = R.string.eyedropper_copy),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ErrorCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private fun RgbColor.toComposeColor(): Color =
    Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
