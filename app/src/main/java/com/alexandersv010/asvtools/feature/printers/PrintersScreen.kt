package com.alexandersv010.asvtools.feature.printers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.ToolRow

/** Índice de la sección «Impresoras 3D», con su herramienta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintersScreen(
    onBack: () -> Unit,
    onOpenTool: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tool_printers_title)) },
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
            item(key = "printers-section-intro") {
                Notice(text = stringResource(id = R.string.printers_section_intro))
            }
            items(items = PrintersCatalog.tools, key = { tool -> tool.titleRes }) { tool ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.group),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)) {
                        ToolRow(
                            title = stringResource(id = tool.titleRes),
                            description = stringResource(id = tool.descriptionRes),
                            icon = tool.icon,
                            accent = sectionAccent(ToolId.PRINTERS),
                            onClick = { onOpenTool(tool.route) },
                        )
                    }
                }
            }
        }
    }
}
