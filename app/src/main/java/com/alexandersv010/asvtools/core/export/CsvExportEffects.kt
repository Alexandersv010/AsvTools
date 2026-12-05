package com.alexandersv010.asvtools.core.export

import android.content.Intent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R

/**
 * Efectos de la exportación CSV: abre el selector de apps para compartir el
 * archivo y, si falló la escritura, muestra el error en el snackbar.
 *
 * Tanto el historial de red como el de velocidad usan este mismo efecto.
 */
@Composable
internal fun CsvExportEffects(
    exportState: CsvExportUiState,
    snackbarHostState: SnackbarHostState,
    onHandled: () -> Unit,
) {
    val context = LocalContext.current
    val shareTitle = stringResource(id = R.string.export_share_title)
    val errorMessage = stringResource(id = R.string.export_error)

    val uri = exportState.exportUri
    LaunchedEffect(uri) {
        if (uri == null) return@LaunchedEffect

        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, shareTitle)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(chooser) }
        onHandled()
    }

    LaunchedEffect(exportState.hasError) {
        if (!exportState.hasError) return@LaunchedEffect
        snackbarHostState.showSnackbar(errorMessage)
        onHandled()
    }
}
