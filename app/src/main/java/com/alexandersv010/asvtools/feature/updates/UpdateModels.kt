package com.alexandersv010.asvtools.feature.updates

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Asset de un Release de GitHub (solo interesan los APK). */
data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    /** SHA-256 en hexadecimal si el Release lo publica como `digest`. */
    val sha256: String?,
)

/** Datos mínimos de la última Release de GitHub. */
data class GithubRelease(
    val tagName: String,
    val versionName: String,
    val htmlUrl: String,
    val notes: String,
    val assets: List<ReleaseAsset>,
)

/** Por qué no se pudo comprobar la actualización. */
enum class UpdateError {
    NOT_FOUND,
    FORBIDDEN,
    RATE_LIMITED,
    NO_NETWORK,
    SERVER_ERROR,
    BAD_RESPONSE,
    NO_APK,
}

/** Por qué falló una descarga o la comprobación del APK. */
enum class DownloadError {
    NETWORK,
    ACCESS,
    HTTP,
    WIFI_ONLY,
    CANCELLED,
    IO,
    SIZE_MISMATCH,
    SHA_MISMATCH,
    SIGNATURE_MISMATCH,
    PACKAGE_MISMATCH,
    INVALID_APK,
}

/** Resultado de una comprobación de versión. */
sealed interface UpdateCheckOutcome {
    data class Available(val release: GithubRelease, val asset: ReleaseAsset) : UpdateCheckOutcome
    data class UpToDate(val currentVersion: String) : UpdateCheckOutcome
    data class Ignored(val versionName: String) : UpdateCheckOutcome
    data class Failed(val error: UpdateError) : UpdateCheckOutcome
}

/** Estado de la descarga del APK. */
sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val bytes: Long, val totalBytes: Long) : UpdateDownloadState {
        val percent: Int? get() = UpdateLogic.progressPercent(bytes, totalBytes)
    }
    data object Verifying : UpdateDownloadState
    data class Ready(
        val versionName: String,
        val fileName: String,
        val sizeBytes: Long,
        val sha256: String?,
        val shaVerified: Boolean,
    ) : UpdateDownloadState
    data class Failed(val error: DownloadError) : UpdateDownloadState
}

/** Resumen del último resultado guardado en preferencias. */
enum class LastOutcomeKind { AVAILABLE, UP_TO_DATE, IGNORED, FAILED }

/** Preferencias persistentes de actualizaciones. */
data class UpdatePrefs(
    val checkEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val lastCheckedAt: Long? = null,
    val lastOutcome: LastOutcomeKind? = null,
    val lastError: UpdateError? = null,
    val lastVersion: String? = null,
    val ignoredVersion: String? = null,
)

/** Datos del APK ya leído del archivo descargado. */
data class ApkFacts(
    val sizeBytes: Long,
    val sha256: String,
    val signerSha256: String?,
    val packageName: String?,
)

/** Estado completo que consumen el hub y Ajustes. */
data class UpdateUiState(
    val checkEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val lastCheckedAt: Long? = null,
    val lastOutcome: LastOutcomeKind? = null,
    val lastError: UpdateError? = null,
    val lastVersion: String? = null,
    val currentVersion: String = "",
    val available: GithubRelease? = null,
    val apkAsset: ReleaseAsset? = null,
    val ignoredVersion: String? = null,
    val checking: Boolean = false,
    val download: UpdateDownloadState = UpdateDownloadState.Idle,
    val canInstallPackages: Boolean = true,
    val needsInstallPermission: Boolean = false,
)

/**
 * Lógica pura de actualizaciones: versiones, JSON de GitHub, elección del APK,
 * estados, errores y validación del archivo. Sin Android, se prueba en JVM.
 */
object UpdateLogic {

    /** Intervalo mínimo entre comprobaciones automáticas al abrir la app. */
    const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    /** Tamaño máximo de las notas cortas que se muestran en la tarjeta. */
    const val NOTES_MAX_CHARS = 320

    /** Quita la «v» inicial, sufijos de pre-release y metadatos de compilación. */
    fun normalizeVersion(raw: String): String = raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .trim()

    /** Partes numéricas de una versión: «v1.29.0» → [1, 29, 0]. */
    fun versionParts(raw: String): List<Int> {
        val normalized = normalizeVersion(raw)
        if (normalized.isEmpty()) return listOf(0)
        return normalized.split('.').map { part ->
            part.trim().takeWhile { char -> char.isDigit() }.toIntOrNull() ?: 0
        }
    }

    /** Compara dos versiones por partes: negativo, cero o positivo. */
    fun compareVersionNames(a: String, b: String): Int {
        val partsA = versionParts(a)
        val partsB = versionParts(b)
        val size = maxOf(partsA.size, partsB.size)
        for (index in 0 until size) {
            val left = partsA.getOrElse(index) { 0 }
            val right = partsB.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    /**
     * True si la versión candidata es más nueva que la instalada.
     * Manda el nombre de versión y, si coinciden, el `versionCode` cuando se conoce.
     */
    fun isNewer(
        candidateName: String,
        candidateCode: Int?,
        installedName: String,
        installedCode: Int,
    ): Boolean {
        val byName = compareVersionNames(candidateName, installedName)
        if (byName != 0) return byName > 0
        return candidateCode != null && candidateCode > installedCode
    }

    /** True si toca comprobar al abrir: activado y sin comprobar en las últimas 24 h. */
    fun shouldCheckOnLaunch(lastCheckedAt: Long?, now: Long, enabled: Boolean): Boolean {
        if (!enabled) return false
        if (lastCheckedAt == null || lastCheckedAt <= 0L) return true
        if (now < lastCheckedAt) return true
        return now - lastCheckedAt >= CHECK_INTERVAL_MS
    }

    /** True si el usuario pidió ignorar esa versión. */
    fun isIgnored(ignoredVersion: String?, releaseVersion: String): Boolean {
        if (ignoredVersion.isNullOrBlank()) return false
        return compareVersionNames(ignoredVersion, releaseVersion) == 0
    }

    /** Lee un `digest` de GitHub («sha256:...») y devuelve el hash en minúsculas. */
    fun parseDigest(digest: String?): String? {
        val raw = digest?.trim().orEmpty()
        if (!raw.startsWith("sha256:", ignoreCase = true)) return null
        val hex = raw.substringAfter(':').trim().lowercase()
        return hex.takeIf { value -> value.length == 64 && value.all { it in "0123456789abcdef" } }
    }

    /** Convierte el JSON de `/releases/latest` en [GithubRelease]; null si no sirve. */
    fun parseGithubRelease(json: String): GithubRelease? {
        val root = try {
            Json.parseToJsonElement(json) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: return null

        val tag = root.string("tag_name")?.trim().orEmpty()
        val htmlUrl = root.string("html_url")?.trim().orEmpty()
        if (tag.isEmpty() || !htmlUrl.startsWith("https://")) return null

        val version = normalizeVersion(tag)
        if (version.isEmpty()) return null

        val notes = root.string("body").orEmpty()
        val assets = (root["assets"] as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val name = obj.string("name")?.trim().orEmpty()
            val url = obj.string("browser_download_url")?.trim().orEmpty()
            if (name.isEmpty() || !url.startsWith("https://")) return@mapNotNull null
            val size = obj.string("size")?.toLongOrNull() ?: 0L
            ReleaseAsset(
                name = name,
                downloadUrl = url,
                sizeBytes = size,
                sha256 = parseDigest(obj.string("digest")),
            )
        }
        return GithubRelease(
            tagName = tag,
            versionName = version,
            htmlUrl = htmlUrl,
            notes = notes,
            assets = assets,
        )
    }

    /** Elige el APK del Release: primero el que lleva la versión, si no el primero válido. */
    fun pickApkAsset(versionName: String, assets: List<ReleaseAsset>): ReleaseAsset? {
        val apks = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.downloadUrl.startsWith("https://")
        }
        if (apks.isEmpty()) return null
        val expected = "asvtools-${normalizeVersion(versionName)}.apk".lowercase()
        return apks.firstOrNull { asset -> asset.name.lowercase() == expected }
            ?: apks.firstOrNull { asset -> asset.name.equals("AsvTools.apk", ignoreCase = true) }
            ?: apks.first()
    }

    /** Notas cortas para la tarjeta: sin marcas de Markdown y con tope de caracteres. */
    fun shortNotes(notes: String, maxChars: Int = NOTES_MAX_CHARS): String {
        val lines = notes.lines()
            .map { line -> line.trim() }
            .map { line -> line.trimStart('#', ' ', '\t') }
            .map { line -> line.replace("**", "").replace("`", "") }
            .filter { line -> line.isNotEmpty() }
        val joined = lines.joinToString(separator = "\n")
        if (joined.length <= maxChars) return joined
        val cut = maxChars.coerceAtLeast(2) - 1
        return joined.take(cut).trimEnd() + "…"
    }

    /** Clasifica un código HTTP de la API de Releases; null si es correcto. */
    fun classifyHttpCode(code: Int, rateLimitRemaining: Int? = null): UpdateError? = when {
        code in 200..299 -> null
        code == 404 -> UpdateError.NOT_FOUND
        code == 401 -> UpdateError.FORBIDDEN
        code == 403 -> if (rateLimitRemaining == 0) UpdateError.RATE_LIMITED else UpdateError.FORBIDDEN
        code == 429 -> UpdateError.RATE_LIMITED
        code in 500..599 -> UpdateError.SERVER_ERROR
        else -> UpdateError.BAD_RESPONSE
    }

    /** Clasifica un código HTTP de la descarga del APK; null si es correcto. */
    fun classifyDownloadCode(code: Int): DownloadError? = when {
        code in 200..299 -> null
        code == 401 || code == 403 || code == 404 -> DownloadError.ACCESS
        else -> DownloadError.HTTP
    }

    /** Decide el resultado de la comprobación sin tocar red ni disco. */
    fun evaluateCheck(
        release: GithubRelease?,
        error: UpdateError?,
        installedName: String,
        installedCode: Int,
        ignoredVersion: String?,
    ): UpdateCheckOutcome {
        if (error != null || release == null) {
            return UpdateCheckOutcome.Failed(error ?: UpdateError.BAD_RESPONSE)
        }
        if (!isNewer(release.versionName, null, installedName, installedCode)) {
            return UpdateCheckOutcome.UpToDate(installedName)
        }
        val asset = pickApkAsset(release.versionName, release.assets)
            ?: return UpdateCheckOutcome.Failed(UpdateError.NO_APK)
        if (isIgnored(ignoredVersion, release.versionName)) {
            return UpdateCheckOutcome.Ignored(release.versionName)
        }
        return UpdateCheckOutcome.Available(release, asset)
    }

    /** Porcentaje entero de descarga; null si el servidor no da el tamaño. */
    fun progressPercent(doneBytes: Long, totalBytes: Long): Int? {
        if (totalBytes <= 0L) return null
        val percent = (doneBytes.coerceAtLeast(0L) * 100L) / totalBytes
        return percent.coerceIn(0L, 100L).toInt()
    }

    /** True si la descarga se bloquea por «Solo WiFi» y la red actual es de datos. */
    fun blockedByWifiOnly(wifiOnly: Boolean, meteredNetwork: Boolean): Boolean =
        wifiOnly && meteredNetwork

    fun checkSize(expectedBytes: Long?, actualBytes: Long): DownloadError? {
        if (expectedBytes == null || expectedBytes <= 0L) return null
        return if (expectedBytes == actualBytes) null else DownloadError.SIZE_MISMATCH
    }

    fun checkSha256(expectedSha256: String?, actualSha256: String): DownloadError? {
        val expected = expectedSha256?.trim()?.lowercase()
        if (expected.isNullOrEmpty()) return null
        return if (expected == actualSha256.trim().lowercase()) null else DownloadError.SHA_MISMATCH
    }

    fun checkSigner(installedSha256: String?, apkSha256: String?): DownloadError? {
        if (installedSha256.isNullOrBlank() || apkSha256.isNullOrBlank()) {
            return DownloadError.SIGNATURE_MISMATCH
        }
        return if (installedSha256.equals(apkSha256, ignoreCase = true)) {
            null
        } else {
            DownloadError.SIGNATURE_MISMATCH
        }
    }

    fun checkPackage(expectedPackage: String, apkPackage: String?): DownloadError? =
        if (apkPackage == expectedPackage) null else DownloadError.PACKAGE_MISMATCH

    /** Valida tamaño, SHA-256 (si existe), paquete y certificado del APK descargado. */
    fun validateApk(
        asset: ReleaseAsset,
        facts: ApkFacts,
        installedPackage: String,
        installedSignerSha256: String?,
    ): DownloadError? {
        checkSize(asset.sizeBytes, facts.sizeBytes)?.let { return it }
        checkSha256(asset.sha256, facts.sha256)?.let { return it }
        if (facts.packageName == null) return DownloadError.INVALID_APK
        checkPackage(installedPackage, facts.packageName)?.let { return it }
        checkSigner(installedSignerSha256, facts.signerSha256)?.let { return it }
        return null
    }

    /** Nombre de archivo seguro dentro de la carpeta de la app. */
    fun safeFileName(raw: String): String {
        val cleaned = raw.map { char ->
            if (char.isLetterOrDigit() || char == '.' || char == '-' || char == '_') char else '_'
        }.joinToString("")
        val trimmed = cleaned.trim('.', '_')
        return if (trimmed.isEmpty()) "update.apk" else trimmed
    }
}

private fun JsonObject.string(key: String): String? {
    val element = this[key] as? JsonPrimitive ?: return null
    return element.contentOrNull
}
