package com.alexandersv010.asvtools.feature.codes.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.repository.QrScanRepository
import com.google.zxing.BarcodeFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Una lectura congelada en la ficha de resultado. */
data class QrScanResult(
    /** Nombre estable del formato (QR_CODE, EAN_13…). */
    val format: String,
    /** Valor crudo tal cual lo devolvió el lector. */
    val value: String,
    /** Contenido interpretado que decide las acciones. */
    val content: QrContent,
    val timestamp: Long,
)

/** Formatos que se decodifican: todos o solo QR (más rápido). */
enum class CodesFormatMode(val formats: List<BarcodeFormat>) {
    ALL(BarcodeFormats.all),
    QR_ONLY(BarcodeFormats.qrOnly),
}

/** Estado del lector de códigos. */
data class CodesScannerUiState(
    val isTorchOn: Boolean = false,
    /** Lectura actual; mientras no sea null la cámara está congelada. */
    val scan: QrScanResult? = null,
    val saveFailed: Boolean = false,
    /** Filtro de formatos elegido por el usuario. */
    val formatMode: CodesFormatMode = CodesFormatMode.ALL,
)

/**
 * ViewModel del lector de códigos.
 *
 * Recibe lecturas ya decodificadas (de la cámara o de una imagen), descarta el
 * mismo valor repetido dentro de [DUPLICATE_WINDOW_MS] y guarda cada lectura
 * nueva en Room sin pedir confirmación: el historial es la lista de lecturas.
 */
@HiltViewModel
class CodesScannerViewModel @Inject constructor(
    private val repository: QrScanRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(CodesScannerUiState())
    val uiState: StateFlow<CodesScannerUiState> = mutableUiState.asStateFlow()

    private var lastValue: String? = null
    private var lastValueAt: Long = 0L

    fun onBarcode(format: String, raw: String) {
        if (raw.isBlank()) return
        if (mutableUiState.value.scan != null) return

        val now = System.currentTimeMillis()
        if (raw == lastValue && now - lastValueAt < DUPLICATE_WINDOW_MS) return

        lastValue = raw
        lastValueAt = now

        val scan = QrScanResult(
            format = format,
            value = raw,
            content = QrContentDetector.detect(raw),
            timestamp = now,
        )
        mutableUiState.update { state ->
            state.copy(
                isTorchOn = false,
                scan = scan,
                saveFailed = false,
            )
        }

        viewModelScope.launch {
            val saved = runCatching {
                repository.saveScan(
                    QrScanEntity(
                        timestamp = now,
                        format = format,
                        value = raw,
                        detectedType = scan.content.type.name,
                    ),
                )
            }.isSuccess

            if (!saved) {
                mutableUiState.update { state -> state.copy(saveFailed = true) }
            }
        }
    }

    fun setTorch(enabled: Boolean) {
        mutableUiState.update { state -> state.copy(isTorchOn = enabled) }
    }

    fun setFormatMode(mode: CodesFormatMode) {
        mutableUiState.update { state -> state.copy(formatMode = mode) }
    }

    /** Cierra la ficha y vuelve a encender la cámara. */
    fun clearScan() {
        mutableUiState.update { state -> state.copy(scan = null, saveFailed = false) }
    }

    fun onSaveNoticeShown() {
        mutableUiState.update { state -> state.copy(saveFailed = false) }
    }

    companion object {
        /** Ventana en la que el mismo valor no se vuelve a mostrar. */
        const val DUPLICATE_WINDOW_MS = 3_000L
    }
}
