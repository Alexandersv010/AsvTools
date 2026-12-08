package com.alexandersv010.asvtools.feature.totp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity
import com.alexandersv010.asvtools.data.repository.TotpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos de la pantalla de códigos 2FA. */
enum class TotpNotice {
    ADDED,
    DELETED,
    INVALID_LINK,
    NOT_TOTP,
    INVALID_SECRET,
    INVALID_DIGITS,
    INVALID_PERIOD,
    INVALID_ALGORITHM,
    KEYSTORE_ERROR,
    SAVE_FAILED,
}

/** Una cuenta ya descifrada y con su código del periodo actual. */
data class TotpAccountUi(
    val id: Long,
    val issuer: String,
    val account: String,
    val label: String,
    val code: String?,
    val digits: Int,
    val period: Int,
    val algorithm: String,
    val secondsRemaining: Int,
    val progress: Float,
    val failed: Boolean,
)

/** Estado de la pantalla. */
data class TotpUiState(
    val accounts: List<TotpAccountUi> = emptyList(),
    val query: String = "",
    val linkText: String = "",
    val isSaving: Boolean = false,
    val isScanning: Boolean = false,
    val hasKeyError: Boolean = false,
    val notice: TotpNotice? = null,
)

/** Resto de la interfaz que no depende de la base de datos. */
private data class TotpFlags(
    val linkText: String = "",
    val isSaving: Boolean = false,
    val isScanning: Boolean = false,
    val notice: TotpNotice? = null,
)

/**
 * ViewModel de «Códigos 2FA (TOTP)».
 *
 * Mantiene los secretos descifrados solo en memoria, genera el código de cada
 * cuenta con el reloj del dispositivo y refresca la cuenta atrás cuatro veces
 * por segundo. El secreto no se expone en el estado ni se escribe en logs.
 */
@HiltViewModel
class TotpViewModel @Inject constructor(
    private val repository: TotpRepository,
) : ViewModel() {

    private val flags = MutableStateFlow(TotpFlags())
    private val query = MutableStateFlow("")

    private val secrets = mutableMapOf<Long, ByteArray>()
    private val failedIds = mutableSetOf<Long>()

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(TICK_MS)
        }
    }

    val uiState: StateFlow<TotpUiState> = combine(
        repository.observeAccounts(),
        flags,
        query,
        ticker,
    ) { accounts, currentFlags, currentQuery, now ->
        buildState(accounts, currentFlags, currentQuery, now)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = TotpUiState(),
    )

    /** Texto del enlace que se está escribiendo o se acaba de escanear. */
    fun setLink(text: String) {
        flags.update { current -> current.copy(linkText = text, notice = null) }
    }

    /** Filtro de la lista. */
    fun setQuery(text: String) {
        query.value = text
    }

    /** Abre o cierra el lector de QR. */
    fun setScanning(scanning: Boolean) {
        flags.update { current -> current.copy(isScanning = scanning) }
    }

    /** Añade una cuenta a partir de un enlace. */
    fun addLink(raw: String = flags.value.linkText) {
        if (flags.value.isSaving) return

        when (val result = OtpauthParser.parse(raw)) {
            is OtpauthResult.Failure -> {
                flags.update { current -> current.copy(notice = noticeFor(result.error)) }
            }

            is OtpauthResult.Success -> {
                flags.update { current -> current.copy(isSaving = true, notice = null) }
                viewModelScope.launch {
                    try {
                        repository.add(result.account)
                        flags.update { current ->
                            current.copy(
                                isSaving = false,
                                isScanning = false,
                                linkText = "",
                                notice = TotpNotice.ADDED,
                            )
                        }
                    } catch (_: SecretCipherException) {
                        flags.update { current ->
                            current.copy(isSaving = false, notice = TotpNotice.KEYSTORE_ERROR)
                        }
                    } catch (_: Exception) {
                        flags.update { current ->
                            current.copy(isSaving = false, notice = TotpNotice.SAVE_FAILED)
                        }
                    }
                }
            }
        }
    }

    /** Enlace leído del QR: se prueba directamente. */
    fun onScanned(raw: String) {
        flags.update { current -> current.copy(linkText = raw, isScanning = false) }
        addLink(raw)
    }

    fun delete(accountId: Long) {
        viewModelScope.launch {
            repository.delete(accountId)
            secrets.remove(accountId)
            failedIds.remove(accountId)
            flags.update { current -> current.copy(notice = TotpNotice.DELETED) }
        }
    }

    fun move(accountId: Long, offset: Int) {
        viewModelScope.launch { repository.move(accountId, offset) }
    }

    fun onNoticeShown() {
        flags.update { current -> current.copy(notice = null) }
    }

    private suspend fun buildState(
        accounts: List<TotpAccountEntity>,
        currentFlags: TotpFlags,
        currentQuery: String,
        now: Long,
    ): TotpUiState {
        val ids = accounts.map { account -> account.id }.toSet()
        secrets.keys.retainAll(ids)
        failedIds.retainAll(ids)
        val epochSeconds = now / 1000L

        val items = accounts.mapNotNull { entity ->
            val secret = secretFor(entity)
            val algorithm = TotpAlgorithm.entries.firstOrNull { it.token == entity.algoritmo }
                ?: TotpAlgorithm.SHA1
            val period = entity.periodo.coerceAtLeast(1)
            val code = secret?.let { bytes ->
                runCatching {
                    TotpGenerator.generate(
                        secret = bytes,
                        epochSeconds = epochSeconds,
                        config = TotpConfig(
                            digits = entity.digitos,
                            period = period,
                            algorithm = algorithm,
                        ),
                    )
                }.getOrNull()
            }

            TotpAccountUi(
                id = entity.id,
                issuer = entity.emisor,
                account = entity.cuenta,
                label = labelOf(entity),
                code = code,
                digits = entity.digitos,
                period = period,
                algorithm = algorithm.token,
                secondsRemaining = TotpGenerator.secondsRemaining(now, period),
                progress = 1f - TotpGenerator.periodProgress(now, period),
                failed = secret == null,
            )
        }

        val filtered = if (currentQuery.isBlank()) {
            items
        } else {
            val needle = currentQuery.trim()
            items.filter { item ->
                item.label.contains(needle, ignoreCase = true) ||
                    item.issuer.contains(needle, ignoreCase = true) ||
                    item.account.contains(needle, ignoreCase = true)
            }
        }

        return TotpUiState(
            accounts = filtered,
            query = currentQuery,
            linkText = currentFlags.linkText,
            isSaving = currentFlags.isSaving,
            isScanning = currentFlags.isScanning,
            hasKeyError = failedIds.isNotEmpty(),
            notice = currentFlags.notice,
        )
    }

    /** Descifra una vez por cuenta y guarda los bytes en memoria. */
    private suspend fun secretFor(entity: TotpAccountEntity): ByteArray? {
        secrets[entity.id]?.let { cached -> return cached }
        if (entity.id in failedIds) return null

        return try {
            val base32 = repository.decryptSecret(entity)
            val bytes = Base32.decode(base32)
            if (bytes == null || bytes.isEmpty()) {
                failedIds += entity.id
                null
            } else {
                secrets[entity.id] = bytes
                bytes
            }
        } catch (_: SecretCipherException) {
            failedIds += entity.id
            null
        }
    }

    private fun labelOf(entity: TotpAccountEntity): String {
        val issuer = entity.emisor.trim()
        val account = entity.cuenta.trim()
        return when {
            issuer.isEmpty() -> account
            account.isEmpty() || account == issuer -> issuer
            else -> "$issuer · $account"
        }.ifEmpty { "Cuenta 2FA" }
    }

    private fun noticeFor(error: OtpauthError): TotpNotice = when (error) {
        OtpauthError.NOT_OTPAUTH -> TotpNotice.INVALID_LINK
        OtpauthError.NOT_TOTP -> TotpNotice.NOT_TOTP
        OtpauthError.MISSING_SECRET, OtpauthError.INVALID_SECRET -> TotpNotice.INVALID_SECRET
        OtpauthError.INVALID_DIGITS -> TotpNotice.INVALID_DIGITS
        OtpauthError.INVALID_PERIOD -> TotpNotice.INVALID_PERIOD
        OtpauthError.INVALID_ALGORITHM -> TotpNotice.INVALID_ALGORITHM
    }

    private companion object {
        const val TICK_MS = 250L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
