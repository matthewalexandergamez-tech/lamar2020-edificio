package pe.condominio.app.domain

import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.ArticuloReglamento
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.MantenimientoDetalle
import pe.condominio.app.data.model.MonedaLavanderia
import pe.condominio.app.data.model.ReporteDano
import pe.condominio.app.data.model.TelefonoEmergencia
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Integrante
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.SolicitudServicio
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import java.time.LocalDate
import java.util.Locale

/* ============ MATRIZ DE PERMISOS ============ */

/** El checklist diario es una herramienta exclusiva del conserje. */
fun Rol.puedeVerChecklist(): Boolean = this == Rol.CONSERJE

/** Solo el conserje mantiene la plantilla de funciones del checklist. */
fun Rol.puedeEditarPlantilla(): Boolean = this == Rol.CONSERJE

fun Rol.puedeVerBitacora(): Boolean = this == Rol.ADMIN

fun Rol.puedeGestionarUsuarios(): Boolean = this == Rol.ADMIN

/** Admin y conserje pueden crear cuentas manualmente (el conserje no puede crear admins). */
fun Rol.puedeCrearUsuarios(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** Solo el conserje registra y entrega paquetes; el admin únicamente visualiza. */
fun Rol.puedeGestionarPaquetes(): Boolean = this == Rol.CONSERJE

/** Solo el propietario del departamento autoriza quién recoge su paquete. */
fun Rol.puedeAutorizarRecojoPaquete(): Boolean = this == Rol.PROPIETARIO

/** Conserje (y admin) pueden registrar el ingreso directo de visitas. */
fun Rol.puedeRegistrarVisitas(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** Propietarios e inquilinos pueden pre-registrar visitas/servicios programados. */
fun Rol.puedePreRegistrarVisitas(): Boolean =
    this == Rol.PROPIETARIO || this == Rol.INQUILINO || this == Rol.ADMIN || this == Rol.CONSERJE

/** Conserje (y admin) validan el ingreso de visitas programadas y marcan salidas. */
fun Rol.puedeValidarIngreso(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** El residente destinatario confirma la recepción de su paquete/correspondencia. */
fun Rol.puedeConfirmarRecepcionPaquete(): Boolean = this == Rol.PROPIETARIO || this == Rol.INQUILINO

/** Solo el admin confirma o cancela reservas. */
fun Rol.puedeConfirmarReservas(): Boolean = this == Rol.ADMIN

/** Admin y conserje registran la verificación post-uso con fotos. */
fun Rol.puedeRegistrarEntregaReserva(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

fun Rol.puedeGestionarGastos(): Boolean = this == Rol.ADMIN

fun Rol.puedePublicarAnuncios(): Boolean = this == Rol.ADMIN

/** Solo el administrador coloca y cambia el estado de las incidencias. */
fun Rol.puedeResolverIncidencias(): Boolean = this == Rol.ADMIN

/** El reglamento solo lo administra el conserje; todos los roles lo leen. */
fun Rol.puedeGestionarReglamento(): Boolean = this == Rol.CONSERJE

/** Teléfonos de emergencia: los alimenta el conserje, todos los consultan. */
fun Rol.puedeGestionarTelefonosEmergencia(): Boolean = this == Rol.CONSERJE

/** Monedas de lavandería: conserje registra, admin liquida/cobra, propietario consulta. */
fun Rol.puedeRegistrarMonedasLavanderia(): Boolean = this == Rol.CONSERJE

fun Rol.puedeLiquidarMonedasLavanderia(): Boolean = this == Rol.ADMIN

/** Reporte de luminarias/objetos averiados: conserje reporta, admin repara. */
fun Rol.puedeReportarDanos(): Boolean = this == Rol.CONSERJE

fun Rol.puedeResolverDanos(): Boolean = this == Rol.ADMIN

/** Mantenimientos técnicos detallados: conserje registra, admin revisa reporte. */
fun Rol.puedeRegistrarMantenimientoDetalle(): Boolean = this == Rol.CONSERJE

/** Admin y conserje mantienen el padrón de residentes; propietarios e inquilinos no lo ven. */
fun Rol.puedeGestionarPadron(): Boolean = this == Rol.ADMIN || this == Rol.CONSERJE

/** Plano comercial: el conserje lo administra; todos lo consultan con ruta GPS. */
fun Rol.puedeGestionarLocalesComerciales(): Boolean = this == Rol.CONSERJE

/**
 * Las lecturas de medidores son responsabilidad exclusiva del conserje.
 * El admin solo visualiza lecturas/fotos, publica costos y liquida montos.
 */
fun Rol.puedeRegistrarMedidores(): Boolean = this == Rol.CONSERJE

fun Rol.puedePublicarMedidores(): Boolean = this == Rol.ADMIN

/** El directorio (locales, delivery y servicios) es exclusivo del conserje; el admin solo lee. */
fun Rol.puedeGestionarDirectorio(): Boolean = this == Rol.CONSERJE

fun Rol.puedeSolicitarServicios(): Boolean = this != Rol.CONSERJE

/** Inventario, checklist, rutinas y mantenimientos son módulos privados del conserje. */
fun Rol.puedeGestionarInventario(): Boolean = this == Rol.CONSERJE

fun Rol.puedeVerTrabajosAdicionales(): Boolean = this == Rol.CONSERJE

fun Rol.puedeVerMantenimientos(): Boolean = this == Rol.CONSERJE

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

/** Integrantes activos de un departamento (pueden ser 2, 3, 4 o más). */
fun AppData.integrantesDe(depto: String): List<Integrante> =
    departamento(depto)?.integrantes?.filter { it.activo }.orEmpty()

/** Nombres seleccionables como destinatario / autorizador: integrantes + inquilino vigente. */
fun AppData.destinatariosDe(depto: String): List<String> {
    val integrantes = integrantesDe(depto).map { it.nombre.trim() }.filter { it.isNotBlank() }
    val inquilino = inquilinoVigenteDe(depto)?.nombre?.trim()?.takeIf { it.isNotBlank() }
    return (integrantes + listOfNotNull(inquilino)).distinct()
}

/** Cantidad total de integrantes registrados (incluye los inactivos históricos). */
fun AppData.cantidadIntegrantes(depto: String): Int =
    departamento(depto)?.integrantes?.count { it.activo } ?: 0

/** Foto principal del departamento: la del primer integrante con foto. */
fun AppData.fotoPrincipalDe(depto: String): String? =
    departamento(depto)?.integrantes?.firstOrNull { it.activo && it.foto != null }?.foto?.archivo

fun AppData.tieneInquilinoVigente(depto: String): Boolean = inquilinoVigenteDe(depto) != null

/** Un paquete puede confirmarse si pertenece al depto del residente y sigue recibido. */
fun Paquete.puedeConfirmarRecepcion(usuario: Usuario): Boolean =
    usuario.rol == Rol.PROPIETARIO || usuario.rol == Rol.INQUILINO

/* ============ VISIBILIDAD DE DATOS POR ROL ============ */

fun AppData.paquetesVisibles(usuario: Usuario): List<Paquete> =
    paquetes.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.visitasVisibles(usuario: Usuario): List<Visita> =
    visitas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.reservasVisibles(usuario: Usuario): List<Reserva> =
    reservas.filter { usuario.rol.veTodoElEdificio() || it.depto == usuario.depto }

fun AppData.gastosVisibles(usuario: Usuario): List<Gasto> = when {
    usuario.rol == Rol.ADMIN -> gastos
    !usuario.rol.puedeVerCuotas() || usuario.rol == Rol.CONSERJE -> emptyList()
    else -> gastos.filter { it.depto == usuario.depto }
}

/**
 * Privacidad de incidencias: solo el admin y el departamento del residente que reportó.
 * El conserje no ve las incidencias de los residentes (usa el módulo de daños).
 */
fun AppData.incidenciasVisibles(usuario: Usuario): List<Incidencia> = when (usuario.rol) {
    Rol.ADMIN -> incidencias
    Rol.CONSERJE -> emptyList()
    else -> incidencias.filter { incidencia ->
        incidencia.reportadoPorId == usuario.id ||
            (usuario.depto != null && incidencia.deptoReportante == usuario.depto) ||
            (incidencia.deptoReportante.isBlank() && usuario.depto != null && incidencia.depto == usuario.depto)
    }
}

fun AppData.reglamentoVisible(): List<ArticuloReglamento> =
    reglamento.sortedWith(compareBy({ it.orden }, { it.id }))

fun AppData.telefonosEmergenciaVisibles(): List<TelefonoEmergencia> =
    telefonosEmergencia.sortedWith(compareBy({ it.orden }, { it.id }))

fun AppData.localesComerciales(): List<Directorio> =
    directorio.filter { it.activo && it.latitud != null && it.longitud != null }

/** Monedas de lavandería visibles: admin y conserje ven todo; el propietario solo su depto. */
fun AppData.monedasLavanderiaVisibles(usuario: Usuario): List<MonedaLavanderia> = when (usuario.rol) {
    Rol.ADMIN, Rol.CONSERJE -> monedasLavanderia
    Rol.PROPIETARIO -> monedasLavanderia.filter { it.depto == usuario.depto }
    Rol.INQUILINO -> emptyList()
}

/** Monedas entregadas y aún no liquidadas (acumulado del periodo de corte) por departamento. */
fun List<MonedaLavanderia>.pendientesPorDepto(depto: String): List<MonedaLavanderia> =
    filter { it.depto == depto && !it.liquidado }

fun List<MonedaLavanderia>.monedasPendientes(depto: String): Int =
    pendientesPorDepto(depto).sumOf { it.cantidad }

fun AppData.reportesDanosVisibles(usuario: Usuario): List<ReporteDano> =
    if (usuario.rol == Rol.ADMIN || usuario.rol == Rol.CONSERJE) reportesDanos else emptyList()

fun AppData.mantenimientosDetalleVisibles(usuario: Usuario): List<MantenimientoDetalle> =
    if (usuario.rol == Rol.ADMIN || usuario.rol == Rol.CONSERJE) mantenimientosDetalle else emptyList()

data class PeriodoCorte(val inicio: LocalDate, val fin: LocalDate) {
    val label: String get() = "${inicio} al ${fin}"
}

/**
 * Corte mensual de consumos/lavandería: del día 13 del mes anterior al 12 del mes actual.
 * Si la fecha es posterior al 12, el periodo vigente ya es el que cierra el 12 del mes siguiente.
 */
fun periodoCorte(fecha: LocalDate = LocalDate.now()): PeriodoCorte {
    val fin = if (fecha.dayOfMonth <= 12) {
        fecha.withDayOfMonth(12)
    } else {
        fecha.plusMonths(1).withDayOfMonth(12)
    }
    val inicio = fin.minusMonths(1).withDayOfMonth(13)
    return PeriodoCorte(inicio, fin)
}

/** Filtra las fechas "yyyy-MM-dd" (o "yyyy-MM-dd HH:mm") dentro del periodo de corte. */
fun List<MonedaLavanderia>.enPeriodo(periodo: PeriodoCorte): List<MonedaLavanderia> =
    filter { moneda ->
        val fecha = moneda.fecha.take(10)
        fecha >= periodo.inicio.toString() && fecha <= periodo.fin.toString()
    }

/** Último control de extintores con próxima recarga vencida o dentro de [diasAlerta] días. */
fun AppData.alertaExtintores(hoy: LocalDate = LocalDate.now(), diasAlerta: Long = 30): MantenimientoDetalle? {
    val ultimo = mantenimientosDetalle
        .filter { it.servicio == "EXTINTORES_RECARGA" && it.proximaRecarga.isNotBlank() }
        .maxByOrNull { it.id }
        ?: return null
    val fecha = runCatching { LocalDate.parse(ultimo.proximaRecarga.take(10)) }.getOrNull() ?: return null
    return if (!fecha.isAfter(hoy.plusDays(diasAlerta))) ultimo else null
}

/** Últimas 20 entradas de paquetería para la vista del propietario. */
fun List<Paquete>.ultimas20(): List<Paquete> = sortedByDescending { it.id }.take(20)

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

/* ============ GEOLOCALIZACIÓN ============ */

private const val RADIO_TIERRA_METROS = 6371000.0

/** Distancia en metros entre dos coordenadas usando la fórmula Haversine. */
fun distanciaMetros(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
        Math.sin(dLng / 2) * Math.sin(dLng / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return RADIO_TIERRA_METROS * c
}

/** Distancia en metros desde el Edificio La Mar 2020 hasta un local comercial. */
fun AppData.distanciaAlEdificio(local: Directorio): Double? {
    val lat = local.latitud ?: return null
    val lng = local.longitud ?: return null
    return distanciaMetros(Catalogos.EDIFICIO_LAT, Catalogos.EDIFICIO_LNG, lat, lng)
}

/** Formatea una distancia en metros como "850 m" o "1.25 km". */
fun formatearDistancia(metros: Double): String {
    if (metros.isNaN() || metros < 0) return "—"
    return if (metros < 1000.0) {
        "${Math.round(metros)} m"
    } else {
        String.format(Locale.US, "%.2f km", metros / 1000.0)
    }
}

/* ============ FORMATO ============ */

fun formatearMonto(monto: Double): String = String.format(Locale.US, "%.2f", monto)

fun formatearSoles(monto: Double): String = "S/ ${formatearMonto(monto)}"

fun formatearConsumo(anterior: Double?, actual: Double): String {
    if (anterior == null) return "—"
    val delta = actual - anterior
    return String.format(Locale.US, "%.2f", delta)
}
