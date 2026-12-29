package pe.condominio.app.domain

import kotlin.math.abs

/**
 * Escala suave de una tarjeta del carrusel Hero según su distancia a la tarjeta
 * activa. [primerVisible] es el índice de la primera tarjeta visible y [fraccion]
 * el avance del scroll entre esa tarjeta y la siguiente (0f..1f).
 */
fun escalaHeroTarjeta(
    indice: Int,
    primerVisible: Int,
    fraccion: Float,
): Float {
    val posicion = primerVisible + fraccion.coerceIn(0f, 1f)
    return (1f - abs(indice - posicion) * 0.07f).coerceIn(0.88f, 1f)
}
