package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cliente guardado para reutilizarlo en presupuestos y recibos. */
@Entity(tableName = "quote_clients")
data class QuoteClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val nif: String,
    val address: String,
    val createdAt: Long,
)
