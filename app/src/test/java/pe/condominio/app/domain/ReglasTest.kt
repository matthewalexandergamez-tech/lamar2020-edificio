package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import java.time.Instant
import java.time.LocalDate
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
        assertFalse(admin.rol.puedeEditarPlantilla())
        assertFalse(admin.rol.puedeVerChecklist())
        assertFalse(admin.rol.puedeGestionarInventario())
        assertFalse(admin.rol.puedeVerTrabajosAdicionales())
        assertFalse(admin.rol.puedeVerMantenimientos())
        assertTrue(admin.rol.puedeResolverIncidencias())
        assertTrue(admin.rol.puedeGestionarGastos())
        assertTrue(admin.rol.puedeConfirmarReservas())

        assertTrue(conserje.rol.puedeVerChecklist())
        assertTrue(conserje.rol.puedeEditarPlantilla())
        assertTrue(conserje.rol.puedeGestionarPaquetes())
        assertTrue(conserje.rol.puedeRegistrarVisitas())
        assertTrue(conserje.rol.puedeValidarIngreso())
        assertTrue(conserje.rol.puedePreRegistrarVisitas())
        assertFalse(conserje.rol.puedeConfirmarReservas())
        assertTrue(conserje.rol.puedeRegistrarEntregaReserva())
        assertFalse(conserje.rol.puedeVerBitacora())
        assertFalse(conserje.rol.puedeGestionarUsuarios())
        assertTrue(conserje.rol.puedeCrearUsuarios())
        assertFalse(conserje.rol.puedeGestionarCompras())
        assertTrue(conserje.rol.puedeRegistrarReembolso())
        assertTrue(conserje.rol.puedeGestionarInventario())
        assertTrue(conserje.rol.puedeVerTrabajosAdicionales())
        assertTrue(conserje.rol.puedeVerMantenimientos())
        assertFalse(conserje.rol.puedeResolverIncidencias())
        assertFalse(conserje.rol.puedeGestionarGastos())
        assertFalse(conserje.rol.puedeConfirmarRecepcionPaquete())

        assertFalse(propietario101.rol.puedeVerChecklist())
        assertFalse(propietario101.rol.puedeGestionarPaquetes())
        assertFalse(propietario101.rol.puedeRegistrarVisitas())
        assertTrue(propietario101.rol.puedePreRegistrarVisitas())
        assertTrue(propietario101.rol.puedeConfirmarRecepcionPaquete())
        assertFalse(propietario101.rol.puedeValidarIngreso())
        assertFalse(propietario101.rol.puedeConfirmarReservas())
        assertFalse(propietario101.rol.puedeVerBitacora())
        assertFalse(propietario101.rol.puedeGestionarUsuarios())
        assertFalse(propietario101.rol.puedeGestionarInventario())
        assertFalse(propietario101.rol.puedeVerTrabajosAdicionales())
        assertFalse(propietario101.rol.puedeVerMantenimientos())
        assertFalse(propietario101.rol.puedeRegistrarMedidores())
        assertTrue(propietario101.rol.puedeVerMedidores())
        assertTrue(admin.rol.puedeConfirmarReservas())
        assertFalse(Rol.INQUILINO.puedeVerCuotas())
        assertFalse(Rol.INQUILINO.puedeVerMedidores())
        assertTrue(Rol.INQUILINO.puedeSolicitarServicios())
        assertTrue(Rol.INQUILINO.puedePreRegistrarVisitas())
        assertTrue(Rol.INQUILINO.puedeConfirmarRecepcionPaquete())
        assertFalse(Rol.INQUILINO.puedeVerChecklist())
    }

    @Test
    fun `catalogo de reservas solo permite Parrilla Azotea`() {
        assertEquals(listOf("Parrilla / Azotea"), pe.condominio.app.data.model.Catalogos.areasComunes)
        assertTrue(demo.reservas.all { it.area in pe.condominio.app.data.model.Catalogos.areasComunes })
    }

    @Test
    fun `padron con multiples integrantes y helpers de destinatarios`() {
        assertEquals(3, demo.cantidadIntegrantes("101"))
        assertTrue(demo.integrantesDe("101").size >= 2)
        val destinatarios101 = demo.destinatariosDe("101")
        assertTrue("María Torres" in destinatarios101)
        assertTrue("Lucía Ramos" in destinatarios101)
        assertTrue(demo.tieneInquilinoVigente("101"))
        assertFalse(demo.tieneInquilinoVigente("102"))
        assertEquals(null, demo.fotoPrincipalDe("101"))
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
        assertTrue(demo.gastosVisibles(conserje).isEmpty())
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
    fun `inquilino vigente respeta fechas y estado activo`() {
        val hoy = LocalDate.of(2026, 12, 16)
        val base = Inquilino(
            id = 1L,
            depto = "101",
            nombre = "Prueba",
            email = "prueba@edificio.pe",
            fechaInicio = "2026-12-01",
            fechaFin = "2026-12-20",
        )
        assertTrue(base.vigente(hoy))
        assertTrue(base.copy(fechaFin = "2026-12-16").vigente(hoy))
        assertFalse(base.copy(fechaFin = "2026-12-15").vigente(hoy))
        assertFalse(base.copy(activo = false).vigente(hoy))
    }

    @Test
    fun `inquilino solo ve datos de su departamento y no cuotas ni medidores`() {
        val inquilino = Usuario(
            id = "u5",
            nombre = "Inquilino Demo",
            email = "inquilino@edificio.pe",
            password = "",
            rol = Rol.INQUILINO,
            depto = "101",
        )
        assertTrue(demo.gastosVisibles(inquilino).isEmpty())
        assertTrue(demo.medidoresVisibles(inquilino).isEmpty())
        assertTrue(demo.paquetesVisibles(inquilino).all { it.depto == "101" })
        assertTrue(demo.visitasVisibles(inquilino).all { it.depto == "101" })
        assertTrue(demo.reservasVisibles(inquilino).all { it.depto == "101" })
        assertTrue(demo.comprasVisibles(inquilino).isEmpty())
        assertTrue(demo.inquilinosVisibles(inquilino).all { it.depto == "101" })
    }

    @Test
    fun `propietario solo ve historial de agua de su depto y compras no`() {
        val medidores = demo.medidoresVisibles(propietario101)
        assertTrue(medidores.all { it.tipo == TipoMedidor.AGUA_DEPTO && it.depto == "101" })
        assertTrue(demo.comprasVisibles(propietario101).isEmpty())
        assertTrue(demo.inquilinosVisibles(propietario101).all { it.depto == "101" })
    }

    @Test
    fun `compras visibles para conserje solo son reembolsos y admin ve todas`() {
        val comprasConserje = demo.comprasVisibles(conserje)
        assertTrue(comprasConserje.all { it.tipo == TipoCompra.REEMBOLSO_CONSERJE })
        assertEquals(demo.compras.size, demo.comprasVisibles(admin).size)
        assertEquals(demo.inquilinos.size, demo.inquilinosVisibles(admin).size)
    }

    @Test
    fun `foto sin timestamp valido usa la fecha de la incidencia`() {
        val ahora = Instant.parse("2026-12-15T12:00:00Z")
        val sinTs = FotoIncidencia("foto.jpg", "fecha-invalida")

        assertTrue(fotoVencida(sinTs, "2026-11-20", ahora))
        assertFalse(fotoVencida(sinTs, "2026-12-10", ahora))
    }
}
