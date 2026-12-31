package pe.condominio.app.util

import java.util.Locale

data class Coordenadas(val latitud: Double, val longitud: Double)

/**
 * Extrae un par latitud/longitud desde texto pegado de Google Maps:
 * "-12.333512, -76.824589", URLs con "@-12.3335,-76.8245,17z",
 * enlaces con "?q=-12.3335,-76.8245" o embebidos "!3d-12.3335!4d-76.8245".
 */
object CoordenadasGoogle {
    private val EMBEBIDAS = Regex("""!3d(-?\d{1,3}(?:\.\d+)?)!4d(-?\d{1,3}(?:\.\d+)?)""")
    private val COMA = Regex("""(-?\d{1,3}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)""")
    private val ESPACIO = Regex("""(-?\d{1,3}(?:\.\d+)?)\s+(-?\d{1,3}(?:\.\d+)?)""")

    fun parsear(texto: String?): Coordenadas? {
        val raw = texto?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val decodificado = raw
            .replace("%2C", ",", ignoreCase = true)
            .replace("%2c", ",")
        val candidatos = listOfNotNull(
            EMBEBIDAS.find(decodificado),
            COMA.find(decodificado),
            ESPACIO.find(decodificado),
        )
        for (m in candidatos) {
            val lat = m.groupValues[1].toDoubleOrNull() ?: continue
            val lng = m.groupValues[2].toDoubleOrNull() ?: continue
            if (lat in -90.0..90.0 && lng in -180.0..180.0) {
                return Coordenadas(lat, lng)
            }
        }
        return null
    }

    fun formatear(valor: Double): String = String.format(Locale.US, "%.6f", valor)
}
