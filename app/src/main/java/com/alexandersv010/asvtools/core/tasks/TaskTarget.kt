package com.alexandersv010.asvtools.core.tasks

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.BufferbloatRoute
import com.alexandersv010.asvtools.core.navigation.DiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.DuplicateFinderRoute
import com.alexandersv010.asvtools.core.navigation.HubRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToPdfRoute
import com.alexandersv010.asvtools.core.navigation.NetworkScanRoute
import com.alexandersv010.asvtools.core.navigation.PackagesRoute
import com.alexandersv010.asvtools.core.navigation.PortScanRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestRoute
import com.alexandersv010.asvtools.core.navigation.StabilityRoute
import com.alexandersv010.asvtools.core.navigation.StlConvertRoute
import com.alexandersv010.asvtools.core.navigation.StlCutRoute
import com.alexandersv010.asvtools.core.navigation.StlRepairRoute
import com.alexandersv010.asvtools.core.navigation.StlTransformRoute
import com.alexandersv010.asvtools.core.navigation.StorageAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.TracerouteRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Herramientas que pueden tener una tarea en curso.
 *
 * [key] viaja en `asvtools://tool/<key>` para que la notificación abra la
 * herramienta exacta. Las claves son estables y no dependen del idioma.
 */
enum class TaskTool(
    val key: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val route: Any,
) {
    NETWORK_SCAN(
        key = "NETWORK_SCAN",
        titleRes = R.string.task_tool_network_scan,
        icon = Icons.Outlined.WifiFind,
        route = NetworkScanRoute,
    ),
    DISCOVERY(
        key = "DISCOVERY",
        titleRes = R.string.task_tool_discovery,
        icon = Icons.Outlined.Sensors,
        route = DiscoveryRoute,
    ),
    PORT_SCAN(
        key = "PORT_SCAN",
        titleRes = R.string.task_tool_port_scan,
        icon = Icons.Outlined.Dns,
        route = PortScanRoute(),
    ),
    SPEED_TEST(
        key = "SPEED_TEST",
        titleRes = R.string.task_tool_speed_test,
        icon = Icons.Outlined.Speed,
        route = SpeedTestRoute,
    ),
    BUFFERBLOAT(
        key = "BUFFERBLOAT",
        titleRes = R.string.task_tool_bufferbloat,
        icon = Icons.AutoMirrored.Outlined.ShowChart,
        route = BufferbloatRoute,
    ),
    TRACEROUTE(
        key = "TRACEROUTE",
        titleRes = R.string.task_tool_traceroute,
        icon = Icons.Outlined.Route,
        route = TracerouteRoute,
    ),
    STABILITY(
        key = "STABILITY",
        titleRes = R.string.task_tool_stability,
        icon = Icons.Outlined.NetworkCheck,
        route = StabilityRoute,
    ),
    DUPLICATES(
        key = "DUPLICATES",
        titleRes = R.string.task_tool_duplicates,
        icon = Icons.Outlined.ContentCopy,
        route = DuplicateFinderRoute,
    ),
    STORAGE(
        key = "STORAGE",
        titleRes = R.string.task_tool_storage,
        icon = Icons.Outlined.DataUsage,
        route = StorageAnalyzerRoute,
    ),
    EXPORT_APK(
        key = "EXPORT_APK",
        titleRes = R.string.task_tool_export_apk,
        icon = Icons.Outlined.Share,
        route = PackagesRoute,
    ),
    IMAGES_TO_PDF(
        key = "IMAGES_TO_PDF",
        titleRes = R.string.task_tool_images_to_pdf,
        icon = Icons.Outlined.PictureAsPdf,
        route = ImagesToPdfRoute,
    ),
    STL_REPAIR(
        key = "STL_REPAIR",
        titleRes = R.string.task_tool_stl_repair,
        icon = Icons.Outlined.ViewInAr,
        route = StlRepairRoute,
    ),
    STL_TRANSFORM(
        key = "STL_TRANSFORM",
        titleRes = R.string.task_tool_stl_transform,
        icon = Icons.Outlined.ViewInAr,
        route = StlTransformRoute,
    ),
    STL_CUT(
        key = "STL_CUT",
        titleRes = R.string.task_tool_stl_cut,
        icon = Icons.Outlined.ViewInAr,
        route = StlCutRoute,
    ),
    STL_CONVERT(
        key = "STL_CONVERT",
        titleRes = R.string.task_tool_stl_convert,
        icon = Icons.Outlined.ViewInAr,
        route = StlConvertRoute,
    ),
    UPDATE(
        key = "UPDATE",
        titleRes = R.string.task_tool_update,
        icon = Icons.Outlined.Download,
        route = HubRoute,
    ),
    ;

    companion object {
        fun fromKey(raw: String?): TaskTool? {
            if (raw.isNullOrBlank()) return null
            val clean = raw.trim()
                .removePrefix("asvtools://tool/")
                .substringBefore('?')
                .trim('/')
                .uppercase()
            return entries.firstOrNull { tool -> tool.key == clean }
        }
    }
}

/**
 * Publica la herramienta pedida desde una tarjeta o notificación de tarea.
 *
 * Usa el mismo esquema público `asvtools://tool/<toolId>` que el widget; las
 * claves de [TaskTool] se resuelven antes que las secciones del hub.
 */
object TaskToolLaunch {

    const val EXTRA_TOOL_KEY = "com.alexandersv010.asvtools.extra.TASK_TOOL_KEY"
    private const val PREFIX = "asvtools://tool/"

    private val _pending = MutableStateFlow<TaskTool?>(null)
    val pending: StateFlow<TaskTool?> = _pending.asStateFlow()

    /** Devuelve true si el intent traía una herramienta de tarea válida. */
    fun publishFromIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        val extra = intent.getStringExtra(EXTRA_TOOL_KEY)
        val data = intent.dataString?.takeIf { value -> value.startsWith(PREFIX) }
        val tool = TaskTool.fromKey(extra ?: data) ?: return false
        _pending.value = tool
        return true
    }

    fun consume() {
        _pending.value = null
    }

    /** Intent que abre la app en la herramienta de la tarea. */
    fun intentFor(context: Context, toolKey: String): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse(PREFIX + toolKey))
            .putExtra(EXTRA_TOOL_KEY, toolKey)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
}
