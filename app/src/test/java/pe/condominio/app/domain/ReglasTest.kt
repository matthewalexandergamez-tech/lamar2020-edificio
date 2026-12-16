package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Rol
import java.time.Instant
import java.time.temporal.ChronoUnit

class ReglasTest {
    private val demo = SeedData.crear()
    private val admin = demo.usuarios.first { it.email == "admin@edificio.pe" }
    private val conserje = demo.usuarios.first { it.email == "conserje@edificio.pe" }
    private val propietario101 = demo.usuarios.first { it.email == "propietario@edificio.pe" }
    private val propietario102 = demo.usuarios.first { it.email == "cruiz@edificio.pe" }

    @Test
    fun `seed contiene las cuentas demo con roles correctos`() {
        assertEquals(Rol.ADMIN, admin.rol)
        assertEquals(Rol.CONSERJE, conserje.rol)
        assertEquals(Rol.PROPIETARIO, propietario101.rol)
        assertEquals("101", propietario101.depto)
        assertEquals("102", propietario102.depto)
        assertEquals(12, demo.departamentos.size)
    }

    @Test
    fun `matriz de permisos por rol`() {
        assertTrue(admin.rol.puedeVerBitacora())
        assertTrue(admin.rol.puedeGestionarUsuarios())
        assertTrue(admin.rol.puedeEditarPlantilla())
        assertTrue(admin.rol.puedeResolverIncidencias())
        assertTrue(admin.rol.puedeGestionarGastos())

        assertTrue(conserje.rol.puedeVerChecklist())
        assertTrue(conserje.rol.puedeGestionarPaquetes())
        assertTrue(conserje.rol.puedeRegistrarVisitas())
        assertTrue(conserje.rol.puedeConfirmarReservas())
        assertFalse(conserje.rol.puedeVerBitacora())
        assertFalse(conserje.rol.puedeGestionarUsuarios())
        assertFalse(conserje.rol.puedeResolverIncidencias())
        assertFalse(conserje.rol.puedeGestionarGastos())

        assertFalse(propietario101.rol.puedeVerChecklist())
        assertFalse(propietario101.rol.puedeGestionarPaquetes())
        assertFalse(propietario101.rol.puedeRegistrarVisitas())
        assertFalse(propietario101.rol.puedeConfirmarReservas())
        assertFalse(propietario101.rol.puedeVerBitacora())
        assertFalse(propietario101.rol.puedeGestionarUsuarios())
    }

    @Test
    fun `propietario solo ve datos de su departamento`() {
        val paquetes101 = demo.paquetesVisibles(propietario101)
        assertEquals(1, paquetes101.size)
        assertEquals("101", paquetes101.single().depto)

        val gastos101 = demo.gastosVisibles(propietario101)
        assertTrue(gastos101.isNotEmpty())
        assertTrue(gastos101.all { it.depto == "101" })

        val gastos102 = demo.gastosVisibles(propietario102)
        assertTrue(gastos102.all { it.depto == "102" })
    }

    @Test
    fun `admin y conserje ven todo el edificio`() {
        assertEquals(demo.paquetes.size, demo.paquetesVisibles(admin).size)
        assertEquals(demo.paquetes.size, demo.paquetesVisibles(conserje).size)
        assertEquals(demo.gastos.size, demo.gastosVisibles(admin).size)
        assertEquals(demo.gastos.size, demo.gastosVisibles(conserje).size)
    }

    @Test
    fun `checklist y bitacora se ocultan al propietario`() {
        assertTrue(demo.eventosVisibles(propietario101).isEmpty())
        assertTrue(demo.checklistVisibles(propietario101).isEmpty())
        assertEquals(demo.eventos.size, demo.eventosVisibles(admin).size)
    }

    @Test
    fun `foto con mas de 15 dias vence y foto reciente no`() {
        val ahora = Instant.parse("2026-12-15T12:00:00Z")
        val vieja = FotoIncidencia("vieja.jpg", ahora.minus(16, ChronoUnit.DAYS).toString())
        val reciente = FotoIncidencia("reciente.jpg", ahora.minus(14, ChronoUnit.DAYS).toString())

        assertTrue(fotoVencida(vieja, "2026-12-01", ahora))
        assertFalse(fotoVencida(reciente, "2026-12-01", ahora))
    }

    @Test
    fun `foto sin timestamp valido usa la fecha de la incidencia`() {
        val ahora = Instant.parse("2026-12-15T12:00:00Z")
        val sinTs = FotoIncidencia("foto.jpg", "fecha-invalida")

        assertTrue(fotoVencida(sinTs, "2026-11-20", ahora))
        assertFalse(fotoVencida(sinTs, "2026-12-10", ahora))
    }
}
