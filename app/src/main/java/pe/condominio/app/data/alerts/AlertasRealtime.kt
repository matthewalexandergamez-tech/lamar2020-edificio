package pe.condominio.app.data.alerts

import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.EstadoDano
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.remote.CompraDto
import pe.condominio.app.data.remote.PaqueteDto
import pe.condominio.app.data.remote.ReporteDanoDto
import pe.condominio.app.data.remote.ReservaDto
import pe.condominio.app.data.remote.SolicitudReposicionDto
import pe.condominio.app.data.remote.SolicitudServicioDto
import pe.condominio.app.data.remote.VisitaDto
import pe.condominio.app.util.Fechas
import java.util.Locale

/** Alerta lista para mostrarse como notificación local. */
data class AlertaRealtime(
    val clave: String,
    val titulo: String,
    val texto: String,
    val ts: String? = null,
)

/**
 * Reglas puras de alertas (sin Android) para poder probarlas en JVM.
 * Devuelven null cuando el registro no debe generar notificación para el rol.
 */
object ReglasAlertasRealtime {

    /** Nueva visita o técnico pre-registrado por un residente (alerta al conserje). */
    fun visitaConserje(dto: VisitaDto): AlertaRealtime? {
        if (dto.estado != EstadoAcceso.PROGRAMADO.label) return null
        if (dto.registradoPorRol !in ROLES_RESIDENTE) return null
        val esTecnico = dto.tipo == TipoAcceso.SERVICIO_LIMPIEZA_TECNICO.label
        val titulo = if (esTecnico) {
            "Técnico pre-registrado por residente"
        } else {
            "Visita pre-registrada por residente"
        }
        val texto = buildString {
            append(dto.visitante)
            append(" · Depto. ")
            append(dto.depto)
            if (dto.motivo.isNotBlank()) append(" · ${dto.motivo}")
            if (!dto.programadoPara.isNullOrBlank()) {
                append(" · programado ${Fechas.aFechaHoraVisible(dto.programadoPara)}")
            }
            if (dto.autorizadoPor.isNotBlank()) append(" · autoriza ${dto.autorizadoPor}")
        }
        return AlertaRealtime(
            clave = "visita-${dto.id}",
            titulo = titulo,
            texto = texto,
            ts = dto.fecha,
        )
    }

    /** Nueva solicitud de servicio del hogar hecha por un residente (alerta al conserje). */
    fun solicitudServicioConserje(dto: SolicitudServicioDto): AlertaRealtime? {
        if (dto.estado != EstadoSolicitud.PENDIENTE_CONTACTO.label) return null
        return AlertaRealtime(
            clave = "solicitud-${dto.id}",
            titulo = "Nueva solicitud de servicio del hogar",
            texto = "${dto.servicioNombre} · Depto. ${dto.depto}: ${dto.detalle}",
            ts = dto.fecha,
        )
    }

    /** Nuevo paquete para el departamento del residente (destaca si es perecible). */
    fun paqueteResidente(dto: PaqueteDto, rol: Rol): AlertaRealtime? {
        if (rol != Rol.PROPIETARIO && rol != Rol.INQUILINO) return null
        if (dto.estado != EstadoPaquete.RECIBIDO.label) return null
        if (dto.confirmadoPorResidente) return null
        val perecible = dto.condicion == CondicionPaquete.PERECIBLE.label
        val tipo = if (dto.tipo == TipoPaquete.CORRESPONDENCIA.label) "Correspondencia" else "Paquete"
        val titulo = if (perecible) {
            "¡Paquete PERECIBLE recibido!"
        } else {
            "Nuevo paquete recibido"
        }
        val texto = buildString {
            append(tipo)
            append(" de ")
            append(dto.remitente)
            append(" para Depto. ")
            append(dto.depto)
            if (perecible) {
                append(". Es perecible: retíralo cuanto antes en conserjería.")
            } else {
                append(". Ya puedes recogerlo en conserjería.")
            }
        }
        return AlertaRealtime(
            clave = "paquete-${dto.id}",
            titulo = titulo,
            texto = texto,
            ts = dto.fecha,
        )
    }

    /** Aprobación o cancelación de la reserva de parrilla del residente. */
    fun reservaResidente(dto: ReservaDto, rol: Rol): AlertaRealtime? {
        if (rol != Rol.PROPIETARIO && rol != Rol.INQUILINO) return null
        val (accion, titulo) = when (dto.estado) {
            "Confirmada" -> "aprobada" to "Reserva de parrilla aprobada"
            "Cancelada" -> "cancelada" to "Reserva de parrilla cancelada"
            else -> return null
        }
        val horario = buildString {
            append(dto.hora.take(5))
            if (!dto.horaFin.isNullOrBlank()) append("–${dto.horaFin.take(5)}")
        }
        return AlertaRealtime(
            clave = "reserva-${dto.id}-${dto.estado}",
            titulo = titulo,
            texto = "Tu reserva de ${dto.area} para el ${dto.fecha} ($horario) fue $accion.",
        )
    }

    /** Luminaria o equipo dañado reportado por el conserje con foto (alerta al admin). */
    fun danoAdmin(dto: ReporteDanoDto): AlertaRealtime? {
        if (dto.estado != EstadoDano.REPORTADO.label) return null
        if (dto.fotoStoragePath.isNullOrBlank()) return null
        val quien = dto.reportadoPorNombre.ifBlank { "conserjería" }
        return AlertaRealtime(
            clave = "dano-${dto.id}",
            titulo = "Equipo dañado reportado",
            texto = "${dto.objeto} en ${dto.ubicacion} · reportado por $quien. Incluye foto.",
            ts = dto.creado ?: dto.fechaReporte,
        )
    }

    /** Compra de reembolso del conserje pendiente de pago (alerta al admin). */
    fun compraAdmin(dto: CompraDto): AlertaRealtime? {
        if (dto.tipo != TipoCompra.REEMBOLSO_CONSERJE.label) return null
        if (dto.estado != EstadoCompra.POR_PAGAR.label) return null
        val quien = dto.registradoPorNombre.ifBlank { "conserjería" }
        val monto = String.format(Locale.US, "%.2f", dto.monto)
        return AlertaRealtime(
            clave = "compra-${dto.id}",
            titulo = "Reembolso pendiente de pago",
            texto = "${dto.concepto} · S/ $monto · registrado por $quien.",
            ts = dto.fecha,
        )
    }

    /** El conserje pide reponer un producto "Por pedir" (alerta al admin). */
    fun solicitudReposicionAdmin(dto: SolicitudReposicionDto): AlertaRealtime? {
        if (dto.estado != EstadoSolicitudReposicion.PENDIENTE.label) return null
        val quien = dto.solicitadoPorNombre.ifBlank { "conserjería" }
        return AlertaRealtime(
            clave = "reposicion-${dto.id}",
            titulo = "Solicitud de reposición de inventario",
            texto = "${dto.nombreProducto} · ${dto.cantidadSolicitada} und. · ${dto.categoria} · solicitado por $quien.",
            ts = dto.fecha.ifBlank { dto.actualizado },
        )
    }

    /** El admin marca la solicitud como Comprada o Entregada (aviso al conserje). */
    fun solicitudReposicionConserje(dto: SolicitudReposicionDto): AlertaRealtime? {
        val estado = when (dto.estado) {
            EstadoSolicitudReposicion.COMPRADO.label -> EstadoSolicitudReposicion.COMPRADO
            EstadoSolicitudReposicion.ENTREGADO.label -> EstadoSolicitudReposicion.ENTREGADO
            else -> return null
        }
        val etiqueta = estado.label.lowercase(Locale.ROOT)
        return AlertaRealtime(
            clave = "reposicion-${dto.id}-${estado.label}",
            titulo = "Reposición: ${estado.label}",
            texto = "${dto.nombreProducto} · ${dto.cantidadSolicitada} und. fue marcado como $etiqueta.",
            ts = dto.actualizado ?: dto.fecha,
        )
    }

    private val ROLES_RESIDENTE = setOf(Rol.PROPIETARIO.label, Rol.INQUILINO.label)
}
