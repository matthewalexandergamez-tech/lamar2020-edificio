package pe.condominio.app.domain

import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudServicio
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.util.Fechas
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/* ============ MATRIZ DE PERMISOS ============ */

fun Rol.puedeVerChecklist(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeEditarPlantilla(): Boolean = this == Rol.ADMIN

fun Rol.puedeVerBitacora(): Boolean = this == Rol.ADMIN

fun Rol.puedeGestionarUsuarios(): Boolean = this == Rol.ADMIN

/** Admin y conserje pueden crear cuentas manualmente (el conserje no puede crear admins). */
fun Rol.puedeCrearUsuarios(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeGestionarPaquetes(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeRegistrarVisitas(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** Solo el admin confirma o cancela reservas. */
fun Rol.puedeConfirmarReservas(): Boolean = this == Rol.ADMIN

/** Admin y conserje registran la verificación post-uso con fotos. */
fun Rol.puedeRegistrarEntregaReserva(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeGestionarGastos(): Boolean = this == Rol.ADMIN

fun Rol.puedePublicarAnuncios(): Boolean = this == Rol.ADMIN

fun Rol.puedeResolverIncidencias(): Boolean = this == Rol.ADMIN

/** Admin y conserje mantienen el padrón de residentes. */
fun Rol.puedeGestionarPadron(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** Admin y conserje registran lecturas; solo el admin publica costos. */
fun Rol.puedeRegistrarMedidores(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedePublicarMedidores(): Boolean = this == Rol.ADMIN

fun Rol.puedeGestionarDirectorio(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeSolicitarServicios(): Boolean = this != Rol.CONSERJE

fun Rol.puedeGestionarInventario(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeGestionarCompras(): Boolean = this == Rol.ADMIN

fun Rol.puedeRegistrarReembolso(): Boolean = this == Rol.CONSERJE

/** El inquilino no ve cuotas ni medidores del propietario. */
fun Rol.puedeVerCuotas(): Boolean = this != Rol.INQUILINO

fun Rol.puedeVerMedidores(): Boolean = this != Rol.INQUILINO

/** Admin y conserje ven todo el edificio; propietario e inquilino solo su departamento. */
fun Rol.veTodoElEdificio(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/* ============ INQUILINOS ============ */

/** Un inquilino está vigente si está activo y la fecha de hoy no supera fecha_fin. */
fun Inquilino.vigente(hoy: LocalDate = LocalDate.now()): Boolean {
    if (!activo) return false
    val fin = runCatching { LocalDate.parse(fechaFin.trim()) }.getOrNull() ?: return false
    return !hoy.isAfter(fin)
}

fun AppData.inquilinoVigenteDe(depto: String): Inquilino? =
    inquilinos.firstOrNull { it.depto == depto && it.vigente() }

fun AppData.inquilinosDe(depto: String): List<Inquilino> =
    inquilinos.filter { it.depto == depto }.sortedByDescending { it.id }

fun AppData.departamento(numero: String): Departamento? =
    departamentos.firstOrNull { it.numero == numero }

/* ============ VISIBILIDAD DE DATOS POR ROL ============ */

fun AppData.paquetesVisibles(usuario: Usuario): List<Paquete> =
    paquetes.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.visitasVisibles(usuario: Usuario): List<Visita> =
    visitas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.reservasVisibles(usuario: Usuario): List<Reserva> =
    reservas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.gastosVisibles(usuario: Usuario): List<Gasto> = when {
    usuario.rol.veTodoElEdificio() -> gastos
    !usuario.rol.puedeVerCuotas() -> emptyList()
    else -> gastos.filter { it.depto == usuario.depto }
}

fun AppData.incidenciasVisibles(@Suppress("UNUSED_PARAMETER") usuario: Usuario): List<Incidencia> = incidencias

fun AppData.anunciosVisibles(@Suppress("UNUSED_PARAMETER") usuario: Usuario): List<Anuncio> = anuncios

fun AppData.checklistVisibles(usuario: Usuario): List<ChecklistRegistro> =
    if (usuario.rol.puedeVerChecklist()) checklistRegistros else emptyList()

fun AppData.eventosVisibles(usuario: Usuario): List<Evento> =
    if (usuario.rol.puedeVerBitacora()) eventos else emptyList()

fun AppData.medidoresVisibles(usuario: Usuario): List<Medidor> = when {
    usuario.rol.veTodoElEdificio() -> medidores
    usuario.rol == Rol.PROPIETARIO ->
        medidores.filter { it.tipo == TipoMedidor.AGUA_DEPTO && it.depto == usuario.depto }
    else -> emptyList()
}

fun AppData.solicitudesVisibles(usuario: Usuario): List<SolicitudServicio> =
    solicitudesServicio.filter {
        usuario.rol.veTodoElEdificio() || it.depto == usuario.depto
    }

fun AppData.comprasVisibles(usuario: Usuario): List<Compra> = when {
    usuario.rol == Rol.ADMIN -> compras
    usuario.rol == Rol.CONSERJE -> compras.filter {
        it.tipo == pe.condominio.app.data.model.TipoCompra.REEMBOLSO_CONSERJE
    }
    else -> emptyList()
}

fun AppData.inquilinosVisibles(usuario: Usuario): List<Inquilino> = when {
    usuario.rol.veTodoElEdificio() -> inquilinos
    else -> inquilinos.filter { it.depto == usuario.depto }
}

/* ============ FOTOS: PURGA A LOS 15 DÍAS ============ */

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

fun formatearConsumo(anterior: Double?, actual: Double): String {
    if (anterior == null) return "—"
    val delta = actual - anterior
    return String.format(Locale.US, "%.2f", delta)
}
