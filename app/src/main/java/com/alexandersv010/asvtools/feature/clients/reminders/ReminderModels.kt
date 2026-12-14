package com.alexandersv010.asvtools.feature.clients.reminders

/** Un recordatorio guardado: una fecha y una nota. */
data class Reminder(
    val id: Long,
    val note: String,
    val dueAt: Long,
    val createdAt: Long,
)
