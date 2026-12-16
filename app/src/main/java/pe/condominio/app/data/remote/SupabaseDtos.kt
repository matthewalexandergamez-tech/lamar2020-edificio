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
)

@Serializable
data class DepartamentoDto(
    val numero: String,
    val propietario: String = "—",
    val ocupado: Boolean = false,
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
)

@Serializable
data class VisitaDto(
    val id: Long,
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val fecha: String,
    val estado: String = "Registrada",
)

@Serializable
data class ReservaDto(
    val id: Long,
    val area: String,
    val depto: String,
    val fecha: String,
    val hora: String,
    val estado: String = "Pendiente",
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
    val estado: String = "Abierta",
    val fecha: String,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String = "",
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
/* Los campos con valor por defecto se omiten si coinciden con el default de Postgres. */

@Serializable
data class PaqueteInsert(
    val depto: String,
    val remitente: String,
    val descripcion: String = "",
    val estado: String = "Recibido",
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class VisitaInsert(
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val estado: String = "Registrada",
    @SerialName("registrado_por") val registradoPor: String,
    @SerialName("registrado_por_nombre") val registradoPorNombre: String,
)

@Serializable
data class ReservaInsert(
    val area: String,
    val depto: String,
    val fecha: String,
    val hora: String,
    val estado: String = "Pendiente",
    @SerialName("solicitado_por") val solicitadoPor: String,
    @SerialName("solicitado_por_nombre") val solicitadoPorNombre: String,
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
    val estado: String = "Abierta",
    @SerialName("reportado_por") val reportadoPor: String,
    @SerialName("reportado_por_nombre") val reportadoPorNombre: String,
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
