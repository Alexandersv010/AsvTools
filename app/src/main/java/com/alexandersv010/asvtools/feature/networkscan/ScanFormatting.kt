package com.alexandersv010.asvtools.feature.networkscan

import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora local en el formato del sistema, por ejemplo "5 dic 2026, 9:20". */
internal fun formatTimestamp(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

/** Segundos con un decimal, sin la unidad (la pone el recurso de texto). */
internal fun formatDurationSeconds(millis: Long): String =
    String.format(Locale.getDefault(), "%.1f", millis / 1000.0)
