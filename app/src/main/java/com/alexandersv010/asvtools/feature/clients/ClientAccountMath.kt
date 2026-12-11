package com.alexandersv010.asvtools.feature.clients

import java.text.Normalizer
import java.util.Locale
import kotlin.random.Random

/**
 * Lógica pura de «Altas de clientes»: correo propuesto y contraseña simple.
 *
 * Todo es determinista salvo la elección de palabras, que recibe un [Random]
 * para poder probarse con una semilla. Sin Android: se prueba en JVM.
 */
object ClientAccountMath {

    /** Palabras cortas y llanas, fáciles de dictar por teléfono. */
    val WORDS: List<String> = listOf(
        "agua", "aire", "alba", "alto", "arco", "ave", "barco", "brisa",
        "cabo", "calle", "campo", "carta", "casa", "cielo", "coche", "costa",
        "dado", "dedo", "duna", "faro", "fiesta", "flor", "fuego", "gato",
        "gota", "hielo", "hoja", "isla", "lago", "libro", "luna", "llave",
        "mano", "mapa", "mar", "mesa", "miel", "monte", "muro", "nieve",
        "nube", "olla", "oro", "palo", "pan", "piedra", "playa", "pluma",
        "puente", "puerto", "queso", "rama", "raton", "red", "reloj", "rio",
        "rojo", "rosa", "ruta", "sal", "silla", "sol", "taza", "tela",
        "tierra", "tren", "uva", "vela", "verde", "viaje", "vino", "zapato",
    )

    /** Prefijo por defecto del correo. */
    const val DEFAULT_PREFIX = "asv"

    /** Dominio por defecto del correo. */
    const val DEFAULT_DOMAIN = "gmail.com"

    /** Número de palabras permitido en la contraseña. */
    const val MIN_WORDS = 2
    const val MAX_WORDS = 4

    /**
     * Nombre del cliente en minúsculas, sin tildes ni espacios.
     *
     * «Juan Pérez» pasa a `juanperez`; los símbolos se descartan. Si no queda
     * nada útil, devuelve cadena vacía y quien llama elige un respaldo.
     */
    fun normalizeName(name: String): String = Normalizer
        .normalize(name, Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .lowercase(Locale.ROOT)
        .filter { character -> character in 'a'..'z' || character in '0'..'9' }

    /** Prefijo limpio: solo minúsculas y números; vacío devuelve `asv`. */
    fun sanitizePrefix(prefix: String): String {
        val clean = prefix.lowercase(Locale.ROOT)
            .filter { character -> character in 'a'..'z' || character in '0'..'9' }
        return clean.ifEmpty { DEFAULT_PREFIX }
    }

    /** Dominio limpio: sin arroba ni espacios; vacío devuelve `gmail.com`. */
    fun sanitizeDomain(domain: String): String {
        val clean = domain.trim().lowercase(Locale.ROOT).removePrefix("@")
        return if (isValidDomain(clean)) clean else DEFAULT_DOMAIN
    }

    /** Dominio con al menos un punto y sin caracteres raros. */
    fun isValidDomain(domain: String): Boolean =
        domain.isNotBlank() &&
            !domain.contains(' ') &&
            !domain.startsWith(".") &&
            !domain.endsWith(".") &&
            domain.contains('.') &&
            domain.all { character ->
                character in 'a'..'z' || character in '0'..'9' ||
                    character == '.' || character == '-'
            }

    /** Número de palabras dentro del rango admitido. */
    fun sanitizeWords(words: Int): Int = words.coerceIn(MIN_WORDS, MAX_WORDS)

    /** Parte local del correo: `prefijo.nombre`; sin nombre usa `cliente`. */
    fun localPart(name: String, prefix: String): String {
        val cleanPrefix = sanitizePrefix(prefix)
        val slug = normalizeName(name).ifEmpty { "cliente" }
        return "$cleanPrefix.$slug"
    }

    /** Correo completo con el dominio ya saneado. */
    fun buildEmail(localPart: String, domain: String): String =
        "$localPart@${sanitizeDomain(domain)}"

    /**
     * Correo propuesto para el cliente.
     *
     * Usa `prefijo.nombre`; si ya existe en [taken], añade un número de dos
     * cifras: `asv.juanperez01@gmail.com`. Devuelve el primero libre.
     */
    fun suggestEmail(
        name: String,
        prefix: String,
        domain: String,
        taken: Collection<String>,
        random: Random = Random.Default,
    ): String {
        val local = localPart(name, prefix)
        val cleanDomain = sanitizeDomain(domain)
        val used = taken.map { email -> email.trim().lowercase(Locale.ROOT) }.toSet()

        val plain = "$local@$cleanDomain"
        if (plain !in used) return plain

        // Número corto aleatorio y, si está ocupado, el primero libre.
        val start = random.nextInt(1, 100)
        for (offset in 0 until 99) {
            val number = (start + offset - 1) % 99 + 1
            val candidate = "$local${"%02d".format(number)}@$cleanDomain"
            if (candidate !in used) return candidate
        }
        return plain
    }

    /**
     * Contraseña simple: [words] palabras en minúsculas y, si [digits], dos
     * cifras. Se dicta por teléfono: sin símbolos raros.
     */
    fun generatePassword(
        words: Int,
        digits: Boolean,
        random: Random = Random.Default,
    ): String {
        val count = sanitizeWords(words)
        val chosen = WORDS.shuffled(random).take(count)
        val parts = chosen.toMutableList()
        if (digits) parts += random.nextInt(10, 100).toString()
        return parts.joinToString(separator = "-")
    }

    /** Correo con forma válida: una arroba, dominio con punto y sin espacios. */
    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        if (clean.isEmpty() || clean.contains(' ')) return false
        val at = clean.indexOf('@')
        if (at <= 0 || at != clean.lastIndexOf('@')) return false
        val local = clean.substring(0, at)
        val domain = clean.substring(at + 1)
        if (local.startsWith(".") || local.endsWith(".") || local.contains("..")) return false
        if (!isValidDomain(domain.lowercase(Locale.ROOT))) return false
        return local.all { character ->
            character.isLetterOrDigit() || character in "._%+-"
        }
    }
}
