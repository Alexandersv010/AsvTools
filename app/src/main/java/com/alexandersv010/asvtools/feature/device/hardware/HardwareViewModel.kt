package com.alexandersv010.asvtools.feature.device.hardware

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.device.formatAndroidVersion
import com.alexandersv010.asvtools.feature.device.formatDensity
import com.alexandersv010.asvtools.feature.device.formatFrequencyMhz
import com.alexandersv010.asvtools.feature.device.formatResolution
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Un núcleo con su frecuencia máxima si el sistema la deja leer. */
data class CoreFrequency(val index: Int, val maxKhz: Int?)

/** Datos de almacenamiento y hardware, ya formateados. */
data class HardwareUiState(
    val loading: Boolean = true,
    val storageTotal: Long = 0L,
    val storageFree: Long = 0L,
    val storageUsed: Long = 0L,
    val storageUsedPercent: Int = 0,
    val ramTotal: Long = 0L,
    val ramAvailable: Long = 0L,
    val lowMemory: Boolean = false,
    val cores: Int = 0,
    val frequencies: List<CoreFrequency> = emptyList(),
    val abi: String = "No disponible",
    val model: String = "",
    val brand: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val securityPatch: String = "No disponible",
    val kernel: String = "No disponible",
    val density: String = "",
    val resolution: String = "",
    val fingerprint: String = "",
    val frequencyNote: String? = null,
)

/**
 * Almacenamiento, memoria y datos del sistema.
 *
 * Solo se lee lo que Android deja sin permisos especiales. Las frecuencias por
 * núcleo salen de `/sys` y algunos fabricantes las ocultan: en ese caso la
 * pantalla dice «No disponible» y no rellena el hueco.
 */
@HiltViewModel
class HardwareViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(HardwareUiState())
    val uiState: StateFlow<HardwareUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val state = withContext(Dispatchers.IO) { read() }
            mutableUiState.value = state
        }
    }

    private fun read(): HardwareUiState {
        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val total = stat?.let { value -> value.blockCountLong * value.blockSizeLong } ?: 0L
        val free = stat?.let { value -> value.availableBlocksLong * value.blockSizeLong } ?: 0L
        val used = (total - free).coerceAtLeast(0L)

        val activityManager = context.getSystemService(ActivityManager::class.java)
        val memory = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(memory) }

        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val frequencies = (0 until cores).map { index ->
            CoreFrequency(index, readMaxFrequencyKhz(index))
        }

        val metrics = context.resources.displayMetrics
        val systemMetrics = android.content.res.Resources.getSystem().displayMetrics
        val width = systemMetrics.widthPixels.takeIf { it > 0 } ?: metrics.widthPixels
        val height = systemMetrics.heightPixels.takeIf { it > 0 } ?: metrics.heightPixels

        return HardwareUiState(
            loading = false,
            storageTotal = total,
            storageFree = free,
            storageUsed = used,
            storageUsedPercent = if (total > 0) ((used * 100) / total).toInt() else 0,
            ramTotal = memory.totalMem,
            ramAvailable = memory.availMem,
            lowMemory = memory.lowMemory,
            cores = cores,
            frequencies = frequencies,
            abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "No disponible",
            model = Build.MODEL.ifBlank { "No disponible" },
            brand = Build.BRAND.ifBlank { "No disponible" },
            manufacturer = Build.MANUFACTURER.ifBlank { "No disponible" },
            androidVersion = formatAndroidVersion(Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
            securityPatch = Build.VERSION.SECURITY_PATCH.ifBlank { "No disponible" },
            kernel = System.getProperty("os.version")?.let { version -> "Linux $version" }
                ?: "No disponible",
            density = formatDensity(metrics.densityDpi),
            resolution = formatResolution(width, height),
            fingerprint = Build.FINGERPRINT.ifBlank { "No disponible" },
            frequencyNote = if (frequencies.all { core -> core.maxKhz == null }) {
                "El fabricante no publica las frecuencias por núcleo en este móvil."
            } else {
                null
            },
        )
    }

    private fun readMaxFrequencyKhz(core: Int): Int? = runCatching {
        val path = "/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_max_freq"
        val text = File(path).readText().trim()
        text.toIntOrNull()?.takeIf { value -> value > 0 }
    }.getOrNull()

    /** Texto de la frecuencia de un núcleo. */
    fun frequencyLabel(core: CoreFrequency): String =
        core.maxKhz?.let { value -> formatFrequencyMhz(value) } ?: "No disponible"
}
