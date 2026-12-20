package com.alexandersv010.asvtools.feature.networktools.cameras

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlinx.coroutines.launch

/**
 * Cámaras RTSP/ONVIF en la red local.
 *
 * La búsqueda es manual y de solo lectura. Cada resultado enseña las fuentes
 * que lo encontraron, los puertos abiertos y las URLs RTSP probables, con
 * botones para copiarlas o abrirlas en otra app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraDiscoveryScreen(
    uiState: CameraDiscoveryUiState,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedText = stringResource(id = R.string.cameras_copied)
    val openFailed = stringResource(id = R.string.cameras_open_failed)

    fun copy(value: String) {
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedText) }
    }

    fun open(value: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(value))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbarHostState.showSnackbar(openFailed) }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.cameras_title)) },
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
            item(key = "cameras-search") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.cameras_intro_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.cameras_intro_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!uiState.isSearching) {
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(
                                onClick = onSearch,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    stringResource(
                                        id = if (uiState.phase == CameraPhase.IDLE) {
                                            R.string.cameras_search_action
                                        } else {
                                            R.string.cameras_search_again_action
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            when (uiState.phase) {
                CameraPhase.SEARCHING -> item(key = "cameras-progress") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.cameras_searching_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.cameras_searching_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            LinearProgressIndicator(
                                progress = { uiState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(id = R.string.cameras_cancel))
                            }
                        }
                    }
                }

                CameraPhase.IDLE -> item(key = "cameras-idle") {
                    Text(
                        text = stringResource(id = R.string.cameras_idle_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                CameraPhase.CANCELLED -> item(key = "cameras-cancelled") {
                    Text(
                        text = stringResource(id = R.string.cameras_cancelled),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                CameraPhase.FAILED -> item(key = "cameras-failed") {
                    Text(
                        text = stringResource(id = R.string.cameras_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                CameraPhase.FINISHED -> {
                    if (uiState.isEmpty) {
                        item(key = "cameras-empty") {
                            Text(
                                text = stringResource(id = R.string.cameras_empty),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        item(key = "cameras-summary") {
                            Text(
                                text = stringResource(
                                    id = R.string.cameras_summary,
                                    uiState.cameras.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        items(
                            items = uiState.cameras,
                            key = { camera -> camera.id },
                        ) { camera ->
                            CameraCard(
                                camera = camera,
                                onCopy = ::copy,
                                onOpen = ::open,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraCard(
    camera: NetworkCamera,
    onCopy: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = camera.name?.takeIf { it.isNotBlank() }
                    ?: stringResource(id = R.string.cameras_unknown_name, camera.ip),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = camera.ip,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )

            val details = buildList {
                camera.manufacturer?.takeIf { it.isNotBlank() }?.let { value ->
                    add(stringResource(id = R.string.cameras_manufacturer, value))
                }
                camera.model?.takeIf { it.isNotBlank() }?.let { value ->
                    add(stringResource(id = R.string.cameras_model, value))
                }
                if (camera.openPorts.isNotEmpty()) {
                    add(
                        stringResource(
                            id = R.string.cameras_ports,
                            camera.openPorts.joinToString(", "),
                        ),
                    )
                }
                if (camera.sources.isNotEmpty()) {
                    add(
                        stringResource(
                            id = R.string.cameras_sources,
                            camera.sources.joinToString(", "),
                        ),
                    )
                }
                camera.server?.takeIf { it.isNotBlank() }?.let { value ->
                    add(stringResource(id = R.string.cameras_server, value))
                }
                when (camera.requiresAuth) {
                    true -> add(stringResource(id = R.string.cameras_auth_required))
                    false -> add(stringResource(id = R.string.cameras_no_auth))
                    null -> Unit
                }
            }
            details.forEach { line ->
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (camera.rtspUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(
                    text = stringResource(id = R.string.cameras_rtsp_urls),
                    style = MaterialTheme.typography.labelLarge,
                )
                camera.rtspUrls.forEach { url ->
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = url,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        OutlinedButton(
                            onClick = { onCopy(url) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.padding(end = Spacing.xs),
                            )
                            Text(stringResource(id = R.string.cameras_copy_url))
                        }
                        OutlinedButton(
                            onClick = { onOpen(url) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.padding(end = Spacing.xs),
                            )
                            Text(stringResource(id = R.string.cameras_open_url))
                        }
                    }
                }
            }

            if (camera.openPorts.contains(80)) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                OutlinedButton(
                    onClick = {
                        val browser = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("http://${camera.ip}/"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(browser) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(id = R.string.cameras_open_browser))
                }
            }
        }
    }
}
