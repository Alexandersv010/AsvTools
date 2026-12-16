package com.alexandersv010.asvtools.feature.security

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import kotlinx.coroutines.launch

/**
 * Huella de un archivo.
 *
 * Se elige con el selector del sistema y se calcula el SHA-256 en streaming,
 * con progreso. El archivo no sale del móvil. Si hay clave de VirusTotal se
 * puede consultar la huella, sin subir el archivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileHashScreen(
    uiState: FileHashUiState,
    onBack: () -> Unit,
    onFilePicked: (android.net.Uri) -> Unit,
    onPastedHashChange: (String) -> Unit,
    onCompare: () -> Unit,
    onCheckReputation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMessage = stringResource(id = R.string.file_copied)
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onFilePicked(uri)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.file_title)) },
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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "file-notice") {
                SettingsHint(text = stringResource(id = R.string.file_not_uploaded))
            }

            item(key = "file-pick") {
                Button(
                    onClick = { pickFile.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(id = R.string.file_choose))
                }
            }

            item(key = "file-data") {
                if (uiState.fileName == null && uiState.hash == null) {
                    SettingsHint(text = stringResource(id = R.string.file_none))
                } else {
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = uiState.fileName ?: stringResource(R.string.file_unknown_value),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${bytesText(uiState.fileSize)} · " +
                                    (uiState.mimeType ?: stringResource(R.string.file_unknown_value)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.sm))
                            if (uiState.hashing) {
                                Text(
                                    text = stringResource(
                                        id = R.string.file_hashing,
                                        bytesText(uiState.readBytes),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            uiState.hash?.let { hash ->
                                Text(
                                    text = hash,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(hash))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(copiedMessage)
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.width(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.xs))
                                    Text(stringResource(id = R.string.file_copy))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "file-compare") {
                SettingsGroupTitle(stringResource(id = R.string.file_compare))
                SettingsGroupCard {
                    OutlinedTextField(
                        value = uiState.pastedHash,
                        onValueChange = onPastedHashChange,
                        singleLine = true,
                        label = { Text(stringResource(id = R.string.file_compare_field)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    )
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        OutlinedButton(
                            onClick = onCompare,
                            enabled = uiState.hash != null && uiState.pastedHash.isNotBlank(),
                        ) {
                            Text(stringResource(id = R.string.file_compare_action))
                        }
                    }
                    uiState.match?.let { match ->
                        SettingsHint(
                            text = stringResource(
                                id = if (match) R.string.file_match else R.string.file_no_match,
                            ),
                        )
                    }
                }
            }

            item(key = "file-reputation") {
                SettingsGroupTitle(stringResource(id = R.string.file_reputation))
                SettingsGroupCard {
                    if (!uiState.hasKey) {
                        SettingsHint(text = stringResource(id = R.string.file_reputation_none))
                    } else {
                        TextButton(
                            onClick = onCheckReputation,
                            enabled = uiState.hash != null && !uiState.checkingReputation,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        ) {
                            Text(
                                stringResource(
                                    id = if (uiState.checkingReputation) {
                                        R.string.link_checking
                                    } else {
                                        R.string.file_reputation_action
                                    },
                                ),
                            )
                        }
                        SettingsHint(text = stringResource(id = R.string.file_reputation_hint))
                        reputationText(uiState.reputation)?.let { text ->
                            SettingsHint(text = text)
                        }
                    }
                }
            }
        }
    }
}

private fun bytesText(value: Long): String = when {
    value <= 0L -> "-"
    value < 1024L -> "$value B"
    value < 1024L * 1024L -> String.format(java.util.Locale("es", "ES"), "%.1f kB", value / 1024.0)
    else -> String.format(
        java.util.Locale("es", "ES"),
        "%.1f MB",
        value / (1024.0 * 1024.0),
    )
}
