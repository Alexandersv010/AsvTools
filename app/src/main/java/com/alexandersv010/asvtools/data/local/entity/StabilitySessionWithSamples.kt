package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/** Una sesión de estabilidad con todas sus muestras para repintar la gráfica. */
data class StabilitySessionWithSamples(
    @Embedded val session: StabilitySessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId",
    )
    val samples: List<StabilitySampleEntity>,
)
