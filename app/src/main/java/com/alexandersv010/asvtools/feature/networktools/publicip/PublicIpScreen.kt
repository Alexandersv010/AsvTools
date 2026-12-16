package com.alexandersv010.asvtools.feature.networktools.publicip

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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VpnKey
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import java.text.DateFormat
import java.util.Date

/**
 * IP pública, ASN y VPN.
 *
 * La IP y los datos geográficos salen de servicios gratuitos; la VPN se lee
 * del sistema. La consulta externa se anuncia en pantalla y, si falla, se
 * conserva lo que hubiera con un aviso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicIpScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PublicIpViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val geo = uiState.geo

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenVisible()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.public_ip_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !uiState.isLoading) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(id = R.string.public_ip_refresh),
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "public-ip-internet") {
                PublicIpBanner(
                    text = stringResource(id = R.string.public_ip_internet_notice),
                    isError = false,
                )
            }

            if (uiState.isLoading) {
                item(key = "public-ip-loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            uiState.notice?.let { notice ->
                item(key = "public-ip-notice") {
                    PublicIpBanner(
                        text = stringResource(
                            id = when (notice) {
                                PublicIpNotice.OFFLINE -> R.string.public_ip_offline
                                PublicIpNotice.GEO_FAILED -> R.string.public_ip_geo_failed
                                PublicIpNotice.ALL_FAILED -> R.string.public_ip_all_failed
                            },
                        ),
                        isError = true,
                    )
                }
            }

            item(key = "public-ip-addresses") {
                AddressesCard(uiState = uiState)
            }

            item(key = "public-ip-vpn") {
                VpnCard(vpn = uiState.vpn, serviceProxy = uiState.geo?.isProxy == true)
            }

            if (geo != null) {
                item(key = "public-ip-geo") {
                    GeoCard(geo = geo)
                }
            }

            item(key = "public-ip-nat") {
                NatCard(situation = uiState.nat, localIp = uiState.localIp)
            }

            item(key = "public-ip-note") {
                Text(
                    text = stringResource(id = R.string.public_ip_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AddressesCard(uiState: PublicIpUiState) {
    val time = uiState.lastQueryAt?.let { millis ->
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(millis))
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.public_ip_addresses_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FieldRow(
                label = stringResource(id = R.string.public_ip_ipv4),
                value = uiState.ipv4 ?: stringResource(id = R.string.public_ip_value_missing),
            )
            FieldRow(
                label = stringResource(id = R.string.public_ip_ipv6),
                value = uiState.ipv6 ?: stringResource(id = R.string.public_ip_ipv6_missing),
            )
            FieldRow(
                label = stringResource(id = R.string.public_ip_connection),
                value = stringResource(id = uiState.transport.labelRes()),
            )
            if (time != null) {
                FieldRow(
                    label = stringResource(id = R.string.public_ip_last_query),
                    value = time,
                )
            }
        }
    }
}

@Composable
private fun VpnCard(vpn: VpnStatus, serviceProxy: Boolean) {
    val active = PublicIpMath.vpnActive(vpn.active, serviceProxy)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (active) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.VpnKey,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(
                        id = if (active) {
                            R.string.public_ip_vpn_active
                        } else {
                            R.string.public_ip_vpn_off
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                val detail = when {
                    vpn.interfaceName != null -> vpn.interfaceName
                    serviceProxy -> stringResource(id = R.string.public_ip_vpn_service)
                    else -> null
                }
                if (detail != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun GeoCard(geo: IpGeo) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.public_ip_geo_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FieldRow(
                label = stringResource(id = R.string.public_ip_country),
                value = geo.country ?: stringResource(id = R.string.public_ip_value_missing),
            )
            FieldRow(
                label = stringResource(id = R.string.public_ip_city),
                value = geo.city ?: stringResource(id = R.string.public_ip_value_missing),
            )
            FieldRow(
                label = stringResource(id = R.string.public_ip_asn),
                value = asnText(geo),
            )
            geo.organization?.let { organization ->
                FieldRow(
                    label = stringResource(id = R.string.public_ip_provider),
                    value = organization,
                )
            }

            if (geo.isProxy || geo.isHosting) {
                Spacer(modifier = Modifier.height(8.dp))
                if (geo.isProxy) {
                    Text(
                        text = stringResource(id = R.string.public_ip_proxy_flag),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (geo.isHosting) {
                    Text(
                        text = stringResource(id = R.string.public_ip_hosting_flag),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun asnText(geo: IpGeo): String = when {
    geo.asn.number != null && geo.asn.name != null -> stringResource(
        id = R.string.public_ip_asn_value,
        geo.asn.number,
        geo.asn.name,
    )

    geo.asn.number != null -> stringResource(id = R.string.public_ip_asn_number, geo.asn.number)
    geo.asn.name != null -> geo.asn.name
    else -> stringResource(id = R.string.public_ip_value_missing)
}

@Composable
private fun NatCard(situation: NatSituation, localIp: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.public_ip_nat_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = when (situation) {
                        NatSituation.NONE -> R.string.public_ip_nat_none
                        NatSituation.ROUTER -> R.string.public_ip_nat_router
                        NatSituation.CGNAT -> R.string.public_ip_nat_cgnat
                        NatSituation.UNKNOWN -> R.string.public_ip_nat_unknown
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (localIp != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(id = R.string.public_ip_nat_local, localIp),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FieldRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1.4f),
        )
    }
}

@Composable
private fun PublicIpBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun ConnectionTransport.labelRes(): Int = when (this) {
    ConnectionTransport.WIFI -> R.string.public_ip_transport_wifi
    ConnectionTransport.MOBILE -> R.string.public_ip_transport_mobile
    ConnectionTransport.ETHERNET -> R.string.public_ip_transport_ethernet
    ConnectionTransport.VPN -> R.string.public_ip_transport_vpn
    ConnectionTransport.OTHER -> R.string.public_ip_transport_other
}
