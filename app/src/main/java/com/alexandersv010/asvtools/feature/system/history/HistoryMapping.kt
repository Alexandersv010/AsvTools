package com.alexandersv010.asvtools.feature.system.history

import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.data.local.entity.KnownNetworkDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.ToolHistoryEntity
import com.alexandersv010.asvtools.feature.calc.formatNumber

/**
 * Convierte cada fila guardada en una entrada del historial global.
 *
 * Aquí vive el formato común (títulos cortos y subtítulos con unidades) para
 * que la pantalla solo pinte y filtre.
 */

private fun short(text: String, max: Int = 80): String =
    if (text.length <= max) text else text.take(max - 1) + "…"

fun scanEntry(entity: ScanEntity): HistoryEntry = HistoryEntry(
    key = "scan-${entity.id}",
    kind = HistoryKind.NETWORK,
    title = "Escaneo de red",
    subtitle = buildString {
        append("${entity.deviceCount} dispositivos")
        entity.networkName?.takeIf { it.isNotBlank() }?.let { name ->
            append(" · $name")
        }
    },
    timestamp = entity.timestamp,
    source = HistorySource.SCAN,
    sourceId = entity.id,
    toolId = ToolId.NETWORK_TOOLS,
)

fun knownDeviceEntry(entity: KnownNetworkDeviceEntity): HistoryEntry = HistoryEntry(
    key = "device-${entity.deviceKey}",
    kind = HistoryKind.NETWORK,
    title = short(entity.name.ifBlank { entity.ip }),
    subtitle = "${entity.ip} · ${entity.deviceType}",
    timestamp = entity.lastSeen,
    source = HistorySource.KNOWN_DEVICE,
    sourceId = 0L,
    sourceKey = entity.deviceKey,
    toolId = ToolId.NETWORK_TOOLS,
)

fun qrScanEntry(entity: QrScanEntity): HistoryEntry = HistoryEntry(
    key = "qr-scan-${entity.id}",
    kind = HistoryKind.CODES,
    title = short(entity.value),
    subtitle = "Código leído · ${entity.format}",
    timestamp = entity.timestamp,
    source = HistorySource.QR_SCAN,
    sourceId = entity.id,
    toolId = ToolId.CODES,
)

fun qrGeneratedEntry(entity: QrGeneratedEntity): HistoryEntry = HistoryEntry(
    key = "qr-generated-${entity.id}",
    kind = HistoryKind.CODES,
    title = short(entity.label.ifBlank { entity.value }),
    subtitle = "Código generado · ${entity.type}",
    timestamp = entity.timestamp,
    source = HistorySource.QR_GENERATED,
    sourceId = entity.id,
    toolId = ToolId.CODES,
)

fun nfcEntry(entity: NfcTagEntity): HistoryEntry = HistoryEntry(
    key = "nfc-${entity.id}",
    kind = HistoryKind.NFC,
    title = short(entity.summary.ifBlank { entity.type }),
    subtitle = if (entity.origin == NfcTagEntity.ORIGIN_WRITE) {
        "Etiqueta escrita · ${entity.type}"
    } else {
        "Etiqueta leída · ${entity.type}"
    },
    timestamp = entity.timestamp,
    source = HistorySource.NFC,
    sourceId = entity.id,
    toolId = ToolId.NFC,
)

fun routeEntry(entity: RouteEntity): HistoryEntry = HistoryEntry(
    key = "route-${entity.id}",
    kind = HistoryKind.ROUTES,
    title = short(entity.name),
    subtitle = "${formatNumber(entity.distanceMeters / 1_000.0, 2)} km · " +
        formatNumber(entity.durationMs / 60_000.0, 0) + " min",
    timestamp = entity.endedAt ?: entity.startedAt,
    source = HistorySource.ROUTE,
    sourceId = entity.id,
    toolId = ToolId.COMPASS,
)

fun pressureEntry(entity: PressureReadingEntity): HistoryEntry = HistoryEntry(
    key = "pressure-${entity.id}",
    kind = HistoryKind.MEASURES,
    title = "${formatNumber(entity.pressureHpa, 1)} hPa",
    subtitle = buildString {
        append("Altitud ${formatNumber(entity.altitudeM, 0)} m")
        entity.note.takeIf { it.isNotBlank() }?.let { note -> append(" · $note") }
    },
    timestamp = entity.recordedAt,
    source = HistorySource.PRESSURE,
    sourceId = entity.id,
    toolId = ToolId.SENSORS,
)

fun speedTestEntry(entity: SpeedTestResultEntity): HistoryEntry = HistoryEntry(
    key = "speed-${entity.id}",
    kind = HistoryKind.MEASURES,
    title = if (entity.error == null) {
        "Test de velocidad"
    } else {
        "Test de velocidad con error"
    },
    subtitle = "${formatNumber(entity.downloadMbps, 1)} Mbps ↓ · " +
        "${formatNumber(entity.uploadMbps, 1)} Mbps ↑ · ${entity.pingMs} ms",
    timestamp = entity.timestamp,
    source = HistorySource.SPEED_TEST,
    sourceId = entity.id,
    toolId = ToolId.NETWORK_TOOLS,
)

fun toolHistoryEntry(entity: ToolHistoryEntity): HistoryEntry {
    val kind = when (entity.kind) {
        ToolHistoryKind.CHARGING.storageKey -> HistoryKind.SYSTEM
        ToolHistoryKind.SCREEN_TEST.storageKey -> HistoryKind.SYSTEM
        else -> HistoryKind.SYSTEM
    }
    return HistoryEntry(
        key = "tool-${entity.id}",
        kind = kind,
        title = entity.title,
        subtitle = entity.subtitle,
        timestamp = entity.timestamp,
        source = HistorySource.TOOL_HISTORY,
        sourceId = entity.id,
        toolId = entity.toolId?.let { name ->
            ToolId.entries.firstOrNull { it.name == name }
        },
    )
}
