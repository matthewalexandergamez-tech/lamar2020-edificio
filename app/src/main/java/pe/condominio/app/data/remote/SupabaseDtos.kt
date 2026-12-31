package pe.condominio.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/* ============ TABLAS DE LECTURA ============ */

@Serializable
data class PerfilDto(
    val id: String,
    val nombre: String,
    val email: String,
    val rol: String,
    val depto: String? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
    val telefono: String? = null,
)

@Serializable
data class DepartamentoDto(
    val numero: String,
    val propietario: String = "—",
    val ocupado: Boolean = false,
    val correo: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    val estacionamientos: Int = 0,
    @SerialName("numeros_estacionamiento") val numerosEstacionamiento: String = "",
    val mascotas: String = "",
    @SerialName("contacto_emergencia") val contactoEmergencia: String = "",
    @SerialName("info_adicional") val infoAdicional: String = "",
    @SerialName("recomendaciones_conserjeria") val recomendacionesConserjeria: String = "",
)

@Serializable
data class InquilinoDto(
    val id: Long,
    val depto: String,
    val nombre: String,
    val email: String,
    val telefono: String = "",
    val whatsapp: String = "",
    @SerialName("fecha_inicio") val fechaInicio: String,
    @SerialName("fecha_fin") val fechaFin: String,
    val recomendaciones: String = "",
    val activo: Boolean = true,
    @SerialName("usuario_id") val usuarioId: String? = null,
)

/** Integrante del departamento (propietario, cónyuge, hijo/a, familiar, etc.) con su foto. */
@Serializable
data class IntegranteDto(
    val id: Long,
    val depto: String,
    val nombre: String,
    @SerialName("rol_parentesco") val rolParentesco: String = "Propietario",
    val correo: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val activo: Boolean = true,
)

@Serializable
data class PaqueteDto(
    val id: Long,
    val depto: String,
    val remitente: String,
    val descripcion: String = "",
    val fecha: String,
    val estado: String = "Recibido",
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val tipo: String = "Paquete",
    val destinatario: String = "",
    @SerialName("confirmado_por_residente") val confirmadoPorResidente: Boolean = false,
    @SerialName("fecha_confirmacion") val fechaConfirmacion: String? = null,
    @SerialName("confirmado_por_nombre") val confirmadoPorNombre: String = "",
    @SerialName("entregado_el") val entregadoEl: String? = null,
    val condicion: String = "NO_PERECIBLE",
    @SerialName("persona_recoge") val personaRecoge: String = "",
    @SerialName("autorizado_recojo_por") val autorizadoRecojoPor: String = "",
    @SerialName("fecha_autorizacion_recojo") val fechaAutorizacionRecojo: String? = null,
)

@Serializable
data class VisitaDto(
    val id: Long,
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val fecha: String,
    val tipo: String = "Visita residente",
    val estado: String = "En edificio",
    @SerialName("hora_ingreso") val horaIngreso: String? = null,
    @SerialName("hora_salida") val horaSalida: String? = null,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
    @SerialName("autorizado_por") val autorizadoPor: String = "",
    @SerialName("programado_para") val programadoPara: String? = null,
    @SerialName("registrado_por_rol") val registradoPorRol: String = "",
    @SerialName("codigo_acceso") val codigoAcceso: String? = null,
    @SerialName("foto_documento") val fotoDocumento: String? = null,
)

@Serializable
data class CodigoPaseDto(
    val codigo: String,
)

@Serializable
data class ReservaDto(
    val id: Long,
    val area: String,
    val depto: String,
    val fecha: String,
    val hora: String,
    @SerialName("hora_fin") val horaFin: String? = null,
    val estado: String = "Pendiente",
    @SerialName("solicita_limpieza") val solicitaLimpieza: Boolean = false,
    @SerialName("estado_entrega") val estadoEntrega: String? = null,
    @SerialName("observaciones_entrega") val observacionesEntrega: String = "",
    @SerialName("entrega_reportada_por_nombre") val entregaReportadaPorNombre: String? = null,
    @SerialName("entrega_el") val entregaEl: String? = null,
)

@Serializable
data class ReservaFotoDto(
    val id: String,
    @SerialName("reserva_id") val reservaId: Long,
    @SerialName("storage_path") val storagePath: String,
    val ts: String,
)

@Serializable
data class GastoDto(
    val id: Long,
    val concepto: String,
    val categoria: String,
    val monto: Double,
    val depto: String? = null,
    val estado: String = "Pendiente",
)

@Serializable
data class AnuncioDto(
    val id: Long,
    val titulo: String,
    val texto: String,
    val fecha: String,
    @SerialName("autor_nombre") val autorNombre: String = "",
)

@Serializable
data class IncidenciaDto(
    val id: Long,
    val titulo: String,
    val depto: String = "Común",
    val estado: String = "Pendiente",
    val fecha: String,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String = "",
    @SerialName("hora_incidencia") val horaIncidencia: String = "",
    @SerialName("reportado_por") val reportadoPor: String? = null,
    @SerialName("depto_reportante") val deptoReportante: String = "",
)

@Serializable
data class IncidenciaFotoDto(
    val id: String,
    @SerialName("incidencia_id") val incidenciaId: Long,
    @SerialName("storage_path") val storagePath: String,
    val ts: String,
    @SerialName("subido_por_nombre") val subidoPorNombre: String = "",
)

@Serializable
data class MedidorDto(
    val id: Long,
    val periodo: String,
    val tipo: String,
    val depto: String? = null,
    @SerialName("lectura_anterior") val lecturaAnterior: Double? = null,
    @SerialName("lectura_actual") val lecturaActual: Double,
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val costo: Double? = null,
    val notas: String = "",
    val publicado: Boolean = false,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
    val fecha: String,
)

@Serializable
data class DirectorioDto(
    val id: Long,
    val nombre: String,
    val categoria: String,
    val telefono: String = "",
    val whatsapp: String = "",
    val direccion: String = "",
    val notas: String = "",
    val tipo: String = "Local / delivery",
    val activo: Boolean = true,
    val rubro: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
)

@Serializable
data class ReglamentoDto(
    val id: Long,
    val seccion: String = "General",
    val titulo: String,
    val contenido: String,
    val orden: Int = 0,
    val actualizado: String? = null,
)

@Serializable
data class TelefonoEmergenciaDto(
    val id: Long,
    val nombre: String,
    val telefono: String,
    val categoria: String = "Emergencia",
    val notas: String = "",
    val orden: Int = 0,
)

@Serializable
data class MonedaLavanderiaDto(
    val id: Long,
    val depto: String,
    val cantidad: Int,
    val fecha: String,
    val notas: String = "",
    @SerialName("precio_unitario") val precioUnitario: Double? = null,
    val liquidado: Boolean = false,
    @SerialName("liquidado_el") val liquidadoEl: String? = null,
    @SerialName("liquidado_por") val liquidadoPor: String = "",
    @SerialName("gasto_id") val gastoId: Long? = null,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
)

@Serializable
data class ReporteDanoDto(
    val id: Long,
    val objeto: String,
    val ubicacion: String,
    val descripcion: String = "",
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val estado: String = "Reportado",
    @SerialName("fecha_reporte") val fechaReporte: String,
    @SerialName("fecha_reparacion") val fechaReparacion: String? = null,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String = "",
    @SerialName("reparado_por_nombre") val reparadoPorNombre: String? = null,
    val creado: String? = null,
)

@Serializable
data class MantenimientoDetalleDto(
    val id: Long,
    val categoria: String,
    val servicio: String,
    val detalle: String = "",
    val fecha: String,
    @SerialName("proxima_recarga") val proximaRecarga: String? = null,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
    val creado: String? = null,
)

@Serializable
data class SolicitudServicioDto(
    val id: Long,
    @SerialName("servicio_id") val servicioId: Long,
    @SerialName("servicio_nombre") val servicioNombre: String,
    val depto: String,
    val detalle: String,
    val estado: String = "Pendiente de contacto",
    val fecha: String,
    val actualizado: String,
)

@Serializable
data class InventarioDto(
    val id: Long,
    val nombre: String,
    val categoria: String,
    val cantidad: Int = 0,
    @SerialName("estado_fisico") val estadoFisico: String = "Bueno",
    @SerialName("estado_reposicion") val estadoReposicion: String = "Disponible",
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val notas: String = "",
)

@Serializable
data class CompraDto(
    val id: Long,
    val tipo: String,
    val concepto: String,
    val monto: Double,
    val fecha: String,
    @SerialName("foto_producto_path") val fotoProductoPath: String? = null,
    @SerialName("foto_boleta_path") val fotoBoletaPath: String? = null,
    val estado: String = "Por pagar",
    val voucher: String = "",
    @SerialName("numero_operacion") val numeroOperacion: String = "",
    @SerialName("registrado_por_nombre") val registradoPorNombre: String = "",
    @SerialName("pagado_por_nombre") val pagadoPorNombre: String? = null,
    @SerialName("fecha_pago") val fechaPago: String? = null,
)

@Serializable
data class SolicitudReposicionDto(
    val id: Long,
    @SerialName("item_id") val itemId: Long? = null,
    @SerialName("nombre_producto") val nombreProducto: String,
    val categoria: String = "Herramientas y equipos",
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("cantidad_solicitada") val cantidadSolicitada: Int = 1,
    val fecha: String = "",
    val estado: String = "Pendiente",
    @SerialName("solicitado_por") val solicitadoPor: String? = null,
    @SerialName("solicitado_por_nombre") val solicitadoPorNombre: String = "",
    val actualizado: String? = null,
)

@Serializable
data class ChecklistPlantillaDto(
    val id: Long,
    val texto: String,
    val orden: Int = 0,
    val activo: Boolean = true,
)

@Serializable
data class ChecklistRegistroDto(
    val id: Long,
    val fecha: String,
    val turno: String,
    @SerialName("encargado_nombre") val encargadoNombre: String = "",
    val nota: String = "",
    val estado: String = "En curso",
    val creado: String,
    @SerialName("cerrado_por_nombre") val cerradoPorNombre: String? = null,
    @SerialName("cerrado_el") val cerradoEl: String? = null,
)

@Serializable
data class ChecklistItemDto(
    val id: Long,
    @SerialName("registro_id") val registroId: Long,
    val texto: String,
    val hecho: Boolean = false,
    val hora: String? = null,
    val orden: Int = 0,
)

@Serializable
data class EventoDto(
    val id: Long,
    val fecha: String,
    @SerialName("actor_nombre") val actorNombre: String = "—",
    val rol: String = "—",
    val tipo: String,
    val detalle: String,
)

/* ============ INSERCIONES ============ */
/* encodeDefaults = false: los campos omitidos usan el default de Postgres. */

@Serializable
data class DepartamentoUpsert(
    val numero: String,
    val propietario: String,
    val ocupado: Boolean? = null,
    val correo: String,
    val telefono: String,
    val whatsapp: String,
    val estacionamientos: Int? = null,
    @SerialName("numeros_estacionamiento") val numerosEstacionamiento: String,
    val mascotas: String,
    @SerialName("contacto_emergencia") val contactoEmergencia: String,
    @SerialName("info_adicional") val infoAdicional: String,
    @SerialName("recomendaciones_conserjeria") val recomendacionesConserjeria: String,
)

@Serializable
data class InquilinoInsert(
    val depto: String,
    val nombre: String,
    val email: String,
    val telefono: String = "",
    val whatsapp: String = "",
    @SerialName("fecha_inicio") val fechaInicio: String,
    @SerialName("fecha_fin") val fechaFin: String,
    val recomendaciones: String = "",
    val activo: Boolean? = null,
    @SerialName("usuario_id") val usuarioId: String? = null,
)

@Serializable
data class IntegranteInsert(
    val depto: String,
    val nombre: String,
    @SerialName("rol_parentesco") val rolParentesco: String = "Propietario",
    val correo: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val activo: Boolean? = null,
)

@Serializable
data class PaqueteInsert(
    val depto: String,
    val remitente: String,
    val descripcion: String = "",
    val estado: String = "Recibido",
    val tipo: String = "Paquete",
    val destinatario: String = "",
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val condicion: String = "NO_PERECIBLE",
)

@Serializable
data class VisitaInsert(
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val tipo: String,
    val estado: String,
    @SerialName("hora_ingreso") val horaIngreso: String? = null,
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
    @SerialName("autorizado_por") val autorizadoPor: String = "",
    @SerialName("programado_para") val programadoPara: String? = null,
    @SerialName("registrado_por_rol") val registradoPorRol: String = "",
    @SerialName("foto_documento") val fotoDocumento: String? = null,
)

@Serializable
data class ReservaInsert(
    val area: String,
    val depto: String,
    val fecha: String,
    val hora: String,
    @SerialName("hora_fin") val horaFin: String,
    val estado: String = "Pendiente",
    @SerialName("solicita_limpieza") val solicitaLimpieza: Boolean? = null,
    @SerialName("solicitado_por") val solicitadoPor: String,
    @SerialName("solicitado_por_nombre") val solicitadoPorNombre: String,
)

@Serializable
data class ReservaFotoInsert(
    @SerialName("reserva_id") val reservaId: Long,
    @SerialName("storage_path") val storagePath: String,
    val ts: String? = null,
)

@Serializable
data class GastoInsert(
    val concepto: String,
    val categoria: String,
    val monto: Double,
    val depto: String? = null,
    val estado: String = "Pendiente",
    @SerialName("creado_por") val creadoPor: String,
    @SerialName("creado_por_nombre") val creadoPorNombre: String,
)

@Serializable
data class AnuncioInsert(
    val titulo: String,
    val texto: String,
    val autor: String,
    @SerialName("autor_nombre") val autorNombre: String,
)

@Serializable
data class IncidenciaInsert(
    val titulo: String,
    val depto: String = "Común",
    val estado: String = "Pendiente",
    @SerialName("reportado_por") val reportadoPor: String,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String,
    @SerialName("hora_incidencia") val horaIncidencia: String = "",
    @SerialName("depto_reportante") val deptoReportante: String = "",
)

@Serializable
data class IncidenciaFotoInsert(
    @SerialName("incidencia_id") val incidenciaId: Long,
    @SerialName("storage_path") val storagePath: String,
    val ts: String? = null,
    @SerialName("subido_por") val subidoPor: String,
    @SerialName("subido_por_nombre") val subidoPorNombre: String,
)

@Serializable
data class MedidorInsert(
    val periodo: String,
    val tipo: String,
    val depto: String? = null,
    @SerialName("lectura_anterior") val lecturaAnterior: Double? = null,
    @SerialName("lectura_actual") val lecturaActual: Double,
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val costo: Double? = null,
    val notas: String = "",
    val publicado: Boolean? = null,
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class DirectorioInsert(
    val nombre: String,
    val categoria: String,
    val telefono: String = "",
    val whatsapp: String = "",
    val direccion: String = "",
    val notas: String = "",
    val tipo: String,
    val activo: Boolean? = null,
    val rubro: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
)

@Serializable
data class ReglamentoUpsert(
    val seccion: String,
    val titulo: String,
    val contenido: String,
    val orden: Int = 0,
)

@Serializable
data class TelefonoEmergenciaUpsert(
    val nombre: String,
    val telefono: String,
    val categoria: String = "Emergencia",
    val notas: String = "",
    val orden: Int = 0,
)

@Serializable
data class MonedaLavanderiaInsert(
    val depto: String,
    val cantidad: Int,
    val notas: String = "",
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class ReporteDanoInsert(
    val objeto: String,
    val ubicacion: String,
    val descripcion: String = "",
    @SerialName("foto_storage_path") val fotoStoragePath: String,
    val estado: String = "Reportado",
    @SerialName("reportado_por") val reportadoPor: String,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String,
)

@Serializable
data class MantenimientoDetalleInsert(
    val categoria: String,
    val servicio: String,
    val detalle: String = "",
    val fecha: String,
    @SerialName("proxima_recarga") val proximaRecarga: String? = null,
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class SolicitudServicioInsert(
    @SerialName("servicio_id") val servicioId: Long,
    @SerialName("servicio_nombre") val servicioNombre: String,
    val depto: String,
    val detalle: String,
    val estado: String = "Pendiente de contacto",
)

@Serializable
data class InventarioInsert(
    val nombre: String,
    val categoria: String,
    val cantidad: Int? = null,
    @SerialName("estado_fisico") val estadoFisico: String,
    @SerialName("estado_reposicion") val estadoReposicion: String,
    @SerialName("foto_storage_path") val fotoStoragePath: String? = null,
    val notas: String = "",
)

@Serializable
data class CompraInsert(
    val tipo: String,
    val concepto: String,
    val monto: Double,
    @SerialName("foto_producto_path") val fotoProductoPath: String? = null,
    @SerialName("foto_boleta_path") val fotoBoletaPath: String? = null,
    val estado: String,
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class SolicitudReposicionInsert(
    @SerialName("item_id") val itemId: Long? = null,
    @SerialName("nombre_producto") val nombreProducto: String,
    val categoria: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("cantidad_solicitada") val cantidadSolicitada: Int,
    @SerialName("solicitado_por") val solicitadoPor: String,
    @SerialName("solicitado_por_nombre") val solicitadoPorNombre: String,
    val estado: String = "Pendiente",
)

@Serializable
data class ChecklistRegistroInsert(
    val fecha: String,
    val turno: String,
    val encargado: String,
    @SerialName("encargado_nombre") val encargadoNombre: String,
    val nota: String = "",
    val estado: String = "En curso",
)

@Serializable
data class ChecklistItemInsert(
    @SerialName("registro_id") val registroId: Long,
    val texto: String,
    val hecho: Boolean = false,
    val orden: Int = 0,
)

@Serializable
data class ChecklistPlantillaInsert(
    val texto: String,
    val orden: Int,
    val activo: Boolean = true,
)
