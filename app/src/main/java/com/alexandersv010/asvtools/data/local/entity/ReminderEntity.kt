package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un recordatorio suelto: una fecha y una nota.
 *
 * No depende de ninguna ficha de cliente: vale para volver a una casa, renovar
 * algo o cualquier aviso simple. El aviso local lo programa WorkManager.
 */
@Entity(
    tableName = "reminders",
    indices = [Index(value = ["dueAt"])],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val note: String,
    val dueAt: Long,
    val createdAt: Long,
)
