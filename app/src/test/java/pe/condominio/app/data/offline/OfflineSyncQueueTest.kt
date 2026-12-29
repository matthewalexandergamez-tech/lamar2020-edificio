package pe.condominio.app.data.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.file.Files

class OfflineSyncQueueTest {

    private fun archivoTemporal(): File {
        val dir = Files.createTempDirectory("offline_queue_test").toFile()
        dir.deleteOnExit()
        return File(dir, OfflineSyncQueue.ARCHIVO)
    }

    private fun operacion(
        tipo: TipoOperacionOffline,
        usuarioId: String = "user-1",
        fotos: List<String> = emptyList(),
        datos: DatosOperacionOffline = DatosOperacionOffline(),
    ) = OperacionOffline(
        tipo = tipo,
        usuarioId = usuarioId,
        usuarioNombre = "Conserje",
        rol = "conserje",
        creado = "2026-12-28T15:00:00Z",
        datos = datos,
        fotos = fotos,
    )

    @Test
    fun `persiste operaciones en disco y las recupera en una nueva instancia`() {
        val archivo = archivoTemporal()
        val cola = OfflineSyncQueue(archivo)
        assertTrue(cola.listar().isEmpty())

        val op1 = operacion(
            TipoOperacionOffline.DANO,
            fotos = listOf("foto_dano.jpg"),
            datos = DatosOperacionOffline(objeto = "Luminaria", ubicacion = "Pasillo 2"),
        )
        val op2 = operacion(
            TipoOperacionOffline.MONEDAS_LAVANDERIA,
            datos = DatosOperacionOffline(depto = "101", cantidad = 4, notas = "Pagó en efectivo"),
        )
        cola.agregar(op1)
        cola.agregar(op2)

        val recargada = OfflineSyncQueue(archivo)
        val lista = recargada.listar()
        assertEquals(2, lista.size)
        assertEquals(listOf("foto_dano.jpg"), lista[0].fotos)
        assertEquals("Luminaria", lista[0].datos.objeto)
        assertEquals(4, lista[1].datos.cantidad)
        assertEquals("101", lista[1].datos.depto)
        // No debe quedar archivo temporal tras escribir.
        assertFalse(File(archivo.parentFile, "${archivo.name}.tmp").exists())

        recargada.eliminar(op1.id)
        val final = OfflineSyncQueue(archivo).listar()
        assertEquals(listOf(op2.id), final.map { it.id })
    }

    @Test
    fun `filtra pendientes por usuario sin mezclar colas`() {
        val archivo = archivoTemporal()
        val cola = OfflineSyncQueue(archivo)
        cola.agregar(operacion(TipoOperacionOffline.PAQUETE, usuarioId = "cons-1"))
        cola.agregar(operacion(TipoOperacionOffline.VISITA, usuarioId = "cons-2"))
        cola.agregar(operacion(TipoOperacionOffline.MEDIDOR, usuarioId = "cons-1"))

        assertEquals(2, cola.pendientesDe("cons-1").size)
        assertEquals(1, cola.pendientesDe("cons-2").size)
        assertTrue(cola.pendientesDe("otro").isEmpty())
    }

    @Test
    fun `tolera un archivo corrupto y permite seguir agregando`() {
        val archivo = archivoTemporal()
        archivo.writeText("{ esto no es json valido ]")
        val cola = OfflineSyncQueue(archivo)
        assertTrue(cola.listar().isEmpty())

        cola.agregar(operacion(TipoOperacionOffline.PAQUETE))
        assertEquals(1, OfflineSyncQueue(archivo).listar().size)
    }

    @Test
    fun `conserva todos los campos de datos al serializar`() {
        val archivo = archivoTemporal()
        val cola = OfflineSyncQueue(archivo)
        val datos = DatosOperacionOffline(
            medidorId = 7L,
            periodo = "2026-12",
            tipoMedidor = "Agua depto",
            depto = "101",
            lecturaAnterior = 120.5,
            lecturaActual = 131.25,
            costo = 45.0,
            notas = "Sin novedad",
            publicado = true,
            objeto = "Bomba",
            ubicacion = "Azotea",
            descripcion = "Gotea",
            cantidad = 3,
            categoria = "Limpieza",
            servicio = "EXTINTORES_RECARGA",
            detalle = "Recarga completa",
            fecha = "2026-12-28",
            proximaRecarga = "2027-06-28",
            tipoPaquete = "Paquete",
            destinatario = "María Torres",
            remitente = "Tienda X",
            condicion = "PERECIBLE",
            visitante = "Técnico",
            motivo = "Reparación",
            tipoAcceso = "Servicio / técnico",
            autorizadoPor = "María Torres",
            horaIngreso = "10:15:00",
        )
        cola.agregar(
            operacion(
                TipoOperacionOffline.MEDIDOR,
                fotos = listOf("medidor.jpg"),
                datos = datos,
            ),
        )
        val recuperada = OfflineSyncQueue(archivo).listar().single()
        assertEquals(datos, recuperada.datos)
        assertEquals(listOf("medidor.jpg"), recuperada.fotos)
        assertEquals("Conserje", recuperada.usuarioNombre)
        assertEquals("conserje", recuperada.rol)
    }

    @Test
    fun `detecta errores de red y nunca trata una respuesta del servidor como red`() {
        assertTrue(esErrorDeRed(IOException("sin red")))
        assertTrue(esErrorDeRed(SocketTimeoutException("timeout")))
        assertTrue(esErrorDeRed(UnknownHostException("sin dns")))
        assertTrue(esErrorDeRed(ConnectException("rechazado")))
        assertTrue(esErrorDeRed(RuntimeException("envoltura", IOException("causa"))))
        assertTrue(esErrorDeRed(IllegalStateException("x", RuntimeException(IOException("anidada")))))

        assertFalse(esErrorDeRed(null))
        assertFalse(esErrorDeRed(IllegalArgumentException("otro")))
        // Una respuesta de error del servidor (no red) no se encola.
        assertFalse(esErrorDeRed(RestException("HTTP 403")))
        assertFalse(esErrorDeRed(RuntimeException("envoltura", RestException("HTTP 400"))))
    }

    /** Simula io.github.jan.supabase.exceptions.RestException (se detecta por nombre simple). */
    private class RestException(mensaje: String) : RuntimeException(mensaje)
}
