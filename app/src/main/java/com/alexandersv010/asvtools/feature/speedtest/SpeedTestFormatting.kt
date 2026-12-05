package com.alexandersv010.asvtools.feature.speedtest

import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora local del test, en el formato del sistema. */
internal fun formatTestTimestamp(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

/** Velocidad en Mbps con un decimal, según la configuración regional. */
internal fun formatMbps(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)
