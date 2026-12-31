package com.alexandersv010.asvtools.feature.device.packages

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.feature.device.formatApkSize
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Pestaña visible. */
enum class PackagesTab { APPS, PERMISSIONS }

/** Avisos de la pantalla de apps. */
enum class PackagesNotice {
    EXPORTED,
    EXPORT_FAILED,
    NO_APK,
    SHARE_FAILED,
    LOAD_FAILED,
}

/** Una app con la ruta de su APK base. */
data class AppRow(
    val app: InstalledApp,
    val sourceDir: String,
    val fileName: String,
) {
    val sizeLabel: String get() = formatApkSize(app.apkBytes)
}

/** Estado de apps instaladas y permisos. */
data class PackagesUiState(
    val loading: Boolean = true,
    val tab: PackagesTab = PackagesTab.APPS,
    val apps: List<AppRow> = emptyList(),
    val query: String = "",
    val groups: List<PermissionGroup> = emptyList(),
    val permissionQuery: String = "",
    val pendingExport: AppRow? = null,
    val working: Boolean = false,
    val notice: PackagesNotice? = null,
)

/**
 * Apps instaladas y revisión de permisos peligrosos.
 *
 * Necesita `QUERY_ALL_PACKAGES` en Android 11+ para ver todas las apps; la
 * pantalla explica por qué. Los permisos se comprueban con
 * `checkPermission`, así solo salen los concedidos de verdad. Exportar usa el
 * selector del sistema: sin root y sin permiso de almacenamiento.
 */
@HiltViewModel
class PackagesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val exportStore: ApkExportStore,
    private val taskManager: TaskManager,
) : ViewModel() {

    private val mutableUiState: MutableStateFlow<PackagesUiState> get() = sharedState
    val uiState: StateFlow<PackagesUiState> = sharedState.asStateFlow()

    private var allApps: List<AppRow> = emptyList()
    private var allGroups: List<PermissionGroup> = emptyList()

    init {
        load()
    }

    fun load() {
        mutableUiState.update { state -> state.copy(loading = true, notice = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { readPackages() }
            if (result == null) {
                mutableUiState.update { state ->
                    state.copy(loading = false, notice = PackagesNotice.LOAD_FAILED)
                }
                return@launch
            }
            allApps = result.first
            allGroups = result.second
            mutableUiState.update { state ->
                state.copy(
                    loading = false,
                    apps = filterInstalledApps(result.first.map { row -> row.app }, state.query)
                        .mapNotNull { app -> result.first.firstOrNull { row -> row.app.packageName == app.packageName } },
                    groups = filterPermissionGroups(result.second, state.permissionQuery),
                )
            }
        }
    }

    private fun readPackages(): Pair<List<AppRow>, List<PermissionGroup>>? = runCatching {
        val manager = context.packageManager
        val dangerousCache = mutableMapOf<String, Boolean>()
        fun isDangerous(permission: String): Boolean = dangerousCache.getOrPut(permission) {
            runCatching {
                manager.getPermissionInfo(permission, 0).protection ==
                    android.content.pm.PermissionInfo.PROTECTION_DANGEROUS
            }.getOrDefault(false)
        }

        val packages = manager.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        val rows = mutableListOf<AppRow>()
        val usage = mutableMapOf<String, MutableList<String>>()

        packages.forEach { info ->
            val appInfo = info.applicationInfo ?: return@forEach
            val packageName = info.packageName ?: return@forEach
            val label = runCatching {
                manager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packageName)
            val sourceDir = appInfo.sourceDir ?: ""
            val apkBytes = buildList {
                if (sourceDir.isNotBlank()) add(File(sourceDir).length())
                appInfo.splitSourceDirs?.forEach { path -> add(File(path).length()) }
            }.sum()

            val grantedDangerous = (info.requestedPermissions ?: emptyArray())
                .filter { permission -> isDangerous(permission) }
                .filter { permission ->
                    runCatching {
                        manager.checkPermission(permission, packageName) == PackageManager.PERMISSION_GRANTED
                    }.getOrDefault(false)
                }
                .distinct()
                .sorted()

            grantedDangerous.forEach { permission ->
                usage.getOrPut(permission) { mutableListOf() }.add(label)
            }

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val version = info.versionName ?: ""
            rows.add(
                AppRow(
                    app = InstalledApp(
                        packageName = packageName,
                        label = label,
                        versionName = version,
                        apkBytes = apkBytes,
                        isSystem = isSystem,
                        permissions = grantedDangerous,
                    ),
                    sourceDir = sourceDir,
                    fileName = apkExportFileName(packageName, version),
                ),
            )
        }

        val groups = groupPermissions(
            usage.map { (permission, labels) -> PermissionUsage(permission, labels) },
        )
        rows.sortedWith(compareBy({ it.app.label.lowercase() }, { it.app.packageName })) to groups
    }.getOrNull()

    fun setTab(tab: PackagesTab) {
        mutableUiState.update { state -> state.copy(tab = tab) }
    }

    fun setQuery(value: String) {
        mutableUiState.update { state ->
            state.copy(
                query = value,
                apps = filterInstalledApps(allApps.map { row -> row.app }, value).mapNotNull { app ->
                    allApps.firstOrNull { row -> row.app.packageName == app.packageName }
                },
            )
        }
    }

    fun setPermissionQuery(value: String) {
        mutableUiState.update { state ->
            state.copy(
                permissionQuery = value,
                groups = filterPermissionGroups(allGroups, value),
            )
        }
    }

    fun startExport(row: AppRow) {
        if (!File(row.sourceDir).isFile) {
            mutableUiState.update { state -> state.copy(notice = PackagesNotice.NO_APK) }
            return
        }
        mutableUiState.update { state -> state.copy(pendingExport = row) }
    }

    fun cancelExport() {
        mutableUiState.update { state -> state.copy(pendingExport = null) }
    }

    /** Copia el APK al destino elegido con el selector del sistema. */
    fun exportTo(destination: Uri) {
        val row = mutableUiState.value.pendingExport ?: return
        if (taskManager.isActive(EXPORT_TASK_ID)) return
        val copying = context.getString(R.string.task_phase_copying)
        mutableUiState.update { state ->
            state.copy(pendingExport = null, working = true, notice = null)
        }
        taskManager.launch(
            id = EXPORT_TASK_ID,
            toolId = TaskTool.EXPORT_APK.key,
            title = context.getString(R.string.task_tool_export_apk),
            phase = copying,
        ) {
            try {
                val source = File(row.sourceDir)
                val total = source.length().coerceAtLeast(1L)
                var copied = 0L
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destination)?.use { output ->
                        source.inputStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                copied += read
                                update((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f), copying)
                            }
                            output.flush()
                        }
                    } ?: throw IllegalStateException("no output")
                }
                mutableUiState.update { state ->
                    state.copy(working = false, notice = PackagesNotice.EXPORTED)
                }
                update(1f, copying)
            } catch (cancelled: CancellationException) {
                mutableUiState.update { state -> state.copy(working = false) }
                throw cancelled
            } catch (error: Exception) {
                mutableUiState.update { state ->
                    state.copy(working = false, notice = PackagesNotice.EXPORT_FAILED)
                }
                throw error
            }
        }
    }

    /** Prepara una copia en caché y entrega su URI de FileProvider para compartir. */
    fun shareApk(row: AppRow, onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val file = exportStore.cacheApk(row.sourceDir, row.fileName)
            val uri = file?.let { cached -> exportStore.shareUri(cached) }
            if (uri == null) {
                mutableUiState.update { state -> state.copy(notice = PackagesNotice.SHARE_FAILED) }
            } else {
                onReady(uri)
            }
        }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    private companion object {
        const val EXPORT_TASK_ID = "export_apk"
        val sharedState = MutableStateFlow(PackagesUiState())
    }
}
