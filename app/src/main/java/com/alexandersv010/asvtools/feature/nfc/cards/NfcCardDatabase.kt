package com.alexandersv010.asvtools.feature.nfc.cards

import java.text.Normalizer
import java.util.Locale

/**
 * Base de consulta offline de familias de tarjetas NFC y RFID.
 *
 * La búsqueda no distingue mayúsculas ni tildes y mira nombre, alias, estándar,
 * frecuencia, ATQA y SAK. Los valores hexadecimales se normalizan sin `0x`, sin
 * espacios y en los dos órdenes de bytes para que valga «0004» o «0400».
 */
object NfcCardDatabase {

    val cards: List<NfcCardFamily> = listOf(
        NfcCardFamily(
            id = "mifare-classic-1k",
            name = "MIFARE Classic 1K",
            aliases = listOf("MIFARE Classic", "MF1S50", "S50", "NXP Classic"),
            standard = "ISO/IEC 14443-A (NXP)",
            frequency = "13,56 MHz",
            atqa = "0x0004",
            sak = "0x08",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil suele detectar la tarjeta, su UID y el SAK. Leer o " +
                "escribir bloques depende del chip NFC del móvil: algunos modelos lo permiten " +
                "con NfcA y otros no. Las claves por defecto o débiles se pueden probar solo " +
                "si la tarjeta es tuya.",
            whatIs = "Tarjeta de memoria de 1 KB con 16 sectores, muy usada en control de " +
                "accesos, transporte, bibliotecas y tarjetas de hotel. Cada sector tiene dos " +
                "claves, A y B, y bloques de datos.",
            risks = "Las claves de fábrica son públicas. Si no se cambian, cualquiera puede " +
                "leer o clonar el contenido. El UID fijo se puede copiar en tarjetas " +
                "compatibles, así que no sirve como único factor de seguridad.",
            notes = "Si el lector muestra NfcA y SAK 08, probablemente es una Classic 1K. " +
                "Guarda las tarjetas de acceso en una funda con bloqueo RFID.",
        ),
        NfcCardFamily(
            id = "mifare-classic-4k",
            name = "MIFARE Classic 4K",
            aliases = listOf("MF1S70", "S70", "Classic 4K"),
            standard = "ISO/IEC 14443-A (NXP)",
            frequency = "13,56 MHz",
            atqa = "0x0002",
            sak = "0x18",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil detecta la tarjeta y su UID como NfcA. La lectura " +
                "de sectores cifrados necesita hardware compatible y las claves; Android no " +
                "trae una API pública de MIFARE Classic.",
            whatIs = "Versión de 4 KB con 40 sectores (32 de 4 bloques y 8 de 16 bloques). " +
                "Se usa cuando la Classic 1K se queda corta, por ejemplo en algunas tarjetas " +
                "de acceso o de transporte.",
            risks = "Comparte los mismos riesgos que la Classic 1K: claves débiles o de " +
                "fábrica y UID clonable. Muchos lectores antiguos solo comprueban el UID.",
            notes = "ATQA 0002 y SAK 18 son la firma habitual de la Classic 4K. Los sectores " +
                "grandes (32 a 39) usan 16 bloques y su bloque de sector es el 15, no el 3.",
        ),
        NfcCardFamily(
            id = "mifare-ultralight",
            name = "MIFARE Ultralight y Ultralight EV1",
            aliases = listOf("Ultralight", "MF0ICU1", "MF0ICU11", "NFC Tipo 2"),
            standard = "ISO/IEC 14443-A · NFC Forum Tipo 2",
            frequency = "13,56 MHz",
            atqa = "0x0044",
            sak = "0x00",
            phoneSupport = NfcPhoneSupport.YES,
            phoneReadDetail = "El móvil la lee y la escribe como etiqueta NFC Tipo 2, con " +
                "NDEF incluido. Las páginas de configuración y los bloqueos pueden requerir " +
                "comandos NfcA especiales.",
            whatIs = "Etiqueta sencilla de pocas decenas de bytes (Ultralight: 48 bytes; " +
                "EV1: 48 a 128 bytes). Se usa en pegatinas, entradas, pulseras y tarjetas " +
                "de visita desechables.",
            risks = "Se puede sobrescribir o borrar sin contraseña. No guarda secretos y su " +
                "UID se puede imitar en tarjetas especiales. Sirve para comodidad, no para " +
                "control de acceso fuerte.",
            notes = "El bloqueo permanente es irreversible. Si la etiqueta se usa para una " +
                "URL o un WiFi, activa la contraseña o el bloqueo cuando termines.",
        ),
        NfcCardFamily(
            id = "mifare-ultralight-c",
            name = "MIFARE Ultralight C",
            aliases = listOf("Ultralight C", "MF0ICU2"),
            standard = "ISO/IEC 14443-A · NFC Forum Tipo 2",
            frequency = "13,56 MHz",
            atqa = "0x0044",
            sak = "0x00",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil la detecta y puede leer la parte NDEF pública. " +
                "La autenticación 3DES y la escritura protegida necesitan una app con " +
                "comandos NfcA concretos.",
            whatIs = "Versión de Ultralight con 192 bytes y autenticación 3DES de 16 bytes. " +
                "Se usa en aplicaciones que quieren algo más de seguridad que Ultralight a " +
                "bajo coste.",
            risks = "3DES de 16 bytes es corto para los estándares actuales. Si la clave es " +
                "débil o compartida entre muchos productos, se puede comprometer.",
            notes = "Comparte ATQA y SAK con Ultralight normal; la diferencia se ve al " +
                "enviar el comando de autenticación o al leer la memoria disponible.",
        ),
        NfcCardFamily(
            id = "mifare-plus",
            name = "MIFARE Plus (S y X)",
            aliases = listOf("MIFARE Plus", "Plus S", "Plus X", "MF1P", "MF1PLUS"),
            standard = "ISO/IEC 14443-A (NXP)",
            frequency = "13,56 MHz",
            atqa = "0x0004 / 0x0042",
            sak = "0x08 / 0x20",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "En nivel de seguridad 1 se comporta como una Classic y el " +
                "móvil la detecta como NfcA. En niveles altos usa AES y el móvil solo suele " +
                "ver el UID, el ATQA y el SAK.",
            whatIs = "Tarjeta de 2 KB o 4 KB pensada para sustituir a Classic con seguridad " +
                "AES. Los niveles S (Security) y X (Security) cambian la autenticación y la " +
                "manera de leer los sectores.",
            risks = "En nivel 1 hereda los riesgos de Classic si no se migran las claves. " +
                "En niveles 2 y 3 es resistente si las claves AES están bien gestionadas; el " +
                "riesgo típico es dejar la configuración por defecto.",
            notes = "ATQA 0042 y SAK 20 indican Plus en modo seguro (SL2/SL3). Se usa en " +
                "transporte y ticketing modernos.",
        ),
        NfcCardFamily(
            id = "mifare-desfire",
            name = "MIFARE DESFire EV1, EV2 y EV3",
            aliases = listOf("DESFire", "EV1", "EV2", "EV3", "MF3D"),
            standard = "ISO/IEC 14443-A · ISO/IEC 7816-4",
            frequency = "13,56 MHz",
            atqa = "0x0344",
            sak = "0x20",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil la detecta como NfcA o ISO-DEP y puede leer el UID " +
                "y los datos públicos. Leer aplicaciones protegidas necesita las claves y " +
                "una app con el protocolo nativo de DESFire.",
            whatIs = "Tarjeta segura con memoria de 2 a 8 KB y aplicaciones independientes " +
                "con claves AES o 3DES. Se usa en transporte, pagos pequeños, acceso a " +
                "edificios y carné de estudiante.",
            risks = "Con claves bien puestas y diversificadas es robusta. Los fallos vienen " +
                "de claves por defecto, de claves compartidas entre muchas tarjetas o de " +
                "implementaciones antiguas de EV1.",
            notes = "SAK 20 es la firma de una tarjeta ISO 14443-4. El UID de 7 bytes es " +
                "aleatorio en muchas unidades (EV2/EV3) y no identifica por sí solo a la " +
                "persona.",
        ),
        NfcCardFamily(
            id = "ntag21x",
            name = "NTAG213, NTAG215 y NTAG216",
            aliases = listOf("NTAG", "NTAG21x", "NFC Tipo 2", "Amiibo"),
            standard = "ISO/IEC 14443-A · NFC Forum Tipo 2",
            frequency = "13,56 MHz",
            atqa = "0x0044",
            sak = "0x00",
            phoneSupport = NfcPhoneSupport.YES,
            phoneReadDetail = "El móvil lee y escribe NDEF directamente. Se pueden usar " +
                "contraseñas y bloqueos con comandos NfcA.",
            whatIs = "Familia de etiquetas NXP con 144, 504 y 888 bytes útiles. Son las " +
                "etiquetas NFC más habituales en pegatinas, tarjetas de visita, carteles y " +
                "figuras tipo Amiibo (NTAG215).",
            risks = "Sin contraseña se pueden reescribir o borrar. La protección de " +
                "contraseña de NTAG es opcional y no cifra los datos: cualquiera que la " +
                "conozca puede leerlos. No guardes secretos.",
            notes = "Son compatibles con NFC Forum Tipo 2. La memoria total incluye bytes " +
                "de configuración y un contador opcional.",
        ),
        NfcCardFamily(
            id = "icode-slix",
            name = "ICODE SLIX y SLIX2",
            aliases = listOf("ICODE", "SLIX", "SLIX2", "NXP ICODE", "NFC Tipo 5"),
            standard = "ISO/IEC 15693 (NFC-V)",
            frequency = "13,56 MHz",
            atqa = "— (NfcV)",
            sak = "— (NfcV)",
            phoneSupport = NfcPhoneSupport.YES,
            phoneReadDetail = "El móvil la detecta con NfcV y lee el NDEF como etiqueta " +
                "Tipo 5. Las funciones propias de NXP, como contraseñas o bloqueo de " +
                "páginas, necesitan comandos ISO 15693 adicionales.",
            whatIs = "Etiquetas de larga distancia relativa y memoria de hasta 256 bytes o " +
                "más, usadas en bibliotecas, control de ropa, eventos y festivales.",
            risks = "Se pueden leer a más distancia que las de ISO 14443-A (hasta " +
                "aproximadamente un metro con antenas grandes), así que se pueden leer sin " +
                "sacar la tarjeta de la cartera. Usa contraseña y protección de páginas.",
            notes = "No usan ATQA ni SAK como las tarjetas de 14443-A; se identifican por " +
                "el protocolo ISO 15693 y el UID de 8 bytes.",
        ),
        NfcCardFamily(
            id = "iso15693-generic",
            name = "ISO/IEC 15693 genérico (NFC-V)",
            aliases = listOf("ISO 15693", "NFC-V", "Vicinity", "Library"),
            standard = "ISO/IEC 15693 (NFC-V)",
            frequency = "13,56 MHz",
            atqa = "— (NfcV)",
            sak = "— (NfcV)",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil suele incluir NfcV y detecta la etiqueta. Leer o " +
                "escribir bloques propios depende de la app y de si la etiqueta está " +
                "bloqueada.",
            whatIs = "Etiquetas y tarjetas de proximidad ampliada, con UID de 8 bytes y " +
                "memoria por bloques. Muchas etiquetas de bibliotecas, inventario y ropa " +
                "usan este estándar.",
            risks = "Algunas variantes no tienen autenticación y se pueden reescribir. La " +
                "lectura a distancia permite inventariar sin línea de visión ni contacto.",
            notes = "ICODE SLIX y Tag-it son implementaciones habituales de este estándar.",
        ),
        NfcCardFamily(
            id = "felica",
            name = "FeliCa (NFC-F)",
            aliases = listOf("FeliCa", "NFC-F", "Suica", "Octopus", "JIS X 6319-4"),
            standard = "ISO/IEC 18092 · JIS X 6319-4",
            frequency = "13,56 MHz",
            atqa = "— (NfcF; usa System Code)",
            sak = "— (NfcF)",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "Muchos móviles con NFC incluyen NfcF y detectan FeliCa, " +
                "pero leer los bloques requiere el System Code y las claves del servicio. " +
                "No todos los modelos tienen el hardware NFC-F activo.",
            whatIs = "Tecnología de Sony con tarjetas rápidas usadas en transporte y pagos " +
                "de Japón y Hong Kong (Suica, Pasmo, Octopus) y en algunos llaveros y " +
                "figuras.",
            risks = "Los datos de pago y transporte van protegidos o firmados; el UID se " +
                "puede leer y sirve para seguimiento si es fijo. La distancia de lectura es " +
                "corta (unos centímetros).",
            notes = "En Android se trabaja con la clase NfcF y el System Code, no con ATQA " +
                "y SAK como en ISO 14443-A.",
        ),
        NfcCardFamily(
            id = "iso14443b",
            name = "ISO/IEC 14443-B (documentos y tarjetas)",
            aliases = listOf("ISO 14443-B", "NfcB", "Pasaporte", "DNI electrónico", "eID"),
            standard = "ISO/IEC 14443-B",
            frequency = "13,56 MHz",
            atqa = "— (ATQB)",
            sak = "— (ATQB)",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil puede detectar la tarjeta con NfcB, pero los " +
                "documentos de identidad y pasaportes exigen claves y protocolos (BAC, PACE, " +
                "Secure Messaging) que no se leen desde una pantalla de consulta.",
            whatIs = "Tarjetas que usan el protocolo B de 13,56 MHz: documentos de " +
                "identidad electrónicos, permisos y algunas tarjetas bancarias o de salud.",
            risks = "El chip de un documento guarda datos personales y biométricos. La " +
                "lectura completa está protegida por claves impresas en el propio documento. " +
                "No conviene dejar documentos con chip en zonas sin control.",
            notes = "En lugar de ATQA usa ATQB, con su propio identificador PUPI.",
        ),
        NfcCardFamily(
            id = "emv-payment",
            name = "Tarjetas bancarias EMV sin contacto",
            aliases = listOf("EMV", "Visa", "Mastercard", "payWave", "PayPass", "Contactless"),
            standard = "ISO/IEC 14443-A · EMV Contactless",
            frequency = "13,56 MHz",
            atqa = "0x0004 (frecuente)",
            sak = "0x20",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "El móvil suele leer el UID, el ATQA, el SAK y el nombre de la " +
                "aplicación EMV. Los datos de pago no se pueden leer: van cifrados con " +
                "claves del banco y solo se muestran tras una transacción autorizada.",
            whatIs = "Tarjeta de débito o crédito con chip contactless. El móvil la reconoce " +
                "como ISO-DEP y, si se abre el historial de la tarjeta, muestra el AID y " +
                "alguna aplicación EMV pública.",
            risks = "La lectura no autorizada de datos de pago es muy limitada, pero el UID " +
                "se puede leer y usar para seguimiento. El riesgo real está en lectores " +
                "manipulados o en tarjetas perdidas. Usa cartera con bloqueo RFID y revisa " +
                "los movimientos.",
            notes = "El UID no es el número de la tarjeta. El número completo y el CVV no " +
                "se transmiten en contactless.",
        ),
        NfcCardFamily(
            id = "iclass",
            name = "HID iCLASS, iCLASS SE y Seos",
            aliases = listOf("iCLASS", "HID", "Seos", "iCLASS SE"),
            standard = "13,56 MHz propietario (ISO 15693 o ISO 14443-A según variante)",
            frequency = "13,56 MHz",
            atqa = "— (según variante)",
            sak = "— (según variante)",
            phoneSupport = NfcPhoneSupport.PARTIAL,
            phoneReadDetail = "Algunas variantes ISO se detectan como NfcV o ISO-DEP, pero " +
                "las aplicaciones de HID van cifradas y necesitan llaves propias. La app " +
                "solo puede mostrar que la tarjeta está presente y su tipo genérico.",
            whatIs = "Tarjetas de control de acceso de HID Global para empresas, campus y " +
                "edificios. iCLASS clásico es propietario; iCLASS SE y Seos usan estándares " +
                "abiertos con seguridad gestionada.",
            risks = "iCLASS clásico con llaves de débito o por defecto puede clonarse con " +
                "equipos especializados. iCLASS SE y Seos con llaves bien gestionadas son " +
                "resistentes. El UID visible no debe usarse como única credencial.",
            notes = "No es una tarjeta de memoria pública: sin las llaves del sistema de " +
                "acceso no se leen los datos de la aplicación.",
        ),
        NfcCardFamily(
            id = "lf-125khz",
            name = "125 kHz: HID Prox, EM4100 y T5577",
            aliases = listOf("125 kHz", "125kHz", "LF", "HID Prox", "EM4100", "EM4305", "T5577", "Proxmark"),
            standard = "125 kHz de baja frecuencia (LF, propietario)",
            frequency = "125 kHz",
            atqa = "— (no es NFC)",
            sak = "— (no es NFC)",
            phoneSupport = NfcPhoneSupport.NO,
            phoneReadDetail = "El NFC del móvil funciona a 13,56 MHz y no tiene antena ni " +
                "radio para 125 kHz. No puede leer ni emular estas tarjetas: hace falta un " +
                "lector LF externo.",
            whatIs = "Tarjetas y llaveros de proximidad de baja frecuencia usados en " +
                "porteros automáticos, garajes, control de acceso antiguo y algunos sistemas " +
                "de mascotas. EM4100 solo transmite un identificador; T5577 se puede " +
                "reescribir.",
            risks = "El identificador se transmite sin cifrar y sin autenticación. Cualquiera " +
                "con un lector LF barato y a pocos centímetros puede copiarlo. No las uses " +
                "para pagos ni para acceso crítico.",
            notes = "Si el lector del portal es de 125 kHz, el móvil no puede hacer de " +
                "llavero. Busca el estándar en la documentación del sistema antes de comprar " +
                "etiquetas.",
        ),
    )

    /**
     * Familia probable a partir de los datos pasivos del Tag.
     *
     * Si hay ATQA se buscan primero las familias con ese valor (en los dos
     * órdenes de bytes) y, si hay SAK, se prefiere la que también coincide.
     * Sin ATQA se usa la tecnología: NfcV, NfcF o NfcB. Nunca inventa una
     * familia cuando no hay pistas suficientes.
     */
    fun identify(
        atqaBytes: ByteArray?,
        sak: Int?,
        technologies: List<String>,
    ): NfcCardFamily? {
        if (atqaBytes != null && atqaBytes.isNotEmpty()) {
            val raw = buildString(atqaBytes.size * 2) {
                atqaBytes.forEach { byte ->
                    append(String.format(Locale.ROOT, "%02x", byte.toInt() and 0xFF))
                }
            }
            val variants = if (raw.length == 4) setOf(raw, swapBytes(raw)) else setOf(raw)
            val candidates = cards.filter { card ->
                hexTokens(card.atqa).any { token -> token in variants }
            }
            if (candidates.isNotEmpty()) {
                if (sak != null) {
                    val wantedSak = sak and 0xFF
                    candidates.firstOrNull { card ->
                        sakMatches(card, variants, wantedSak)
                    }?.let { return it }
                }
                return candidates.first()
            }
        }

        val techs = technologies.map { tech -> tech.lowercase(Locale.ROOT) }.toSet()
        return when {
            "nfcf" in techs -> cards.firstOrNull { card -> card.id == "felica" }
            "nfcv" in techs -> cards.firstOrNull { card -> card.id == "iso15693-generic" }
            "nfcb" in techs -> cards.firstOrNull { card -> card.id == "iso14443b" }
            else -> null
        }
    }

    /** Busca por texto libre; una consulta vacía devuelve todas las familias. */
    fun search(query: String): List<NfcCardFamily> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return cards
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return cards
        return cards.filter { card ->
            val haystack = haystackOf(card)
            tokens.all { token -> tokenMatches(token, haystack) }
        }
    }

    private fun tokenMatches(token: String, haystack: String): Boolean {
        if (token in haystack) return true
        // Un ATQA o SAK escrito sin 0x puede venir en orden de bytes invertido.
        val hex = token.removePrefix("0x")
        if (hex.length >= 2 && hex.all { character -> character in "0123456789abcdef" }) {
            if (hex in haystack) return true
            return hex.length == 4 && swapBytes(hex) in haystack
        }
        return false
    }

    private fun haystackOf(card: NfcCardFamily): String = buildString {
        append(normalize(card.name)).append(' ')
        append(normalize(card.aliases.joinToString(" "))).append(' ')
        append(normalize(card.standard)).append(' ')
        append(normalize(card.frequency)).append(' ')
        append(normalize(card.whatIs)).append(' ')
        append(normalize(card.phoneReadDetail)).append(' ')
        append(hexVariants(card.atqa)).append(' ')
        append(hexVariants(card.sak)).append(' ')
        append(normalize(card.atqa)).append(' ')
        append(normalize(card.sak))
    }

    private fun hexVariants(value: String): String {
        val tokens = value.lowercase(Locale.ROOT).split(Regex("[^0-9a-fx]+"))
            .map { token -> token.removePrefix("0x") }
            .filter { token -> token.length >= 2 && token.all { it in "0123456789abcdef" } }
        return tokens.flatMap { token ->
            if (token.length == 4) listOf(token, swapBytes(token)) else listOf(token)
        }.joinToString(" ")
    }

    private fun hexTokens(value: String): List<String> =
        Regex("0x[0-9a-fA-F]+").findAll(value)
            .map { match -> match.value.removePrefix("0x").lowercase(Locale.ROOT) }
            .toList()

    /**
     * Cuando una ficha tiene varias parejas ATQA/SAK (por ejemplo MIFARE Plus),
     * el SAK se compara con la misma posición del ATQA que coincidió.
     */
    private fun sakMatches(card: NfcCardFamily, atqaVariants: Set<String>, wantedSak: Int): Boolean {
        val atqas = hexTokens(card.atqa)
        val saks = hexTokens(card.sak)
        if (atqas.isEmpty() || saks.isEmpty()) return false
        val index = atqas.indexOfFirst { token -> token in atqaVariants }
        if (index < 0) return false
        val sakToken = saks.getOrNull(index) ?: saks.firstOrNull() ?: return false
        return sakToken.toIntOrNull(16) == wantedSak
    }

    private fun swapBytes(hex: String): String = hex.substring(2, 4) + hex.substring(0, 2)

    private fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        val stripped = decomposed.replace(Regex("\\p{M}+"), "")
        return stripped.lowercase(Locale.ROOT)
            .replace("13.56", "13,56")
            .replace("13,56mhz", "13,56 mhz")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
