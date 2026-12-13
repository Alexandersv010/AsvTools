package com.alexandersv010.asvtools.feature.security

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado de «Huella de un archivo». */
data class FileHashUiState(
    val fileName: String? = null,
    val fileSize: Long = 0L,
    val mimeType: String? = null,
    val hash: String? = null,
    val hashing: Boolean = false,
    val readBytes: Long = 0L,
    val pastedHash: String = "",
    val match: Boolean? = null,
    val reputation: ReputationOutcome? = null,
    val checkingReputation: Boolean = false,
    val hasKey: Boolean = false,
    val reputationEnabled: Boolean = false,
)

/**
 * Calcula el SHA-256 de un archivo elegido, sin subirlo.
 *
 * Lee en bloques, avisa del progreso y compara con el hash que se pegue. La
 * consulta por huella en VirusTotal solo se ofrece si hay clave.
 */
@HiltViewModel
class FileHashViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: PackageAuditRepository,
    private val settings: SecuritySettingsStore,
    private val reputationClient: ReputationClient,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(
        FileHashUiState(
            hasKey = settings.hasKey(),
            reputationEnabled = settings.isReputationEnabled(),
        ),
    )
    val uiState: StateFlow<FileHashUiState> = mutableUiState.asStateFlow()

    /** Lee el archivo elegido con el selector del sistema. */
    fun onFilePicked(uri: Uri) {
        mutableUiState.update { state ->
            state.copy(
                hashing = true,
                hash = null,
                match = null,
                reputation = null,
                readBytes = 0L,
            )
        }
        viewModelScope.launch {
            val metadata = withContext(Dispatchers.IO) { readMetadata(uri) }
            mutableUiState.update { state ->
                state.copy(
                    fileName = metadata.first,
                    fileSize = metadata.second,
                    mimeType = context.contentResolver.getType(uri),
                )
            }
            val hash = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        sha256OfStream(input) { read ->
                            mutableUiState.update { state -> state.copy(readBytes = read) }
                        }
                    }
                }.getOrNull()
            }
            mutableUiState.update { state ->
                state.copy(hashing = false, hash = hash)
            }
            if (hash != null) {
                repository.recordQuery(
                    tipo = PackageAuditRepository.TIPO_FILE,
                    objetivo = hash,
                    resumen = "${metadata.first ?: "archivo"} · ${metadata.second} B",
                )
            }
        }
    }

    private fun readMetadata(uri: Uri): Pair<String?, Long> = runCatching {
        var name: String? = uri.lastPathSegment
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        name to size
    }.getOrDefault(null to 0L)

    fun setPastedHash(value: String) {
        mutableUiState.update { state -> state.copy(pastedHash = value, match = null) }
    }

    /** Compara el hash pegado con el del archivo. */
    fun compare() {
        val state = mutableUiState.value
        val hash = state.hash ?: return
        mutableUiState.update { current ->
            current.copy(match = hashesMatch(hash, current.pastedHash))
        }
    }

    /** Consulta la huella en VirusTotal; sin clave no se hace nada. */
    fun checkReputation() {
        val state = mutableUiState.value
        val hash = state.hash ?: return
        if (!settings.hasKey()) return
        mutableUiState.update { current -> current.copy(checkingReputation = true) }
        viewModelScope.launch {
            val outcome = reputationClient.checkHash(hash)
            mutableUiState.update { current ->
                current.copy(checkingReputation = false, reputation = outcome)
            }
        }
    }

    fun refreshSettings() {
        mutableUiState.update { state ->
            state.copy(
                hasKey = settings.hasKey(),
                reputationEnabled = settings.isReputationEnabled(),
            )
        }
    }
}
