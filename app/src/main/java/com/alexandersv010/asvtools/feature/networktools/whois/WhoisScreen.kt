package com.alexandersv010.asvtools.feature.networktools.whois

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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.alexandersv010.asvtools.R

/**
 * Whois/RDAP de un dominio o una IP.
 *
 * La consulta sale a internet (rdap.org). El resultado se ordena en bloques y
 * la respuesta en bruto se puede desplegar y copiar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhoisScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WhoisViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.whois_title)) },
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
            item(key = "whois-notice") {
                WhoisBanner(
                    text = stringResource(id = R.string.whois_internet_notice),
                    isError = false,
                )
            }

            item(key = "whois-form") {
                WhoisForm(
                    query = uiState.query,
                    isLoading = uiState.isLoading,
                    onQueryChange = viewModel::onQueryChange,
                    onLookup = {
                        focusManager.clearFocus()
                        viewModel.lookup()
                    },
                    focusManager = focusManager,
                )
            }

            if (uiState.isLoading) {
                item(key = "whois-loading") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            uiState.error?.let { error ->
                item(key = "whois-error") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WhoisBanner(
                            text = stringResource(
                                id = when (error) {
                                    WhoisError.INVALID_INPUT -> R.string.whois_error_invalid
                                    WhoisError.NOT_FOUND -> R.string.whois_error_not_found
                                    WhoisError.NETWORK -> R.string.whois_error_network
                                },
                            ),
                            isError = true,
                        )
                        if (error != WhoisError.INVALID_INPUT) {
                            Button(
                                onClick = viewModel::retry,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.whois_retry))
                            }
                        }
                    }
                }
            }

            uiState.record?.let { record ->
                item(key = "whois-summary") { SummaryCard(record = record) }

                val dates = record.events.filter { event ->
                    WhoisMath.formatDate(event.date) != null
                }
                if (dates.isNotEmpty()) {
                    item(key = "whois-dates") { DatesCard(dates = dates) }
                }

                if (record.nameservers.isNotEmpty()) {
                    item(key = "whois-nameservers") {
                        ListCard(
                            title = stringResource(id = R.string.whois_nameservers),
                            values = record.nameservers,
                            monospace = true,
                        )
                    }
                }

                if (record.statuses.isNotEmpty()) {
                    item(key = "whois-status") {
                        ListCard(
                            title = stringResource(id = R.string.whois_status_title),
                            values = record.statuses,
                            monospace = false,
                        )
                    }
                }

                val contacts = record.entities.filter { entity ->
                    entity.name != null
                }
                if (contacts.isNotEmpty()) {
                    item(key = "whois-contacts") { ContactsCard(contacts = contacts) }
                }

                item(key = "whois-raw") {
                    RawCard(
                        raw = record.raw,
                        expanded = uiState.showRaw,
                        onToggle = viewModel::toggleRaw,
                    )
                }
            }

            if (uiState.record == null && uiState.error == null && !uiState.isLoading) {
                item(key = "whois-hint") {
                    Text(
                        text = stringResource(id = R.string.whois_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun WhoisForm(
    query: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onLookup: () -> Unit,
    focusManager: FocusManager,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(text = stringResource(id = R.string.whois_query_label)) },
            placeholder = { Text(text = stringResource(id = R.string.whois_query_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(
                onGo = {
                    focusManager.clearFocus()
                    onLookup()
                },
            ),
        )
        Button(
            onClick = onLookup,
            enabled = query.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.whois_query_action))
        }
    }
}

@Composable
private fun SummaryCard(record: RdapRecord) {
    val range = if (record.startAddress != null && record.endAddress != null) {
        "${record.startAddress} – ${record.endAddress}"
    } else {
        null
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = if (record.kind.contains("ip")) {
                        R.string.whois_ip_network
                    } else {
                        R.string.whois_domain
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            record.name?.let { FieldRow(stringResource(id = R.string.whois_name), it) }
            record.kind.takeIf { kind -> kind.contains("ip") }?.let {
                record.ipVersion?.let { version ->
                    FieldRow(stringResource(id = R.string.whois_ip_version), version)
                }
                range?.let { FieldRow(stringResource(id = R.string.whois_ip_range), it) }
            }
            record.handle?.let { FieldRow(stringResource(id = R.string.whois_handle), it) }
            record.country?.let { FieldRow(stringResource(id = R.string.whois_country), it) }
            record.entityFor("registrar")?.name?.let { registrar ->
                FieldRow(stringResource(id = R.string.whois_registrar), registrar)
            }
        }
    }
}

@Composable
private fun DatesCard(dates: List<RdapEvent>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.whois_dates_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            dates.forEach { event ->
                FieldRow(
                    label = stringResource(id = event.labelRes()),
                    value = WhoisMath.formatDate(event.date).orEmpty(),
                )
            }
        }
    }
}

@Composable
private fun ContactsCard(contacts: List<RdapEntity>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.whois_contacts),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            contacts.forEach { contact ->
                FieldRow(
                    label = contact.role ?: stringResource(id = R.string.whois_contact),
                    value = contact.name.orEmpty(),
                )
            }
        }
    }
}

@Composable
private fun ListCard(title: String, values: List<String>, monospace: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            values.forEach { value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = if (monospace) FontFamily.Monospace else null,
                )
            }
        }
    }
}

@Composable
private fun RawCard(raw: String, expanded: Boolean, onToggle: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            TextButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = null,
                )
                Text(
                    text = stringResource(
                        id = if (expanded) R.string.whois_raw_hide else R.string.whois_raw_show,
                    ),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (expanded) {
                SelectionContainer {
                    Text(
                        text = raw,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 400,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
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
            modifier = Modifier.weight(1.5f),
        )
    }
}

@Composable
private fun WhoisBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        )
    }
}

private fun RdapEvent.labelRes(): Int = when (action) {
    "registration" -> R.string.whois_created
    "expiration" -> R.string.whois_expires
    "last changed", "last update of RDAP database" -> R.string.whois_updated
    else -> R.string.whois_other_date
}
