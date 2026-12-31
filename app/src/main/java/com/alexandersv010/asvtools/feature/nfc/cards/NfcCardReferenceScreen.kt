package com.alexandersv010.asvtools.feature.nfc.cards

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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.warningColor
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/**
 * Consulta offline de familias de tarjetas NFC y RFID.
 *
 * La búsqueda mira nombre, alias, estándar, frecuencia y ATQA/SAK. Cada ficha
 * explica qué es la familia, si el móvil puede leerla y qué riesgos tiene.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcCardReferenceScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    val results = remember(query) { NfcCardDatabase.search(query) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_cards_title)) },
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "nfc-cards-intro") {
                SettingsHint(text = stringResource(id = R.string.nfc_cards_intro))
            }

            item(key = "nfc-cards-search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { value -> query = value },
                    singleLine = true,
                    label = { Text(stringResource(id = R.string.nfc_cards_search)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "nfc-cards-count") {
                Text(
                    text = stringResource(id = R.string.nfc_cards_results, results.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (results.isEmpty()) {
                item(key = "nfc-cards-empty") {
                    Text(
                        text = stringResource(id = R.string.nfc_cards_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                items(
                    items = results,
                    key = { card -> card.id },
                ) { card ->
                    NfcCardItem(
                        card = card,
                        expanded = expandedId == card.id,
                        onToggle = {
                            expandedId = if (expandedId == card.id) null else card.id
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NfcCardItem(
    card: NfcCardFamily,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = "${card.standard} · ${card.frequency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = R.string.nfc_cards_readable_label) + ": " +
                    supportLabel(card.phoneSupport),
                style = MaterialTheme.typography.labelMedium,
                color = supportColor(card.phoneSupport),
            )

            if (!expanded) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(id = R.string.nfc_cards_tap_for_details),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Spacer(modifier = Modifier.height(Spacing.md))
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_what),
                body = card.whatIs,
            )
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_standard),
                body = "${card.standard}\n${card.frequency}",
            )
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_identifiers),
                body = stringResource(id = R.string.nfc_cards_atqa_sak, card.atqa, card.sak),
                monospace = true,
            )
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_phone),
                body = supportLabel(card.phoneSupport) + ". " + card.phoneReadDetail,
            )
            if (card.aliases.isNotEmpty()) {
                CardSection(
                    title = stringResource(id = R.string.nfc_cards_aliases),
                    body = card.aliases.joinToString(", "),
                )
            }
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_risks),
                body = card.risks,
            )
            CardSection(
                title = stringResource(id = R.string.nfc_cards_section_notes),
                body = card.notes,
            )
        }
    }
}

@Composable
private fun CardSection(
    title: String,
    body: String,
    monospace: Boolean = false,
) {
    Column(modifier = Modifier.padding(bottom = Spacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) FontFamily.Monospace else null,
        )
    }
}

@Composable
private fun supportLabel(support: NfcPhoneSupport): String = stringResource(
    id = when (support) {
        NfcPhoneSupport.YES -> R.string.nfc_cards_support_yes
        NfcPhoneSupport.PARTIAL -> R.string.nfc_cards_support_partial
        NfcPhoneSupport.NO -> R.string.nfc_cards_support_no
    },
)

@Composable
private fun supportColor(support: NfcPhoneSupport): Color = when (support) {
    NfcPhoneSupport.YES -> MaterialTheme.colorScheme.tertiary
    NfcPhoneSupport.PARTIAL -> warningColor()
    NfcPhoneSupport.NO -> MaterialTheme.colorScheme.error
}
