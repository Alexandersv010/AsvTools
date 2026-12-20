package com.alexandersv010.asvtools.feature.security.root

import java.util.Locale

/** Gestor de root que se puede reconocer por paquetes, rutas o `su -v`. */
enum class RootManagerKind(
    val label: String,
    val packages: List<String>,
    val paths: List<String>,
) {
    MAGISK(
        label = "Magisk",
        packages = listOf(
            "com.topjohnwu.magisk",
            "io.github.vvb2060.magisk",
        ),
        paths = listOf(
            "/data/adb/magisk",
            "/data/adb/magisk.db",
            "/data/adb/modules",
            "/sbin/.magisk",
            "/debug_ramdisk/.magisk",
            "/cache/.disable_magisk",
        ),
    ),
    KERNELSU(
        label = "KernelSU",
        packages = listOf(
            "me.weishu.kernelsu",
            "me.weishu.kernelsu.next",
        ),
        paths = listOf(
            "/data/adb/ksu",
            "/data/adb/ksud",
            "/data/adb/ksu/bin",
        ),
    ),
    APATCH(
        label = "APatch",
        packages = listOf("me.bmax.apatch"),
        paths = listOf(
            "/data/adb/ap",
            "/data/adb/apd",
            "/data/adb/apatch",
        ),
    ),
    SUPERSU(
        label = "SuperSU",
        packages = listOf(
            "eu.chainfire.supersu",
            "com.noshufou.android.su",
            "com.koushikdutta.superuser",
            "com.thirdparty.superuser",
            "com.yellowes.su",
        ),
        paths = listOf(
            "/system/app/SuperSU",
            "/system/app/Superuser.apk",
            "/data/adb/supersu",
        ),
    ),
    OTHER(
        label = "Otro gestor o binario su",
        packages = listOf(
            "com.kingroot.kinguser",
            "com.kingo.root",
            "com.smedialink.oneclickroot",
            "com.zhiqupk.root.global",
            "com.alephzain.framaroot",
        ),
        paths = emptyList(),
    ),
}

/** Veredicto de la detección. */
enum class RootVerdict {
    LIKELY_ROOTED,
    POSSIBLE,
    NO_SIGNS,
}

/** Señales brutas que recoge [RootDetector]. */
data class RootSignals(
    val foundPackages: List<String> = emptyList(),
    val foundPaths: List<String> = emptyList(),
    val suBinaryFound: Boolean = false,
    val suVersionOutput: String? = null,
    val systemTestKeys: Boolean = false,
)

/** Resumen calculado a partir de las señales. */
data class RootAssessment(
    val verdict: RootVerdict,
    val manager: RootManagerKind?,
) {
    val managerLabel: String? get() = manager?.label
}

/** Reglas puras de detección de root, sin Android ni procesos. */
object RootRules {

    /** Rutas donde suele estar el binario `su` en sistemas con root. */
    val suPaths: List<String> = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/system/sbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/vendor/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/adb/su",
        "/magisk/.core/bin/su",
        "/data/adb/ksu/bin/su",
    )

    /** Paquetes de gestores de root habituales, sin repetir. */
    val managerPackages: List<String> =
        RootManagerKind.entries.flatMap { kind -> kind.packages }.distinct()

    /** Rutas de gestores de root habituales, sin repetir. */
    val managerPaths: List<String> =
        RootManagerKind.entries.flatMap { kind -> kind.paths }.distinct()

    /** Todos los paquetes que conviene comprobar. */
    val allPackages: List<String> = managerPackages

    /** Todas las rutas que conviene comprobar. */
    val allPaths: List<String> = (suPaths + managerPaths).distinct()

    fun isTestKeys(tags: String?): Boolean =
        tags?.lowercase(Locale.ROOT)?.contains("test-keys") == true

    /** Reconoce el gestor por la salida de `su -v`. */
    fun classifySuVersion(output: String?): RootManagerKind? {
        val text = output?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (text.isEmpty()) return null
        return when {
            "magisk" in text -> RootManagerKind.MAGISK
            "kernelsu" in text || "kernel su" in text || "kernelsu" in text.replace(" ", "") ->
                RootManagerKind.KERNELSU
            "apatch" in text -> RootManagerKind.APATCH
            "supersu" in text || "superuser" in text -> RootManagerKind.SUPERSU
            else -> RootManagerKind.OTHER
        }
    }

    /** Decide veredicto y gestor probable a partir de las señales. */
    fun assess(signals: RootSignals): RootAssessment {
        val suVersionOutput = signals.suVersionOutput?.trim()?.takeIf { it.isNotBlank() }
        val versionManager = classifySuVersion(suVersionOutput)
        val packageManagers = RootManagerKind.entries.filter { kind ->
            kind.packages.any { pkg -> pkg in signals.foundPackages }
        }
        val pathManagers = RootManagerKind.entries.filter { kind ->
            kind.paths.any { path -> path in signals.foundPaths }
        }
        val manager = versionManager
            ?: packageManagers.firstOrNull()
            ?: pathManagers.firstOrNull()
            ?: if (signals.suBinaryFound) RootManagerKind.OTHER else null

        val strongSignal = signals.suBinaryFound ||
            suVersionOutput != null ||
            packageManagers.isNotEmpty() ||
            pathManagers.isNotEmpty() ||
            signals.foundPaths.any { path -> path in suPaths }

        val verdict = when {
            strongSignal -> RootVerdict.LIKELY_ROOTED
            signals.systemTestKeys -> RootVerdict.POSSIBLE
            else -> RootVerdict.NO_SIGNS
        }
        return RootAssessment(verdict = verdict, manager = manager)
    }
}
