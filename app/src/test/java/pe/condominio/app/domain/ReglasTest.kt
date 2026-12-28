package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.MantenimientoDetalle
import pe.condominio.app.data.model.MonedaLavanderia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import java.time.LocalDate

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

        assertTrue(admin.rol.puedeLiquidarMonedasLavanderia())
        assertTrue(admin.rol.puedeResolverDanos())
        assertTrue(admin.rol.puedePublicarMedidores())
        assertFalse(admin.rol.puedeRegistrarMedidores())
        assertFalse(admin.rol.puedeGestionarDirectorio())
        assertTrue(admin.rol.puedeGestionarPadron())
        assertTrue(conserje.rol.puedeRegistrarMedidores())
        assertTrue(conserje.rol.puedeGestionarDirectorio())
        assertTrue(conserje.rol.puedeGestionarPadron())
        assertFalse(propietario101.rol.puedeGestionarPadron())
        assertFalse(Rol.INQUILINO.puedeGestionarPadron())
        assertFalse(propietario101.rol.puedeGestionarDirectorio())
        assertFalse(admin.rol.puedeGestionarPaquetes())
        assertFalse(admin.rol.puedeAutorizarRecojoPaquete())
        assertFalse(admin.rol.puedeGestionarReglamento())
        assertFalse(admin.rol.puedeGestionarTelefonosEmergencia())
        assertFalse(admin.rol.puedeRegistrarMonedasLavanderia())
        assertFalse(admin.rol.puedeReportarDanos())
        assertFalse(admin.rol.puedeRegistrarMantenimientoDetalle())

        assertTrue(conserje.rol.puedeGestionarReglamento())
        assertTrue(conserje.rol.puedeGestionarTelefonosEmergencia())
        assertTrue(conserje.rol.puedeRegistrarMonedasLavanderia())
        assertFalse(conserje.rol.puedeLiquidarMonedasLavanderia())
        assertTrue(conserje.rol.puedeReportarDanos())
        assertFalse(conserje.rol.puedeResolverDanos())
        assertTrue(conserje.rol.puedeRegistrarMantenimientoDetalle())
        assertTrue(conserje.rol.puedeGestionarLocalesComerciales())
        assertFalse(conserje.rol.puedeAutorizarRecojoPaquete())

        assertTrue(propietario101.rol.puedeAutorizarRecojoPaquete())
        assertFalse(propietario101.rol.puedeRegistrarMonedasLavanderia())
        assertFalse(propietario101.rol.puedeGestionarReglamento())
        assertFalse(propietario101.rol.puedeReportarDanos())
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
    fun `distancia al edificio usa haversine y formatea metros o kilometros`() {
        assertEquals(0.0, distanciaMetros(-12.3335, -76.8245, -12.3335, -76.8245), 0.001)
        val aprox = distanciaMetros(-12.3335, -76.8245, -12.3435, -76.8245)
        assertEquals(1112.0, aprox, 8.0)
        assertEquals("0 m", formatearDistancia(0.4))
        assertEquals("850 m", formatearDistancia(850.0))
        assertEquals("1.25 km", formatearDistancia(1250.0))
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
    fun `incidencias privadas solo para admin y autor o su departamento`() {
        val incidencia = demo.incidencias.first()
        assertTrue(demo.incidenciasVisibles(admin).any { it.id == incidencia.id })
        assertTrue(demo.incidenciasVisibles(conserje).isEmpty())
        assertTrue(demo.incidenciasVisibles(propietario101).any { it.id == incidencia.id })
        assertTrue(demo.incidenciasVisibles(propietario102).isEmpty())

        val inquilino101 = Usuario(
            id = "u-test-inq",
            nombre = "Inquilino 101",
            email = "inq101@edificio.pe",
            password = "",
            rol = Rol.INQUILINO,
            depto = "101",
        )
        assertTrue(demo.incidenciasVisibles(inquilino101).any { it.id == incidencia.id })
    }

    @Test
    fun `periodo de corte de lavanderia va del 13 al 12`() {
        val antesDel12 = periodoCorte(LocalDate.of(2026, 12, 5))
        assertEquals(LocalDate.of(2026, 11, 13), antesDel12.inicio)
        assertEquals(LocalDate.of(2026, 12, 12), antesDel12.fin)

        val despuesDel12 = periodoCorte(LocalDate.of(2026, 12, 13))
        assertEquals(LocalDate.of(2026, 12, 13), despuesDel12.inicio)
        assertEquals(LocalDate.of(2027, 1, 12), despuesDel12.fin)
    }

    @Test
    fun `monedas de lavanderia visibles por rol y pendientes por departamento`() {
        assertEquals(demo.monedasLavanderia.size, demo.monedasLavanderiaVisibles(admin).size)
        assertTrue(demo.monedasLavanderiaVisibles(propietario101).all { it.depto == "101" })
        assertTrue(demo.monedasLavanderiaVisibles(propietario102).all { it.depto == "102" })
        val inquilino = Usuario("u-inq-mon", "Inquilino", "i@edificio.pe", "", Rol.INQUILINO, "101")
        assertTrue(demo.monedasLavanderiaVisibles(inquilino).isEmpty())
        assertTrue(demo.monedasLavanderia.monedasPendientes("101") > 0)
    }

    @Test
    fun `enPeriodo filtra monedas dentro del corte 13 al 12`() {
        val corte = PeriodoCorte(LocalDate.of(2026, 11, 13), LocalDate.of(2026, 12, 12))
        val lista = listOf(
            MonedaLavanderia(id = 1, depto = "101", cantidad = 3, fecha = "2026-11-12 23:00"),
            MonedaLavanderia(id = 2, depto = "101", cantidad = 2, fecha = "2026-11-13 08:00"),
            MonedaLavanderia(id = 3, depto = "102", cantidad = 4, fecha = "2026-12-12 10:00"),
            MonedaLavanderia(id = 4, depto = "102", cantidad = 1, fecha = "2026-12-13 00:01"),
        )
        assertEquals(listOf(2L, 3L), lista.enPeriodo(corte).map { it.id })
    }

    @Test
    fun `ultimas 20 entradas de paquetes quedan descendentes`() {
        val lista = (1..25).map {
            Paquete(
                id = it.toLong(),
                depto = "101",
                remitente = "Remitente $it",
                descripcion = "",
                fecha = "2026-12-27 10:00",
                registradoPor = "Conserje",
            )
        }
        val ultimas = lista.ultimas20()
        assertEquals(20, ultimas.size)
        assertEquals(25L, ultimas.first().id)
        assertEquals(6L, ultimas.last().id)
    }

    @Test
    fun `alerta de extintores vence o avisa dentro de 30 dias`() {
        val control = MantenimientoDetalle(
            id = 99,
            categoria = "Extintores",
            servicio = "EXTINTORES_RECARGA",
            detalle = "Extintor 10 kg · PQS ABC",
            fecha = "2026-01-10",
            proximaRecarga = "2027-01-10",
        )
        val data = demo.copy(mantenimientosDetalle = demo.mantenimientosDetalle + control)
        assertTrue(data.alertaExtintores(LocalDate.of(2026, 12, 27), 30) != null)
        assertTrue(data.alertaExtintores(LocalDate.of(2026, 11, 1), 30) == null)
        val texto = Catalogos.mantenimientosTecnicos
        assertEquals(18, texto.size)
        assertEquals(11, Catalogos.camarasVigilancia.size)
        assertTrue(Catalogos.camarasVigilancia.contains("DVR"))
        assertTrue(Catalogos.rubrosComerciales.any { it.first == "COMIDA_RESTAURANTES" })
        assertTrue(Catalogos.rubrosComerciales.any { it.first == "ABASTOS_BODEGAS" })
    }

    @Test
    fun `directorio mide distancia desde el edificio y tolera locales sin coordenadas`() {
        val conCoords = demo.directorio.first { it.latitud != null && it.longitud != null }
        val distancia = demo.distanciaAlEdificio(conCoords)
        assertTrue(distancia != null && distancia > 0.0)
        val sinCoords = conCoords.copy(latitud = null, longitud = null)
        assertEquals(null, demo.distanciaAlEdificio(sinCoords))
    }
}
