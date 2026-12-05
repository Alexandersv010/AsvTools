package com.alexandersv010.asvtools.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R

/**
 * Tiempo relativo de un instante (epoch millis) como "hace 2 min".
 *
 * Es el único formateo relativo de la app: lo usan el hub y el lector WiFi.
 * Quien lo pinta tiene que recomponerse para que el texto se actualice; el hub
 * lo hace con los Flow de Room y la pantalla WiFi con su refresco periódico.
 */
@Composable
internal fun relativeTimeText(timestampMillis: Long): String {
    val seconds = ((System.currentTimeMillis() - timestampMillis) / 1000).coerceAtLeast(0)

    return when {
        seconds < 60 -> stringResource(R.string.relative_seconds, seconds)
        seconds < 3_600 -> stringResource(R.string.relative_minutes, seconds / 60)
        seconds < 86_400 -> stringResource(R.string.relative_hours, seconds / 3_600)
        else -> stringResource(R.string.relative_days, seconds / 86_400)
    }
}
