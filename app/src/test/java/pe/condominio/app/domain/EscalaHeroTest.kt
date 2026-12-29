package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EscalaHeroTest {

    @Test
    fun tarjetaActivaTieneEscalaCompleta() {
        assertEquals(1f, escalaHeroTarjeta(indice = 0, primerVisible = 0, fraccion = 0f), 0.0001f)
        assertEquals(1f, escalaHeroTarjeta(indice = 2, primerVisible = 1, fraccion = 1f), 0.0001f)
    }

    @Test
    fun tarjetaSiguienteSeReduceYSiempreEsPositiva() {
        val actual = escalaHeroTarjeta(indice = 0, primerVisible = 0, fraccion = 0f)
        val siguiente = escalaHeroTarjeta(indice = 1, primerVisible = 0, fraccion = 0f)
        assertTrue(siguiente < actual)
        assertTrue(siguiente >= 0.88f)
        val lejana = escalaHeroTarjeta(indice = 9, primerVisible = 0, fraccion = 0f)
        assertEquals(0.88f, lejana, 0.0001f)
    }

    @Test
    fun fraccionSeLimitaAlRangoValido() {
        val inicio = escalaHeroTarjeta(indice = 1, primerVisible = 0, fraccion = -2f)
        val fin = escalaHeroTarjeta(indice = 1, primerVisible = 0, fraccion = 3f)
        assertEquals(escalaHeroTarjeta(1, 0, 0f), inicio, 0.0001f)
        assertEquals(escalaHeroTarjeta(1, 0, 1f), fin, 0.0001f)
    }
}
