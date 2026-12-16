package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.feature.device.formatApkSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Ficha de una app instalada.
 *
 * Sin paquete en la ruta enseña el buscador para elegir la app. Con paquete
 * enseña datos, firma, avisos y permisos: los de riesgo primero y los normales
 * después, cada uno con texto claro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    uiState: AppDetailUiState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = uiState.app
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val copiedMessage = stringResource(id = R.string.security_detail_copied)

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (app == null) {
                                R.string.security_detail_pick_title
                            } else {
                                R.string.security_detail_title
                            },
                        ),
                    )
                },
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
        when {
            uiState.loading -> Text(
                text = stringResource(id = R.string.security_audit_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Spacing.lg),
            )

            uiState.notFound -> Text(
                text = stringResource(id = R.string.security_detail_not_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Spacing.lg),
            )

            app == null -> PickerContent(
                uiState = uiState,
                onQuery = onQuery,
                onOpenApp = onOpenApp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )

            else -> DetailContent(
                app = app,
                onCopySignature = { signature ->
                    clipboard.setText(AnnotatedString(signature.sha256))
                    scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerContent(
    uiState: AppDetailUiState,
    onQuery: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = Spacing.lg)) {
        OutlinedTextField(
            value = uiState.query,
            onValueChange = onQuery,
            singleLine = true,
            label = { Text(stringResource(id = R.string.security_detail_pick_search)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = null)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.sm),
        )
        Text(
            text = stringResource(id = R.string.security_detail_pick_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = Spacing.sm),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            items(items = uiState.pickable, key = { app -> app.packageName }) { app ->
                Card(
                    onClick = { onOpenApp(app.packageName) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(Spacing.md)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    app: InstalledAppInfo,
    onCopySignature: (AppSignature) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val riskText = stringResource(id = R.string.security_risk, app.risk.score)
    val icon = remember(app.packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(app.packageName)
                .toBitmap(width = 128, height = 128)
                .asImageBitmap()
        }.getOrNull()
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Spacing.lg,
            top = Spacing.sm,
            end = Spacing.lg,
            bottom = Spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        item(key = "detail-header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${app.versionName.ifBlank { "-" }} · $riskText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (app.sideloaded || app.signals.accessibility) {
            item(key = "detail-warnings") {
                SettingsGroupCard {
                    if (app.sideloaded) {
                        SettingsHint(stringResource(id = R.string.security_detail_outside_warning))
                    }
                    if (app.signals.accessibility) {
                        SettingsHint(
                            stringResource(id = R.string.security_detail_accessibility_warning),
                        )
                    }
                }
            }
        }

        item(key = "detail-risk") {
            SettingsGroupCard {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = stringResource(id = R.string.security_risk_level, riskLevelText(app.risk.level)),
                        style = MaterialTheme.typography.titleSmall,
                        color = riskColor(app.risk.level),
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    RiskBar(score = app.risk.score, level = app.risk.level)
                    app.risk.reasons.forEach { reason ->
                        Text(
                            text = "· ${riskReasonText(reason)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = Spacing.xs),
                        )
                    }
                }
            }
        }

        item(key = "detail-data") {
            SettingsGroupCard {
                DetailRow(
                    label = stringResource(id = R.string.security_detail_version),
                    value = app.versionName.ifBlank { "-" },
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_installer),
                    value = app.installer
                        ?: stringResource(id = R.string.security_installer_unknown),
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_installed),
                    value = dateText(app.installedAt),
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_updated),
                    value = dateText(app.updatedAt),
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_size),
                    value = formatApkSize(app.apkBytes),
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_target),
                    value = app.targetSdk.toString(),
                )
                DetailRow(
                    label = stringResource(id = R.string.security_detail_min),
                    value = app.minSdk.toString(),
                )
            }
        }

        item(key = "detail-signature") {
            SettingsGroupTitle(stringResource(id = R.string.security_detail_signature))
            SettingsGroupCard {
                val signature = app.signature
                if (signature == null) {
                    SettingsHint(stringResource(id = R.string.security_detail_no_signature))
                } else {
                    DetailRow(
                        label = stringResource(id = R.string.security_detail_sha),
                        value = signature.sha256,
                    )
                    DetailRow(
                        label = stringResource(id = R.string.security_detail_subject),
                        value = signature.subject,
                    )
                    DetailRow(
                        label = stringResource(id = R.string.security_detail_algorithm),
                        value = signature.algorithm,
                    )
                    TextButton(
                        onClick = { onCopySignature(signature) },
                        modifier = Modifier.padding(horizontal = Spacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        Text(stringResource(id = R.string.security_detail_copy))
                    }
                }
            }
        }

        item(key = "detail-permissions") {
            val risky = app.riskyPermissions
            SettingsGroupTitle(
                stringResource(id = R.string.security_detail_permissions_risky, risky.size),
            )
            if (risky.isEmpty()) {
                SettingsGroupCard { SettingsHint(stringResource(id = R.string.security_no_reasons)) }
            } else {
                SettingsGroupCard {
                    risky.forEach { permission -> PermissionRow(permission) }
                }
            }
        }

        item(key = "detail-normal-permissions") {
            val normal = app.normalPermissions
            SettingsGroupTitle(
                stringResource(id = R.string.security_detail_permissions_normal, normal.size),
            )
            if (normal.isEmpty()) {
                SettingsGroupCard {
                    SettingsHint(stringResource(id = R.string.security_detail_no_permissions))
                }
            } else {
                SettingsGroupCard {
                    normal.forEach { permission -> PermissionRow(permission) }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.6f),
        )
    }
}

@Composable
private fun PermissionRow(permission: AppPermission) {
    Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)) {
        Text(text = permission.label, style = MaterialTheme.typography.titleSmall)
        Text(
            text = permission.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun dateText(millis: Long): String =
    if (millis <= 0L) {
        "-"
    } else {
        SimpleDateFormat("d MMM yyyy", Locale("es", "ES")).format(Date(millis))
    }
