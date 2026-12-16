package com.alexandersv010.asvtools.feature.networktools.subnet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Calculadora de subred IPv4 e IPv6, sin red.
 *
 * Calcula la red, la máscara, el comodín, el rango, el broadcast y el número de
 * hosts, y lista las subredes de un prefijo mayor con un tope de 256.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubnetScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable { mutableStateOf("192.168.1.10/24") }
    var result by remember { mutableStateOf<SubnetResult?>(null) }
    var error by remember { mutableStateOf(false) }
    var newPrefix by rememberSaveable { mutableStateOf("") }
    var subnets by remember { mutableStateOf<List<SubnetEntry>>(emptyList()) }
    var subnetError by remember { mutableStateOf(false) }

    fun calculate() {
        val value = SubnetMath.calculate(input)
        result = value
        error = value == null
        subnets = emptyList()
        subnetError = false
    }

    fun listSubnets() {
        val prefix = newPrefix.trim().toIntOrNull()
        if (prefix == null) {
            subnetError = true
            subnets = emptyList()
            return
        }
        val list = SubnetMath.subnets(input, prefix)
        subnets = list
        subnetError = list.isEmpty()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.subnet_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "subnet-form") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.subnet_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { value ->
                            input = value
                            error = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(id = R.string.subnet_input_label)) },
                        placeholder = { Text(text = stringResource(id = R.string.subnet_input_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                    )
                    Button(onClick = ::calculate, modifier = Modifier.fillMaxWidth()) {
                        Text(text = stringResource(id = R.string.subnet_calc_action))
                    }
                    if (error) {
                        SubnetBanner(
                            text = stringResource(id = R.string.subnet_error),
                            isError = true,
                        )
                    }
                }
            }

            result?.let { value ->
                item(key = "subnet-result") { ResultCard(result = value) }

                item(key = "subnet-more-form") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.subnet_subnets_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPrefix,
                                onValueChange = { text ->
                                    newPrefix = text
                                    subnetError = false
                                },
                                modifier = Modifier.weight(1f),
                                label = {
                                    Text(text = stringResource(id = R.string.subnet_new_prefix_label))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                            )
                            Button(
                                onClick = ::listSubnets,
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Text(text = stringResource(id = R.string.subnet_list_action))
                            }
                        }
                        if (subnetError) {
                            SubnetBanner(
                                text = stringResource(id = R.string.subnet_list_empty),
                                isError = false,
                            )
                        }
                    }
                }

                items(items = subnets, key = { entry -> entry.cidr }) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = entry.cidr,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    id = R.string.subnet_subnet_range,
                                    entry.firstAddress,
                                    entry.lastAddress,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (subnets.isNotEmpty()) {
                    item(key = "subnet-list-note") {
                        Text(
                            text = stringResource(id = R.string.subnet_list_note, subnets.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "subnet-offline-note") {
                Text(
                    text = stringResource(id = R.string.subnet_offline_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(result: SubnetResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.subnet_network),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FieldRow(stringResource(id = R.string.subnet_network), result.network)
            FieldRow(stringResource(id = R.string.subnet_mask), result.mask)
            FieldRow(stringResource(id = R.string.subnet_wildcard), result.wildcard)
            FieldRow(
                stringResource(id = R.string.subnet_range),
                "${result.firstAddress} – ${result.lastAddress}",
            )
            result.broadcast?.let { broadcast ->
                FieldRow(stringResource(id = R.string.subnet_broadcast), broadcast)
            }
            FieldRow(stringResource(id = R.string.subnet_hosts), result.usableHosts)
            FieldRow(stringResource(id = R.string.subnet_total), result.totalAddresses)
            FieldRow(stringResource(id = R.string.subnet_type), addressTypeLabel(result.addressType))
            FieldRow(stringResource(id = R.string.subnet_class), result.ipClass)
        }
    }
}

@Composable
private fun FieldRow(label: String, value: String) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 3.dp)) {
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
private fun addressTypeLabel(type: AddressType): String = stringResource(
    id = when (type) {
        AddressType.UNSPECIFIED -> R.string.subnet_type_unspecified
        AddressType.LOOPBACK -> R.string.subnet_type_loopback
        AddressType.LINK_LOCAL -> R.string.subnet_type_link_local
        AddressType.MULTICAST -> R.string.subnet_type_multicast
        AddressType.PRIVATE -> R.string.subnet_type_private
        AddressType.UNIQUE_LOCAL -> R.string.subnet_type_unique_local
        AddressType.PUBLIC -> R.string.subnet_type_public
        AddressType.GLOBAL -> R.string.subnet_type_global
    },
)

@Composable
private fun SubnetBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
