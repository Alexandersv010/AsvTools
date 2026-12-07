package com.alexandersv010.asvtools.feature.texttools.password

import java.security.SecureRandom
import kotlin.math.log2

data class PasswordOptions(
    val length: Int = 20,
    val uppercase: Boolean = true,
    val lowercase: Boolean = true,
    val digits: Boolean = true,
    val symbols: Boolean = true,
    val excludeAmbiguous: Boolean = false,
)

/**
 * Contraseñas y frases con [SecureRandom] y entropía calculada en bits.
 *
 * La contraseña garantiza al menos un carácter de cada juego elegido y luego
 * mezcla el resto. La frase usa una lista local de palabras, sin diccionarios
 * externos ni red.
 */
object PasswordTools {

    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 64
    const val MIN_WORDS = 3
    const val MAX_WORDS = 8

    private const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{};:,.?/"
    private const val AMBIGUOUS = "0O1lI"

    private val random = SecureRandom()

    val wordList: List<String> = listOf(
        "agua", "aire", "alba", "alma", "alto", "amigo", "amor", "ancla",
        "arena", "árbol", "astro", "avión", "azul", "barco", "barrio", "base",
        "beso", "blanco", "boca", "bosque", "bravo", "brillo", "bueno", "cable",
        "calma", "campo", "canción", "cara", "carro", "casa", "cielo", "cima",
        "claro", "cobre", "color", "cometa", "coral", "corazón", "corte", "costa",
        "danza", "dato", "dedo", "delfín", "diente", "diosa", "dulce", "duque",
        "eco", "enero", "energía", "estrella", "faro", "fiesta", "fino", "flor",
        "fuego", "fuerte", "gato", "gema", "giro", "globo", "gota", "grande",
        "gris", "grupo", "guía", "hielo", "hoja", "hondo", "huevo", "idea",
        "isla", "jardín", "joven", "juego", "lago", "lanza", "largo", "leche",
        "lento", "libro", "lima", "linda", "llave", "lobo", "luna", "luz",
        "madera", "mano", "mar", "marea", "mesa", "metal", "miel", "mundo",
        "nube", "nuevo", "obra", "océano", "ojo", "ola", "oro", "oso",
        "padre", "palma", "pan", "papel", "parque", "paz", "perla", "piedra",
        "playa", "pluma", "poco", "poema", "prado", "puente", "puerto", "punto",
        "radio", "rama", "rayo", "red", "reloj", "río", "roca", "rojo",
        "rosa", "ruta", "sal", "selva", "señal", "sereno", "silla", "sol",
        "sombra", "sueño", "tarde", "techo", "tierra", "tigre", "tinta", "todo",
        "torre", "tren", "trigo", "uva", "valle", "vapor", "verde", "viaje",
        "vida", "viento", "vino", "voz", "vuelo", "zafiro", "zona", "zorro",
    )

    fun generate(options: PasswordOptions): String {
        val groups = buildList {
            if (options.uppercase) add(UPPERCASE)
            if (options.lowercase) add(LOWERCASE)
            if (options.digits) add(DIGITS)
            if (options.symbols) add(SYMBOLS)
        }.map { group ->
            if (options.excludeAmbiguous) group.filterNot { it in AMBIGUOUS } else group
        }.filter { it.isNotEmpty() }

        if (groups.isEmpty()) return ""

        val length = options.length.coerceIn(MIN_LENGTH, MAX_LENGTH)
        val pool = groups.joinToString(separator = "")
        val password = StringBuilder(length)

        groups.forEach { group -> password.append(group[random.nextInt(group.length)]) }
        while (password.length < length) {
            password.append(pool[random.nextInt(pool.length)])
        }

        for (index in password.lastIndex downTo 1) {
            val swap = random.nextInt(index + 1)
            val current = password[index]
            password[index] = password[swap]
            password[swap] = current
        }
        return password.toString()
    }

    fun entropyBits(options: PasswordOptions): Double {
        val pool = buildString {
            if (options.uppercase) append(UPPERCASE)
            if (options.lowercase) append(LOWERCASE)
            if (options.digits) append(DIGITS)
            if (options.symbols) append(SYMBOLS)
        }.let { if (options.excludeAmbiguous) it.filterNot { char -> char in AMBIGUOUS } else it }
            .toSet()

        if (pool.isEmpty()) return 0.0
        return options.length.coerceIn(MIN_LENGTH, MAX_LENGTH) * log2(pool.size.toDouble())
    }

    fun passphrase(wordCount: Int): String {
        val count = wordCount.coerceIn(MIN_WORDS, MAX_WORDS)
        return List(count) { wordList[random.nextInt(wordList.size)] }.joinToString("-")
    }

    fun passphraseEntropyBits(wordCount: Int): Double =
        wordCount.coerceIn(MIN_WORDS, MAX_WORDS) * log2(wordList.size.toDouble())
}
