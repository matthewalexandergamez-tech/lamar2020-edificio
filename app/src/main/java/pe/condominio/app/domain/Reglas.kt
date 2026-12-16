package pe.condominio.app.domain

import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.util.Fechas
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

/* ============ MATRIZ DE PERMISOS (§6) ============ */

fun Rol.puedeVerChecklist(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeEditarPlantilla(): Boolean = this == Rol.ADMIN

fun Rol.puedeVerBitacora(): Boolean = this == Rol.ADMIN

fun Rol.puedeGestionarUsuarios(): Boolean = this == Rol.ADMIN

fun Rol.puedeGestionarPaquetes(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeRegistrarVisitas(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeConfirmarReservas(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeGestionarGastos(): Boolean = this == Rol.ADMIN

fun Rol.puedePublicarAnuncios(): Boolean = this == Rol.ADMIN

fun Rol.puedeResolverIncidencias(): Boolean = this == Rol.ADMIN

/** Admin y conserje ven todo el edificio; el propietario solo lo de su departamento. */
fun Rol.veTodoElEdificio(): Boolean = this != Rol.PROPIETARIO

/* ============ VISIBILIDAD DE DATOS POR ROL ============ */

fun AppData.paquetesVisibles(usuario: Usuario): List<Paquete> =
    paquetes.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.visitasVisibles(usuario: Usuario): List<Visita> =
    visitas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.reservasVisibles(usuario: Usuario): List<Reserva> =
    reservas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.gastosVisibles(usuario: Usuario): List<Gasto> =
    gastos.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.incidenciasVisibles(@Suppress("UNUSED_PARAMETER") usuario: Usuario): List<Incidencia> = incidencias

fun AppData.anunciosVisibles(@Suppress("UNUSED_PARAMETER") usuario: Usuario): List<Anuncio> = anuncios

fun AppData.checklistVisibles(usuario: Usuario): List<ChecklistRegistro> =
    if (usuario.rol.puedeVerChecklist()) checklistRegistros else emptyList()

fun AppData.eventosVisibles(usuario: Usuario): List<Evento> =
    if (usuario.rol.puedeVerBitacora()) eventos else emptyList()

/* ============ FOTOS: PURGA A LOS 15 DÍAS (§5) ============ */

/**
 * Una foto vence si su marca de tiempo (o, en su defecto, la fecha de la incidencia)
 * es anterior a [ahora] menos [dias] días.
 */
fun fotoVencida(
    foto: FotoIncidencia,
    fechaIncidencia: String,
    ahora: Instant = Instant.now(),
    dias: Long = Catalogos.DIAS_FOTO,
): Boolean {
    val ts = Fechas.parseIso(foto.ts)
        ?: Fechas.parseFecha(fechaIncidencia)
        ?: return false
    return ts.isBefore(ahora.minus(dias, ChronoUnit.DAYS))
}

/* ============ FORMATO ============ */

fun formatearMonto(monto: Double): String = String.format(Locale.US, "%.2f", monto)

fun formatearSoles(monto: Double): String = "S/ ${formatearMonto(monto)}"
