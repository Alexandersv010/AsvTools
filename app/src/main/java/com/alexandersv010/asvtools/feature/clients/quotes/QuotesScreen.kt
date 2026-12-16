package com.alexandersv010.asvtools.feature.clients.quotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.AsvSearchField
import com.alexandersv010.asvtools.core.ui.components.EmptyState

/** Lista de presupuestos y recibos con buscador, orden y ajustes del negocio. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotesScreen(
    onBack: () -> Unit,
    onNewQuote: () -> Unit,
    onNewReceipt: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuotesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.quotes_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.onShowSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.quotes_settings),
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.quotes_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "search") {
                AsvSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    onClear = { viewModel.onQueryChanged("") },
                    placeholder = stringResource(id = R.string.quotes_search),
                )
            }

            item(key = "new") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onNewQuote,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.quotes_new_quote),
                            modifier = Modifier.padding(start = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onNewReceipt,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.quotes_new_receipt),
                            modifier = Modifier.padding(start = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item(key = "sort") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = uiState.newestFirst,
                        onClick = { viewModel.setNewestFirst(true) },
                        label = { Text(text = stringResource(id = R.string.quotes_sort_recent)) },
                    )
                    FilterChip(
                        selected = !uiState.newestFirst,
                        onClick = { viewModel.setNewestFirst(false) },
                        label = { Text(text = stringResource(id = R.string.quotes_sort_oldest)) },
                    )
                }
            }

            if (!uiState.isLoading && uiState.documents.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        text = stringResource(
                            id = if (uiState.query.isBlank()) {
                                R.string.quotes_empty
                            } else {
                                R.string.quotes_empty_search
                            },
                        ),
                    )
                }
            }

            items(
                items = uiState.documents,
                key = { document -> document.id },
            ) { document ->
                QuoteRow(document = document, onClick = { onOpen(document.id) })
            }
        }
    }

    if (uiState.showSettings) {
        QuotesSettingsSheet(
            business = uiState.business,
            onChange = viewModel::setBusiness,
            onDismiss = { viewModel.onShowSettings(false) },
        )
    }
}

@Composable
private fun QuoteRow(
    document: QuoteDocument,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = document.clientName.ifBlank {
                        stringResource(id = R.string.quotes_no_client)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = QuoteMath.statusLabel(document.status),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "${QuoteMath.typeLabel(document.type)} · ${document.code} · " +
                    QuoteMath.formatDate(document.dateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${document.lines.size} líneas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = QuoteMath.formatCents(document.totalCents),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuotesSettingsSheet(
    business: QuoteBusiness,
    onChange: (QuoteBusiness) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(business) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(id = R.string.quotes_settings),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.quotes_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = draft.name,
                onValueChange = { value ->
                    draft = draft.copy(name = value)
                    onChange(draft)
                },
                label = { Text(text = stringResource(id = R.string.quotes_business_name)) },
                singleLine = true,
                shape = RoundedCornerShape(Radius.medium),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.nif,
                onValueChange = { value ->
                    draft = draft.copy(nif = value)
                    onChange(draft)
                },
                label = { Text(text = stringResource(id = R.string.quotes_business_nif)) },
                singleLine = true,
                shape = RoundedCornerShape(Radius.medium),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.phone,
                onValueChange = { value ->
                    draft = draft.copy(phone = value)
                    onChange(draft)
                },
                label = { Text(text = stringResource(id = R.string.quotes_business_phone)) },
                singleLine = true,
                shape = RoundedCornerShape(Radius.medium),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.address,
                onValueChange = { value ->
                    draft = draft.copy(address = value)
                    onChange(draft)
                },
                label = { Text(text = stringResource(id = R.string.quotes_business_address)) },
                minLines = 2,
                shape = RoundedCornerShape(Radius.medium),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.quotes_settings_done))
            }
        }
    }
}
