package com.alexandersv010.asvtools.feature.networktools.whois

import com.alexandersv010.asvtools.feature.networktools.publicip.PublicIpMath
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** Objetivo de la consulta whois. */
sealed interface WhoisTarget {
    data class Domain(val value: String) : WhoisTarget
    data class Ip(val value: String) : WhoisTarget
}

/** Fecha de un evento RDAP. */
data class RdapEvent(val action: String, val date: String?)

/** Contacto o entidad de la respuesta. */
data class RdapEntity(val role: String?, val name: String?)

/** Respuesta RDAP ya ordenada. */
data class RdapRecord(
    val kind: String,
    val handle: String?,
    val name: String?,
    val country: String?,
    val statuses: List<String>,
    val nameservers: List<String>,
    val events: List<RdapEvent>,
    val entities: List<RdapEntity>,
    val startAddress: String?,
    val endAddress: String?,
    val ipVersion: String?,
    val raw: String,
) {
    /** Primer contacto con el rol pedido (por ejemplo, «registrar»). */
    fun entityFor(role: String): RdapEntity? =
        entities.firstOrNull { entity -> entity.role?.contains(role, ignoreCase = true) == true }

    fun eventDate(action: String): String? =
        events.firstOrNull { event -> event.action == action }?.date
}

/**
 * Lógica pura del whois/RDAP.
 *
 * Valida el objetivo, parsea la respuesta JSON a bloques legibles y formatea
 * las fechas en español. No usa Android, así que se prueba en la JVM.
 */
object WhoisMath {

    private val DOMAIN = Regex(
        """^(?=.{1,253}$)([a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\.)+[a-zA-Z]{2,63}$""",
    )

    private val MONTHS = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic",
    )

    /** Convierte el texto del campo en dominio o IP, o null si no vale. */
    fun target(text: String): WhoisTarget? {
        val clean = text.trim()
        if (clean.isEmpty() || clean.contains(' ') || clean.contains('/')) return null

        if (PublicIpMath.isIpv4(clean) || PublicIpMath.isIpv6(clean)) {
            return WhoisTarget.Ip(clean)
        }
        val domain = clean.lowercase().trimEnd('.')
        return if (isValidDomain(domain)) WhoisTarget.Domain(domain) else null
    }

    fun isValidDomain(text: String): Boolean {
        val clean = text.trim().trimEnd('.').lowercase()
        if (!DOMAIN.matches(clean)) return false
        return clean.split('.').all { label -> label.isNotEmpty() && label.length <= 63 }
    }

    /** Fecha ISO 8601 a «14 ago 1995»; null si no se puede leer. */
    fun formatDate(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        val clean = iso.trim()

        val date = runCatching {
            OffsetDateTime.parse(clean).toLocalDate()
        }.recoverCatching {
            Instant.parse(clean).atZone(ZoneOffset.UTC).toLocalDate()
        }.recoverCatching {
            LocalDate.parse(clean)
        }.getOrNull() ?: return null

        val month = MONTHS[date.monthValue - 1]
        return "${date.dayOfMonth} $month ${date.year}"
    }

    /**
     * Parsea una respuesta RDAP.
     *
     * Acepta dominios y redes IP. Los campos que falten quedan en null o en
     * listas vacías; la respuesta en bruto se conserva para mostrarla.
     */
    fun parse(raw: String): RdapRecord? {
        val root = RdapJsonParser.parse(raw) as? JsonValue.Obj ?: return null
        val kind = root.string("objectClassName") ?: inferKind(root)
        if (kind == null) return null

        val entities = root.objects("entities").map { entity ->
            RdapEntity(
                role = entity.stringList("roles").firstOrNull(),
                name = entityName(entity),
            )
        }

        val events = root.objects("events").map { event ->
            RdapEvent(
                action = event.string("eventAction").orEmpty(),
                date = event.string("eventDate"),
            )
        }

        return RdapRecord(
            kind = kind,
            handle = root.string("handle"),
            name = root.string("ldhName") ?: root.string("name"),
            country = root.string("country"),
            statuses = root.stringList("status"),
            nameservers = root.objects("nameservers")
                .mapNotNull { server -> server.string("ldhName") ?: server.string("unicodeName") },
            events = events.filter { event -> event.action.isNotBlank() },
            entities = entities,
            startAddress = root.string("startAddress"),
            endAddress = root.string("endAddress"),
            ipVersion = root.string("ipVersion"),
            raw = raw,
        )
    }

    private fun inferKind(root: JsonValue.Obj): String? = when {
        root.fields.containsKey("startAddress") || root.fields.containsKey("endAddress") -> "ip network"
        root.fields.containsKey("ldhName") || root.fields.containsKey("nameservers") -> "domain"
        else -> null
    }

    /** Nombre del contacto dentro de vCard: entrada «fn» del arreglo. */
    private fun entityName(entity: JsonValue.Obj): String? {
        val vcard = entity.fields["vcardArray"] as? JsonValue.Arr ?: return null
        val entries = (vcard.items.getOrNull(1) as? JsonValue.Arr)?.items ?: return null

        entries.forEach { entry ->
            val fields = (entry as? JsonValue.Arr)?.items ?: return@forEach
            val key = (fields.getOrNull(0) as? JsonValue.Str)?.value
            if (key == "fn") {
                val value = (fields.getOrNull(3) as? JsonValue.Str)?.value
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }
}
