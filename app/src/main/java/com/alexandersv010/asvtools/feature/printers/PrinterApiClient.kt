package com.alexandersv010.asvtools.feature.printers

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Cliente de la API local de OctoPrint y de Klipper/Moonraker. */
@Singleton
class PrinterApiClient @Inject constructor(
    private val http: PrinterHttpClient,
) {

    suspend fun fetchSnapshot(profile: PrinterProfile, apiKey: String): PrinterSnapshot =
        withContext(Dispatchers.IO) {
            try {
                when (profile.type) {
                    PrinterType.OCTOPRINT -> fetchOctoPrint(profile, apiKey)
                    PrinterType.MOONRAKER -> fetchMoonraker(profile, apiKey)
                }
            } catch (e: PrinterApiException) {
                throw e
            } catch (e: PrinterHttpException) {
                throw PrinterApiException(e.failure, e)
            } catch (e: IOException) {
                throw PrinterApiException(PrinterFailure.UNREACHABLE, e)
            }
        }

    suspend fun sendCommand(
        profile: PrinterProfile,
        apiKey: String,
        command: PrinterCommand,
    ) = withContext(Dispatchers.IO) {
        try {
            val headers = jsonHeaders(apiKey)
            val response = when (profile.type) {
                PrinterType.OCTOPRINT -> http.execute(
                    url = PrinterApiUrls.octoPrintJob(profile.baseUrl),
                    method = "POST",
                    headers = headers,
                    body = PrinterApiUrls.octoPrintCommandBody(command).toByteArray(Charsets.UTF_8),
                )

                PrinterType.MOONRAKER -> http.execute(
                    url = PrinterApiUrls.moonrakerCommand(profile.baseUrl, command),
                    method = "POST",
                    headers = headers,
                    body = "{}".toByteArray(Charsets.UTF_8),
                )
            }
            when {
                response.status in 200..299 -> Unit
                response.status == 401 || response.status == 403 ->
                    throw PrinterApiException(PrinterFailure.UNAUTHORIZED)

                response.status == 404 ->
                    throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)

                response.status in 400..499 ->
                    throw PrinterApiException(PrinterFailure.COMMAND_FAILED)

                else -> throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
            }
        } catch (e: PrinterApiException) {
            throw e
        } catch (e: PrinterHttpException) {
            throw PrinterApiException(e.failure, e)
        } catch (e: IOException) {
            throw PrinterApiException(PrinterFailure.UNREACHABLE, e)
        }
    }

    private fun fetchOctoPrint(profile: PrinterProfile, apiKey: String): PrinterSnapshot {
        val headers = jsonHeaders(apiKey)
        val job = http.execute(PrinterApiUrls.octoPrintJob(profile.baseUrl), headers = headers)
        ensureOk(job.status)
        val printerBody = runCatching {
            http.execute(PrinterApiUrls.octoPrintPrinter(profile.baseUrl), headers = headers)
        }.getOrNull()
            ?.takeIf { it.status in 200..299 }
            ?.body
            ?.toString(Charsets.UTF_8)
        return PrinterResponseParser.parseOctoPrint(
            jobBody = job.body.toString(Charsets.UTF_8),
            printerBody = printerBody,
        ) ?: throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
    }

    private fun fetchMoonraker(profile: PrinterProfile, apiKey: String): PrinterSnapshot {
        val headers = jsonHeaders(apiKey)
        val objects = http.execute(PrinterApiUrls.moonrakerObjects(profile.baseUrl), headers = headers)
        ensureOk(objects.status)
        val objectsBody = objects.body.toString(Charsets.UTF_8)
        val infoBody = runCatching {
            http.execute(PrinterApiUrls.moonrakerInfo(profile.baseUrl), headers = headers)
        }.getOrNull()
            ?.takeIf { it.status in 200..299 }
            ?.body
            ?.toString(Charsets.UTF_8)

        val first = PrinterResponseParser.parseMoonraker(objectsBody, infoBody, null)
            ?: throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
        val fileName = first.fileName
        if (fileName == null ||
            first.status == PrinterStatus.READY ||
            first.status == PrinterStatus.ERROR ||
            first.status == PrinterStatus.UNKNOWN
        ) {
            return first
        }
        val metadataBody = runCatching {
            http.execute(PrinterApiUrls.moonrakerMetadata(profile.baseUrl, fileName), headers = headers)
        }.getOrNull()
            ?.takeIf { it.status in 200..299 }
            ?.body
            ?.toString(Charsets.UTF_8)
        return metadataBody?.let { PrinterResponseParser.parseMoonraker(objectsBody, infoBody, it) } ?: first
    }

    /** Lista los archivos G-code de la impresora (/api/files o /server/files/list). */
    suspend fun listGcodeFiles(profile: PrinterProfile, apiKey: String): List<PrinterGcodeFile> =
        withContext(Dispatchers.IO) {
            try {
                val url = when (profile.type) {
                    PrinterType.OCTOPRINT -> PrinterApiUrls.octoPrintFiles(profile.baseUrl)
                    PrinterType.MOONRAKER -> PrinterApiUrls.moonrakerFiles(profile.baseUrl)
                }
                val response = http.execute(url, headers = jsonHeaders(apiKey))
                ensureOk(response.status)
                val body = response.body.toString(Charsets.UTF_8)
                when (profile.type) {
                    PrinterType.OCTOPRINT -> PrinterFilesParser.parseOctoPrintFiles(body)
                    PrinterType.MOONRAKER -> PrinterFilesParser.parseMoonrakerFiles(body)
                }
            } catch (e: PrinterApiException) {
                throw e
            } catch (e: PrinterHttpException) {
                throw PrinterApiException(e.failure, e)
            } catch (e: IOException) {
                throw PrinterApiException(PrinterFailure.UNREACHABLE, e)
            }
        }

    /** Abre el archivo G-code en streaming (OctoPrint o Moonraker). */
    suspend fun openFileStream(
        profile: PrinterProfile,
        apiKey: String,
        path: String,
    ): PrinterHttpStream = withContext(Dispatchers.IO) {
        try {
            val url = when (profile.type) {
                PrinterType.OCTOPRINT -> PrinterFilesParser.octoPrintFileUrl(profile.baseUrl, path)
                PrinterType.MOONRAKER -> PrinterFilesParser.moonrakerFileUrl(profile.baseUrl, path)
            }
            val stream = http.openStream(
                url = url,
                headers = mapOf("X-Api-Key" to apiKey),
                connectTimeoutMs = PrinterHttpClient.CONNECT_TIMEOUT_MS,
                readTimeoutMs = PrinterHttpClient.STREAM_READ_TIMEOUT_MS,
            )
            when (stream.status) {
                in 200..299 -> stream
                401, 403 -> {
                    stream.close()
                    throw PrinterApiException(PrinterFailure.UNAUTHORIZED)
                }

                404 -> {
                    stream.close()
                    throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
                }

                else -> {
                    stream.close()
                    throw PrinterApiException(PrinterFailure.UNREACHABLE)
                }
            }
        } catch (e: PrinterApiException) {
            throw e
        } catch (e: PrinterHttpException) {
            throw PrinterApiException(e.failure, e)
        } catch (e: IOException) {
            throw PrinterApiException(PrinterFailure.UNREACHABLE, e)
        }
    }

    private fun jsonHeaders(apiKey: String): Map<String, String> = mapOf(
        "X-Api-Key" to apiKey,
        "Accept" to "application/json",
        "Content-Type" to "application/json",
    )

    private fun ensureOk(status: Int) {
        when {
            status in 200..299 -> Unit
            status == 401 || status == 403 -> throw PrinterApiException(PrinterFailure.UNAUTHORIZED)
            else -> throw PrinterApiException(PrinterFailure.INVALID_RESPONSE)
        }
    }
}
