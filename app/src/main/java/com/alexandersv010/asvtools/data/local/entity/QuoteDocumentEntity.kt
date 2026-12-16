package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un presupuesto o recibo guardado en Room.
 *
 * Las líneas se guardan como JSON en [linesJson] (concepto, cantidad como
 * texto decimal y precio unitario en céntimos enteros). Los importes se
 * guardan ya calculados en céntimos para que la lista y el detalle no dependan
 * de redondeos posteriores.
 */
@Entity(
    tableName = "quote_documents",
    indices = [
        Index(value = ["docType"]),
        Index(value = ["dateMillis"]),
        Index(value = ["updatedAt"]),
    ],
)
data class QuoteDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val docType: String,
    val series: String,
    val number: Int,
    val dateMillis: Long,
    val status: String,
    val clientName: String,
    val clientNif: String,
    val clientAddress: String,
    val notes: String,
    val linesJson: String,
    val discountPercent: Int,
    val vatPercent: Int,
    val subtotalCents: Long,
    val discountCents: Long,
    val taxCents: Long,
    val totalCents: Long,
    val createdAt: Long,
    val updatedAt: Long,
)
