package com.alexandersv010.asvtools.feature.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.settings.SettingsMath

/**
 * Panel de actualización disponible: notas cortas, descarga con progreso y
 * cancelación, instalación y opción de ignorar la versión. Se usa en el hub y
 * en Ajustes.
 */
@Composable
fun UpdatePanel(
    state: UpdateUiState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onIgnore: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showIgnore: Boolean = true,
) {
    val release = state.available ?: return
    val asset = state.apkAsset
    val notes = UpdateLogic.shortNotes(release.notes)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            text = stringResource(id = R.string.update_hub_title, release.versionName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val sizeText = asset?.sizeBytes?.takeIf { it > 0L }?.let { bytes ->
            SettingsMath.formatBytes(bytes)
        }
        Text(
            text = if (sizeText != null) {
                stringResource(id = R.string.update_hub_subtitle, state.currentVersion, sizeText)
            } else {
                stringResource(id = R.string.update_hub_subtitle_no_size, state.currentVersion)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (notes.isNotBlank()) {
            Text(
                text = notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(Spacing.xs))

        when (val download = state.download) {
            is UpdateDownloadState.Downloading -> {
                val percent = download.percent
                LinearProgressIndicator(
                    progress = { (percent ?: 0) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (percent != null) {
                        stringResource(
                            id = R.string.update_downloading,
                            percent,
                            SettingsMath.formatBytes(download.bytes),
                            SettingsMath.formatBytes(download.totalBytes),
                        )
                    } else {
                        stringResource(
                            id = R.string.update_downloading_unknown,
                            SettingsMath.formatBytes(download.bytes),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onCancel) {
                    Text(text = stringResource(id = R.string.update_cancel))
                }
            }

            UpdateDownloadState.Verifying -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(id = R.string.update_verifying),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is UpdateDownloadState.Ready -> {
                if (download.versionName == release.versionName) {
                    Button(onClick = onInstall) {
                        Text(text = stringResource(id = R.string.update_install))
                    }
                    Text(
                        text = stringResource(id = R.string.update_install_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!state.canInstallPackages) {
                        Notice(text = stringResource(id = R.string.update_install_permission_needed))
                        OutlinedButton(onClick = onOpenInstallSettings) {
                            Text(text = stringResource(id = R.string.update_open_install_settings))
                        }
                    }
                } else {
                    Button(onClick = onDownload) {
                        Text(text = stringResource(id = R.string.update_download))
                    }
                }
            }

            is UpdateDownloadState.Failed -> {
                Text(
                    text = updateDownloadErrorText(download.error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Button(onClick = onDownload) {
                    Text(text = stringResource(id = R.string.update_retry))
                }
            }

            UpdateDownloadState.Idle -> {
                Button(onClick = onDownload) {
                    Text(text = stringResource(id = R.string.update_download))
                }
            }
        }

        if (showIgnore) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onIgnore) {
                    Text(text = stringResource(id = R.string.update_ignore))
                }
            }
        }
    }
}

/** Texto del último resultado guardado (fecha relativa y detalle). */
@Composable
fun updateLastResultText(state: UpdateUiState): String {
    val checkedAt = state.lastCheckedAt
        ?: return stringResource(id = R.string.settings_updates_never)
    val detail = when (state.lastOutcome) {
        LastOutcomeKind.AVAILABLE -> {
            val version = state.lastVersion ?: state.available?.versionName.orEmpty()
            if (UpdateLogic.isIgnored(state.ignoredVersion, version)) {
                stringResource(id = R.string.settings_updates_result_ignored, version)
            } else {
                stringResource(id = R.string.settings_updates_result_available, version)
            }
        }
        LastOutcomeKind.UP_TO_DATE -> stringResource(
            id = R.string.settings_updates_result_up_to_date,
            state.lastVersion ?: state.currentVersion,
        )
        LastOutcomeKind.IGNORED -> stringResource(
            id = R.string.settings_updates_result_ignored,
            state.lastVersion.orEmpty(),
        )
        LastOutcomeKind.FAILED -> stringResource(
            id = R.string.settings_updates_result_failed,
            updateCheckErrorText(state.lastError ?: UpdateError.BAD_RESPONSE),
        )
        null -> stringResource(id = R.string.settings_updates_never)
    }
    return stringResource(
        id = R.string.settings_updates_last_result,
        relativeTimeText(checkedAt),
        detail,
    )
}

@Composable
fun updateCheckErrorText(error: UpdateError): String = stringResource(
    id = when (error) {
        UpdateError.NOT_FOUND -> R.string.update_error_not_found
        UpdateError.FORBIDDEN -> R.string.update_error_forbidden
        UpdateError.RATE_LIMITED -> R.string.update_error_rate_limited
        UpdateError.NO_NETWORK -> R.string.update_error_no_network
        UpdateError.SERVER_ERROR -> R.string.update_error_server
        UpdateError.BAD_RESPONSE -> R.string.update_error_bad_response
        UpdateError.NO_APK -> R.string.update_error_no_apk
    },
)

@Composable
fun updateDownloadErrorText(error: DownloadError): String = stringResource(
    id = when (error) {
        DownloadError.NETWORK -> R.string.update_download_error_network
        DownloadError.ACCESS -> R.string.update_download_error_access
        DownloadError.HTTP -> R.string.update_download_error_http
        DownloadError.WIFI_ONLY -> R.string.update_download_error_wifi_only
        DownloadError.CANCELLED -> R.string.update_download_error_cancelled
        DownloadError.IO -> R.string.update_download_error_io
        DownloadError.SIZE_MISMATCH -> R.string.update_download_error_size
        DownloadError.SHA_MISMATCH -> R.string.update_download_error_sha
        DownloadError.SIGNATURE_MISMATCH -> R.string.update_download_error_signature
        DownloadError.PACKAGE_MISMATCH -> R.string.update_download_error_package
        DownloadError.INVALID_APK -> R.string.update_download_error_invalid
    },
)
