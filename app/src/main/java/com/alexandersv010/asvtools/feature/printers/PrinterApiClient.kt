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
