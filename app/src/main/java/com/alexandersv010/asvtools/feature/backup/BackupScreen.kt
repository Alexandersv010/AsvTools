package com.alexandersv010.asvtools.feature.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Pantalla con ViewModel de la copia de seguridad. */
@Composable
fun BackupRouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    BackupScreen(
        operation = operation,
        onBack = onBack,
        onExport = viewModel::export,
        onImport = viewModel::import,
        suggestedFileName = viewModel::suggestedFileName,
        onDismissResult = viewModel::reset,
        modifier = modifier,
    )
}

/**
 * Copia de seguridad completa y cifrada.
 *
 * Exporta con el selector de archivos de Android (sin nube) y avisa antes de
 * reemplazar los datos al importar. La contraseña no se guarda en ningún sitio:
 * sin ella el archivo no se puede abrir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    operation: BackupOperation,
    onBack: () -> Unit,
    onExport: (Uri, String) -> Unit,
    onImport: (Uri, String) -> Unit,
    suggestedFileName: () -> String,
    onDismissResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val working = operation is BackupOperation.Working
    var exportPassword by remember { mutableStateOf("") }
    var exportRepeat by remember { mutableStateOf("") }
    var exportVisible by remember { mutableStateOf(false) }
    var importPassword by remember { mutableStateOf("") }
    var importVisible by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            onExport(uri, exportPassword)
            exportPassword = ""
            exportRepeat = ""
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) pendingImport = uri
    }

    val canExport = exportPassword.length >= MIN_PASSWORD &&
        exportPassword == exportRepeat &&
        !working
    val canImport = importPassword.length >= MIN_PASSWORD && !working

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.backup_title)) },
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item(key = "backup-intro") {
                Notice(text = stringResource(id = R.string.backup_intro))
            }

            item(key = "backup-status") {
                when (operation) {
                    is BackupOperation.Working -> Card(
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
                                text = stringResource(
                                    id = if (operation.importing) {
                                        R.string.backup_importing
                                    } else {
                                        R.string.backup_exporting
                                    },
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            LinearProgressIndicator(
                                progress = { operation.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    is BackupOperation.Done -> ResultCard(
                        text = if (operation.imported) {
                            stringResource(
                                id = R.string.backup_import_done,
                                operation.summary.tables,
                                operation.summary.rows,
                            )
                        } else {
                            stringResource(
                                id = R.string.backup_export_done,
                                operation.summary.tables,
                                operation.summary.rows,
                            )
                        },
                        onDismiss = onDismissResult,
                    )
                    is BackupOperation.Failed -> ResultCard(
                        text = stringResource(id = errorText(operation.error)),
                        onDismiss = onDismissResult,
                    )
                    BackupOperation.Idle -> Unit
                }
            }

            item(key = "backup-export") {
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
                            text = stringResource(id = R.string.backup_export_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(id = R.string.backup_export_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PasswordField(
                            value = exportPassword,
                            onValueChange = { value -> exportPassword = value },
                            visible = exportVisible,
                            onVisibleChange = { value -> exportVisible = value },
                            label = stringResource(id = R.string.backup_password),
                        )
                        PasswordField(
                            value = exportRepeat,
                            onValueChange = { value -> exportRepeat = value },
                            visible = exportVisible,
                            onVisibleChange = { value -> exportVisible = value },
                            label = stringResource(id = R.string.backup_password_repeat),
                            error = exportRepeat.isNotEmpty() && exportRepeat != exportPassword,
                        )
                        Text(
                            text = stringResource(id = R.string.backup_password_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { exportLauncher.launch(suggestedFileName()) },
                            enabled = canExport,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.backup_export_action))
                        }
                    }
                }
            }

            item(key = "backup-import") {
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
                            text = stringResource(id = R.string.backup_import_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(id = R.string.backup_import_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PasswordField(
                            value = importPassword,
                            onValueChange = { value -> importPassword = value },
                            visible = importVisible,
                            onVisibleChange = { value -> importVisible = value },
                            label = stringResource(id = R.string.backup_password),
                        )
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            enabled = canImport,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.backup_import_action))
                        }
                    }
                }
            }

            item(key = "backup-note") {
                Text(
                    text = stringResource(id = R.string.backup_keystore_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(text = stringResource(id = R.string.backup_replace_title)) },
            text = { Text(text = stringResource(id = R.string.backup_replace_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImport = null
                        onImport(uri, importPassword)
                        importPassword = ""
                    },
                ) {
                    Text(text = stringResource(id = R.string.backup_replace_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

/** Campo de contraseña con el ojo para verla. */
@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    label: String,
    error: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        isError = error,
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = { onVisibleChange(!visible) }) {
                Icon(
                    imageVector = if (visible) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = stringResource(
                        id = if (visible) R.string.backup_hide else R.string.backup_show,
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Tarjeta de resultado, con un botón para cerrarla. */
@Composable
private fun ResultCard(text: String, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_dismiss))
            }
        }
    }
}

/** Texto claro para cada fallo de la copia. */
private fun errorText(error: BackupError): Int = when (error) {
    BackupError.WRONG_PASSWORD -> R.string.backup_error_password
    BackupError.INVALID_FILE -> R.string.backup_error_invalid
    BackupError.NEWER_VERSION -> R.string.backup_error_newer
    BackupError.IO -> R.string.backup_error_io
}

/** Longitud mínima de la contraseña de la copia. */
private const val MIN_PASSWORD = 6
