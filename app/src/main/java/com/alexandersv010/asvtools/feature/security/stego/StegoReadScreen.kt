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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlinx.coroutines.launch

/**
 * Leer un mensaje oculto en una imagen.
 *
 * Elige una imagen PNG, pide la contraseña solo si el mensaje está cifrado y
 * muestra el texto encontrado. No guarda nada: la lectura es local y se
 * descarta al salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StegoReadScreen(
    uiState: StegoReadUiState,
    onBack: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(id = R.string.stego_copied)

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onImagePicked(uri) }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.stego_read_title)) },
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
            item(key = "stego-read-intro") {
                Text(
                    text = stringResource(id = R.string.stego_read_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "stego-read-source") {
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
                            Spacer(modifier = Modifier.height(Spacing.sm))
                        }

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
                                    id = if (uiState.hasImage) R.string.images_change else R.string.stego_read_pick,
                                ),
                            )
                        }
                    }
                }
            }

            if (uiState.hasImage) {
                item(key = "stego-read-password") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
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
                                supportingText = {
                                    Text(text = stringResource(id = R.string.stego_read_password_help))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(Spacing.sm))
                            Button(
                                onClick = onRead,
                                enabled = !uiState.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.stego_read_action))
                            }
                            if (uiState.isWorking) {
                                Spacer(modifier = Modifier.height(Spacing.sm))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text(
                                        text = stringResource(id = R.string.stego_reading),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.result?.let { message ->
                    item(key = "stego-read-result") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(Spacing.lg)) {
                                Text(
                                    text = stringResource(id = R.string.stego_read_result_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(
                                        id = if (uiState.encrypted) {
                                            R.string.stego_read_encrypted_badge
                                        } else {
                                            R.string.stego_read_plain_badge
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(Spacing.sm))
                                SelectionContainer {
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                                Spacer(modifier = Modifier.height(Spacing.sm))
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(message))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(copiedText)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(text = stringResource(id = R.string.stego_copy_message))
                                }
                            }
                        }
                    }
                }

                uiState.error?.let { error ->
                    item(key = "stego-read-error") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(Spacing.lg)) {
                                Text(
                                    text = stringResource(id = R.string.stego_read_error_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.height(Spacing.xs))
                                Text(
                                    text = stringResource(id = error.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun StegoReadError.labelRes(): Int = when (this) {
    StegoReadError.NO_MESSAGE -> R.string.stego_error_no_message
    StegoReadError.UNSUPPORTED -> R.string.stego_error_unsupported
    StegoReadError.CORRUPT -> R.string.stego_error_corrupt
    StegoReadError.EMPTY -> R.string.stego_error_empty
    StegoReadError.PASSWORD_REQUIRED -> R.string.stego_error_password_required
    StegoReadError.WRONG_PASSWORD -> R.string.stego_error_wrong_password
    StegoReadError.IMAGE_TOO_LARGE -> R.string.stego_notice_image_too_large
    StegoReadError.LOAD_FAILED -> R.string.stego_notice_load_failed
    StegoReadError.INVALID_IMAGE -> R.string.stego_error_corrupt
}
