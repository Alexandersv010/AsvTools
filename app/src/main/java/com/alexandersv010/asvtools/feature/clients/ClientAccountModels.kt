package com.alexandersv010.asvtools.feature.clients

/** Estado de una cuenta de cliente; el token no depende del texto visible. */
enum class ClientAccountStatus(val token: String) {
    PENDING("PENDIENTE"),
    CREATED("CREADA"),
    DELIVERED("ENTREGADA"),
    ;

    /** Estado siguiente al tocar la fila: pendiente → creada → entregada. */
    fun next(): ClientAccountStatus = when (this) {
        PENDING -> CREATED
        CREATED -> DELIVERED
        DELIVERED -> PENDING
    }

    companion object {
        fun fromToken(token: String?): ClientAccountStatus =
            entries.firstOrNull { status -> status.token == token } ?: PENDING
    }
}

/** Ajustes de la herramienta, guardados en DataStore. */
data class ClientAccountsSettings(
    val prefix: String = "asv",
    val words: Int = 3,
    val digits: Boolean = true,
    val domain: String = "gmail.com",
)

/** Datos que espera el repositorio para crear o editar una cuenta. */
data class ClientAccountInput(
    val cliente: String,
    val correo: String,
    val etiqueta: String,
    val notas: String,
    val password: String,
)

/** Error de validación del formulario, con su texto junto al campo. */
enum class ClientAccountFormError {
    CLIENT,
    EMAIL,
    PASSWORD,
}

/** Fila ya descifrada para la lista y el detalle. */
data class ClientAccount(
    val id: Long,
    val cliente: String,
    val correo: String,
    val etiqueta: String,
    val estado: ClientAccountStatus,
    val notas: String,
    val password: String?,
    val creadoEn: Long,
    val estadoCambiadoEn: Long,
)
