package com.alexandersv010.asvtools.feature.bluetooth.tracker

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsEmpty
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsRow
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import java.text.DateFormat
import java.util.Date

/**
 * Ajustes del detector: los dispositivos marcados como «Es mío» no vuelven a
 * avisar mientras sigan en la lista. Se pueden quitar aquí, en una sola
 * tarjeta suave con filas y sin cajas separadas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BtTrackerSettingsScreen(
    ignored: List<BtIgnoredEntity>,
    onBack: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_tracker_ignored_title)) },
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
            contentPadding = PaddingValues(Spacing.lg),
        ) {
            item(key = "ignored") {
                SettingsGroupCard {
                    SettingsHint(text = stringResource(id = R.string.bt_tracker_ignored_hint))
                    if (ignored.isEmpty()) {
                        SettingsEmpty(text = stringResource(id = R.string.bt_tracker_ignored_empty))
                    }
                    ignored.forEach { item ->
                        SettingsRow(
                            title = item.label,
                            subtitle = rememberFormattedRow(item),
                            trailing = {
                                IconButton(onClick = { onRemove(item.address) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(
                                            id = R.string.bt_tracker_ignored_remove,
                                        ),
                                    )
                                }
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.xs))
                }
            }
        }
    }
}

/** Dirección y fecha del aviso, en una sola línea de apoyo. */
@Composable
private fun rememberFormattedRow(item: BtIgnoredEntity): String {
    val context = LocalContext.current
    val date = androidx.compose.runtime.remember(item.createdAt, context) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(item.createdAt))
    }
    return "${item.address} · $date"
}
