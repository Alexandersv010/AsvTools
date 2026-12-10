package com.alexandersv010.asvtools.feature.networktools.subnet

import java.math.BigInteger

/** Dirección y prefijo ya validados. */
data class ParsedCidr(
    val address: BigInteger,
    val prefix: Int,
    val version: Int,
)

/** Tipo de dirección, para el resumen de la calculadora. */
enum class AddressType {
    UNSPECIFIED,
    LOOPBACK,
    LINK_LOCAL,
    MULTICAST,
    PRIVATE,
    UNIQUE_LOCAL,
    PUBLIC,
    /** Dirección global IPv6 fuera de los rangos especiales. */
    GLOBAL,
}

/** Resultado completo de una subred. */
data class SubnetResult(
    val input: String,
    val version: Int,
    val prefix: Int,
    val network: String,
    val mask: String,
    val wildcard: String,
    val firstAddress: String,
    val lastAddress: String,
    val broadcast: String?,
    val usableHosts: String,
    val totalAddresses: String,
    val addressType: AddressType,
    val ipClass: String,
)

/** Una subred de la lista. */
data class SubnetEntry(
    val cidr: String,
    val firstAddress: String,
    val lastAddress: String,
)

/**
 * Cálculo de subredes IPv4 e IPv6, todo local.
 *
 * Trabaja con enteros de 32 o 128 bits, sin red ni librerías externas. El
 * resultado incluye red, máscara, comodín, rango, broadcast y el tipo de
 * dirección, y permite dividir la red en subredes con un tope.
 */
object SubnetMath {

    const val MAX_SUBNETS = 256

    fun parseCidr(text: String): ParsedCidr? {
        val clean = text.trim()
        if (clean.isEmpty()) return null

        val separator = when {
            clean.contains('/') -> '/'
            clean.contains(' ') -> ' '
            else -> return null
        }
        val parts = clean.split(separator).filter { part -> part.isNotBlank() }
        if (parts.size != 2) return null

        val addressText = parts[0].trim()
        val version = when {
            addressText.contains(':') -> 6
            addressText.contains('.') -> 4
            else -> return null
        }
        val address = parseAddress(addressText, version) ?: return null

        val prefix = parsePrefix(parts[1].trim(), version) ?: return null
        return ParsedCidr(address = address, prefix = prefix, version = version)
    }

    fun calculate(input: String): SubnetResult? {
        val parsed = parseCidr(input) ?: return null
        val bits = if (parsed.version == 4) 32 else 128
        val full = fullMask(bits)
        val mask = maskOf(bits, parsed.prefix)
        val wildcard = mask.xor(full)
        val network = parsed.address.and(mask)
        val last = network.or(wildcard)
        val available = BigInteger.ONE.shiftLeft(bits - parsed.prefix)

        val (firstHost, lastHost) = if (parsed.version == 4) {
            when (parsed.prefix) {
                32 -> network to network
                31 -> network to last
                else -> network.add(BigInteger.ONE) to last.subtract(BigInteger.ONE)
            }
        } else {
            network to last
        }

        val broadcast = if (parsed.version == 4) format(last, 4) else null

        return SubnetResult(
            input = input.trim(),
            version = parsed.version,
            prefix = parsed.prefix,
            network = format(network, parsed.version) + "/" + parsed.prefix,
            mask = format(mask, parsed.version),
            wildcard = format(wildcard, parsed.version),
            firstAddress = format(firstHost, parsed.version),
            lastAddress = format(lastHost, parsed.version),
            broadcast = broadcast,
            usableHosts = formatCount(usableHosts(parsed.prefix, parsed.version)),
            totalAddresses = formatCount(available),
            addressType = addressType(parsed.address, parsed.version),
            ipClass = ipClass(parsed.address, parsed.version),
        )
    }

    /** Hosts utilizables: /31 y /32 de IPv4 son los dos casos especiales. */
    fun usableHosts(prefix: Int, version: Int): BigInteger {
        val bits = if (version == 4) 32 else 128
        if (prefix !in 0..bits) return BigInteger.ZERO
        if (version == 4) {
            return when (prefix) {
                32 -> BigInteger.ONE
                31 -> BigInteger.valueOf(2)
                else -> BigInteger.ONE.shiftLeft(bits - prefix).subtract(BigInteger.valueOf(2))
                    .max(BigInteger.ZERO)
            }
        }
        return BigInteger.ONE.shiftLeft(bits - prefix)
    }

    /**
     * Divide la red en subredes de prefijo [newPrefix].
     *
     * Devuelve como mucho [limit] subredes (máximo [MAX_SUBNETS]) y una lista
     * vacía si el prefijo nuevo no es mayor que el de la red.
     */
    fun subnets(input: String, newPrefix: Int, limit: Int = MAX_SUBNETS): List<SubnetEntry> {
        val parsed = parseCidr(input) ?: return emptyList()
        val bits = if (parsed.version == 4) 32 else 128
        if (newPrefix <= parsed.prefix || newPrefix > bits) return emptyList()

        val cap = limit.coerceIn(1, MAX_SUBNETS)
        val mask = maskOf(bits, parsed.prefix)
        val network = parsed.address.and(mask)
        val newMask = maskOf(bits, newPrefix)
        val size = BigInteger.ONE.shiftLeft(bits - newPrefix)
        val total = BigInteger.ONE.shiftLeft(newPrefix - parsed.prefix)
        val count = total.min(BigInteger.valueOf(cap.toLong())).toInt()

        return (0 until count).map { index ->
            val base = network.add(size.multiply(BigInteger.valueOf(index.toLong())))
            val end = base.or(newMask.xor(fullMask(bits)))
            SubnetEntry(
                cidr = format(base, parsed.version) + "/" + newPrefix,
                firstAddress = format(base, parsed.version),
                lastAddress = format(end, parsed.version),
            )
        }
    }

    /** Tipo de dirección, con los rangos especiales más comunes. */
    fun addressType(address: BigInteger, version: Int): AddressType {
        if (version == 4) {
            val first = address.shiftRight(24).toInt()
            val second = address.shiftRight(16).and(BigInteger.valueOf(0xFF)).toInt()
            return when {
                address == BigInteger.ZERO -> AddressType.UNSPECIFIED
                first == 127 -> AddressType.LOOPBACK
                first == 169 && second == 254 -> AddressType.LINK_LOCAL
                first in 224..239 -> AddressType.MULTICAST
                first == 10 -> AddressType.PRIVATE
                first == 172 && second in 16..31 -> AddressType.PRIVATE
                first == 192 && second == 168 -> AddressType.PRIVATE
                else -> AddressType.PUBLIC
            }
        }

        val firstByte = address.shiftRight(120).toInt()
        return when {
            address == BigInteger.ZERO -> AddressType.UNSPECIFIED
            address == BigInteger.ONE -> AddressType.LOOPBACK
            firstByte == 0xFF -> AddressType.MULTICAST
            firstByte == 0xFE && address.shiftRight(112).and(BigInteger.valueOf(0xFF)).toInt() in 0x80..0xBF ->
                AddressType.LINK_LOCAL

            firstByte == 0xFC || firstByte == 0xFD -> AddressType.UNIQUE_LOCAL
            firstByte == 0x20 && address.shiftRight(116).and(BigInteger.valueOf(0xF)).toInt() in 0..3 ->
                AddressType.GLOBAL

            else -> AddressType.PUBLIC
        }
    }

    /** Clase clásica de IPv4; IPv6 no tiene clases. */
    fun ipClass(address: BigInteger, version: Int): String {
        if (version == 6) return "IPv6"
        val first = address.shiftRight(24).toInt()
        return when {
            first == 0 -> "Reservada"
            first in 1..126 -> "A"
            first == 127 -> "Loopback"
            first in 128..191 -> "B"
            first in 192..223 -> "C"
            first in 224..239 -> "D (multicast)"
            else -> "E (experimental)"
        }
    }

    /** Conteo con separadores de miles: «18.446.744.073.709.551.616». */
    fun formatCount(value: BigInteger): String {
        val digits = value.toString()
        return digits.reversed().chunked(3).joinToString(".").reversed()
    }

    fun format(value: BigInteger, version: Int): String =
        if (version == 4) formatIpv4(value) else formatIpv6(value)

    private fun parseAddress(text: String, version: Int): BigInteger? =
        if (version == 4) parseIpv4(text) else parseIpv6(text)

    private fun parsePrefix(text: String, version: Int): Int? {
        val bits = if (version == 4) 32 else 128
        text.toIntOrNull()?.let { prefix -> return prefix.takeIf { it in 0..bits } }

        // Máscara escrita como dirección: 255.255.255.0.
        if (version == 4) {
            val mask = parseIpv4(text) ?: return null
            val binary = mask.toString(2)
            if ("01" in binary) return null
            return binary.count { char -> char == '1' }
        }
        return null
    }

    private fun maskOf(bits: Int, prefix: Int): BigInteger {
        if (prefix <= 0) return BigInteger.ZERO
        if (prefix >= bits) return fullMask(bits)
        return fullMask(bits).shiftRight(bits - prefix).shiftLeft(bits - prefix)
    }

    private fun fullMask(bits: Int): BigInteger =
        BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE)

    private fun parseIpv4(text: String): BigInteger? {
        val parts = text.split('.')
        if (parts.size != 4) return null

        var value = BigInteger.ZERO
        parts.forEach { part ->
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255 || part.length > 3) return null
            value = value.shiftLeft(8).add(BigInteger.valueOf(octet.toLong()))
        }
        return value
    }

    private fun parseIpv6(text: String): BigInteger? {
        val clean = text.trim()
        if (clean.isEmpty() || clean.contains('%')) return null

        val halves = clean.split("::")
        if (halves.size > 2) return null

        val left = halves[0].split(":").filter { group -> group.isNotEmpty() }
        val right = if (halves.size == 2) {
            halves[1].split(":").filter { group -> group.isNotEmpty() }
        } else {
            emptyList()
        }

        if (halves.size == 1 && left.size != 8) return null
        if (left.size + right.size > 8) return null
        // Con «::» hay que comprimir al menos un grupo.
        if (halves.size == 2 && left.size + right.size == 8) return null

        val groups = left + List(8 - left.size - right.size) { "0" } + right
        var value = BigInteger.ZERO
        groups.forEach { group ->
            if (group.length !in 1..4) return null
            if (group.any { char -> char.digitToIntOrNull(16) == null }) return null
            value = value.shiftLeft(16).add(BigInteger.valueOf(group.toLong(16)))
        }
        return value
    }

    private fun formatIpv4(value: BigInteger): String = buildString {
        append(value.shiftRight(24).and(BigInteger.valueOf(0xFF)))
        append('.')
        append(value.shiftRight(16).and(BigInteger.valueOf(0xFF)))
        append('.')
        append(value.shiftRight(8).and(BigInteger.valueOf(0xFF)))
        append('.')
        append(value.and(BigInteger.valueOf(0xFF)))
    }

    private fun formatIpv6(value: BigInteger): String {
        val groups = LongArray(8) { index ->
            value.shiftRight((7 - index) * 16).and(BigInteger.valueOf(0xFFFF)).toLong()
        }

        var bestStart = -1
        var bestLength = 0
        var index = 0
        while (index < 8) {
            if (groups[index] == 0L) {
                val start = index
                while (index < 8 && groups[index] == 0L) index++
                val length = index - start
                if (length > bestLength) {
                    bestLength = length
                    bestStart = start
                }
            } else {
                index++
            }
        }

        val hex = groups.map { group -> group.toString(16) }
        return if (bestLength >= 2) {
            val before = hex.subList(0, bestStart).joinToString(":")
            val after = hex.subList(bestStart + bestLength, 8).joinToString(":")
            "$before::$after"
        } else {
            hex.joinToString(":")
        }
    }
}
