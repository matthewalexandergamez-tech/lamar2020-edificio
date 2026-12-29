package pe.condominio.app.domain

import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.CategoriaInventario
import pe.condominio.app.data.model.EstadoReposicion
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudReposicion
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.VinculoInventarioCompra
import java.util.Locale

/* ============ REPOSICIÓN DE INVENTARIO (CONSERJE → ADMIN) ============ */

/** Solo el conserje solicita reposición de los productos marcados "Por pedir". */
fun Rol.puedeSolicitarReposicion(): Boolean = this == Rol.CONSERJE

/** Solo el administrador atiende (marca Comprado / Entregado) las solicitudes. */
fun Rol.puedeAtenderSolicitudReposicion(): Boolean = this == Rol.ADMIN

/**
 * El inventario sigue siendo privado del conserje.
 * Ni el admin ni los residentes reciben ítems del inventario desde la app.
 */
fun AppData.inventarioVisible(usuario: Usuario): List<InventarioItem> =
    if (usuario.rol == Rol.CONSERJE) inventario else emptyList()

/** El admin ve todas las solicitudes del conserje; el conserje solo las suyas. */
fun AppData.solicitudesReposicionVisibles(usuario: Usuario): List<SolicitudReposicion> = when (usuario.rol) {
    Rol.ADMIN -> solicitudesReposicion
    Rol.CONSERJE -> solicitudesReposicion.filter {
        it.solicitadoPorId.isBlank() || it.solicitadoPorId == usuario.id
    }
    else -> emptyList()
}

fun AppData.solicitudesReposicionPendientes(): List<SolicitudReposicion> =
    solicitudesReposicion.filter { it.estado == EstadoSolicitudReposicion.PENDIENTE }

private fun normalizarProducto(texto: String): String =
    texto.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

/** Una solicitud corresponde a un ítem si apunta a su id o coincide el nombre normalizado. */
fun SolicitudReposicion.correspondeA(item: InventarioItem): Boolean =
    itemId == item.id || normalizarProducto(nombreProducto) == normalizarProducto(item.nombre)

/** Busca una solicitud pendiente para el ítem (por id o nombre) dentro de la lista dada. */
fun List<SolicitudReposicion>.pendienteDe(item: InventarioItem): SolicitudReposicion? =
    firstOrNull { it.estado == EstadoSolicitudReposicion.PENDIENTE && it.correspondeA(item) }

/** Estados a los que puede pasar una solicitud (solo avanza: Pendiente → Comprado → Entregado). */
fun SolicitudReposicion.puedeCambiarA(nuevo: EstadoSolicitudReposicion): Boolean = when (nuevo) {
    EstadoSolicitudReposicion.PENDIENTE -> false
    EstadoSolicitudReposicion.COMPRADO -> estado == EstadoSolicitudReposicion.PENDIENTE
    EstadoSolicitudReposicion.ENTREGADO -> estado != EstadoSolicitudReposicion.ENTREGADO
}

/** Al ingresar stock de un producto, suma la cantidad y lo deja Disponible. */
fun InventarioItem.conCantidadAgregada(cantidadAgregada: Int): InventarioItem {
    if (cantidadAgregada <= 0) return this
    return copy(
        cantidad = cantidad + cantidadAgregada,
        estadoReposicion = EstadoReposicion.DISPONIBLE,
    )
}

/** Cierra como Entregado las solicitudes pendientes del producto que ingresó al inventario. */
fun List<SolicitudReposicion>.cerrarPendientesDe(
    itemId: Long?,
    nombreProducto: String,
    estadoFinal: EstadoSolicitudReposicion = EstadoSolicitudReposicion.ENTREGADO,
): List<SolicitudReposicion> {
    val nombreNormalizado = normalizarProducto(nombreProducto)
    return map { solicitud ->
        val coincide = (itemId != null && solicitud.itemId == itemId) ||
            (nombreNormalizado.isNotEmpty() && normalizarProducto(solicitud.nombreProducto) == nombreNormalizado)
        if (solicitud.estado == EstadoSolicitudReposicion.PENDIENTE && coincide) {
            solicitud.copy(estado = estadoFinal)
        } else {
            solicitud
        }
    }
}

/** Valida el vínculo de una compra de reembolso con el inventario privado del conserje. */
fun vinculoInventarioValido(
    vinculo: VinculoInventarioCompra,
    inventario: List<InventarioItem>,
): Boolean = when (vinculo) {
    VinculoInventarioCompra.Ninguno -> true
    is VinculoInventarioCompra.SumarExistente ->
        vinculo.cantidad > 0 && inventario.any { it.id == vinculo.itemId }
    is VinculoInventarioCompra.CrearNuevo ->
        vinculo.cantidad > 0 && vinculo.categoria in CategoriaInventario.entries
}

/** Mensaje listo para compartir por WhatsApp con los productos marcados "Por pedir". */
fun mensajeListaReposicion(items: List<InventarioItem>, solicitante: String = ""): String {
    val porPedir = items
        .filter { it.estadoReposicion == EstadoReposicion.POR_PEDIR }
        .sortedWith(compareBy<InventarioItem> { it.categoria.ordinal }.thenBy { it.nombre })
    if (porPedir.isEmpty()) return ""
    return buildString {
        appendLine("*Reposición de inventario · La Mar 2020*")
        appendLine("Productos por pedir:")
        porPedir.forEach { item ->
            append("• ${item.nombre} (${item.categoria.label}) · stock actual: ${item.cantidad}")
            if (item.notas.isNotBlank()) append(" · ${item.notas.trim()}")
            appendLine()
        }
        if (solicitante.isNotBlank()) append("Solicitado por: $solicitante")
    }.trim()
}
