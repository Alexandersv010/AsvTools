package com.alexandersv010.asvtools.feature.images

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.R

/** Tarjeta con título y contenido, como en el resto de la app. */
@Composable
internal fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

/** Fila «etiqueta / valor» de un detalle. */
@Composable
internal fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * Puerta del permiso de almacenamiento heredado.
 *
 * Hasta Android 9, escribir en `Pictures/AsvTools` necesita
 * WRITE_EXTERNAL_STORAGE; el diálogo explica para qué y solo entonces se pide.
 * Devuelve la acción de guardar que debe llamar el botón.
 */
@Composable
internal fun rememberStorageSaveGate(
    onProceed: () -> Unit,
    onDenied: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    var showDialog by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onProceed() else onDenied()
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(text = stringResource(id = R.string.images_permission_title)) },
            text = { Text(text = stringResource(id = R.string.images_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    },
                ) {
                    Text(text = stringResource(id = R.string.images_permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = stringResource(id = R.string.images_permission_dismiss))
                }
            },
        )
    }

    return {
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            showDialog = true
        } else {
            onProceed()
        }
    }
}

/** Abre el selector de apps para compartir una imagen de la caché. */
internal fun shareImage(context: Context, uri: Uri, mimeType: String, title: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, title)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(chooser) }.isSuccess
}
