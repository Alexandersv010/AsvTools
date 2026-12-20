package com.alexandersv010.asvtools.feature.security.root

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Informe completo de la detección de root. */
data class RootReport(
    val assessment: RootAssessment,
    val foundPackages: List<String>,
    val foundPaths: List<String>,
    val suBinaryFound: Boolean,
    val suVersionOutput: String?,
    val suVersionTimedOut: Boolean,
    val systemTags: String?,
    val checkedPackages: Int,
    val checkedPaths: Int,
)

/**
 * Recoge las señales de root del dispositivo.
 *
 * Comprueba paquetes instalados (con el permiso de apps ya declarado), rutas
 * habituales y ejecuta `su -v` con un tope de 1,5 segundos. Si el gestor pide
 * confirmación, el proceso se mata al vencer el plazo y no se bloquea la app.
 */
@Singleton
class RootDetector @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun detect(): RootReport = withContext(Dispatchers.IO) {
        val packageManager = appContext.packageManager
        val foundPackages = RootRules.allPackages.filter { pkg -> isPackageInstalled(packageManager, pkg) }
        val foundPaths = RootRules.allPaths.filter { path -> pathExists(path) }
        val suBinaryFound = foundPaths.any { path -> path in RootRules.suPaths }

        val suResult = runSuVersion()
        val tags = Build.TAGS
        val signals = RootSignals(
            foundPackages = foundPackages,
            foundPaths = foundPaths,
            suBinaryFound = suBinaryFound,
            suVersionOutput = suResult.output,
            systemTestKeys = RootRules.isTestKeys(tags),
        )
        RootReport(
            assessment = RootRules.assess(signals),
            foundPackages = foundPackages,
            foundPaths = foundPaths,
            suBinaryFound = suBinaryFound,
            suVersionOutput = suResult.output,
            suVersionTimedOut = suResult.timedOut,
            systemTags = tags,
            checkedPackages = RootRules.allPackages.size,
            checkedPaths = RootRules.allPaths.size,
        )
    }

    private fun isPackageInstalled(packageManager: PackageManager, packageName: String): Boolean =
        runCatching {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)

    private fun pathExists(path: String): Boolean = runCatching { File(path).exists() }
        .getOrDefault(false)

    private data class SuResult(val output: String?, val timedOut: Boolean)

    private fun runSuVersion(): SuResult {
        val process = try {
            ProcessBuilder("su", "-v")
                .redirectErrorStream(true)
                .start()
        } catch (_: Exception) {
            return SuResult(output = null, timedOut = false)
        }

        val output = StringBuilder()
        val reader = Thread {
            runCatching {
                process.inputStream.bufferedReader().use { bufferedReader ->
                    val buffer = CharArray(256)
                    var total = 0
                    while (total < MAX_OUTPUT_CHARS) {
                        val read = bufferedReader.read(buffer, 0, buffer.size)
                        if (read <= 0) break
                        output.append(buffer, 0, read)
                        total += read
                    }
                }
            }
        }
        reader.isDaemon = true
        reader.start()

        val finished = runCatching {
            process.waitFor(SU_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }.getOrDefault(false)

        if (!finished) {
            runCatching { process.destroyForcibly() }
            runCatching { reader.join(150) }
            return SuResult(output = null, timedOut = true)
        }
        runCatching { reader.join(150) }
        runCatching { process.destroy() }

        val text = output.toString()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .trim()
            .take(MAX_OUTPUT_CHARS)
        return SuResult(output = text.takeIf { it.isNotBlank() }, timedOut = false)
    }

    private companion object {
        const val SU_TIMEOUT_MS = 1_500L
        const val MAX_OUTPUT_CHARS = 200
    }
}
