package com.alexandersv010.asvtools.feature.wifi

import java.util.Locale

/** Metros con un decimal por debajo de 10 y sin decimales a partir de ahí. */
internal fun formatDistanceMeters(meters: Double): String =
    String.format(Locale.getDefault(), if (meters < 10.0) "%.1f" else "%.0f", meters)
