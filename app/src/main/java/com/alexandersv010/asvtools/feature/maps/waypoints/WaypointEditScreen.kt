package com.alexandersv010.asvtools.feature.maps.waypoints

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MyLocation
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest

/** Alta y edición de un waypoint. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaypointEditScreen(
    uiState: WaypointEditUiState,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onLatitudeChanged: (String) -> Unit,
    onLongitudeChanged: (String) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onSave: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var pendingLocation by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted && pendingLocation) {
            pendingLocation = false
            onUseCurrentLocation()
        }
    }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    if (showPermissionDialog) {
        PermissionsExplanationDialog(
            titleRes = R.string.waypoint_permission_title,
            messageRes = R.string.waypoint_permission_message,
            onConfirm = {
                showPermissionDialog = false
                permissions.onRequestPermissions()
            },
            onDismiss = { showPermissionDialog = false },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (uiState.isNew) {
                                R.string.waypoint_edit_title_new
                            } else {
                                R.string.waypoint_edit_title_edit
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.isMissing) {
                Text(
                    text = stringResource(id = R.string.waypoint_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                return@Column
            }

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = { Text(text = stringResource(id = R.string.waypoint_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedTextField(
                value = uiState.notes,
                onValueChange = onNotesChanged,
                label = { Text(text = stringResource(id = R.string.waypoint_notes)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
            )

            OutlinedTextField(
                value = uiState.latitude,
                onValueChange = onLatitudeChanged,
                label = { Text(text = stringResource(id = R.string.waypoint_latitude)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            OutlinedTextField(
                value = uiState.longitude,
                onValueChange = onLongitudeChanged,
                label = { Text(text = stringResource(id = R.string.waypoint_longitude)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            OutlinedButton(
                onClick = {
                    if (permissions.allPermissionsGranted) {
                        onUseCurrentLocation()
                    } else {
                        pendingLocation = true
                        showPermissionDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = null,
                )
                Text(
                    text = stringResource(id = R.string.waypoint_use_location),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            if (uiState.locationUnavailable) {
                Text(
                    text = stringResource(id = R.string.waypoint_location_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val error = uiState.error
            if (error != null) {
                Text(
                    text = stringResource(id = error.messageRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (uiState.saveFailed) {
                Text(
                    text = stringResource(id = R.string.waypoint_save_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = onSave,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = if (uiState.isSaving) {
                            R.string.waypoint_saving
                        } else {
                            R.string.waypoint_save
                        },
                    ),
                )
            }
        }
    }
}

@StringRes
private fun WaypointError.messageRes(): Int = when (this) {
    WaypointError.EMPTY_NAME -> R.string.waypoint_error_empty_name
    WaypointError.NAME_TOO_LONG -> R.string.waypoint_error_name_long
    WaypointError.INVALID_LATITUDE -> R.string.waypoint_error_latitude
    WaypointError.INVALID_LONGITUDE -> R.string.waypoint_error_longitude
}
