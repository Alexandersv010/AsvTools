package com.alexandersv010.asvtools.feature.clients.quotes

/** Tipo de documento: presupuesto o recibo, cada uno con su serie y numeración. */
enum class QuoteType(val token: String, val defaultSeries: String) {
    QUOTE("PRESUPUESTO", "PRE"),
    RECEIPT("RECIBO", "REC"),
    ;

    companion object {
        fun fromToken(token: String?): QuoteType =
            entries.firstOrNull { type -> type.token == token } ?: QUOTE
    }
}

/** Estado del documento. */
enum class QuoteStatus(val token: String) {
    DRAFT("BORRADOR"),
    SENT("ENVIADO"),
    PAID("COBRADO"),
    ;

    companion object {
        fun fromToken(token: String?): QuoteStatus =
            entries.firstOrNull { status -> status.token == token } ?: DRAFT
    }
}

/** Una línea con concepto, cantidad decimal y precio unitario en céntimos. */
data class QuoteLine(
    val concept: String,
    val quantity: String,
    val unitPriceCents: Long,
)

/** Documento completo ya calculado. */
data class QuoteDocument(
    val id: Long = 0L,
    val type: QuoteType,
    val series: String,
    val number: Int,
    val dateMillis: Long,
    val status: QuoteStatus,
    val clientName: String,
    val clientNif: String,
    val clientAddress: String,
    val notes: String,
    val lines: List<QuoteLine>,
    val discountPercent: Int,
    val vatPercent: Int,
    val subtotalCents: Long,
    val discountCents: Long,
    val taxCents: Long,
    val totalCents: Long,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val code: String get() = QuoteMath.documentCode(series, number)
}

/** Cliente guardado para elegirlo en un documento nuevo. */
data class QuoteClient(
    val id: Long,
    val name: String,
    val nif: String,
    val address: String,
)

/** Datos del negocio que encabezan los documentos y el PDF. */
data class QuoteBusiness(
    val name: String = "",
    val nif: String = "",
    val phone: String = "",
    val address: String = "",
)

/** Totales en céntimos enteros. */
data class QuoteTotals(
    val subtotalCents: Long,
    val discountCents: Long,
    val baseCents: Long,
    val taxCents: Long,
    val totalCents: Long,
)

/** Error de una línea del formulario. */
enum class QuoteLineError {
    CONCEPT,
    QUANTITY,
    PRICE,
}
