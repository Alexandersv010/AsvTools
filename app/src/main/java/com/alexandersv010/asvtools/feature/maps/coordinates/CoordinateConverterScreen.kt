package com.alexandersv010.asvtools.feature.maps.coordinates

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Place
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import kotlinx.coroutines.launch

/**
 * Conversor de coordenadas: decimal, GMS, GDM, UTM y MGRS.
 *
 * El usuario escribe una representación y ve todas las demás. Los composables
 * solo pintan el estado del ViewModel; la conversión está en [CoordinateMath].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoordinateConverterScreen(
    uiState: CoordinateUiState,
    onBack: () -> Unit,
    onModeSelected: (CoordinateMode) -> Unit,
    onDecimalLatChanged: (String) -> Unit,
    onDecimalLonChanged: (String) -> Unit,
    onDmsLatChanged: (String) -> Unit,
    onDmsLonChanged: (String) -> Unit,
    onDdmLatChanged: (String) -> Unit,
    onDdmLonChanged: (String) -> Unit,
    onUtmZoneBandChanged: (String) -> Unit,
    onUtmEastingChanged: (String) -> Unit,
    onUtmNorthingChanged: (String) -> Unit,
    onMgrsChanged: (String) -> Unit,
    onSaveWaypoint: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(id = R.string.coord_copied)

    val copy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.coord_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.mode.ordinal,
                edgePadding = 0.dp,
            ) {
                CoordinateMode.entries.forEach { mode ->
                    Tab(
                        selected = uiState.mode == mode,
                        onClick = { onModeSelected(mode) },
                        text = {
                            Text(
                                text = stringResource(id = mode.labelRes()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.coord_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (uiState.mode) {
                            CoordinateMode.DECIMAL -> {
                                CoordinateField(
                                    value = uiState.decimalLat,
                                    onValueChange = onDecimalLatChanged,
                                    label = stringResource(id = R.string.coord_lat),
                                    hint = stringResource(id = R.string.coord_hint_lat_decimal),
                                    keyboardType = KeyboardType.Decimal,
                                )
                                CoordinateField(
                                    value = uiState.decimalLon,
                                    onValueChange = onDecimalLonChanged,
                                    label = stringResource(id = R.string.coord_lon),
                                    hint = stringResource(id = R.string.coord_hint_lon_decimal),
                                    keyboardType = KeyboardType.Decimal,
                                )
                            }

                            CoordinateMode.DMS -> {
                                CoordinateField(
                                    value = uiState.dmsLat,
                                    onValueChange = onDmsLatChanged,
                                    label = stringResource(id = R.string.coord_lat_dms),
                                    hint = stringResource(id = R.string.coord_hint_lat_dms),
                                )
                                CoordinateField(
                                    value = uiState.dmsLon,
                                    onValueChange = onDmsLonChanged,
                                    label = stringResource(id = R.string.coord_lon_dms),
                                    hint = stringResource(id = R.string.coord_hint_lon_dms),
                                )
                            }

                            CoordinateMode.DDM -> {
                                CoordinateField(
                                    value = uiState.ddmLat,
                                    onValueChange = onDdmLatChanged,
                                    label = stringResource(id = R.string.coord_lat_ddm),
                                    hint = stringResource(id = R.string.coord_hint_lat_ddm),
                                )
                                CoordinateField(
                                    value = uiState.ddmLon,
                                    onValueChange = onDdmLonChanged,
                                    label = stringResource(id = R.string.coord_lon_ddm),
                                    hint = stringResource(id = R.string.coord_hint_lon_ddm),
                                )
                            }

                            CoordinateMode.UTM -> {
                                CoordinateField(
                                    value = uiState.utmZoneBand,
                                    onValueChange = onUtmZoneBandChanged,
                                    label = stringResource(id = R.string.coord_utm_zone_band),
                                    hint = stringResource(id = R.string.coord_hint_utm_zone),
                                )
                                CoordinateField(
                                    value = uiState.utmEasting,
                                    onValueChange = onUtmEastingChanged,
                                    label = stringResource(id = R.string.coord_utm_easting),
                                    hint = stringResource(id = R.string.coord_hint_utm_easting),
                                    keyboardType = KeyboardType.Number,
                                )
                                CoordinateField(
                                    value = uiState.utmNorthing,
                                    onValueChange = onUtmNorthingChanged,
                                    label = stringResource(id = R.string.coord_utm_northing),
                                    hint = stringResource(id = R.string.coord_hint_utm_northing),
                                    keyboardType = KeyboardType.Number,
                                )
                            }

                            CoordinateMode.MGRS -> {
                                CoordinateField(
                                    value = uiState.mgrs,
                                    onValueChange = onMgrsChanged,
                                    label = stringResource(id = R.string.coord_mgrs),
                                    hint = stringResource(id = R.string.coord_hint_mgrs),
                                )
                            }
                        }

                        val error = uiState.error
                        if (error != null) {
                            Text(
                                text = stringResource(id = error.messageRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                val output = uiState.output
                if (output != null) {
                    Text(
                        text = stringResource(id = R.string.coord_output_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    CoordinateOutputRow(
                        label = stringResource(id = R.string.coord_output_decimal),
                        value = output.decimal,
                        onCopy = { copy(output.decimal) },
                    )
                    CoordinateOutputRow(
                        label = stringResource(id = R.string.coord_output_dms),
                        value = output.dms,
                        onCopy = { copy(output.dms) },
                    )
                    CoordinateOutputRow(
                        label = stringResource(id = R.string.coord_output_ddm),
                        value = output.ddm,
                        onCopy = { copy(output.ddm) },
                    )
                    output.utm?.let { utm ->
                        CoordinateOutputRow(
                            label = stringResource(id = R.string.coord_output_utm),
                            value = utm,
                            onCopy = { copy(utm) },
                        )
                    }
                    output.mgrs1m?.let { mgrs ->
                        CoordinateOutputRow(
                            label = stringResource(id = R.string.coord_output_mgrs_1m),
                            value = mgrs,
                            onCopy = { copy(mgrs) },
                        )
                    }
                    output.mgrs10m?.let { mgrs ->
                        CoordinateOutputRow(
                            label = stringResource(id = R.string.coord_output_mgrs_10m),
                            value = mgrs,
                            onCopy = { copy(mgrs) },
                        )
                    }
                    output.mgrs100m?.let { mgrs ->
                        CoordinateOutputRow(
                            label = stringResource(id = R.string.coord_output_mgrs_100m),
                            value = mgrs,
                            onCopy = { copy(mgrs) },
                        )
                    }

                    if (uiState.utmNote != null) {
                        Text(
                            text = stringResource(id = R.string.coord_note_utm_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedButton(
                        onClick = { onSaveWaypoint(output.latitude, output.longitude) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.coord_save_waypoint),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoordinateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        placeholder = { Text(text = hint) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}

@Composable
private fun CoordinateOutputRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SelectionContainer {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(id = R.string.coord_copy),
                )
            }
        }
    }
}

@StringRes
private fun CoordinateMode.labelRes(): Int = when (this) {
    CoordinateMode.DECIMAL -> R.string.coord_tab_decimal
    CoordinateMode.DMS -> R.string.coord_tab_dms
    CoordinateMode.DDM -> R.string.coord_tab_ddm
    CoordinateMode.UTM -> R.string.coord_tab_utm
    CoordinateMode.MGRS -> R.string.coord_tab_mgrs
}

@StringRes
private fun CoordinateError.messageRes(): Int = when (this) {
    CoordinateError.EMPTY -> R.string.coord_error_empty
    CoordinateError.INVALID_NUMBER -> R.string.coord_error_invalid_number
    CoordinateError.INVALID_FORMAT -> R.string.coord_error_invalid_format
    CoordinateError.LATITUDE_RANGE -> R.string.coord_error_latitude_range
    CoordinateError.LONGITUDE_RANGE -> R.string.coord_error_longitude_range
    CoordinateError.MINUTES_RANGE -> R.string.coord_error_minutes_range
    CoordinateError.SECONDS_RANGE -> R.string.coord_error_seconds_range
    CoordinateError.HEMISPHERE_CONFLICT -> R.string.coord_error_hemisphere_conflict
    CoordinateError.WRONG_HEMISPHERE -> R.string.coord_error_wrong_hemisphere
    CoordinateError.INVALID_ZONE -> R.string.coord_error_invalid_zone
    CoordinateError.INVALID_BAND -> R.string.coord_error_invalid_band
    CoordinateError.EASTING_RANGE -> R.string.coord_error_easting_range
    CoordinateError.NORTHING_RANGE -> R.string.coord_error_northing_range
    CoordinateError.OUTSIDE_UTM -> R.string.coord_error_outside_utm
    CoordinateError.INVALID_MGRS -> R.string.coord_error_invalid_mgrs
    CoordinateError.MGRS_DIGITS -> R.string.coord_error_mgrs_digits
    CoordinateError.BAND_MISMATCH -> R.string.coord_error_band_mismatch
    CoordinateError.ZONE_MISMATCH -> R.string.coord_error_zone_mismatch
}
