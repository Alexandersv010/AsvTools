package com.alexandersv010.asvtools.feature.system.shortcuts

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry

/**
 * «Atajos y widget»: favoritas, atajos dinámicos y widget del escritorio.
 *
 * Las estrellas del hub son la forma principal de añadir favoritas. Esta
 * pantalla las repasa, publica los atajos y pide colocar el widget. Si el
 * lanzador no admite atajos, widgets o anclaje, se avisa y nada más falla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutsScreen(
    favorites: List<ToolId>,
    onBack: () -> Unit,
    onToggleFavorite: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var notice by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.shortcuts_title)) },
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.shortcuts_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (favorites.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.shortcuts_empty),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        favorites.forEach { id ->
                            FavoriteRow(
                                toolId = id,
                                onRemove = { onToggleFavorite(id) },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    updateToolShortcuts(context, favorites)
                    notice = R.string.shortcuts_updated
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.shortcuts_update))
            }

            OutlinedButton(
                onClick = {
                    val manager = AppWidgetManager.getInstance(context)
                    val supported = manager?.isRequestPinAppWidgetSupported == true
                    notice = if (supported) {
                        runCatching {
                            manager?.requestPinAppWidget(
                                ComponentName(context, FavoritesWidgetProvider::class.java),
                                null,
                                null,
                            )
                        }.getOrNull().let { requested ->
                            if (requested == true) {
                                R.string.shortcuts_widget_requested
                            } else {
                                R.string.shortcuts_widget_unsupported
                            }
                        }
                    } else {
                        R.string.shortcuts_widget_unsupported
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.shortcuts_widget))
            }

            if (!supportsDynamicShortcuts(context)) {
                NoticeCard(text = stringResource(id = R.string.shortcuts_not_supported))
            }

            notice?.let { message ->
                NoticeCard(text = stringResource(id = message))
            }

            Text(
                text = stringResource(id = R.string.shortcuts_widget_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = R.string.shortcuts_limits),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FavoriteRow(
    toolId: ToolId,
    onRemove: () -> Unit,
) {
    val tool = ToolRegistry.tools.firstOrNull { entry -> entry.id == toolId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tool?.let { stringResource(id = it.titleRes) } ?: toolId.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        )
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = stringResource(id = R.string.shortcuts_remove),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun NoticeCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(16.dp),
        )
    }
}
