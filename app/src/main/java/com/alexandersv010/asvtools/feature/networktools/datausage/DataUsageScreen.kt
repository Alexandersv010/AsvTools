package com.alexandersv010.asvtools.feature.networktools.datausage

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Consumo de datos por app.
 *
 * Si falta el permiso especial, muestra la explicación y abre los ajustes del
 * sistema. Con permiso, resume móvil y WiFi por separado y lista las apps por
 * consumo, con icono, cantidad y barra proporcional.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataUsageScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DataUsageViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var customDialog by rememberSaveable { mutableStateOf(CustomDialog.NONE) }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenVisible()
    }

    fun openUsageSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.data_usage_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::refresh,
                        enabled = uiState.hasUsageAccess && !uiState.isLoading,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(id = R.string.data_usage_refresh),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (!uiState.hasUsageAccess) {
            UsagePermissionExplanation(
                onOpenSettings = { openUsageSettings() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "data-usage-period") {
                PeriodSelector(
                    selected = uiState.period,
                    onSelect = viewModel::selectPeriod,
                    onCustomStart = { customDialog = CustomDialog.START },
                    onCustomEnd = { customDialog = CustomDialog.END },
                    customStart = uiState.customStart,
                    customEnd = uiState.customEnd,
                )
            }

            if (uiState.isLoading) {
                item(key = "data-usage-loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            uiState.error?.let { error ->
                item(key = "data-usage-error") {
                    UsageNotice(
                        text = stringResource(
                            id = when (error) {
                                DataUsageError.MISSING_PERMISSION ->
                                    R.string.data_usage_error_permission

                                DataUsageError.NO_NETWORK_STATS ->
                                    R.string.data_usage_error_no_stats

                                DataUsageError.UNEXPECTED ->
                                    R.string.data_usage_error_unexpected
                            },
                        ),
                        isError = true,
                    )
                }
            }

            item(key = "data-usage-totals") {
                TotalsCard(totals = uiState.totals)
            }

            if (!uiState.isLoading && uiState.isEmpty) {
                item(key = "data-usage-empty") {
                    UsageNotice(
                        text = stringResource(id = R.string.data_usage_empty),
                        isError = false,
                    )
                }
            }

            items(items = uiState.apps, key = { app -> app.packageName }) { app ->
                AppUsageRow(
                    app = app,
                    maxBytes = uiState.maxAppBytes,
                    onClick = { viewModel.selectApp(app) },
                )
            }

            item(key = "data-usage-note") {
                Text(
                    text = stringResource(id = R.string.data_usage_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    val selected = uiState.selectedApp
    if (selected != null) {
        AppUsageDialog(app = selected, onDismiss = { viewModel.selectApp(null) })
    }

    if (customDialog != CustomDialog.NONE) {
        val initial = if (customDialog == CustomDialog.START) {
            uiState.customStart
        } else {
            uiState.customEnd
        }
        val initialMillis = parseDay(initial)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { customDialog = CustomDialog.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            val day = java.time.Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            val start = parseDay(uiState.customStart)?.let { value ->
                                java.time.Instant.ofEpochMilli(value)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            } ?: LocalDate.now().minusDays(6)
                            val end = parseDay(uiState.customEnd)?.let { value ->
                                java.time.Instant.ofEpochMilli(value)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            } ?: LocalDate.now()

                            if (customDialog == CustomDialog.START) {
                                viewModel.applyCustomRange(day, if (end.isBefore(day)) day else end)
                            } else {
                                viewModel.applyCustomRange(if (start.isAfter(day)) day else start, day)
                            }
                        }
                        customDialog = CustomDialog.NONE
                    },
                ) {
                    Text(text = stringResource(id = R.string.data_usage_custom_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { customDialog = CustomDialog.NONE }) {
                    Text(text = stringResource(id = R.string.data_usage_custom_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private enum class CustomDialog { NONE, START, END }

/** Día guardado como epoch millis a medianoche UTC; null si no hay. */
private fun parseDay(text: String?): Long? {
    if (text.isNullOrBlank()) return null
    return runCatching {
        LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSelector(
    selected: UsagePeriod,
    onSelect: (UsagePeriod) -> Unit,
    onCustomStart: () -> Unit,
    onCustomEnd: () -> Unit,
    customStart: String?,
    customEnd: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val options = listOf(
                UsagePeriod.TODAY to R.string.data_usage_period_today,
                UsagePeriod.YESTERDAY to R.string.data_usage_period_yesterday,
                UsagePeriod.WEEK to R.string.data_usage_period_week,
                UsagePeriod.MONTH to R.string.data_usage_period_month,
                UsagePeriod.CUSTOM to R.string.data_usage_period_custom,
            )
            options.forEach { (period, labelRes) ->
                FilterChip(
                    selected = selected == period,
                    onClick = { onSelect(period) },
                    label = { Text(text = stringResource(id = labelRes)) },
                )
            }
        }

        if (selected == UsagePeriod.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCustomStart, modifier = Modifier.weight(1f)) {
                    Text(
                        text = customStart ?: stringResource(id = R.string.data_usage_custom_start),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onCustomEnd, modifier = Modifier.weight(1f)) {
                    Text(
                        text = customEnd ?: stringResource(id = R.string.data_usage_custom_end),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalsCard(totals: DataTotals) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.data_usage_totals_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            TotalRow(
                label = stringResource(id = R.string.data_usage_mobile),
                value = DataUsageMath.formatBytes(totals.mobileBytes),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            TotalRow(
                label = stringResource(id = R.string.data_usage_wifi),
                value = DataUsageMath.formatBytes(totals.wifiBytes),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            TotalRow(
                label = stringResource(id = R.string.data_usage_total),
                value = DataUsageMath.formatBytes(totals.totalBytes),
                strong = true,
            )
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, strong: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (strong) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = if (strong) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun AppUsageRow(
    app: AppUsage,
    maxBytes: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = DataUsageMath.barFraction(app.totalBytes, maxBytes)
    val icon = rememberAppIcon(app.packageName)

    Card(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        id = R.string.data_usage_app_split,
                        DataUsageMath.formatBytes(app.mobileBytes),
                        DataUsageMath.formatBytes(app.wifiBytes),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = DataUsageMath.formatBytes(app.totalBytes),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun AppUsageDialog(app: AppUsage, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = app.label) },
        text = {
            Column {
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                TotalRow(
                    label = stringResource(id = R.string.data_usage_mobile),
                    value = DataUsageMath.formatBytes(app.mobileBytes),
                )
                TotalRow(
                    label = stringResource(id = R.string.data_usage_wifi),
                    value = DataUsageMath.formatBytes(app.wifiBytes),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                TotalRow(
                    label = stringResource(id = R.string.data_usage_total),
                    value = DataUsageMath.formatBytes(app.totalBytes),
                    strong = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}

@Composable
private fun UsageNotice(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun UsagePermissionExplanation(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(id = R.string.data_usage_permission_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.data_usage_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.data_usage_permission_steps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(id = R.string.data_usage_open_settings))
        }
        Text(
            text = stringResource(id = R.string.data_usage_permission_return),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Icono de una app, cargado una vez por paquete. */
@Composable
private fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(width = 96, height = 96)
                .asImageBitmap()
        }.getOrNull()
    }
}
