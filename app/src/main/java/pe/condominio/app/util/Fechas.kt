package pe.condominio.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Utilidades de fecha/hora con el mismo formato que usa el prototipo web. */
object Fechas {
    private val formatoFechaHora: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val formatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val formatoHoraDb: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun ahora(): String = LocalDateTime.now().format(formatoFechaHora)

    fun hoy(): String = LocalDate.now().format(formatoFecha)

    fun hoyMasDias(dias: Long): String = LocalDate.now().plusDays(dias).format(formatoFecha)

    /** Hora exacta para marcar una tarea del checklist. */
    fun horaActual(): String = LocalDateTime.now().format(formatoHora)

    /** Hora con segundos para columnas time de Postgres. */
    fun horaActualDb(): String = LocalTime.now().format(formatoHoraDb)

    /** Marca de tiempo ISO-8601 (UTC) para las fotos. */
    fun ahoraIso(): String = Instant.now().toString()

    fun parseFechaHora(texto: String): Instant? = runCatching {
        LocalDateTime.parse(texto.trim(), formatoFechaHora)
            .atZone(ZoneId.systemDefault())
            .toInstant()
    }.getOrNull()

    fun parseFecha(texto: String): Instant? = runCatching {
        LocalDate.parse(texto.trim())
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
    }.getOrNull()

    /** Acepta marcas de tiempo de Supabase (Z u offset +00:00). */
    fun parseIso(texto: String): Instant? = try {
        Instant.parse(texto.trim())
    } catch (_: Exception) {
        runCatching { OffsetDateTime.parse(texto.trim()).toInstant() }.getOrNull()
    }

    /** Convierte un timestamptz de Supabase a "yyyy-MM-dd HH:mm" en hora local. */
    fun aFechaHoraVisible(iso: String): String {
        val instant = parseIso(iso) ?: return iso.take(16).replace('T', ' ')
        return instant.atZone(ZoneId.systemDefault()).toLocalDateTime().format(formatoFechaHora)
    }

    /** Convierte un timestamptz de Supabase a "yyyy-MM-dd" en hora local. */
    fun aFechaVisible(iso: String): String {
        val instant = parseIso(iso) ?: return iso.take(10)
        return instant.atZone(ZoneId.systemDefault()).toLocalDate().format(formatoFecha)
    }

    /** Normaliza una hora de Postgres ("17:00:00") a "17:00" para la interfaz. */
    fun horaVisible(texto: String): String = texto.trim().take(5)

    /** Valida "HH:MM" o "HH:MM:SS" y devuelve el valor para una columna time. */
    fun horaParaDb(texto: String): String? {
        val limpio = texto.trim()
        return when {
            Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(limpio) -> "$limpio:00"
            Regex("^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$").matches(limpio) -> limpio
            else -> null
        }
    }

    /** Normaliza una fecha de Postgres ("2026-12-15" o ISO) a "yyyy-MM-dd". */
    fun fechaParaDb(texto: String): String? {
        val limpio = texto.trim()
        return if (esFechaValida(limpio)) limpio else null
    }

    fun esFechaValida(texto: String): Boolean = runCatching {
        LocalDate.parse(texto.trim())
    }.isSuccess
}
