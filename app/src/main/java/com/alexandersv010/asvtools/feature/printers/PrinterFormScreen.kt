package com.alexandersv010.asvtools.feature.printers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterFormScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PrinterFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onBack()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (uiState.isEditing) {
                                R.string.printer_form_edit_title
                            } else {
                                R.string.printer_form_add_title
                            },
                        ),
                    )
                },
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
        if (uiState.missing) {
            EmptyState(
                text = stringResource(id = R.string.printer_form_error_missing),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }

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
            if (uiState.saveError) {
                item(key = "form-cipher-error") {
                    Notice(text = stringResource(id = R.string.printer_form_error_cipher))
                }
            }

            item(key = "form-name") {
                val nameInvalid = PrinterField.NAME in uiState.invalidFields
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text(text = stringResource(id = R.string.printer_form_name)) },
                    singleLine = true,
                    isError = nameInvalid,
                    supportingText = if (nameInvalid) {
                        { Text(text = stringResource(id = R.string.printer_form_error_name)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-type") {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(id = R.string.printer_form_type),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = Spacing.xs),
                    )
                    SettingsGroupCard {
                        SettingsChoiceRow(
                            title = stringResource(id = R.string.printer_form_type_octoprint),
                            subtitle = stringResource(id = R.string.printer_form_type_octoprint_hint),
                            selected = uiState.type == PrinterType.OCTOPRINT,
                            onClick = { viewModel.onTypeChange(PrinterType.OCTOPRINT) },
                        )
                        SettingsChoiceRow(
                            title = stringResource(id = R.string.printer_form_type_moonraker),
                            subtitle = stringResource(id = R.string.printer_form_type_moonraker_hint),
                            selected = uiState.type == PrinterType.MOONRAKER,
                            onClick = { viewModel.onTypeChange(PrinterType.MOONRAKER) },
                        )
                    }
                }
            }

            item(key = "form-url") {
                val urlInvalid = PrinterField.BASE_URL in uiState.invalidFields
                val urlError = when (PrinterUrlPolicy.checkUrl(PrinterUrlPolicy.normalizeBaseUrl(uiState.baseUrl))) {
                    PrinterUrlResult.EMPTY -> R.string.printer_form_error_url_empty
                    PrinterUrlResult.HTTP_NOT_LOCAL -> R.string.printer_form_error_url_local
                    else -> R.string.printer_form_error_url
                }
                OutlinedTextField(
                    value = uiState.baseUrl,
                    onValueChange = viewModel::onBaseUrlChange,
                    label = { Text(text = stringResource(id = R.string.printer_form_url)) },
                    singleLine = true,
                    isError = urlInvalid,
                    supportingText = {
                        Text(
                            text = if (urlInvalid) {
                                stringResource(id = urlError)
                            } else {
                                stringResource(id = R.string.printer_form_url_hint)
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-key") {
                val keyInvalid = PrinterField.API_KEY in uiState.invalidFields
                OutlinedTextField(
                    value = uiState.apiKey,
                    onValueChange = viewModel::onApiKeyChange,
                    label = { Text(text = stringResource(id = R.string.printer_form_api_key)) },
                    singleLine = true,
                    isError = keyInvalid,
                    supportingText = {
                        Text(
                            text = if (keyInvalid) {
                                stringResource(id = R.string.printer_form_error_api_key)
                            } else {
                                stringResource(
                                    id = if (uiState.isEditing) {
                                        R.string.printer_form_api_key_edit_hint
                                    } else {
                                        R.string.printer_form_api_key_new_hint
                                    },
                                )
                            },
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-webcam") {
                val webcamInvalid = PrinterField.WEBCAM_URL in uiState.invalidFields
                val webcamError = when (
                    PrinterUrlPolicy.checkUrl(
                        value = uiState.webcamUrl,
                        allowQuery = true,
                        allowFragment = true,
                    )
                ) {
                    PrinterUrlResult.HTTP_NOT_LOCAL -> R.string.printer_form_error_webcam_local
                    else -> R.string.printer_form_error_webcam
                }
                OutlinedTextField(
                    value = uiState.webcamUrl,
                    onValueChange = viewModel::onWebcamUrlChange,
                    label = { Text(text = stringResource(id = R.string.printer_form_webcam)) },
                    singleLine = true,
                    isError = webcamInvalid,
                    supportingText = {
                        Text(
                            text = if (webcamInvalid) {
                                stringResource(id = webcamError)
                            } else {
                                stringResource(id = R.string.printer_form_webcam_hint)
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-save") {
                Button(
                    onClick = viewModel::save,
                    enabled = uiState.loaded && !uiState.saving && !uiState.saved,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (uiState.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                    }
                    Text(text = stringResource(id = R.string.printer_form_save))
                }
            }
        }
    }
}
