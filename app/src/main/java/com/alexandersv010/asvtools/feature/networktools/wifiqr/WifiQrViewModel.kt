package com.alexandersv010.asvtools.feature.networktools.wifiqr

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection
import com.alexandersv010.asvtools.feature.codes.generator.QrImageStore
import com.alexandersv010.asvtools.feature.codes.generator.QrTooLargeException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WifiQrNotice {
    SAVED,
    SAVE_FAILED,
    PERMISSION_DENIED,
}

data class WifiQrUiState(
    val ssid: String = "",
    val password: String = "",
    val security: WifiQrSecurity = WifiQrSecurity.WPA,
    val hidden: Boolean = false,
    val content: String? = null,
    val error: WifiQrError? = null,
    val showSettings: Boolean = false,
    val isSaving: Boolean = false,
    val isSharing: Boolean = false,
    val shareUri: Uri? = null,
    val notice: WifiQrNotice? = null,
)

@HiltViewModel
class WifiQrViewModel @Inject constructor(
    private val imageStore: QrImageStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WifiQrUiState())
    val uiState = _uiState.asStateFlow()

    fun setSsid(value: String) {
        updateInput { state -> state.copy(ssid = value) }
    }

    fun setPassword(value: String) {
        updateInput { state -> state.copy(password = value) }
    }

    fun setSecurity(security: WifiQrSecurity) {
        updateInput { state ->
            state.copy(
                security = security,
                password = if (security == WifiQrSecurity.OPEN) "" else state.password,
            )
        }
    }

    fun setHidden(hidden: Boolean) {
        updateInput { state -> state.copy(hidden = hidden) }
    }

    /** Carga los datos de un QR leído; devuelve false si el texto no es WIFI. */
    fun loadFromQr(raw: String): Boolean {
        val parsed = WifiQrMath.parse(raw) ?: return false
        _uiState.update { state ->
            val next = state.copy(
                ssid = parsed.ssid,
                password = parsed.password,
                security = parsed.security,
                hidden = parsed.hidden,
                notice = null,
            )
            val error = WifiQrMath.validate(next.ssid, next.password, next.security)
            next.copy(
                error = error,
                content = if (error == null) {
                    WifiQrMath.format(next.ssid, next.password, next.security, next.hidden)
                } else {
                    null
                },
            )
        }
        return true
    }

    fun showSettings(show: Boolean) {
        _uiState.update { state -> state.copy(showSettings = show) }
    }

    private fun updateInput(transform: (WifiQrUiState) -> WifiQrUiState) {
        _uiState.update { state ->
            val next = transform(state).copy(notice = null)
            val error = WifiQrMath.validate(next.ssid, next.password, next.security)
            next.copy(
                error = error,
                content = if (error == null) {
                    WifiQrMath.format(next.ssid, next.password, next.security, next.hidden)
                } else {
                    null
                },
            )
        }
    }

    fun savePng() {
        val state = _uiState.value
        val content = state.content ?: return
        if (state.isSaving || state.isSharing) return
        _uiState.update { current -> current.copy(isSaving = true, notice = null) }
        viewModelScope.launch {
            val bitmap = render(content)
            if (bitmap == null) {
                _uiState.update { current -> current.copy(isSaving = false, notice = WifiQrNotice.SAVE_FAILED) }
                return@launch
            }
            val saved = imageStore.saveToPictures(bitmap, fileName(state.ssid))
            bitmap.recycle()
            _uiState.update { current ->
                current.copy(
                    isSaving = false,
                    notice = if (saved) WifiQrNotice.SAVED else WifiQrNotice.SAVE_FAILED,
                )
            }
        }
    }

    fun share() {
        val state = _uiState.value
        val content = state.content ?: return
        if (state.isSaving || state.isSharing) return
        _uiState.update { current -> current.copy(isSharing = true, notice = null) }
        viewModelScope.launch {
            val bitmap = render(content)
            if (bitmap == null) {
                _uiState.update { current -> current.copy(isSharing = false, notice = WifiQrNotice.SAVE_FAILED) }
                return@launch
            }
            val uri = imageStore.cacheForShare(bitmap, fileName(state.ssid))
            bitmap.recycle()
            _uiState.update { current ->
                current.copy(isSharing = false, shareUri = uri, notice = if (uri == null) WifiQrNotice.SAVE_FAILED else null)
            }
        }
    }

    fun onShareHandled() {
        _uiState.update { state -> state.copy(shareUri = null) }
    }

    fun onNoticeShown() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    fun onPermissionDenied() {
        _uiState.update { state -> state.copy(notice = WifiQrNotice.PERMISSION_DENIED) }
    }

    private suspend fun render(content: String): Bitmap? = withContext(Dispatchers.Default) {
        try {
            QrEncoder.bitmap(content, QrErrorCorrection.M, QR_IMAGE_SIZE_PX)
        } catch (_: QrTooLargeException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun fileName(ssid: String): String {
        val safe = ssid.filter { character -> character.isLetterOrDigit() || character == '_' || character == '-' }
            .ifEmpty { "qr" }
            .take(32)
        return "wifi_${safe}.png"
    }

    companion object {
        const val QR_IMAGE_SIZE_PX = 1024
    }
}
