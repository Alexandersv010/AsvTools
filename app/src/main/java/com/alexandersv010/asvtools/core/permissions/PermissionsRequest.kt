package com.alexandersv010.asvtools.core.permissions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Card
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

/**
 * Estado de una solicitud de permisos, listo para usar desde cualquier pantalla.
 */
@Stable
class PermissionsRequestState(
    val permissions: List<String>,
    val allPermissionsGranted: Boolean,
    val shouldShowRationale: Boolean,
    val onRequestPermissions: () -> Unit,
)

/**
 * Helper reutilizable de permisos basado en Accompanist.
 *
 * Cualquier pantalla puede pedir su grupo de permisos con una sola llamada:
 * el estado indica si están concedidos y [onRequestPermissions] lanza la
 * solicitud del sistema.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberPermissionsRequest(
    permissions: List<String> = AsvToolsPermissions.all,
): PermissionsRequestState {
    val permissionsState = rememberMultiplePermissionsState(permissions = permissions)

    return PermissionsRequestState(
        permissions = permissions,
        allPermissionsGranted = permissionsState.allPermissionsGranted,
        shouldShowRationale = permissionsState.shouldShowRationale,
        onRequestPermissions = { permissionsState.launchMultiplePermissionRequest() },
    )
}

/**
 * Diálogo que explica para qué sirve un permiso antes de pedirlo.
 */
@Composable
fun PermissionsExplanationDialog(
    @StringRes titleRes: Int,
    @StringRes messageRes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = titleRes)) },
        text = { Text(text = stringResource(id = messageRes)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(id = R.string.permission_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.permission_dialog_dismiss))
            }
        },
    )
}

/**
 * Tarjeta de permisos: muestra el estado y pide los permisos con una
 * explicación previa.
 */
@Composable
fun PermissionRequestCard(
    state: PermissionsRequestState,
    modifier: Modifier = Modifier,
) {
    var showExplanation by rememberSaveable { mutableStateOf(false) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.permissions_status_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = if (state.allPermissionsGranted) {
                        R.string.permissions_status_granted
                    } else {
                        R.string.permissions_status_missing
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!state.allPermissionsGranted) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { showExplanation = true }) {
                    Text(text = stringResource(id = R.string.permissions_request_action))
                }
            }
        }
    }

    if (showExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.permissions_explanation_title,
            messageRes = R.string.permissions_explanation_message,
            onConfirm = {
                showExplanation = false
                state.onRequestPermissions()
            },
            onDismiss = { showExplanation = false },
        )
    }
}
