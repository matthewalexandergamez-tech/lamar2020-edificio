package pe.condominio.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.domain.fotoVencida
import java.time.Instant

class FechasTest {
    @Test
    fun `parseIso acepta timestamps con offset de Supabase`() {
        val conOffset = Fechas.parseIso("2026-12-15T12:00:00.123456+00:00")
        assertEquals(Instant.parse("2026-12-15T12:00:00.123456Z"), conOffset)

        val conZ = Fechas.parseIso("2026-12-15T12:00:00Z")
        assertEquals(Instant.parse("2026-12-15T12:00:00Z"), conZ)
    }

    @Test
    fun `foto con timestamp offset tambien vence a los 15 dias`() {
        val ahora = Instant.parse("2026-12-15T12:00:00Z")
        val vieja = FotoIncidencia("vieja.jpg", "2026-11-20T10:00:00+00:00")
        assertTrue(fotoVencida(vieja, "2026-11-20", ahora))
    }

    @Test
    fun `normaliza horas de Postgres y valida HH MM`() {
        assertEquals("17:00", Fechas.horaVisible("17:00:00"))
        assertEquals("17:00:00", Fechas.horaParaDb("17:00"))
        assertEquals("17:05:30", Fechas.horaParaDb("17:05:30"))
        assertNull(Fechas.horaParaDb("25:00"))
        assertNull(Fechas.horaParaDb("17"))
    }

    @Test
    fun `valida fechas para columnas date`() {
        assertEquals("2026-12-15", Fechas.fechaParaDb("2026-12-15"))
        assertTrue(Fechas.esFechaValida("2026-02-28"))
        assertFalse(Fechas.esFechaValida("2026-02-30"))
        assertNull(Fechas.fechaParaDb("15/12/2026"))
    }
}
