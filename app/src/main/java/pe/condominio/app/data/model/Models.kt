package pe.condominio.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Roles del sistema. Los nombres serializados coinciden con el prototipo web. */
@Serializable
enum class Rol(val label: String) {
    @SerialName("admin")
    ADMIN("admin"),

    @SerialName("conserje")
    CONSERJE("conserje"),

    @SerialName("propietario")
    PROPIETARIO("propietario");

    companion object {
        fun fromKey(key: String): Rol? = entries.firstOrNull { it.label.equals(key, ignoreCase = true) }
    }
}

@Serializable
enum class EstadoPaquete(val label: String) {
    @SerialName("Recibido")
    RECIBIDO("Recibido"),

    @SerialName("Entregado")
    ENTREGADO("Entregado"),
}

@Serializable
enum class EstadoVisita(val label: String) {
    @SerialName("Registrada")
    REGISTRADA("Registrada"),
}

@Serializable
enum class EstadoReserva(val label: String) {
    @SerialName("Pendiente")
    PENDIENTE("Pendiente"),

    @SerialName("Confirmada")
    CONFIRMADA("Confirmada"),

    @SerialName("Cancelada")
    CANCELADA("Cancelada"),
}

@Serializable
enum class EstadoGasto(val label: String) {
    @SerialName("Pendiente")
    PENDIENTE("Pendiente"),

    @SerialName("Pagado")
    PAGADO("Pagado"),
}

@Serializable
enum class EstadoIncidencia(val label: String) {
    @SerialName("Abierta")
    ABIERTA("Abierta"),

    @SerialName("Resuelta")
    RESUELTA("Resuelta"),
}

@Serializable
enum class EstadoChecklist(val label: String) {
    @SerialName("En curso")
    EN_CURSO("En curso"),

    @SerialName("Finalizado")
    FINALIZADO("Finalizado"),
}

@Serializable
enum class Turno(val label: String) {
    @SerialName("Mañana")
    MANANA("Mañana"),

    @SerialName("Tarde")
    TARDE("Tarde"),

    @SerialName("Noche")
    NOCHE("Noche"),
}

@Serializable
data class Usuario(
    val id: String,
    val nombre: String,
    val email: String,
    /** Solo para el prototipo local. En producción se usa Supabase Auth / hash. */
    val password: String,
    val rol: Rol,
    val depto: String? = null,
)

@Serializable
data class Departamento(
    val numero: String,
    val propietario: String = "—",
    val ocupado: Boolean = false,
)

@Serializable
data class Paquete(
    val id: Long,
    val depto: String,
    val remitente: String,
    val descripcion: String,
    val fecha: String,
    val estado: EstadoPaquete = EstadoPaquete.RECIBIDO,
    val registradoPor: String,
)

@Serializable
data class Visita(
    val id: Long,
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val fecha: String,
    val estado: EstadoVisita = EstadoVisita.REGISTRADA,
)

@Serializable
data class Reserva(
    val id: Long,
    val area: String,
    val depto: String,
    val fecha: String,
    val hora: String,
    val estado: EstadoReserva = EstadoReserva.PENDIENTE,
)

@Serializable
data class Gasto(
    val id: Long,
    val concepto: String,
    val categoria: String,
    val monto: Double,
    val depto: String = "—",
    val estado: EstadoGasto = EstadoGasto.PENDIENTE,
)

@Serializable
data class Anuncio(
    val id: Long,
    val titulo: String,
    val texto: String,
    val fecha: String,
    val autor: String,
)

/**
 * Las fotos se guardan como archivo JPEG dentro de filesDir/photos, nunca en base64.
 * En modo Supabase, [storagePath] y [remoteId] identifican el objeto en Storage y su fila.
 */
@Serializable
data class FotoIncidencia(
    val archivo: String,
    val ts: String,
    val storagePath: String? = null,
    val remoteId: String? = null,
)

@Serializable
data class Incidencia(
    val id: Long,
    val titulo: String,
    val depto: String = "Común",
    val estado: EstadoIncidencia = EstadoIncidencia.ABIERTA,
    val fecha: String,
    val fotos: List<FotoIncidencia> = emptyList(),
)

@Serializable
data class ChecklistItem(
    val texto: String,
    val hecho: Boolean = false,
    val hora: String? = null,
    val id: Long = 0,
)

@Serializable
data class ChecklistRegistro(
    val id: Long,
    val fecha: String,
    val turno: Turno,
    val encargado: String,
    val items: List<ChecklistItem>,
    val nota: String = "",
    val estado: EstadoChecklist = EstadoChecklist.EN_CURSO,
    val creado: String = "",
    val cerradoPor: String? = null,
    val cerradoEl: String? = null,
)

@Serializable
data class Evento(
    val id: Long,
    val fecha: String,
    val actor: String,
    val rol: String,
    val tipo: String,
    val detalle: String,
)

/** Base de datos local completa del prototipo. */
@Serializable
data class AppData(
    val usuarios: List<Usuario> = emptyList(),
    val departamentos: List<Departamento> = emptyList(),
    val paquetes: List<Paquete> = emptyList(),
    val visitas: List<Visita> = emptyList(),
    val reservas: List<Reserva> = emptyList(),
    val gastos: List<Gasto> = emptyList(),
    val anuncios: List<Anuncio> = emptyList(),
    val incidencias: List<Incidencia> = emptyList(),
    val checklistPlantilla: List<String> = emptyList(),
    val checklistRegistros: List<ChecklistRegistro> = emptyList(),
    val eventos: List<Evento> = emptyList(),
)

object Catalogos {
    const val SIN_DEPTO = "—"

    val areasComunes = listOf(
        "Sala de usos múltiples",
        "Quincho / parrilla",
        "Sala de estudios",
        "Gimnasio",
    )

    val categoriasGasto = listOf(
        "Cuota mensual",
        "Fondo de reserva",
        "Multa",
        "Mantenimiento",
        "Extraordinario",
    )

    val turnos = Turno.entries

    const val DIAS_FOTO = 15L
}
