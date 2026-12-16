package com.alexandersv010.asvtools.feature.device.hardware

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.device.DeviceBar
import com.alexandersv010.asvtools.feature.device.DeviceInfoRow
import com.alexandersv010.asvtools.feature.device.DeviceNotice
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.formatDeviceBytes
import com.alexandersv010.asvtools.feature.device.formatFrequencyMhz

/** Almacenamiento, memoria, CPU y datos del sistema. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareScreen(
    uiState: HardwareUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.device_hardware_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(innerPadding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "storage") {
                DeviceSection(title = stringResource(id = R.string.device_hardware_storage)) {
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_total),
                        formatDeviceBytes(uiState.storageTotal),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_used),
                        formatDeviceBytes(uiState.storageUsed),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_free),
                        formatDeviceBytes(uiState.storageFree),
                    )
                    DeviceBar(
                        fraction = uiState.storageUsedPercent / 100f,
                        label = "${uiState.storageUsedPercent} %",
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.device_hardware_categories),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            item(key = "memory") {
                DeviceSection(title = stringResource(id = R.string.device_hardware_memory)) {
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_total),
                        formatDeviceBytes(uiState.ramTotal),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_available),
                        formatDeviceBytes(uiState.ramAvailable),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_low_memory),
                        if (uiState.lowMemory) {
                            stringResource(id = R.string.device_hardware_yes)
                        } else {
                            stringResource(id = R.string.device_hardware_no)
                        },
                    )
                    val usedFraction = if (uiState.ramTotal > 0) {
                        (uiState.ramTotal - uiState.ramAvailable).toFloat() / uiState.ramTotal
                    } else {
                        0f
                    }
                    DeviceBar(
                        fraction = usedFraction,
                        label = stringResource(id = R.string.device_hardware_ram_used),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }

            item(key = "cpu") {
                DeviceSection(title = stringResource(id = R.string.device_hardware_cpu)) {
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_cores),
                        uiState.cores.toString(),
                    )
                    DeviceInfoRow(stringResource(id = R.string.device_hardware_abi), uiState.abi)
                    uiState.frequencies.forEach { core ->
                        DeviceInfoRow(
                            label = "CPU ${core.index}",
                            value = core.maxKhz?.let { khz -> formatFrequencyMhz(khz) }
                                ?: stringResource(id = R.string.device_hardware_unavailable),
                        )
                    }
                    uiState.frequencyNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            item(key = "system") {
                DeviceSection(title = stringResource(id = R.string.device_hardware_system)) {
                    DeviceInfoRow(stringResource(id = R.string.device_hardware_model), uiState.model)
                    DeviceInfoRow(stringResource(id = R.string.device_hardware_brand), uiState.brand)
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_manufacturer),
                        uiState.manufacturer,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_android),
                        uiState.androidVersion,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_security_patch),
                        uiState.securityPatch,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_kernel),
                        uiState.kernel,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_density),
                        uiState.density,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_resolution),
                        uiState.resolution,
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_hardware_fingerprint),
                        uiState.fingerprint,
                    )
                }
            }

            item(key = "notice") {
                DeviceNotice(text = stringResource(id = R.string.device_hardware_notice))
            }
        }
    }
}
