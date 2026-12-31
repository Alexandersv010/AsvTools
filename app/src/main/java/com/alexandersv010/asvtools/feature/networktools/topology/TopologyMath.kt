package com.alexandersv010.asvtools.feature.networktools.topology

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import kotlin.math.cos
import kotlin.math.sin

/**
 * Grupo visible del mapa de topología.
 *
 * Los tipos finos del escáner (Chromecast, NAS, cámara, TV...) se juntan en
 * «IoT» para que el esquema quede limpio; el resto tiene su propio grupo.
 */
enum class TopologyGroup {
    ROUTER,
    MOBILE,
    COMPUTER,
    PRINTER,
    IOT,
    UNKNOWN,
}

/** Datos mínimos de un dispositivo del escaneo para dibujarlo. */
data class TopologySeed(
    val ip: String,
    val mac: String? = null,
    val name: String? = null,
    val vendor: String? = null,
    val kind: DeviceKind = DeviceKind.UNKNOWN,
    val reason: String? = null,
)

/**
 * Nodo ya colocado en el mapa.
 *
 * [x] e [y] van de -1 a 1 con el router en (0, 0); la pantalla los multiplica
 * por el radio visible. [ring] indica el anillo (0 es el más cercano).
 */
data class TopologyNode(
    val id: String,
    val ip: String,
    val mac: String?,
    val name: String?,
    val vendor: String?,
    val group: TopologyGroup,
    val reason: String?,
    val isGateway: Boolean,
    val angleDegrees: Double,
    val radius: Float,
    val ring: Int,
    val x: Float,
    val y: Float,
)

/** Recuento de un grupo para la leyenda. */
data class TopologyGroupCount(
    val group: TopologyGroup,
    val count: Int,
)

/** Mapa completo: router en el centro y dispositivos alrededor. */
data class TopologyGraph(
    val router: TopologyNode,
    val devices: List<TopologyNode>,
    val groups: List<TopologyGroupCount>,
) {
    val nodes: List<TopologyNode> get() = listOf(router) + devices

    val totalDevices: Int get() = devices.size

    fun node(id: String?): TopologyNode? =
        if (id == null) null else nodes.firstOrNull { node -> node.id == id }
}

/**
 * Lógica pura del mapa de topología.
 *
 * Elige el router (la puerta de enlace o el primer dispositivo de tipo router),
 * ordena el resto por grupo y por IP y los reparte en uno, dos o tres anillos
 * alrededor del centro. No usa Android ni red: solo colocación y recuentos.
 */
object TopologyMath {

    const val ROUTER_ID = "router"
    const val MAX_LABEL_LENGTH = 12
    const val START_ANGLE_DEGREES = -90.0

    private val ONE_RING = listOf(0.72f)
    private val TWO_RINGS = listOf(0.58f, 0.92f)
    private val THREE_RINGS = listOf(0.46f, 0.72f, 0.96f)

    /** Tipo del escáner traducido a los seis grupos del mapa. */
    fun groupFor(kind: DeviceKind): TopologyGroup = when (kind) {
        DeviceKind.ROUTER -> TopologyGroup.ROUTER
        DeviceKind.MOBILE -> TopologyGroup.MOBILE
        DeviceKind.COMPUTER -> TopologyGroup.COMPUTER
        DeviceKind.PRINTER -> TopologyGroup.PRINTER
        DeviceKind.CHROMECAST,
        DeviceKind.APPLE_TV,
        DeviceKind.TV,
        DeviceKind.NAS,
        DeviceKind.CAMERA,
        DeviceKind.IOT,
        -> TopologyGroup.IOT

        DeviceKind.UNKNOWN -> TopologyGroup.UNKNOWN
    }

    /** Construye el mapa a partir de los dispositivos guardados del escaneo. */
    fun build(seeds: List<TopologySeed>, gatewayIp: String?): TopologyGraph {
        val unique = seeds
            .map { seed -> seed.copy(ip = seed.ip.trim()) }
            .filter { seed -> seed.ip.isNotEmpty() }
            .distinctBy { seed -> seed.ip }

        val gatewayText = gatewayIp?.trim()?.takeIf { value -> value.isNotEmpty() }
        val gatewaySeed = unique.firstOrNull { seed -> seed.ip == gatewayText }
            ?: unique.firstOrNull { seed -> seed.kind == DeviceKind.ROUTER }

        val router = if (gatewaySeed != null) {
            TopologyNode(
                id = ROUTER_ID,
                ip = gatewaySeed.ip,
                mac = gatewaySeed.mac,
                name = gatewaySeed.name,
                vendor = gatewaySeed.vendor,
                group = TopologyGroup.ROUTER,
                reason = gatewaySeed.reason,
                isGateway = true,
                angleDegrees = 0.0,
                radius = 0f,
                ring = 0,
                x = 0f,
                y = 0f,
            )
        } else {
            TopologyNode(
                id = ROUTER_ID,
                ip = gatewayText.orEmpty(),
                mac = null,
                name = null,
                vendor = null,
                group = TopologyGroup.ROUTER,
                reason = null,
                isGateway = true,
                angleDegrees = 0.0,
                radius = 0f,
                ring = 0,
                x = 0f,
                y = 0f,
            )
        }

        val peripherals = unique
            .filter { seed -> seed !== gatewaySeed }
            .sortedWith(
                compareBy<TopologySeed> { seed -> groupFor(seed.kind).ordinal }
                    .thenBy { seed -> ipKey(seed.ip) }
                    .thenBy { seed -> seed.ip },
            )

        val total = peripherals.size
        val ringCount = when {
            total <= 8 -> 1
            total <= 16 -> 2
            else -> 3
        }
        val radii = when (ringCount) {
            1 -> ONE_RING
            2 -> TWO_RINGS
            else -> THREE_RINGS
        }
        val step = if (total == 0) 0.0 else 360.0 / total

        val devices = peripherals.mapIndexed { index, seed ->
            val ring = index % ringCount
            val ringOffset = if (ringCount > 1 && ring > 0) step * ring / 2.0 else 0.0
            val angle = normalizeAngle(START_ANGLE_DEGREES + index * step + ringOffset)
            val radius = radii[ring]
            val radians = Math.toRadians(angle)
            TopologyNode(
                id = seed.ip,
                ip = seed.ip,
                mac = seed.mac,
                name = seed.name,
                vendor = seed.vendor,
                group = groupFor(seed.kind),
                reason = seed.reason,
                isGateway = false,
                angleDegrees = angle,
                radius = radius,
                ring = ring,
                x = (cos(radians) * radius).toFloat(),
                y = (sin(radians) * radius).toFloat(),
            )
        }

        return TopologyGraph(
            router = router,
            devices = devices,
            groups = summarize(router, devices),
        )
    }

    /** Texto corto para el nodo: nombre, fabricante o IP, sin pasar del límite. */
    fun shortLabel(node: TopologyNode, maxLength: Int = MAX_LABEL_LENGTH): String {
        val limit = maxLength.coerceAtLeast(1)
        val raw = listOf(node.name, node.vendor, node.ip)
            .firstOrNull { value -> !value.isNullOrBlank() }
            ?.trim()
            ?: "?"
        if (raw.length <= limit) return raw
        if (limit == 1) return "…"
        return raw.take(limit - 1).trimEnd() + "…"
    }

    private fun summarize(
        router: TopologyNode,
        devices: List<TopologyNode>,
    ): List<TopologyGroupCount> {
        val counts = IntArray(TopologyGroup.entries.size)
        counts[router.group.ordinal] += 1
        devices.forEach { node -> counts[node.group.ordinal] += 1 }
        return TopologyGroup.entries.mapNotNull { group ->
            val count = counts[group.ordinal]
            if (count > 0) TopologyGroupCount(group, count) else null
        }
    }

    private fun normalizeAngle(angle: Double): Double {
        val wrapped = angle % 360.0
        return if (wrapped < 0.0) wrapped + 360.0 else wrapped
    }

    /** Clave numérica de una IPv4 para ordenar; las no válidas van al final. */
    private fun ipKey(ip: String): Long {
        val parts = ip.split('.')
        if (parts.size != 4) return Long.MAX_VALUE
        var value = 0L
        for (part in parts) {
            val octet = part.toIntOrNull() ?: return Long.MAX_VALUE
            if (octet !in 0..255) return Long.MAX_VALUE
            value = (value shl 8) or octet.toLong()
        }
        return value
    }
}
