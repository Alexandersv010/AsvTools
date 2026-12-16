package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow

/**
 * Ajustes de «Seguridad práctica».
 *
 * La clave de VirusTotal es opcional y se guarda en el móvil; después solo se
 * indica si existe. El interruptor de reputación viene apagado. El consumo se
 * calcula en el propio móvil para respetar los límites de la cuenta gratuita.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsScreen(
    uiState: SecuritySettingsUiState,
    onBack: () -> Unit,
    onKeyDraftChange: (String) -> Unit,
    onSaveKey: () -> Unit,
    onClearKey: () -> Unit,
    onReputationChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.security_settings_title)) },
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
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            item(key = "settings-key") {
                SettingsGroupTitle(stringResource(id = R.string.settings_key_title))
                SettingsGroupCard {
                    OutlinedTextField(
                        value = uiState.keyDraft,
                        onValueChange = onKeyDraftChange,
                        singleLine = true,
                        label = { Text(stringResource(id = R.string.settings_key_field)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    )
                    Button(
                        onClick = onSaveKey,
                        enabled = uiState.keyDraft.isNotBlank(),
                        modifier = Modifier.padding(horizontal = Spacing.sm),
                    ) {
                        Text(stringResource(id = R.string.settings_key_save))
                    }
                    SettingsHint(text = stringResource(id = R.string.settings_key_hint))
                    if (settings.hasKey) {
                        Text(
                            text = stringResource(id = R.string.settings_key_present),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        )
                        TextButton(
                            onClick = onClearKey,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        ) {
                            Text(stringResource(id = R.string.settings_key_delete))
                        }
                    } else {
                        SettingsHint(text = stringResource(id = R.string.settings_key_absent))
                    }
                    if (uiState.keySaved) {
                        SettingsHint(text = stringResource(id = R.string.settings_key_saved))
                    }
                }
            }

            item(key = "settings-reputation") {
                SettingsGroupTitle(stringResource(id = R.string.settings_reputation))
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.settings_reputation),
                        subtitle = stringResource(id = R.string.settings_reputation_hint),
                        checked = settings.reputationEnabled,
                        onCheckedChange = onReputationChange,
                    )
                }
            }

            item(key = "settings-usage") {
                SettingsGroupTitle(stringResource(id = R.string.settings_usage))
                SettingsGroupCard {
                    SettingsHint(
                        text = stringResource(
                            id = R.string.settings_usage_value,
                            settings.remainingToday,
                            REPUTATION_PER_DAY,
                            settings.remainingMinute,
                            REPUTATION_PER_MINUTE,
                        ),
                    )
                }
            }

            item(key = "settings-privacy") {
                SettingsGroupTitle(stringResource(id = R.string.settings_privacy_title))
                SettingsGroupCard {
                    SettingsHint(text = stringResource(id = R.string.settings_privacy_urls))
                    SettingsHint(text = stringResource(id = R.string.settings_privacy_files))
                    SettingsHint(text = stringResource(id = R.string.settings_privacy_apps))
                    SettingsHint(text = stringResource(id = R.string.file_not_uploaded))
                }
            }
        }
    }
}
