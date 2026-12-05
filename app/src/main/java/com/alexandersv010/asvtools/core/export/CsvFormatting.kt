package com.alexandersv010.asvtools.core.export

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora del CSV en un formato estable, independiente del idioma. */
internal fun csvDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))

/** Número del CSV con punto decimal, para que cualquier hoja lo lea igual. */
internal fun csvNumber(value: Double): String =
    String.format(Locale.US, "%.2f", value)
