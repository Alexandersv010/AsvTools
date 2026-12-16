package com.alexandersv010.asvtools.feature.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import com.alexandersv010.asvtools.core.ui.components.Button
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
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import kotlinx.coroutines.launch

/**
 * Alta o edición de una cuenta de cliente.
 *
 * El correo se propone con el nombre y se puede editar. La contraseña es
 * dictable y se puede cambiar con «Otra» o escribir a mano. «Añadir cuenta»
 * copia el correo y abre la pantalla del sistema; guardar deja la cuenta como
 * pendiente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientAccountFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClientAccountFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val copiedText = stringResource(id = R.string.clients_copied)
    val accountHint = stringResource(id = R.string.clients_add_account_hint)
    val noApps = stringResource(id = R.string.clients_error_no_apps)

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (uiState.isEditing) {
                                R.string.clients_form_edit_title
                            } else {
                                R.string.clients_form_new_title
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (uiState.notFound) {
            EmptyState(
                text = stringResource(id = R.string.clients_not_found),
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "form-intro") {
                Notice(text = accountHint)
            }

            item(key = "form-client") {
                OutlinedTextField(
                    value = uiState.cliente,
                    onValueChange = viewModel::setCliente,
                    label = { Text(text = stringResource(id = R.string.clients_field_client)) },
                    singleLine = true,
                    isError = ClientAccountFormError.CLIENT in uiState.errors,
                    supportingText = {
                        FieldSupport(
                            isError = ClientAccountFormError.CLIENT in uiState.errors,
                            errorRes = R.string.clients_error_client,
                            hintRes = null,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-label") {
                OutlinedTextField(
                    value = uiState.etiqueta,
                    onValueChange = viewModel::setEtiqueta,
                    label = { Text(text = stringResource(id = R.string.clients_field_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "form-email") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = uiState.correo,
                        onValueChange = viewModel::setCorreo,
                        label = { Text(text = stringResource(id = R.string.clients_field_email)) },
                        singleLine = true,
                        isError = ClientAccountFormError.EMAIL in uiState.errors,
                        supportingText = {
                            FieldSupport(
                                isError = ClientAccountFormError.EMAIL in uiState.errors,
                                errorRes = R.string.clients_error_email,
                                hintRes = R.string.clients_email_hint,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            if (uiState.correo.isBlank()) return@OutlinedButton
                            clipboard.setText(AnnotatedString(uiState.correo))
                            scope.launch { snackbarHostState.showSnackbar(copiedText) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.clients_copy_email),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            item(key = "form-password") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = viewModel::setPassword,
                        label = {
                            Text(text = stringResource(id = R.string.clients_field_password))
                        },
                        singleLine = true,
                        isError = ClientAccountFormError.PASSWORD in uiState.errors,
                        supportingText = {
                            FieldSupport(
                                isError = ClientAccountFormError.PASSWORD in uiState.errors,
                                errorRes = R.string.clients_error_password,
                                hintRes = R.string.clients_password_hint,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = viewModel::generateAnotherPassword,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.clients_password_other))
                        }
                        OutlinedButton(
                            onClick = {
                                if (uiState.password.isBlank()) return@OutlinedButton
                                clipboard.setText(AnnotatedString(uiState.password))
                                scope.launch { snackbarHostState.showSnackbar(copiedText) }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.clients_copy_password))
                        }
                    }
                }
            }

            item(key = "form-add-account") {
                Button(
                    onClick = {
                        if (uiState.correo.isNotBlank()) {
                            clipboard.setText(AnnotatedString(uiState.correo))
                        }
                        val target = ClientAccountIntents.openAddAccount(context)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (target == null) noApps else accountHint,
                            )
                        }
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.clients_add_account))
                }
            }

            item(key = "form-save") {
                OutlinedButton(
                    onClick = viewModel::save,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.clients_save))
                }
            }
        }
    }
}

/** Texto bajo el campo: el error si lo hay, o la pista de siempre. */
@Composable
private fun FieldSupport(
    isError: Boolean,
    errorRes: Int,
    hintRes: Int?,
) {
    if (!isError && hintRes == null) return
    Text(
        text = stringResource(id = if (isError) errorRes else hintRes!!),
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}
