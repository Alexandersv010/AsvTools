package com.alexandersv010.asvtools.feature.device.packages

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import com.alexandersv010.asvtools.feature.device.DeviceNotice
import com.alexandersv010.asvtools.feature.device.DeviceSection

/**
 * Apps instaladas, exportación de APK y revisión de permisos.
 *
 * La exportación usa `ACTION_CREATE_DOCUMENT`: el usuario elige la carpeta y la
 * app escribe ahí sin permisos de almacenamiento. Compartir usa una copia en
 * caché con FileProvider. `QUERY_ALL_PACKAGES` está explicado en la pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackagesScreen(
    uiState: PackagesUiState,
    onBack: () -> Unit,
    onOpenGlobalSettings: () -> Unit = {},
    onTab: (PackagesTab) -> Unit,
    onQuery: (String) -> Unit,
    onPermissionQuery: (String) -> Unit,
    onExport: (AppRow) -> Unit,
    onExportTo: (Uri) -> Unit,
    onCancelExport: () -> Unit,
    onShareApk: (AppRow, (Uri) -> Unit) -> Unit,
    onOpenSettings: (String) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val exported = stringResource(id = R.string.device_packages_exported)
    val exportFailed = stringResource(id = R.string.device_packages_export_failed)
    val noApk = stringResource(id = R.string.device_packages_no_apk)
    val shareFailed = stringResource(id = R.string.device_packages_share_failed)
    val loadFailed = stringResource(id = R.string.device_packages_load_failed)

    LaunchedEffect(uiState.notice) {
        val message = when (uiState.notice) {
            PackagesNotice.EXPORTED -> exported
            PackagesNotice.EXPORT_FAILED -> exportFailed
            PackagesNotice.NO_APK -> noApk
            PackagesNotice.SHARE_FAILED -> shareFailed
            PackagesNotice.LOAD_FAILED -> loadFailed
            null -> return@LaunchedEffect
        }
        snackbarHostState.showSnackbar(message)
        onNoticeShown()
    }

    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
    ) { uri ->
        if (uri != null) onExportTo(uri) else onCancelExport()
    }

    LaunchedEffect(uiState.pendingExport) {
        uiState.pendingExport?.let { row -> createDocument.launch(row.fileName) }
    }

    val accent = panelAccent(ToolId.DEVICE)
    AsvPanelScaffold(
        toolId = ToolId.DEVICE,
        title = stringResource(id = R.string.device_packages_title),
        onBack = onBack,
        onOpenSettings = onOpenGlobalSettings,
        favoriteKey = hubToolKey(ToolId.DEVICE, R.string.device_tool_packages_title),
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            AsvModeChips(
                labels = listOf(
                    stringResource(id = R.string.device_packages_tab_apps),
                    stringResource(id = R.string.device_packages_tab_permissions),
                ),
                selectedIndex = if (uiState.tab == PackagesTab.APPS) 0 else 1,
                accent = accent,
                edgePadding = 0.dp,
                onSelected = { index ->
                    onTab(if (index == 0) PackagesTab.APPS else PackagesTab.PERMISSIONS)
                },
            )

            if (uiState.tab == PackagesTab.APPS) {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    label = { Text(stringResource(id = R.string.device_packages_search)) },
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
                        .padding(top = 8.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item(key = "query-notice") {
                        DeviceNotice(text = stringResource(id = R.string.device_packages_query_notice))
                    }
                    items(items = uiState.apps, key = { row -> row.app.packageName }) { row ->
                        AppCard(
                            row = row,
                            onExport = { onExport(row) },
                            onShare = {
                                onShareApk(row) { uri ->
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/vnd.android.package-archive"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(send, row.app.label),
                                        )
                                    }
                                }
                            },
                            onSettings = { onOpenSettings(row.app.packageName) },
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = uiState.permissionQuery,
                    onValueChange = onPermissionQuery,
                    singleLine = true,
                    label = { Text(stringResource(id = R.string.device_packages_permission_search)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.permissionQuery.isNotEmpty()) {
                            IconButton(onClick = { onPermissionQuery("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = null)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )

                if (uiState.groups.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.device_packages_no_permissions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items = uiState.groups, key = { group -> group.permission }) { group ->
                            PermissionCard(
                                group = group,
                                onAppClick = { label ->
                                    val row = uiState.apps.firstOrNull { app ->
                                        app.app.label == label
                                    }
                                    row?.let { appRow -> onOpenSettings(appRow.app.packageName) }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCard(
    row: AppRow,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = row.app.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(row.app.versionName.ifBlank { "sin versión" })
                    append(" · ")
                    append(appOriginLabel(row.app.isSystem))
                    append(" · ")
                    append(row.sizeLabel)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = permissionSummary(row.app.permissions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onExport) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.device_packages_export))
                }
                TextButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.action_share))
                }
                TextButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.device_packages_settings))
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    group: PermissionGroup,
    onAppClick: (String) -> Unit,
) {
    DeviceSection(
        title = "${group.label} (${group.apps.size})",
    ) {
        Text(
            text = group.permission,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.padding(top = 4.dp)) {
            group.apps.forEach { app ->
                TextButton(
                    onClick = { onAppClick(app) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = app,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(18.dp),
                        )
                    }
                }
            }
        }
    }
}
