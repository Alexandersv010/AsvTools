package com.alexandersv010.asvtools.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.PermissionRequestCard
import com.alexandersv010.asvtools.core.permissions.PermissionsRequestState
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.core.theme.themePreviewColors
import com.alexandersv010.asvtools.feature.system.shortcuts.FavoritesWidgetProvider
import com.alexandersv010.asvtools.feature.updates.UpdatePanel
import com.alexandersv010.asvtools.feature.updates.UpdateUiState
import com.alexandersv010.asvtools.feature.updates.updateLastResultText
import com.alexandersv010.asvtools.core.ui.components.CollapsibleSettingsGroup
import com.alexandersv010.asvtools.core.ui.components.SettingsActionRow
import com.alexandersv010.asvtools.core.ui.components.SettingsBody
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/** Acciones que piden confirmación antes de borrar. */
private enum class ConfirmAction { RECENT, HISTORY, CACHE }

/**
 * Ajustes generales, cortos y suaves.
 *
 * Solo lo que afecta a toda la app: aspecto (tema, letra y orden del hub),
 * uso (historial, favoritas y recientes), almacenamiento, privacidad y acerca
 * de. Cada grupo es una tarjeta que se pliega y se despliega sin líneas ni
 * cajas dentro. Los ajustes de una herramienta viven en su pantalla.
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
    updateState: UpdateUiState,
    onUpdateCheckEnabled: (Boolean) -> Unit,
    onUpdateWifiOnly: (Boolean) -> Unit,
    onUpdateCheckNow: () -> Unit,
    onUpdateDownload: () -> Unit,
    onUpdateCancel: () -> Unit,
    onUpdateInstall: () -> Unit,
    onUpdateIgnore: () -> Unit,
    onUpdateClearIgnored: () -> Unit,
    onUpdateOpenInstallSettings: () -> Unit,
    onUpdateRefreshPermission: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }
    val fontOption = SettingsMath.optionFor(fontScale)
    val context = LocalContext.current
    var aspectExpanded by rememberSaveable { mutableStateOf(true) }
    var usageExpanded by rememberSaveable { mutableStateOf(true) }
    var storageExpanded by rememberSaveable { mutableStateOf(true) }
    var updatesExpanded by rememberSaveable { mutableStateOf(true) }
    var aboutExpanded by rememberSaveable { mutableStateOf(false) }

    // Al volver del instalador o del ajuste de permisos se relee el estado.
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onUpdateRefreshPermission()
    }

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                top = Spacing.sm,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "group-aspect") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_aspect))
            }
            item(key = "aspect") {
                CollapsibleSettingsGroup(
                    title = stringResource(id = R.string.settings_theme_header),
                    hint = stringResource(id = R.string.settings_theme_hint),
                    expanded = aspectExpanded,
                    onExpandedChange = { aspectExpanded = it },
                ) {
                    ThemePicker(
                        selected = themeMode,
                        onSelected = onThemeModeSelected,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    )
                    SettingsHint(
                        text = stringResource(id = themeMode.hintRes()),
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    SettingsHint(text = stringResource(id = R.string.settings_font_size_header))
                    FontScaleOption.entries.forEach { option ->
                        SettingsChoiceRow(
                            title = stringResource(id = option.labelRes()),
                            selected = option == fontOption,
                            onClick = { onFontScaleSelected(option.scale) },
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    SettingsActionRow(
                        title = stringResource(id = R.string.settings_reset_order),
                        subtitle = stringResource(id = R.string.settings_reset_order_hint),
                        onClick = onResetSectionOrder,
                    )
                }
            }

            item(key = "group-usage") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_usage))
            }
            item(key = "usage") {
                CollapsibleSettingsGroup(
                    title = stringResource(id = R.string.settings_group_usage),
                    expanded = usageExpanded,
                    onExpandedChange = { usageExpanded = it },
                ) {
                    SettingsActionRow(
                        title = stringResource(id = R.string.settings_shortcuts),
                        subtitle = stringResource(id = R.string.settings_shortcuts_hint),
                        onClick = onOpenShortcuts,
                    )
                    SettingsActionRow(
                        title = stringResource(id = R.string.settings_widget_add),
                        subtitle = stringResource(id = R.string.settings_widget_hint),
                        onClick = { addWidget(context) },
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
                    SettingsActionRow(
                        title = stringResource(id = R.string.settings_open_history),
                        subtitle = stringResource(id = R.string.settings_open_history_hint),
                        onClick = onOpenHistory,
                    )
                }
            }

            item(key = "group-storage") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_storage))
            }
            item(key = "storage") {
                CollapsibleSettingsGroup(
                    title = stringResource(id = R.string.settings_group_storage),
                    expanded = storageExpanded,
                    onExpandedChange = { storageExpanded = it },
                ) {
                    SettingsActionRow(
                        title = stringResource(id = R.string.settings_cache_size),
                        subtitle = stringResource(
                            id = R.string.settings_cache_hint,
                            SettingsMath.formatBytes(cacheBytes),
                        ),
                        onClick = { confirm = ConfirmAction.CACHE },
                    )
                }
            }

            item(key = "group-privacy") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_privacy))
            }
            item(key = "privacy") {
                SettingsGroupCard {
                    SettingsBody(text = stringResource(id = R.string.settings_privacy_body))
                    SettingsHint(text = stringResource(id = R.string.settings_network_note))
                }
            }
            item(key = "permissions") {
                PermissionRequestCard(state = permissionsState)
            }

            item(key = "group-updates") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_updates))
            }
            item(key = "updates") {
                CollapsibleSettingsGroup(
                    title = stringResource(id = R.string.settings_updates_title),
                    hint = stringResource(id = R.string.settings_updates_hint),
                    expanded = updatesExpanded,
                    onExpandedChange = { updatesExpanded = it },
                ) {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.settings_updates_check_switch),
                        subtitle = stringResource(id = R.string.settings_updates_check_hint),
                        checked = updateState.checkEnabled,
                        onCheckedChange = onUpdateCheckEnabled,
                    )
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.settings_updates_wifi_only),
                        subtitle = stringResource(id = R.string.settings_updates_wifi_only_hint),
                        checked = updateState.wifiOnly,
                        onCheckedChange = onUpdateWifiOnly,
                    )
                    SettingsActionRow(
                        title = if (updateState.checking) {
                            stringResource(id = R.string.settings_updates_checking)
                        } else {
                            stringResource(id = R.string.settings_updates_check_now)
                        },
                        subtitle = updateLastResultText(updateState),
                        enabled = !updateState.checking,
                        onClick = onUpdateCheckNow,
                    )
                    updateState.ignoredVersion?.let { version ->
                        SettingsActionRow(
                            title = stringResource(id = R.string.settings_updates_unignore, version),
                            subtitle = stringResource(id = R.string.settings_updates_unignore_hint),
                            onClick = onUpdateClearIgnored,
                        )
                    }
                    if (updateState.available != null) {
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        UpdatePanel(
                            state = updateState,
                            onDownload = onUpdateDownload,
                            onCancel = onUpdateCancel,
                            onInstall = onUpdateInstall,
                            onIgnore = onUpdateIgnore,
                            onOpenInstallSettings = onUpdateOpenInstallSettings,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        )
                    }
                    SettingsHint(text = stringResource(id = R.string.settings_updates_no_network_note))
                }
            }

            item(key = "group-about") {
                SettingsGroupTitle(text = stringResource(id = R.string.settings_group_about))
            }
            item(key = "about") {
                CollapsibleSettingsGroup(
                    title = stringResource(id = R.string.settings_version_label, appVersion),
                    expanded = aboutExpanded,
                    onExpandedChange = { aboutExpanded = it },
                ) {
                    SettingsBody(text = stringResource(id = R.string.settings_signature_note))
                    SettingsHint(text = stringResource(id = R.string.settings_update_note))
                    SettingsHint(text = stringResource(id = R.string.settings_licenses_note))
                    Spacer(modifier = Modifier.height(Spacing.xs))
                }
            }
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

/** Pide al lanzador colocar el widget; si no puede, lo explica. */
private fun addWidget(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val supported = runCatching {
        manager?.isRequestPinAppWidgetSupported == true
    }.getOrDefault(false)
    val requested = supported && runCatching {
        manager?.requestPinAppWidget(
            ComponentName(context, FavoritesWidgetProvider::class.java),
            null,
            null,
        )
    }.getOrNull() == true
    Toast.makeText(
        context,
        if (requested) {
            R.string.shortcuts_widget_requested
        } else {
            R.string.shortcuts_widget_unsupported
        },
        Toast.LENGTH_SHORT,
    ).show()
}

/**
 * Selector de tema con una miniatura de cada dirección visual.
 *
 * Tres tarjetas pequeñas (Luz, Cristal y Sereno) con su fondo, su tarjeta o
 * línea fina y su acento. Al tocar una se aplica al instante.
 */
@Composable
private fun ThemePicker(
    selected: ThemeMode,
    onSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        ThemeMode.entries.forEach { mode ->
            val preview = themePreviewColors(mode)
            val isSelected = mode == selected
            val shape = RoundedCornerShape(Radius.medium)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelected(mode) },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(shape)
                        .background(preview.background)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                preview.outline
                            },
                            shape = shape,
                        )
                        .padding(10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(preview.accent),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(preview.text.copy(alpha = 0.85f)),
                            )
                        }
                        if (mode == ThemeMode.SERENO) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(preview.outline),
                            )
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(preview.secondary.copy(alpha = 0.8f)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(preview.card)
                                    .border(
                                        width = 1.dp,
                                        color = preview.outline,
                                        shape = RoundedCornerShape(7.dp),
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(preview.secondary.copy(alpha = 0.8f)),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            ),
                    )
                    if (isSelected) Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(id = mode.labelRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.LUZ -> R.string.settings_theme_luz
    ThemeMode.CRISTAL -> R.string.settings_theme_cristal
    ThemeMode.SERENO -> R.string.settings_theme_sereno
}

@StringRes
private fun ThemeMode.hintRes(): Int = when (this) {
    ThemeMode.LUZ -> R.string.settings_theme_luz_hint
    ThemeMode.CRISTAL -> R.string.settings_theme_cristal_hint
    ThemeMode.SERENO -> R.string.settings_theme_sereno_hint
}

@StringRes
private fun FontScaleOption.labelRes(): Int = when (this) {
    FontScaleOption.NORMAL -> R.string.settings_font_normal
    FontScaleOption.LARGE -> R.string.settings_font_large
    FontScaleOption.XLARGE -> R.string.settings_font_xlarge
}
