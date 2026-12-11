package com.alexandersv010.asvtools.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.PermissionRequestCard
import com.alexandersv010.asvtools.core.permissions.PermissionsRequestState
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode

/** Acciones que piden confirmación antes de borrar. */
private enum class ConfirmAction { RECENT, HISTORY, CACHE }

/**
 * Ajustes generales, cortos.
 *
 * Solo lo que afecta a toda la app: aspecto (tema, letra y orden del hub),
 * uso (historial, favoritas y recientes), almacenamiento, privacidad y acerca
 * de. Los ajustes de una herramienta viven en su pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    fontScale: Float,
    cacheBytes: Long,
    appVersion: String,
    permissionsState: PermissionsRequestState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onFontScaleSelected: (Float) -> Unit,
    onResetSectionOrder: () -> Unit,
    onClearRecent: () -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }
    val fontOption = SettingsMath.optionFor(fontScale)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.settings_title)) },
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
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        ) {
            GroupHeader(text = stringResource(id = R.string.settings_group_aspect))
            SectionHeader(
                text = stringResource(id = R.string.settings_theme_header),
                hint = stringResource(id = R.string.settings_theme_hint),
            )
            ThemeMode.entries.forEach { mode ->
                ThemeModeOption(
                    label = stringResource(id = mode.labelRes()),
                    selected = mode == themeMode,
                    onSelect = { onThemeModeSelected(mode) },
                )
            }

            Spacer(modifier = Modifier.height(Spacing.sm))
            SectionHeader(
                text = stringResource(id = R.string.settings_font_size_header),
                hint = stringResource(id = R.string.settings_font_hint),
            )
            FontScaleOption.entries.forEach { option ->
                ThemeModeOption(
                    label = stringResource(id = option.labelRes()),
                    selected = option == fontOption,
                    onSelect = { onFontScaleSelected(option.scale) },
                )
            }

            Spacer(modifier = Modifier.height(Spacing.sm))
            SettingsActionRow(
                title = stringResource(id = R.string.settings_reset_order),
                subtitle = stringResource(id = R.string.settings_reset_order_hint),
                onClick = onResetSectionOrder,
            )

            GroupDivider()

            GroupHeader(text = stringResource(id = R.string.settings_group_usage))
            SettingsActionRow(
                title = stringResource(id = R.string.settings_open_history),
                subtitle = stringResource(id = R.string.settings_open_history_hint),
                onClick = onOpenHistory,
            )
            SettingsActionRow(
                title = stringResource(id = R.string.settings_shortcuts),
                subtitle = stringResource(id = R.string.settings_shortcuts_hint),
                onClick = onOpenShortcuts,
            )
            SettingsActionRow(
                title = stringResource(id = R.string.settings_clear_recent),
                subtitle = stringResource(id = R.string.settings_clear_recent_hint),
                onClick = { confirm = ConfirmAction.RECENT },
            )
            SettingsActionRow(
                title = stringResource(id = R.string.settings_clear_history),
                subtitle = stringResource(id = R.string.settings_clear_history_hint),
                onClick = { confirm = ConfirmAction.HISTORY },
            )

            GroupDivider()

            GroupHeader(text = stringResource(id = R.string.settings_group_storage))
            SettingsActionRow(
                title = stringResource(id = R.string.settings_cache_size),
                subtitle = stringResource(
                    id = R.string.settings_cache_hint,
                    SettingsMath.formatBytes(cacheBytes),
                ),
                onClick = { confirm = ConfirmAction.CACHE },
            )

            GroupDivider()

            GroupHeader(text = stringResource(id = R.string.settings_group_privacy))
            Text(
                text = stringResource(id = R.string.settings_privacy_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(id = R.string.settings_network_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            PermissionRequestCard(state = permissionsState)

            GroupDivider()

            GroupHeader(text = stringResource(id = R.string.settings_group_about))
            Text(
                text = stringResource(id = R.string.settings_version_label, appVersion),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = R.string.settings_signature_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = R.string.settings_update_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = R.string.settings_licenses_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }

    confirm?.let { action ->
        val textRes = when (action) {
            ConfirmAction.RECENT -> R.string.settings_clear_recent_confirm
            ConfirmAction.HISTORY -> R.string.settings_clear_history_confirm
            ConfirmAction.CACHE -> R.string.settings_clear_cache_confirm
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(text = stringResource(id = R.string.settings_confirm_title)) },
            text = { Text(text = stringResource(id = textRes)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (action) {
                            ConfirmAction.RECENT -> onClearRecent()
                            ConfirmAction.HISTORY -> onClearHistory()
                            ConfirmAction.CACHE -> onClearCache()
                        }
                        confirm = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.settings_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
    )
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.md))
}

@Composable
private fun SectionHeader(text: String, hint: String? = null) {
    Column(modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xs)) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Fila pulsable de ajuste, con título y detalle opcional. */
@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Opción seleccionable con radio y toda la fila pulsable. */
@Composable
private fun ThemeModeOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(Spacing.md))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun FontScaleOption.labelRes(): Int = when (this) {
    FontScaleOption.NORMAL -> R.string.settings_font_normal
    FontScaleOption.LARGE -> R.string.settings_font_large
    FontScaleOption.XLARGE -> R.string.settings_font_xlarge
}
