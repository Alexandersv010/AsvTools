package com.alexandersv010.asvtools.feature.security.stego

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.feature.images.DetailRow
import com.alexandersv010.asvtools.feature.images.formatDimensions
import com.alexandersv010.asvtools.feature.images.formatFileSize
import com.alexandersv010.asvtools.feature.images.rememberStorageSaveGate

/**
 * Ocultar texto en una imagen (esteganografía).
 *
 * Elige una imagen con el selector del sistema, escribe un mensaje corto y
 * guarda una copia PNG con el texto escondido en los bits menos significativos.
 * La contraseña es opcional: si se activa, el mensaje se cifra antes de
 * esconderlo. Todo ocurre en el móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StegoHideScreen(
    uiState: StegoHideUiState,
    onBack: () -> Unit,
    onOpenRead: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onMessageChanged: (String) -> Unit,
    onEncryptChanged: (Boolean) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onSave: () -> Unit,
    onPermissionDenied: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onImagePicked(uri) }

    val saveWithPermission = rememberStorageSaveGate(
        onProceed = onSave,
        onDenied = onPermissionDenied,
    )

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.stego_hide_title)) },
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
            item(key = "stego-intro") {
                Text(
                    text = stringResource(id = R.string.stego_hide_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "stego-open-read") {
                OutlinedButton(
                    onClick = onOpenRead,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.stego_open_read))
                }
            }

            item(key = "stego-source") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        val preview = uiState.preview
                        if (preview != null) {
                            Image(
                                bitmap = preview.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (uiState.isLoading) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(id = R.string.images_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        if (uiState.hasImage) {
                            Spacer(modifier = Modifier.height(Spacing.sm))
                            DetailRow(
                                label = stringResource(id = R.string.images_dimensions_label),
                                value = formatDimensions(uiState.width, uiState.height),
                            )
                            DetailRow(
                                label = stringResource(id = R.string.stego_capacity_label),
                                value = stringResource(id = R.string.stego_capacity_value, uiState.maxMessageBytes),
                            )
                        }

                        Spacer(modifier = Modifier.height(Spacing.md))
                        Button(
                            onClick = {
                                pickImage.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (uiState.hasImage) R.string.images_change else R.string.images_pick,
                                ),
                            )
                        }
                    }
                }
            }

            if (uiState.hasImage) {
                item(key = "stego-message") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            OutlinedTextField(
                                value = uiState.message,
                                onValueChange = onMessageChanged,
                                label = { Text(text = stringResource(id = R.string.stego_message_label)) },
                                minLines = 3,
                                isError = uiState.tooLarge,
                                supportingText = {
                                    if (uiState.tooLarge) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.stego_too_large,
                                                uiState.messageBytes,
                                                uiState.maxMessageBytes,
                                            ),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(
                                                id = R.string.stego_usage,
                                                uiState.messageBytes,
                                                uiState.maxMessageBytes,
                                            ),
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(modifier = Modifier.height(Spacing.sm))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Switch(
                                    checked = uiState.encrypt,
                                    onCheckedChange = onEncryptChanged,
                                )
                                Column(modifier = Modifier.padding(start = Spacing.sm)) {
                                    Text(
                                        text = stringResource(id = R.string.stego_encrypt_switch),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = stringResource(id = R.string.stego_encrypt_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (uiState.encrypt) {
                                Spacer(modifier = Modifier.height(Spacing.sm))
                                OutlinedTextField(
                                    value = uiState.password,
                                    onValueChange = onPasswordChanged,
                                    label = { Text(text = stringResource(id = R.string.stego_password_label)) },
                                    singleLine = true,
                                    visualTransformation = if (uiState.passwordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    isError = uiState.password.isEmpty(),
                                    supportingText = if (uiState.password.isEmpty()) {
                                        {
                                            Text(
                                                text = stringResource(id = R.string.stego_password_required),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = onTogglePasswordVisible) {
                                            Icon(
                                                imageVector = if (uiState.passwordVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = stringResource(
                                                    id = if (uiState.passwordVisible) {
                                                        R.string.stego_hide_password
                                                    } else {
                                                        R.string.stego_show_password
                                                    },
                                                ),
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                item(key = "stego-save") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        if (uiState.isSaving) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(id = R.string.stego_saving),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        uiState.saved?.let { saved ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(Spacing.lg)) {
                                    Text(
                                        text = stringResource(id = R.string.stego_saved_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    DetailRow(
                                        label = stringResource(id = R.string.compress_saved_file),
                                        value = saved.fileName,
                                    )
                                    DetailRow(
                                        label = stringResource(id = R.string.compress_saved_size),
                                        value = formatFileSize(saved.sizeBytes),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = saveWithPermission,
                            enabled = uiState.canSave,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.stego_save_png))
                        }
                        Text(
                            text = stringResource(id = R.string.stego_original_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun StegoNotice.messageRes(): Int = when (this) {
    StegoNotice.SAVED -> R.string.stego_notice_saved
    StegoNotice.FAILED -> R.string.stego_notice_failed
    StegoNotice.LOAD_FAILED -> R.string.stego_notice_load_failed
    StegoNotice.TOO_LARGE -> R.string.stego_notice_too_large
    StegoNotice.EMPTY_MESSAGE -> R.string.stego_notice_empty
    StegoNotice.PASSWORD_REQUIRED -> R.string.stego_notice_password
    StegoNotice.IMAGE_TOO_LARGE -> R.string.stego_notice_image_too_large
    StegoNotice.MESSAGE_TOO_LONG -> R.string.stego_notice_message_long
    StegoNotice.PERMISSION_DENIED -> R.string.images_permission_denied
}
