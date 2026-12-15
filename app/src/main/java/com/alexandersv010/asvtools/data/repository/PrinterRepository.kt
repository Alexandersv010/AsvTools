package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.PrinterDao
import com.alexandersv010.asvtools.data.local.entity.PrinterEntity
import com.alexandersv010.asvtools.feature.printers.PrinterCipherException
import com.alexandersv010.asvtools.feature.printers.PrinterField
import com.alexandersv010.asvtools.feature.printers.PrinterFormInput
import com.alexandersv010.asvtools.feature.printers.PrinterKeyCipher
import com.alexandersv010.asvtools.feature.printers.PrinterProfile
import com.alexandersv010.asvtools.feature.printers.PrinterProfileValidation
import com.alexandersv010.asvtools.feature.printers.PrinterType
import com.alexandersv010.asvtools.feature.printers.PrinterUrlPolicy
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Resultado de leer la clave de API de una impresora. */
sealed interface PrinterKeyResult {
    data class Available(val apiKey: String) : PrinterKeyResult
    data object Missing : PrinterKeyResult
    data object Unreadable : PrinterKeyResult
}

/** Resultado de guardar un perfil. */
sealed interface PrinterSaveResult {
    data class Saved(val id: Long) : PrinterSaveResult
    data class Invalid(val fields: Set<PrinterField>) : PrinterSaveResult
    data object CipherFailure : PrinterSaveResult
    data object NotFound : PrinterSaveResult
}

interface PrinterRepository {
    fun observePrinters(): Flow<List<PrinterProfile>>
    suspend fun getPrinter(printerId: Long): PrinterProfile?
    suspend fun savePrinter(
        printerId: Long?,
        name: String,
        type: PrinterType,
        baseUrl: String,
        apiKey: String,
        webcamUrl: String,
    ): PrinterSaveResult
    suspend fun deletePrinter(printerId: Long)
    suspend fun loadApiKey(printerId: Long): PrinterKeyResult
}

@Singleton
class RoomPrinterRepository @Inject constructor(
    private val printerDao: PrinterDao,
    private val keyCipher: PrinterKeyCipher,
) : PrinterRepository {

    override fun observePrinters(): Flow<List<PrinterProfile>> =
        printerDao.observeAll().map { list -> list.map { entity -> entity.toProfile() } }

    override suspend fun getPrinter(printerId: Long): PrinterProfile? =
        printerDao.getById(printerId)?.toProfile()

    override suspend fun savePrinter(
        printerId: Long?,
        name: String,
        type: PrinterType,
        baseUrl: String,
        apiKey: String,
        webcamUrl: String,
    ): PrinterSaveResult {
        val normalizedBaseUrl = PrinterUrlPolicy.normalizeBaseUrl(baseUrl)
        val normalizedWebcam = PrinterUrlPolicy.normalizeWebcamUrl(webcamUrl)
        val cleanName = name.trim()
        val cleanApiKey = apiKey.trim()
        val existing = printerId?.let { printerDao.getById(it) }

        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = cleanName,
                baseUrl = normalizedBaseUrl,
                apiKey = cleanApiKey,
                webcamUrl = normalizedWebcam,
                isEditing = printerId != null,
            ),
        )
        if (invalid.isNotEmpty()) return PrinterSaveResult.Invalid(invalid)
        if (printerId != null && existing == null) return PrinterSaveResult.NotFound

        val now = System.currentTimeMillis()
        return try {
            if (existing == null) {
                val encrypted = keyCipher.encrypt(cleanApiKey)
                val id = printerDao.insert(
                    PrinterEntity(
                        name = cleanName,
                        type = type.name,
                        baseUrl = normalizedBaseUrl,
                        apiKeyCipher = encrypted.cipherText,
                        apiKeyIv = encrypted.iv,
                        webcamUrl = normalizedWebcam,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                PrinterSaveResult.Saved(id)
            } else {
                val cipherText: String
                val iv: String
                if (cleanApiKey.isEmpty()) {
                    cipherText = existing.apiKeyCipher
                    iv = existing.apiKeyIv
                } else {
                    val encrypted = keyCipher.encrypt(cleanApiKey)
                    cipherText = encrypted.cipherText
                    iv = encrypted.iv
                }
                printerDao.update(
                    existing.copy(
                        name = cleanName,
                        type = type.name,
                        baseUrl = normalizedBaseUrl,
                        apiKeyCipher = cipherText,
                        apiKeyIv = iv,
                        webcamUrl = normalizedWebcam,
                        updatedAt = now,
                    ),
                )
                PrinterSaveResult.Saved(existing.id)
            }
        } catch (_: PrinterCipherException) {
            PrinterSaveResult.CipherFailure
        }
    }

    override suspend fun deletePrinter(printerId: Long) {
        printerDao.deleteById(printerId)
    }

    override suspend fun loadApiKey(printerId: Long): PrinterKeyResult {
        val entity = printerDao.getById(printerId) ?: return PrinterKeyResult.Missing
        return try {
            PrinterKeyResult.Available(
                keyCipher.decrypt(entity.apiKeyCipher, entity.apiKeyIv),
            )
        } catch (_: PrinterCipherException) {
            PrinterKeyResult.Unreadable
        }
    }

    private fun PrinterEntity.toProfile(): PrinterProfile = PrinterProfile(
        id = id,
        name = name,
        type = PrinterType.fromToken(type) ?: PrinterType.OCTOPRINT,
        baseUrl = baseUrl,
        webcamUrl = webcamUrl,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
