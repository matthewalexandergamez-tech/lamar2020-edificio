package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Visita
import pe.condominio.app.util.WhatsApp
import kotlin.random.Random

class PaseRapidoTest {
    private val demo = SeedData.crear()

    @Test
    fun `genera codigo de 4 digitos que evita los activos`() {
        val ocupados = setOf("0000", "0001", "0002")
        repeat(50) { semilla ->
            val codigo = generarCodigoAcceso(ocupados, Random(semilla))
            assertEquals(4, codigo.length)
            assertTrue(codigo.all { it.isDigit() })
            assertFalse(codigo in ocupados)
        }
    }

    @Test
    fun `solo los pases programados o dentro del edificio reservan su codigo`() {
        fun visita(id: Long, estado: EstadoAcceso, codigo: String) = Visita(
            id = id,
            visitante = "Invitado $id",
            depto = "101",
            fecha = "2026-12-28 10:00",
            estado = estado,
            codigoAcceso = codigo,
        )

        val activos = listOf(
            visita(1, EstadoAcceso.PROGRAMADO, "4821"),
            visita(2, EstadoAcceso.EN_EDIFICIO, "7350"),
            visita(3, EstadoAcceso.RETIRADO, "1111"),
            visita(4, EstadoAcceso.PROGRAMADO, ""),
            visita(5, EstadoAcceso.EN_EDIFICIO, "12"),
        ).codigosActivos()

        assertEquals(setOf("4821", "7350"), activos)
    }

    @Test
    fun `mensaje de aviso de paquete coincide con la plantilla`() {
        val mensaje = mensajeAvisoPaquete(
            nombre = "María Torres",
            tipo = TipoPaquete.PAQUETE,
            condicion = CondicionPaquete.PERECIBLE,
            depto = "101",
        )
        assertEquals(
            "Hola María Torres, te informamos desde portería de La Mar 2020 que acaba de llegar un " +
                "Paquete (Perecible) para el Depto. 101.",
            mensaje,
        )
        val noPerecible = mensajeAvisoPaquete(
            nombre = "Carlos Ruiz",
            tipo = TipoPaquete.CORRESPONDENCIA,
            condicion = CondicionPaquete.NO_PERECIBLE,
            depto = "102",
        )
        assertTrue(noPerecible.contains("un Correspondencia (No perecible) para el Depto. 102."))
    }

    @Test
    fun `mensaje de aviso de visita coincide con la plantilla`() {
        val mensaje = mensajeAvisoVisita(
            nombre = "María Torres",
            visitante = "Juan Pérez",
            depto = "101",
        )
        assertEquals(
            "Hola María Torres, está en recepción de La Mar 2020 Juan Pérez solicitando ingreso " +
                "al Depto. 101. ¿Confirmas su pase?",
            mensaje,
        )
    }

    @Test
    fun `mensaje de pase rapido incluye codigo y datos de la visita`() {
        val visita = Visita(
            id = 9,
            visitante = "Juan Pérez",
            depto = "101",
            fecha = "2026-12-28 18:00",
            tipo = TipoAcceso.VISITA_RESIDENTE,
            estado = EstadoAcceso.PROGRAMADO,
            autorizadoPor = "María Torres",
            programadoPara = "2026-12-28 18:00",
            codigoAcceso = "4821",
        )
        val mensaje = mensajePaseRapido(visita)
        assertTrue(mensaje.contains("Código de acceso: 4821"))
        assertTrue(mensaje.contains("Departamento: 101"))
        assertTrue(mensaje.contains("Autoriza: María Torres"))
    }

    @Test
    fun `contacto whatsapp prioriza al residente indicado y luego al propietario`() {
        val preferido = demo.contactoWhatsAppDe("101", "Pedro Torres")
        assertNotNull(preferido)
        assertEquals("Pedro Torres", preferido?.nombre)
        assertEquals("999 111 222", preferido?.numero)

        val inquilino = demo.contactoWhatsAppDe("101", "Lucía Ramos")
        assertEquals("Lucía Ramos", inquilino?.nombre)
        assertEquals("986 333 444", inquilino?.numero)

        val fallback = demo.contactoWhatsAppDe("101", "Nombre Inexistente")
        assertEquals("María Torres", fallback?.nombre)
        assertEquals("987 654 321", fallback?.numero)

        assertNull(demo.contactoWhatsAppDe("999"))
    }

    @Test
    fun `normaliza numeros peruanos para wa me`() {
        assertEquals("51987654321", WhatsApp.normalizarNumero("987 654 321"))
        assertEquals("51987654321", WhatsApp.normalizarNumero("+51 987 654 321"))
        assertEquals("51987100200", WhatsApp.normalizarNumero("51987100200"))
        assertEquals("", WhatsApp.normalizarNumero("sin numero"))
    }
}
