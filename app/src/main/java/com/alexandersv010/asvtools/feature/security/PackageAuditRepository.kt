package com.alexandersv010.asvtools.feature.security

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import com.alexandersv010.asvtools.data.local.SecurityQueryDao
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import com.alexandersv010.asvtools.feature.device.packages.permissionLabel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Lectura de las apps instaladas para «Seguridad práctica».
 *
 * Todo se mira en el propio móvil con `PackageManager`: no se sube nada y no
 * hace falta red. La lista se guarda en memoria mientras la app vive y se
 * renueva a petición. El resumen de cada consulta va a Room, sin la lista.
 */
@Singleton
class PackageAuditRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val securityDao: SecurityQueryDao,
) {

    private var cached: List<InstalledAppInfo>? = null

    /** Apps instaladas, de más riesgo a menos. */
    suspend fun apps(force: Boolean = false): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val current = cached
            if (current != null && !force) return@withContext current
            val loaded = readApps().sortedWith(
                compareByDescending<InstalledAppInfo> { app -> app.risk.score }
                    .thenBy { app -> app.label.lowercase() },
            )
            cached = loaded
            loaded
        }

    /** Una app por su paquete, o null si ya no está instalada. */
    suspend fun app(packageName: String, force: Boolean = false): InstalledAppInfo? =
        apps(force).firstOrNull { app -> app.packageName == packageName }

    /** Guarda el resumen de una consulta; nunca la lista de apps. */
    suspend fun recordQuery(
        tipo: String,
        objetivo: String,
        resumen: String,
        puntuacion: Int = 0,
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                securityDao.insert(
                    SecurityQueryEntity(
                        tipo = tipo,
                        objetivo = objetivo.take(MAX_OBJECTIVE_CHARS),
                        resumen = resumen.take(MAX_SUMMARY_CHARS),
                        puntuacion = puntuacion.coerceIn(0, 100),
                        creadoEn = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    /** Última consulta guardada, si hay alguna. */
    suspend fun lastQuery(): SecurityQueryEntity? = withContext(Dispatchers.IO) {
        runCatching { securityDao.last() }.getOrNull()
    }

    /** Las últimas 100 consultas, de la más nueva a la más vieja. */
    fun queries(): Flow<List<SecurityQueryEntity>> = securityDao.observeRecent()

    suspend fun deleteQuery(id: Long) = withContext(Dispatchers.IO) {
        runCatching { securityDao.delete(id) }
    }

    suspend fun clearQueries() = withContext(Dispatchers.IO) {
        runCatching { securityDao.clear() }
    }

    private fun readApps(): List<InstalledAppInfo> = runCatching {
        val manager = context.packageManager
        val accessibility = accessibilityPackages(manager)
        val admins = deviceAdminPackages(manager)
        val packages = manager.getInstalledPackages(
            PackageManager.GET_PERMISSIONS or
                PackageManager.GET_SIGNING_CERTIFICATES or
                PackageManager.GET_SERVICES,
        )

        packages.mapNotNull { info -> toApp(manager, info, accessibility, admins) }
    }.getOrDefault(emptyList())

    private fun toApp(
        manager: PackageManager,
        info: PackageInfo,
        accessibility: Set<String>,
        admins: Set<String>,
    ): InstalledAppInfo? {
        val appInfo = info.applicationInfo ?: return null
        val packageName = info.packageName.ifBlank { return null }
        val label = runCatching {
            manager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName)
        val installer = installerOf(manager, packageName)
        val requested = (info.requestedPermissions ?: emptyArray()).distinct()

        val permissions = requested.map { name ->
            AppPermission(
                name = name,
                label = permissionLabel(name),
                description = securityPermissionDescription(name),
                risky = permissionIsRisky(name),
            )
        }.sortedBy { permission -> permission.label.lowercase() }

        val signals = AppSignals(
            accessibility = packageName in accessibility,
            deviceAdmin = packageName in admins,
            overlay = "android.permission.SYSTEM_ALERT_WINDOW" in requested,
            installPackages = "android.permission.REQUEST_INSTALL_PACKAGES" in requested,
            smsOrCalls = requested.any { name -> name in SMS_CALL_PERMISSIONS },
            backgroundLocation = "android.permission.ACCESS_BACKGROUND_LOCATION" in requested,
            backgroundCameraMic = backgroundCameraOrMic(info),
            sideloaded = !isKnownStore(installer),
            targetSdk = appInfo.targetSdkVersion,
        )

        return InstalledAppInfo(
            packageName = packageName,
            label = label,
            versionName = info.versionName.orEmpty(),
            installer = installer,
            sideloaded = signals.sideloaded,
            isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            apkBytes = apkBytes(appInfo),
            targetSdk = appInfo.targetSdkVersion,
            minSdk = appInfo.minSdkVersion,
            installedAt = info.firstInstallTime,
            updatedAt = info.lastUpdateTime,
            signature = signatureOf(info),
            signals = signals,
            permissions = permissions,
        )
    }

    private fun apkBytes(appInfo: ApplicationInfo): Long = buildList {
        val base = appInfo.sourceDir
        if (!base.isNullOrBlank()) add(File(base).length())
        appInfo.splitSourceDirs?.forEach { path -> add(File(path).length()) }
    }.sum()

    @Suppress("DEPRECATION")
    private fun installerOf(manager: PackageManager, packageName: String): String? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                manager.getInstallerPackageName(packageName)
            }
        }.getOrNull()

    /** Cámara o micrófono como servicio en primer plano. */
    private fun backgroundCameraOrMic(info: PackageInfo): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        // Cámara (64) y micrófono (128) como servicio en primer plano.
        val mask = FOREGROUND_CAMERA or FOREGROUND_MICROPHONE
        return info.services.orEmpty().any { service ->
            service.foregroundServiceType and mask != 0
        }
    }

    @Suppress("DEPRECATION")
    private fun signatureOf(info: PackageInfo): AppSignature? = runCatching {
        val signer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        } ?: return null

        val bytes = signer.toByteArray()
        val certificate = CertificateFactory.getInstance("X.509")
            .generateCertificate(bytes.inputStream()) as? X509Certificate ?: return null
        AppSignature(
            sha256 = sha256Hex(bytes),
            subject = certificate.subjectX500Principal.name,
            algorithm = certificate.sigAlgName,
        )
    }.getOrNull()

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString(separator = ":") { byte -> "%02X".format(byte) }

    /** Apps que declaran un servicio de accesibilidad. */
    private fun accessibilityPackages(manager: PackageManager): Set<String> =
        runCatching {
            manager.queryIntentServices(
                Intent(ACCESSIBILITY_SERVICE_ACTION),
                PackageManager.MATCH_ALL,
            ).mapNotNull { resolve -> resolve.serviceInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())

    /** Apps que declaran un receptor de administrador del dispositivo. */
    private fun deviceAdminPackages(manager: PackageManager): Set<String> =
        runCatching {
            manager.queryBroadcastReceivers(
                Intent(DEVICE_ADMIN_ACTION),
                PackageManager.MATCH_ALL,
            ).mapNotNull { resolve -> resolve.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())

    companion object {

        /** Consulta de apps: auditoría o firmas. */
        const val TIPO_APP = "APP"

        /** Consulta de un enlace. */
        const val TIPO_LINK = "ENLACE"

        /** Consulta de un archivo por su huella. */
        const val TIPO_FILE = "ARCHIVO"

        private const val MAX_OBJECTIVE_CHARS = 300

        private const val MAX_SUMMARY_CHARS = 200

        private const val ACCESSIBILITY_SERVICE_ACTION =
            "android.accessibilityservice.AccessibilityService"

        private const val DEVICE_ADMIN_ACTION = "android.app.action.DEVICE_ADMIN_ENABLED"

        private const val FOREGROUND_CAMERA = 64

        private const val FOREGROUND_MICROPHONE = 128

        private val SMS_CALL_PERMISSIONS = setOf(
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.CALL_PHONE",
        )
    }
}
