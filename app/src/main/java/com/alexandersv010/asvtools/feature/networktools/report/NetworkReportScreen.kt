package com.alexandersv010.asvtools.feature.networktools.report

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel
import com.alexandersv010.asvtools.R

/**
 * Informe de red en PDF.
 *
 * Primero enseña lo que va a entrar, con casillas para quitar secciones y un
 * nombre para el encabezado. Al crear el PDF se guarda en la caché y se abre el
 * selector de Android para compartirlo. Nada se sube a ningún sitio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkReportRouteScreen(
    onBack: () -> Unit,
    viewModel: NetworkReportViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    NetworkReportScreen(
        uiState = uiState,
        onBack = onBack,
        onTitleChange = viewModel::onTitleChange,
        onSectionToggled = viewModel::onSectionToggled,
        onCreate = viewModel::generatePdf,
        onShareHandled = viewModel::onShareHandled,
        onDeleteLast = viewModel::deleteLastReport,
        onErrorShown = viewModel::onGenerateErrorShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkReportScreen(
    uiState: NetworkReportUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSectionToggled: (ReportSection) -> Unit,
    onCreate: () -> Unit,
    onShareHandled: () -> Unit,
    onDeleteLast: () -> Unit,
    onErrorShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val generateError = stringResource(id = R.string.network_report_error_generate)

    LaunchedEffect(uiState.generated) {
        val report = uiState.generated ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, report.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.network_report_share)),
        )
        onShareHandled()
    }

    LaunchedEffect(uiState.generateFailed) {
        if (uiState.generateFailed) {
            snackbarHostState.showSnackbar(generateError)
            onErrorShown()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.network_report_title)) },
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.isError -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(id = R.string.network_report_no_network),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.network_report_no_network_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "title") {
                        OutlinedTextField(
                            value = uiState.title,
                            onValueChange = onTitleChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(text = stringResource(id = R.string.network_report_name_label))
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(
                                        id = R.string.network_report_name_hint,
                                    ),
                                )
                            },
                        )
                    }

                    item(key = "sections") {
                        SectionsCard(
                            sections = uiState.sections,
                            onToggle = onSectionToggled,
                        )
                    }

                    item(key = "preview-title") {
                        Text(
                            text = stringResource(id = R.string.network_report_preview_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    item(key = "preview-header") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = uiState.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.network_report_footer_hint,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = uiState.entries,
                        key = { index, _ -> "entry-$index" },
                    ) { _, entry ->
                        Text(
                            text = entry.text,
                            style = if (entry.isHeading) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.bodySmall
                            },
                            fontWeight = if (entry.isHeading) FontWeight.Bold else null,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    item(key = "create") {
                        Button(
                            onClick = onCreate,
                            enabled = !uiState.isGenerating && uiState.data != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Text(
                                text = if (uiState.isGenerating) {
                                    stringResource(id = R.string.network_report_creating)
                                } else {
                                    stringResource(id = R.string.network_report_create)
                                },
                            )
                        }
                    }

                    if (uiState.lastFilePath != null) {
                        item(key = "delete") {
                            TextButton(
                                onClick = onDeleteLast,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(
                                        id = R.string.network_report_delete,
                                    ),
                                )
                            }
                        }
                    }

                    item(key = "note") {
                        Text(
                            text = stringResource(id = R.string.network_report_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionsCard(
    sections: ReportSections,
    onToggle: (ReportSection) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = stringResource(id = R.string.network_report_sections_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
            )
            SectionRow(
                label = stringResource(id = R.string.network_report_section_devices),
                checked = sections.devices,
                onToggle = { onToggle(ReportSection.DEVICES) },
            )
            SectionRow(
                label = stringResource(id = R.string.network_report_section_ports),
                checked = sections.ports,
                onToggle = { onToggle(ReportSection.PORTS) },
            )
            SectionRow(
                label = stringResource(id = R.string.network_report_section_dns),
                checked = sections.dns,
                onToggle = { onToggle(ReportSection.DNS) },
            )
            SectionRow(
                label = stringResource(id = R.string.network_report_section_speed),
                checked = sections.speed,
                onToggle = { onToggle(ReportSection.SPEED) },
            )
        }
    }
}

@Composable
private fun SectionRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
