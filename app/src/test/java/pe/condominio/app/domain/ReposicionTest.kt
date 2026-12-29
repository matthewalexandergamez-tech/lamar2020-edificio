package pe.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.CategoriaInventario
import pe.condominio.app.data.model.EstadoFisico
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudReposicion
import pe.condominio.app.data.model.VinculoInventarioCompra

class ReposicionTest {
    private val demo = SeedData.crear()
    private val admin = demo.usuarios.first { it.email == "admin@edificio.pe" }
    private val conserje = demo.usuarios.first { it.email == "conserje@edificio.pe" }
    private val propietario = demo.usuarios.first { it.email == "propietario@edificio.pe" }

    private fun item(
        id: Long = 7,
        nombre: String = "Foco LED 9 W",
        cantidad: Int = 0,
        estado: EstadoReposicion = EstadoReposicion.POR_PEDIR,
    ) = InventarioItem(
        id = id,
        nombre = nombre,
        categoria = CategoriaInventario.PIEZAS_REPUESTOS,
        cantidad = cantidad,
        estadoFisico = EstadoFisico.BUENO,
        estadoReposicion = estado,
    )

    private fun solicitud(
        id: Long = 1,
        itemId: Long? = 7,
        nombre: String = "Foco LED 9 W",
        estado: EstadoSolicitudReposicion = EstadoSolicitudReposicion.PENDIENTE,
        solicitadoPorId: String = conserje.id,
    ) = SolicitudReposicion(
        id = id,
        itemId = itemId,
        nombreProducto = nombre,
        categoria = CategoriaInventario.PIEZAS_REPUESTOS,
        cantidadSolicitada = 4,
        estado = estado,
        solicitadoPorId = solicitadoPorId,
        solicitadoPorNombre = "Juan Conserje",
    )

    @Test
    fun `solo conserje solicita y solo admin atiende`() {
        assertTrue(Rol.CONSERJE.puedeSolicitarReposicion())
        assertFalse(Rol.ADMIN.puedeSolicitarReposicion())
        assertFalse(Rol.PROPIETARIO.puedeSolicitarReposicion())

        assertTrue(Rol.ADMIN.puedeAtenderSolicitudReposicion())
        assertFalse(Rol.CONSERJE.puedeAtenderSolicitudReposicion())
        assertFalse(Rol.INQUILINO.puedeAtenderSolicitudReposicion())
    }

    @Test
    fun `inventario privado no se expone a admin ni residentes`() {
        val datos = demo.copy(
            solicitudesReposicion = listOf(
                solicitud(solicitadoPorId = conserje.id),
                solicitud(id = 2, solicitadoPorId = "otro-conserje"),
            ),
        )

        assertEquals(3, datos.inventarioVisible(conserje).size)
        assertTrue(datos.inventarioVisible(admin).isEmpty())
        assertTrue(datos.inventarioVisible(propietario).isEmpty())

        assertEquals(2, datos.solicitudesReposicionVisibles(admin).size)
        assertEquals(1, datos.solicitudesReposicionVisibles(conserje).size)
        assertTrue(datos.solicitudesReposicionVisibles(propietario).isEmpty())
    }

    @Test
    fun `agregar stock deja el item disponible y conserva el resto de campos`() {
        val porPedir = item(cantidad = 0, estado = EstadoReposicion.POR_PEDIR)
        val actualizado = porPedir.conCantidadAgregada(6)
        assertEquals(6, actualizado.cantidad)
        assertEquals(EstadoReposicion.DISPONIBLE, actualizado.estadoReposicion)
        assertEquals(porPedir.nombre, actualizado.nombre)
        assertEquals(porPedir.categoria, actualizado.categoria)

        val terminando = item(cantidad = 2, estado = EstadoReposicion.SE_ESTA_TERMINANDO)
        val repuesto = terminando.conCantidadAgregada(3)
        assertEquals(5, repuesto.cantidad)
        assertEquals(EstadoReposicion.DISPONIBLE, repuesto.estadoReposicion)

        // Cantidades inválidas no alteran el ítem.
        assertEquals(porPedir, porPedir.conCantidadAgregada(0))
        assertEquals(porPedir, porPedir.conCantidadAgregada(-3))
    }

    @Test
    fun `solicitud pendiente se detecta por id o por nombre normalizado`() {
        val foco = item(id = 7, nombre = "Foco LED 9 W")
        val pendiente = solicitud(id = 1, itemId = 7, nombre = "Foco LED 9 W")
        val soloNombre = solicitud(id = 2, itemId = 99, nombre = "  foco   led 9 w ")
        val cerrada = solicitud(id = 3, estado = EstadoSolicitudReposicion.ENTREGADO)
        val otro = solicitud(id = 4, itemId = 8, nombre = "Lejía 1 L")

        assertNotNull(listOf(pendiente).pendienteDe(foco))
        assertNotNull(listOf(soloNombre).pendienteDe(foco))
        assertNull(listOf(cerrada).pendienteDe(foco))
        assertNull(listOf(otro).pendienteDe(foco))
    }

    @Test
    fun `ingresar stock cierra solo las solicitudes pendientes del mismo producto`() {
        val lista = listOf(
            solicitud(id = 1, itemId = 7, nombre = "Foco LED 9 W"),
            solicitud(id = 2, itemId = null, nombre = "foco led 9 w"),
            solicitud(id = 3, itemId = 8, nombre = "Lejía 1 L"),
            solicitud(id = 4, itemId = 7, nombre = "Foco LED 9 W", estado = EstadoSolicitudReposicion.COMPRADO),
        )
        val cerradas = lista.cerrarPendientesDe(itemId = 7, nombreProducto = "Foco LED 9 W")

        assertEquals(EstadoSolicitudReposicion.ENTREGADO, cerradas[0].estado)
        assertEquals(EstadoSolicitudReposicion.ENTREGADO, cerradas[1].estado)
        assertEquals(EstadoSolicitudReposicion.PENDIENTE, cerradas[2].estado)
        // Una solicitud ya comprada no cambia a entregada por este cierre.
        assertEquals(EstadoSolicitudReposicion.COMPRADO, cerradas[3].estado)

        // Un producto nuevo sin id también cierra por nombre.
        val porNombre = listOf(solicitud(id = 5, itemId = null, nombre = "Lejía 1 L"))
        val cerradaPorNombre = porNombre.cerrarPendientesDe(null, "LEJÍA 1 L")
        assertEquals(EstadoSolicitudReposicion.ENTREGADO, cerradaPorNombre.single().estado)
    }

    @Test
    fun `transiciones de estado solo avanzan`() {
        val pendiente = solicitud(estado = EstadoSolicitudReposicion.PENDIENTE)
        val comprada = solicitud(estado = EstadoSolicitudReposicion.COMPRADO)
        val entregada = solicitud(estado = EstadoSolicitudReposicion.ENTREGADO)

        assertFalse(pendiente.puedeCambiarA(EstadoSolicitudReposicion.PENDIENTE))
        assertTrue(pendiente.puedeCambiarA(EstadoSolicitudReposicion.COMPRADO))
        assertTrue(pendiente.puedeCambiarA(EstadoSolicitudReposicion.ENTREGADO))

        assertFalse(comprada.puedeCambiarA(EstadoSolicitudReposicion.PENDIENTE))
        assertFalse(comprada.puedeCambiarA(EstadoSolicitudReposicion.COMPRADO))
        assertTrue(comprada.puedeCambiarA(EstadoSolicitudReposicion.ENTREGADO))

        assertFalse(entregada.puedeCambiarA(EstadoSolicitudReposicion.PENDIENTE))
        assertFalse(entregada.puedeCambiarA(EstadoSolicitudReposicion.COMPRADO))
        assertFalse(entregada.puedeCambiarA(EstadoSolicitudReposicion.ENTREGADO))
    }

    @Test
    fun `vinculo de compra con inventario exige item o cantidad validos`() {
        val inventario = listOf(item(id = 7, cantidad = 1))
        assertTrue(vinculoInventarioValido(VinculoInventarioCompra.Ninguno, inventario))
        assertTrue(vinculoInventarioValido(VinculoInventarioCompra.SumarExistente(7, 3), inventario))
        assertFalse(vinculoInventarioValido(VinculoInventarioCompra.SumarExistente(7, 0), inventario))
        assertFalse(vinculoInventarioValido(VinculoInventarioCompra.SumarExistente(99, 2), inventario))
        assertTrue(
            vinculoInventarioValido(
                VinculoInventarioCompra.CrearNuevo(CategoriaInventario.INSUMOS_LIMPIEZA, 2),
                inventario,
            ),
        )
        assertFalse(
            vinculoInventarioValido(
                VinculoInventarioCompra.CrearNuevo(CategoriaInventario.INSUMOS_LIMPIEZA, 0),
                inventario,
            ),
        )
    }

    @Test
    fun `mensaje de whatsapp solo incluye items por pedir`() {
        val items = listOf(
            item(id = 1, nombre = "Lejía 1 L", cantidad = 2, estado = EstadoReposicion.SE_ESTA_TERMINANDO),
            item(id = 2, nombre = "Foco LED 9 W", cantidad = 0, estado = EstadoReposicion.POR_PEDIR)
                .copy(notas = "Reponer para pasillos."),
            item(id = 3, nombre = "Taladro", cantidad = 1, estado = EstadoReposicion.DISPONIBLE),
        )
        val mensaje = mensajeListaReposicion(items, "Juan Conserje")

        assertTrue(mensaje.contains("Foco LED 9 W"))
        assertTrue(mensaje.contains("stock actual: 0"))
        assertTrue(mensaje.contains("Reponer para pasillos."))
        assertTrue(mensaje.contains("Juan Conserje"))
        assertFalse(mensaje.contains("Lejía"))
        assertFalse(mensaje.contains("Taladro"))

        assertTrue(mensajeListaReposicion(emptyList()).isBlank())
        assertTrue(mensajeListaReposicion(listOf(items[0], items[2])).isBlank())
    }
}
