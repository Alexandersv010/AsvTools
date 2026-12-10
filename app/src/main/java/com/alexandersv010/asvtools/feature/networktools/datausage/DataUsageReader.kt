package com.alexandersv010.asvtools.feature.networktools.datausage

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lee el consumo de datos por app con [NetworkStatsManager].
 *
 * Necesita el permiso especial PACKAGE_USAGE_STATS, que el dueño concede en
 * Ajustes. Si falta, [read] devuelve una lista vacía y la pantalla muestra la
 * explicación. Los paquetes sin icono de lanzador se descartan para no llenar
 * la lista con servicios del sistema.
 */
@Singleton
class DataUsageReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Comprueba con AppOpsManager si el dueño concedió el acceso de uso. */
    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Consumo por app del intervalo; solo apps visibles para el dueño. */
    fun read(range: UsageRange): List<AppUsage> {
        if (!range.isValid) return emptyList()

        val statsManager = context.getSystemService(NetworkStatsManager::class.java)
            ?: return emptyList()

        val mobileByUid = HashMap<Int, Long>()
        val wifiByUid = HashMap<Int, Long>()

        collect(
            type = ConnectivityManager.TYPE_MOBILE,
            range = range,
            statsManager = statsManager,
            target = mobileByUid,
        )
        collect(
            type = ConnectivityManager.TYPE_WIFI,
            range = range,
            statsManager = statsManager,
            target = wifiByUid,
        )

        val packageManager = context.packageManager
        val uids = (mobileByUid.keys + wifiByUid.keys).filter { uid -> uid > 0 }

        val apps = uids.mapNotNull { uid ->
            val packageName = visiblePackage(packageManager, uid) ?: return@mapNotNull null
            val label = runCatching {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageName, 0),
                ).toString()
            }.getOrNull() ?: packageName

            AppUsage(
                packageName = packageName,
                label = label,
                mobileBytes = mobileByUid[uid] ?: 0L,
                wifiBytes = wifiByUid[uid] ?: 0L,
            )
        }

        return DataUsageMath.sortByUsage(apps)
    }

    private fun collect(
        type: Int,
        range: UsageRange,
        statsManager: NetworkStatsManager,
        target: MutableMap<Int, Long>,
    ) {
        val stats = runCatching {
            statsManager.querySummary(type, null, range.startMillis, range.endMillis)
        }.getOrNull() ?: return

        stats.use { networkStats ->
            val bucket = NetworkStats.Bucket()
            while (networkStats.hasNextBucket()) {
                if (!networkStats.getNextBucket(bucket)) break
                val used = bucket.rxBytes + bucket.txBytes
                if (used > 0L) {
                    target[bucket.uid] = (target[bucket.uid] ?: 0L) + used
                }
            }
        }
    }

    /** Primer paquete del UID que el dueño puede abrir; null si no hay. */
    private fun visiblePackage(packageManager: PackageManager, uid: Int): String? {
        val packages = runCatching { packageManager.getPackagesForUid(uid) }.getOrNull()
            ?: return null

        return packages.firstOrNull { packageName ->
            packageName == context.packageName ||
                runCatching { packageManager.getLaunchIntentForPackage(packageName) }.getOrNull() != null
        }
    }
}
