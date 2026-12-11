package com.alexandersv010.asvtools.feature.clients

import com.alexandersv010.asvtools.core.export.csvDate

/** Columnas y filas del CSV de cuentas de clientes. */
object ClientAccountsCsv {

    fun header(includePasswords: Boolean): List<String> = buildList {
        add("Cliente")
        add("Correo")
        add("Etiqueta Chromecast")
        add("Estado")
        add("Notas")
        add("Creada")
        add("Estado cambiado")
        if (includePasswords) add("Contrasena")
    }

    /**
     * Filas en el orden de [accounts]. La contraseña solo aparece si
     * [passwords] la trae; por defecto el CSV no la incluye.
     */
    fun rows(
        accounts: List<ClientAccount>,
        includePasswords: Boolean,
        passwords: Map<Long, String> = emptyMap(),
    ): List<List<String>> = accounts.map { account ->
        buildList {
            add(account.cliente)
            add(account.correo)
            add(account.etiqueta)
            add(statusLabel(account.estado))
            add(account.notas)
            add(csvDate(account.creadoEn))
            add(csvDate(account.estadoCambiadoEn))
            if (includePasswords) add(passwords[account.id].orEmpty())
        }
    }

    /** Texto del estado para el CSV, en español y sin depender de la UI. */
    fun statusLabel(status: ClientAccountStatus): String = when (status) {
        ClientAccountStatus.PENDING -> "Pendiente"
        ClientAccountStatus.CREATED -> "Creada"
        ClientAccountStatus.DELIVERED -> "Entregada"
    }
}
