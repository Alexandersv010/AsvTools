package com.alexandersv010.asvtools.feature.updates

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskTool
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Comprueba, descarga y verifica las actualizaciones de AsvTools.
 *
 * La comprobación automática se hace como mucho una vez al día y nunca bloquea
 * el arranque. La descarga va a `files/updates`, se puede cancelar y se valida
 * antes de ofrecer el instalador de Android.
 */
@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val releaseClient: GithubReleaseClient,
    private val preferences: UpdatePreferences,
    private val verifier: ApkFileVerifier,
    private val taskManager: TaskManager,
) {

    private data class Runtime(
        val checking: Boolean = false,
        val release: GithubRelease? = null,
        val asset: ReleaseAsset? = null,
        val download: UpdateDownloadState = UpdateDownloadState.Idle,
        val canInstall: Boolean = true,
        val permissionRequested: Boolean = false,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val runtime = MutableStateFlow(Runtime(canInstall = canInstallPackages()))
    private val checkMutex = Mutex()
    private var downloadJob: Job? = null

    val uiState: StateFlow<UpdateUiState> = combine(preferences.state, runtime) { prefs, current ->
        val ignored = prefs.ignoredVersion
        val release = current.release?.takeIf { item -> !UpdateLogic.isIgnored(ignored, item.versionName) }
        val asset = if (release == null) null else current.asset
        val download = when (val state = current.download) {
            is UpdateDownloadState.Ready -> {
                if (UpdateLogic.isIgnored(ignored, state.versionName)) {
                    UpdateDownloadState.Idle
                } else {
                    state
                }
            }
            else -> state
        }
        UpdateUiState(
            checkEnabled = prefs.checkEnabled,
            wifiOnly = prefs.wifiOnly,
            lastCheckedAt = prefs.lastCheckedAt,
            lastOutcome = prefs.lastOutcome,
            lastError = prefs.lastError,
            lastVersion = prefs.lastVersion,
            currentVersion = BuildConfig.VERSION_NAME,
            available = release,
            apkAsset = asset,
            ignoredVersion = ignored,
            checking = current.checking,
            download = download,
            canInstallPackages = current.canInstall,
            needsInstallPermission = current.permissionRequested && !current.canInstall,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = UpdateUiState(currentVersion = BuildConfig.VERSION_NAME),
    )

    /** Comprueba al abrir la app si está activado y no se comprobó hoy. */
    fun checkOnLaunch() {
        scope.launch {
            val prefs = preferences.current()
            val now = System.currentTimeMillis()
            if (!UpdateLogic.shouldCheckOnLaunch(prefs.lastCheckedAt, now, prefs.checkEnabled)) {
                return@launch
            }
            runCheck()
        }
    }

    /** Botón «Buscar actualización ahora»: ignora el intervalo diario. */
    fun checkNow() {
        scope.launch { runCheck() }
    }

    fun setCheckEnabled(enabled: Boolean) {
        scope.launch { preferences.setCheckEnabled(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        scope.launch { preferences.setWifiOnly(enabled) }
    }

    /** Descarga el APK de la Release disponible; no repite una descarga completa igual. */
    fun download() {
        val release = runtime.value.release ?: return
        val asset = runtime.value.asset ?: return
        val current = runtime.value.download
        if (current is UpdateDownloadState.Downloading || current is UpdateDownloadState.Verifying) return
        if (current is UpdateDownloadState.Ready && current.versionName == release.versionName) return
        if (taskManager.isActive(UPDATE_TASK_ID)) return

        val downloading = context.getString(R.string.task_phase_downloading)
        val verifying = context.getString(R.string.task_phase_verifying)
        val registered = taskManager.registerExternal(
            id = UPDATE_TASK_ID,
            toolId = TaskTool.UPDATE.key,
            title = context.getString(R.string.task_tool_update),
            phase = downloading,
            indeterminate = false,
            onCancel = { downloadJob?.cancel() },
        )
        if (!registered) return

        downloadJob?.cancel()
        downloadJob = scope.launch {
            var finished = false
            try {
                val prefs = preferences.current()
                if (UpdateLogic.blockedByWifiOnly(prefs.wifiOnly, isNetworkMetered())) {
                    runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.WIFI_ONLY)) }
                    taskManager.finishExternal(UPDATE_TASK_ID, success = false)
                    finished = true
                    return@launch
                }

                val directory = updatesDirectory()
                val target = File(directory, UpdateLogic.safeFileName(asset.name))
                val part = File(directory, UpdateLogic.safeFileName(asset.name) + ".part")
                runtime.update {
                    it.copy(download = UpdateDownloadState.Downloading(0L, asset.sizeBytes))
                }

                downloadToFile(asset, part) { done, total ->
                    runtime.update { state ->
                        state.copy(
                            download = UpdateDownloadState.Downloading(
                                bytes = done,
                                totalBytes = if (total > 0L) total else asset.sizeBytes,
                            ),
                        )
                    }
                    val fraction = if (total > 0L) done.toFloat() / total.toFloat() else null
                    taskManager.update(UPDATE_TASK_ID, fraction, downloading)
                }
                currentCoroutineContext().ensureActive()
                runtime.update { it.copy(download = UpdateDownloadState.Verifying) }
                taskManager.update(UPDATE_TASK_ID, null, verifying)
                val error = withContext(Dispatchers.IO) { verifier.verify(asset, part) }
                if (error != null) {
                    part.delete()
                    runtime.update { it.copy(download = UpdateDownloadState.Failed(error)) }
                    taskManager.finishExternal(UPDATE_TASK_ID, success = false)
                    finished = true
                    return@launch
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.delete()
                    runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.IO)) }
                    taskManager.finishExternal(UPDATE_TASK_ID, success = false)
                    finished = true
                    return@launch
                }
                runtime.update {
                    it.copy(
                        download = UpdateDownloadState.Ready(
                            versionName = release.versionName,
                            fileName = target.name,
                            sizeBytes = target.length(),
                            sha256 = asset.sha256,
                            shaVerified = asset.sha256 != null,
                        ),
                    )
                }
                taskManager.update(UPDATE_TASK_ID, 1f, verifying)
                taskManager.finishExternal(UPDATE_TASK_ID, success = true)
                finished = true
            } catch (cancelled: CancellationException) {
                partDeleteSilently(asset)
                runtime.update { it.copy(download = UpdateDownloadState.Idle) }
                throw cancelled
            } catch (_: DownloadHttpException) {
                partDeleteSilently(asset)
                runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.HTTP)) }
                if (!finished) taskManager.finishExternal(UPDATE_TASK_ID, success = false)
            } catch (_: IOException) {
                partDeleteSilently(asset)
                runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.NETWORK)) }
                if (!finished) taskManager.finishExternal(UPDATE_TASK_ID, success = false)
            }
        }
    }

    private fun partDeleteSilently(asset: ReleaseAsset) {
        runCatching {
            File(updatesDirectory(), UpdateLogic.safeFileName(asset.name) + ".part").delete()
        }
    }

    /** Cancela la descarga en curso y borra el archivo parcial. */
    fun cancelDownload() {
        taskManager.cancel(UPDATE_TASK_ID)
        downloadJob?.cancel()
        downloadJob = null
        runtime.update { state ->
            if (state.download is UpdateDownloadState.Downloading ||
                state.download is UpdateDownloadState.Verifying
            ) {
                state.copy(download = UpdateDownloadState.Idle)
            } else {
                state
            }
        }
    }

    /** Abre el instalador de Android o pide antes el permiso de instalar apps. */
    fun install() {
        val ready = runtime.value.download as? UpdateDownloadState.Ready ?: return
        if (!canInstallPackages()) {
            runtime.update { it.copy(canInstall = false, permissionRequested = true) }
            openInstallSettings()
            return
        }
        val file = File(updatesDirectory(), ready.fileName)
        if (!file.exists()) {
            runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.IO)) }
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            runtime.update { it.copy(download = UpdateDownloadState.Failed(DownloadError.IO)) }
        }
    }

    /** Abre el ajuste de Android «Instalar apps desconocidas» para AsvTools. */
    fun openInstallSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
    }

    /** Relee si Android ya permite instalar apps desconocidas para AsvTools. */
    fun refreshInstallPermission() {
        val can = canInstallPackages()
        runtime.update { state ->
            state.copy(
                canInstall = can,
                permissionRequested = if (can) false else state.permissionRequested,
            )
        }
    }

    /** Oculta el aviso de la versión disponible hasta que el usuario lo reactive. */
    fun ignoreAvailable() {
        val version = runtime.value.release?.versionName
            ?: (runtime.value.download as? UpdateDownloadState.Ready)?.versionName
            ?: return
        taskManager.cancel(UPDATE_TASK_ID)
        downloadJob?.cancel()
        downloadJob = null
        runtime.update { it.copy(download = UpdateDownloadState.Idle) }
        scope.launch { preferences.setIgnoredVersion(version) }
    }

    /** Vuelve a mostrar la versión ignorada. */
    fun clearIgnored() {
        scope.launch {
            preferences.setIgnoredVersion(null)
            runtime.value.release?.let { release ->
                runtime.value.asset?.let { asset -> prepareExistingDownload(release, asset) }
            }
        }
    }

    private suspend fun runCheck() {
        checkMutex.withLock {
            if (runtime.value.checking) return
            runtime.update { it.copy(checking = true) }
            try {
                val fetch = releaseClient.fetchLatest()
                val prefs = preferences.current()
                val outcome = UpdateLogic.evaluateCheck(
                    release = fetch.release,
                    error = fetch.error,
                    installedName = BuildConfig.VERSION_NAME,
                    installedCode = BuildConfig.VERSION_CODE,
                    ignoredVersion = prefs.ignoredVersion,
                )
                preferences.saveCheckResult(System.currentTimeMillis(), outcome)
                when (outcome) {
                    is UpdateCheckOutcome.Available -> {
                        val changed = runtime.value.release?.versionName != outcome.release.versionName
                        runtime.update { state ->
                            state.copy(
                                release = outcome.release,
                                asset = outcome.asset,
                                download = if (changed) UpdateDownloadState.Idle else state.download,
                            )
                        }
                        prepareExistingDownload(outcome.release, outcome.asset)
                    }
                    is UpdateCheckOutcome.UpToDate -> {
                        runtime.update { state ->
                            val ready = state.download as? UpdateDownloadState.Ready
                            val stale = ready != null &&
                                UpdateLogic.compareVersionNames(ready.versionName, outcome.currentVersion) <= 0
                            if (stale) File(updatesDirectory(), ready!!.fileName).delete()
                            state.copy(
                                release = null,
                                asset = null,
                                download = if (stale) UpdateDownloadState.Idle else state.download,
                            )
                        }
                    }
                    is UpdateCheckOutcome.Ignored -> {
                        val release = fetch.release
                        runtime.update { state ->
                            state.copy(
                                release = release,
                                asset = release?.let { item ->
                                    UpdateLogic.pickApkAsset(item.versionName, item.assets)
                                },
                            )
                        }
                    }
                    is UpdateCheckOutcome.Failed -> Unit
                }
            } finally {
                runtime.update { it.copy(checking = false) }
            }
        }
    }

    /** Si ya hay un APK de esa versión en disco, lo valida para no volver a descargarlo. */
    private fun prepareExistingDownload(release: GithubRelease, asset: ReleaseAsset) {
        scope.launch {
            val current = runtime.value.download
            if (current is UpdateDownloadState.Ready && current.versionName == release.versionName) return@launch
            val file = File(updatesDirectory(), UpdateLogic.safeFileName(asset.name))
            if (!file.exists()) return@launch
            runtime.update { it.copy(download = UpdateDownloadState.Verifying) }
            val error = withContext(Dispatchers.IO) { verifier.verify(asset, file) }
            if (error == null) {
                runtime.update {
                    it.copy(
                        download = UpdateDownloadState.Ready(
                            versionName = release.versionName,
                            fileName = file.name,
                            sizeBytes = file.length(),
                            sha256 = asset.sha256,
                            shaVerified = asset.sha256 != null,
                        ),
                    )
                }
            } else {
                file.delete()
                runtime.update { it.copy(download = UpdateDownloadState.Idle) }
            }
        }
    }

    private suspend fun downloadToFile(
        asset: ReleaseAsset,
        destination: File,
        onProgress: (Long, Long) -> Unit,
    ) = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "AsvTools/${BuildConfig.VERSION_NAME}")
            }
            val code = connection.responseCode
            UpdateLogic.classifyDownloadCode(code)?.let { error ->
                throw DownloadHttpException(error)
            }
            val total = connection.contentLengthLong.takeIf { length -> length > 0L } ?: asset.sizeBytes
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var done = 0L
                    onProgress(0L, total)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        onProgress(done, total)
                    }
                    output.flush()
                }
            }
        } finally {
            connection?.disconnect()
        }
    }

    private fun updatesDirectory(): File =
        File(context.filesDir, "updates").apply { mkdirs() }

    private fun canInstallPackages(): Boolean = runCatching {
        context.packageManager.canRequestPackageInstalls()
    }.getOrDefault(false)

    private fun isNetworkMetered(): Boolean = runCatching {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = manager?.activeNetwork ?: return false
        manager.isActiveNetworkMetered || manager.getNetworkCapabilities(network) == null
    }.getOrDefault(false)

    private class DownloadHttpException(val error: DownloadError) : IOException()

    private companion object {
        const val UPDATE_TASK_ID = "update"
    }
}
