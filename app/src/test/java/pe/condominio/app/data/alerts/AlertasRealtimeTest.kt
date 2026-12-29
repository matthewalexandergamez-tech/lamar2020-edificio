package pe.condominio.app.data.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.remote.CompraDto
import pe.condominio.app.data.remote.PaqueteDto
import pe.condominio.app.data.remote.ReporteDanoDto
import pe.condominio.app.data.remote.ReservaDto
import pe.condominio.app.data.remote.SolicitudReposicionDto
import pe.condominio.app.data.remote.SolicitudServicioDto
import pe.condominio.app.data.remote.VisitaDto

class AlertasRealtimeTest {

    private fun paquete(
        id: Long = 1,
        estado: String = "Recibido",
        condicion: String = "PERECIBLE",
        confirmado: Boolean = false,
    ) = PaqueteDto(
        id = id,
        depto = "101",
        remitente = "Supermercado",
        fecha = "2026-12-28T15:00:00Z",
        estado = estado,
        tipo = "Paquete",
        condicion = condicion,
        confirmadoPorResidente = confirmado,
    )

    @Test
    fun `paquete perecible se destaca y solo avisa a propietarios e inquilinos`() {
        val alerta = ReglasAlertasRealtime.paqueteResidente(paquete(), Rol.PROPIETARIO)
        assertNotNull(alerta)
        assertTrue(alerta!!.titulo.contains("PERECIBLE"))
        assertTrue(alerta.texto.contains("perecible"))
        assertTrue(alerta.texto.contains("Depto. 101"))
        assertEquals("paquete-1", alerta.clave)

        assertNotNull(ReglasAlertasRealtime.paqueteResidente(paquete(), Rol.INQUILINO))
        assertNull(ReglasAlertasRealtime.paqueteResidente(paquete(), Rol.CONSERJE))
        assertNull(ReglasAlertasRealtime.paqueteResidente(paquete(), Rol.ADMIN))
    }

    @Test
    fun `paquete no perecible usa texto normal y no avisa si ya fue confirmado o entregado`() {
        val normal = ReglasAlertasRealtime.paqueteResidente(
            paquete(condicion = "NO_PERECIBLE"),
            Rol.PROPIETARIO,
        )
        assertNotNull(normal)
        assertEquals("Nuevo paquete recibido", normal!!.titulo)
        assertTrue(normal.texto.contains("recogerlo en conserjería"))

        assertNull(ReglasAlertasRealtime.paqueteResidente(paquete(confirmado = true), Rol.PROPIETARIO))
        assertNull(
            ReglasAlertasRealtime.paqueteResidente(
                paquete(estado = "Entregado"),
                Rol.INQUILINO,
            ),
        )
    }

    @Test
    fun `reserva de parrilla avisa aprobacion y cancelacion solo a residentes`() {
        fun reserva(estado: String) = ReservaDto(
            id = 5,
            area = "Parrilla",
            depto = "101",
            fecha = "2027-01-05",
            hora = "18:00:00",
            horaFin = "22:00:00",
            estado = estado,
        )

        val aprobada = ReglasAlertasRealtime.reservaResidente(reserva("Confirmada"), Rol.PROPIETARIO)
        assertNotNull(aprobada)
        assertEquals("Reserva de parrilla aprobada", aprobada!!.titulo)
        assertTrue(aprobada.texto.contains("Parrilla"))
        assertTrue(aprobada.texto.contains("18:00–22:00"))
        assertTrue(aprobada.texto.contains("fue aprobada"))
        assertEquals("reserva-5-Confirmada", aprobada.clave)

        val cancelada = ReglasAlertasRealtime.reservaResidente(reserva("Cancelada"), Rol.INQUILINO)
        assertNotNull(cancelada)
        assertEquals("Reserva de parrilla cancelada", cancelada!!.titulo)
        assertTrue(cancelada.texto.contains("fue cancelada"))

        assertNull(ReglasAlertasRealtime.reservaResidente(reserva("Pendiente"), Rol.PROPIETARIO))
        assertNull(ReglasAlertasRealtime.reservaResidente(reserva("Confirmada"), Rol.CONSERJE))
        assertNull(ReglasAlertasRealtime.reservaResidente(reserva("Confirmada"), Rol.ADMIN))
    }

    @Test
    fun `conserje recibe aviso de visitas y tecnicos pre-registrados por residentes`() {
        val visita = VisitaDto(
            id = 9,
            visitante = "Juan Pérez",
            depto = "101",
            motivo = "Visita familiar",
            fecha = "2026-12-28T15:00:00Z",
            tipo = "Visita residente",
            estado = "Programado",
            autorizadoPor = "María Torres",
            programadoPara = "2026-12-28T18:00:00Z",
            registradoPorRol = "propietario",
        )
        val alerta = ReglasAlertasRealtime.visitaConserje(visita)
        assertNotNull(alerta)
        assertEquals("Visita pre-registrada por residente", alerta!!.titulo)
        assertTrue(alerta.texto.contains("Juan Pérez"))
        assertTrue(alerta.texto.contains("Depto. 101"))
        assertTrue(alerta.texto.contains("María Torres"))
        assertEquals("visita-9", alerta.clave)

        val tecnico = ReglasAlertasRealtime.visitaConserje(
            visita.copy(id = 10, visitante = "Gasfitero", tipo = "Servicio / técnico", registradoPorRol = "inquilino"),
        )
        assertNotNull(tecnico)
        assertEquals("Técnico pre-registrado por residente", tecnico!!.titulo)

        // Registrada por el propio conserje o ya dentro del edificio: no alerta.
        assertNull(ReglasAlertasRealtime.visitaConserje(visita.copy(registradoPorRol = "conserje")))
        assertNull(ReglasAlertasRealtime.visitaConserje(visita.copy(estado = "En edificio")))
    }

    @Test
    fun `conserje recibe aviso de nueva solicitud de servicio del hogar`() {
        val solicitud = SolicitudServicioDto(
            id = 3,
            servicioId = 8,
            servicioNombre = "Gasfitería",
            depto = "202",
            detalle = "Fuga en lavaplatos",
            estado = "Pendiente de contacto",
            fecha = "2026-12-28T15:00:00Z",
            actualizado = "2026-12-28T15:00:00Z",
        )
        val alerta = ReglasAlertasRealtime.solicitudServicioConserje(solicitud)
        assertNotNull(alerta)
        assertEquals("Nueva solicitud de servicio del hogar", alerta!!.titulo)
        assertTrue(alerta.texto.contains("Gasfitería"))
        assertTrue(alerta.texto.contains("Depto. 202"))
        assertTrue(alerta.texto.contains("Fuga en lavaplatos"))

        assertNull(
            ReglasAlertasRealtime.solicitudServicioConserje(
                solicitud.copy(estado = "En coordinación"),
            ),
        )
    }

    @Test
    fun `admin recibe aviso de dano con foto y de reembolso pendiente`() {
        val dano = ReporteDanoDto(
            id = 4,
            objeto = "Luminaria",
            ubicacion = "Pasillo 3",
            fechaReporte = "2026-12-28T15:00:00Z",
            creado = "2026-12-28T15:00:00Z",
            reportadoPorNombre = "Carlos Conserje",
            fotoStoragePath = "uid/danos/foto.jpg",
        )
        val alertaDano = ReglasAlertasRealtime.danoAdmin(dano)
        assertNotNull(alertaDano)
        assertEquals("Equipo dañado reportado", alertaDano!!.titulo)
        assertTrue(alertaDano.texto.contains("Luminaria"))
        assertTrue(alertaDano.texto.contains("Pasillo 3"))
        assertTrue(alertaDano.texto.contains("foto"))
        assertEquals("dano-4", alertaDano.clave)

        assertNull(ReglasAlertasRealtime.danoAdmin(dano.copy(fotoStoragePath = null)))
        assertNull(ReglasAlertasRealtime.danoAdmin(dano.copy(estado = "Reparado")))

        val compra = CompraDto(
            id = 6,
            tipo = "Reembolso conserje",
            concepto = "Focos LED",
            monto = 42.5,
            fecha = "2026-12-28T15:00:00Z",
            estado = "Por pagar",
            registradoPorNombre = "Carlos Conserje",
        )
        val alertaCompra = ReglasAlertasRealtime.compraAdmin(compra)
        assertNotNull(alertaCompra)
        assertEquals("Reembolso pendiente de pago", alertaCompra!!.titulo)
        assertTrue(alertaCompra.texto.contains("Focos LED"))
        assertTrue(alertaCompra.texto.contains("S/ 42.50"))
        assertTrue(alertaCompra.texto.contains("Carlos Conserje"))
        assertEquals("compra-6", alertaCompra.clave)

        assertNull(ReglasAlertasRealtime.compraAdmin(compra.copy(tipo = "Compra directa")))
        assertNull(ReglasAlertasRealtime.compraAdmin(compra.copy(estado = "Pagado")))
    }

    @Test
    fun `admin recibe aviso de solicitud de reposicion y conserje de su estado`() {
        val solicitud = SolicitudReposicionDto(
            id = 12,
            itemId = 3,
            nombreProducto = "Foco LED 9 W",
            categoria = "Piezas y repuestos",
            cantidadSolicitada = 4,
            fecha = "2026-12-28T15:00:00Z",
            estado = "Pendiente",
            solicitadoPorNombre = "Carlos Conserje",
            actualizado = "2026-12-28T15:00:00Z",
        )
        val alertaAdmin = ReglasAlertasRealtime.solicitudReposicionAdmin(solicitud)
        assertNotNull(alertaAdmin)
        assertEquals("Solicitud de reposición de inventario", alertaAdmin!!.titulo)
        assertTrue(alertaAdmin.texto.contains("Foco LED 9 W"))
        assertTrue(alertaAdmin.texto.contains("4 und."))
        assertTrue(alertaAdmin.texto.contains("Piezas y repuestos"))
        assertTrue(alertaAdmin.texto.contains("Carlos Conserje"))
        assertEquals("reposicion-12", alertaAdmin.clave)
        assertEquals("2026-12-28T15:00:00Z", alertaAdmin.ts)

        assertNull(ReglasAlertasRealtime.solicitudReposicionAdmin(solicitud.copy(estado = "Comprado")))
        assertNull(ReglasAlertasRealtime.solicitudReposicionAdmin(solicitud.copy(estado = "Entregado")))

        val comprada = ReglasAlertasRealtime.solicitudReposicionConserje(solicitud.copy(estado = "Comprado"))
        assertNotNull(comprada)
        assertEquals("Reposición: Comprado", comprada!!.titulo)
        assertTrue(comprada.texto.contains("fue marcado como comprado"))
        assertEquals("reposicion-12-Comprado", comprada.clave)

        val entregada = ReglasAlertasRealtime.solicitudReposicionConserje(solicitud.copy(estado = "Entregado"))
        assertNotNull(entregada)
        assertEquals("Reposición: Entregado", entregada!!.titulo)
        assertTrue(entregada.texto.contains("fue marcado como entregado"))
        assertEquals("reposicion-12-Entregado", entregada.clave)

        assertNull(ReglasAlertasRealtime.solicitudReposicionConserje(solicitud))
    }
}
