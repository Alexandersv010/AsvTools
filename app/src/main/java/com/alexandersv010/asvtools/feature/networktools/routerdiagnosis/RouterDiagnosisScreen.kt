package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.warningColor

/** Color del semáforo; el gris queda para lo que no se pudo comprobar. */
@Composable
private fun stateColor(state: CheckState, error: Color, muted: Color): Color = when (state) {
    CheckState.OK -> MaterialTheme.colorScheme.tertiary
    CheckState.WARNING -> warningColor()
    CheckState.PROBLEM -> error
    CheckState.UNKNOWN -> muted
}

/**
 * Diagnóstico del router.
 *
 * Tres puntos con semáforo: doble NAT, redirecciones UPnP y prueba del puerto.
 * Explica cada aviso en lenguaje llano y los pasos para abrir el puerto. No
 * promete arreglos: la app solo mira y cuenta lo que ve.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterDiagnosisScreen(
    uiState: RouterDiagnosisUiState,
    onBack: () -> Unit,
    onPortChanged: (String) -> Unit,
    onStart: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val noticeText = when (uiState.notice) {
        DiagnosisNotice.NO_NETWORK ->
            stringResource(id = R.string.router_diagnosis_notice_no_network)
        DiagnosisNotice.NO_PUBLIC_IP ->
            stringResource(id = R.string.router_diagnosis_notice_no_public_ip)
        DiagnosisNotice.INVALID_PORT ->
            stringResource(id = R.string.router_diagnosis_port_error)
        DiagnosisNotice.FAILED ->
            stringResource(id = R.string.router_diagnosis_notice_failed)
        null -> null
    }

    LaunchedEffect(uiState.notice) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onNoticeShown()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.router_diagnosis_title)) },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.router_diagnosis_intro),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            item(key = "network") {
                NetworkCard(uiState = uiState)
            }

            item(key = "port-input") {
                OutlinedTextField(
                    value = uiState.portText,
                    onValueChange = onPortChanged,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !uiState.isRunning,
                    isError = uiState.portError,
                    label = {
                        Text(text = stringResource(id = R.string.router_diagnosis_port_label))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = if (uiState.portError) {
                        {
                            Text(
                                text = stringResource(
                                    id = R.string.router_diagnosis_port_error,
                                ),
                            )
                        }
                    } else {
                        null
                    },
                )
            }

            item(key = "start") {
                Button(
                    onClick = onStart,
                    enabled = !uiState.isRunning && !uiState.isLoadingNetwork,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (uiState.isRunning) {
                            stringResource(id = R.string.router_diagnosis_running)
                        } else {
                            stringResource(id = R.string.router_diagnosis_start)
                        },
                    )
                }
            }

            if (uiState.isRunning) {
                item(key = "progress") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = stringResource(id = R.string.router_diagnosis_running),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            uiState.overall?.let { overall ->
                item(key = "overall") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StateDot(state = overall)
                            Spacer(modifier = Modifier.size(12.dp))
                            Column {
                                Text(
                                    text = stringResource(
                                        id = R.string.router_diagnosis_summary_title,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = RouterDiagnosisMath.overallText(overall),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            uiState.nat?.let { nat ->
                item(key = "nat") {
                    CheckCard(
                        title = stringResource(id = R.string.router_diagnosis_nat_title),
                        state = nat.state,
                        detail = nat.detail,
                        badge = nat.title,
                    )
                }
            }

            uiState.upnp?.let { upnp ->
                item(key = "upnp") {
                    UpnpCard(upnp = upnp)
                }
            }

            uiState.port?.let { port ->
                item(key = "port-result") {
                    CheckCard(
                        title = stringResource(
                            id = R.string.router_diagnosis_port_title,
                            port.port,
                        ),
                        state = when (port.result) {
                            PortTestResult.OPEN -> CheckState.OK
                            PortTestResult.CLOSED_OR_NO_LOOPBACK -> CheckState.WARNING
                            PortTestResult.UNKNOWN -> CheckState.UNKNOWN
                        },
                        detail = port.detail,
                        badge = RouterDiagnosisMath.stateLabel(
                            when (port.result) {
                                PortTestResult.OPEN -> CheckState.OK
                                PortTestResult.CLOSED_OR_NO_LOOPBACK -> CheckState.WARNING
                                PortTestResult.UNKNOWN -> CheckState.UNKNOWN
                            },
                        ),
                    )
                }

                if (port.result != PortTestResult.OPEN) {
                    item(key = "steps") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(
                                        id = R.string.router_diagnosis_steps_title,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                RouterDiagnosisMath.portForwardingSteps(port.port)
                                    .forEachIndexed { index, step ->
                                        Text(
                                            text = "${index + 1}. $step",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(vertical = 2.dp),
                                        )
                                    }
                            }
                        }
                    }
                }
            }

            item(key = "note") {
                Text(
                    text = stringResource(id = R.string.router_diagnosis_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun NetworkCard(uiState: RouterDiagnosisUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.router_diagnosis_network_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val local = uiState.localIp
            if (local == null) {
                Text(
                    text = stringResource(id = R.string.router_diagnosis_network_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(
                        id = R.string.router_diagnosis_network_name,
                        uiState.networkName ?: "Ethernet",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(id = R.string.router_diagnosis_local_ip, local),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = stringResource(
                        id = R.string.router_diagnosis_gateway,
                        uiState.gatewayIp ?: "no disponible",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun UpnpCard(upnp: IgdResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StateDot(state = if (upnp.available) CheckState.OK else CheckState.UNKNOWN)
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = stringResource(id = R.string.router_diagnosis_upnp_title),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (!upnp.available) {
                Text(text = upnp.message, style = MaterialTheme.typography.bodySmall)
                return@Column
            }

            Text(text = upnp.message, style = MaterialTheme.typography.bodySmall)
            upnp.externalIp?.let { ip ->
                Text(
                    text = stringResource(
                        id = R.string.router_diagnosis_upnp_external,
                        ip,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
            upnp.mappings.forEach { mapping ->
                Text(
                    text = stringResource(
                        id = R.string.router_diagnosis_upnp_mapping,
                        mapping.externalPort ?: 0,
                        mapping.protocol.ifBlank { "TCP" },
                        mapping.internalClient.ifBlank { "-" },
                        mapping.internalPort ?: 0,
                        mapping.description,
                    ).trim(),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun CheckCard(
    title: String,
    state: CheckState,
    detail: String,
    badge: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StateDot(state = state)
                Spacer(modifier = Modifier.size(12.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = stateColor(
                        state = state,
                        error = MaterialTheme.colorScheme.error,
                        muted = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StateDot(state: CheckState) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(
                stateColor(
                    state = state,
                    error = MaterialTheme.colorScheme.error,
                    muted = MaterialTheme.colorScheme.outline,
                ),
            ),
    )
}
