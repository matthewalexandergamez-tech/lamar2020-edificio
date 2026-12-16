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
    PROPIETARIO("propietario"),

    @SerialName("inquilino")
    INQUILINO("inquilino");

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

/** Tipo de acceso: visita de un residente o servicio/técnico (limpieza, proveedor, mudanza). */
@Serializable
enum class TipoAcceso(val label: String) {
    @SerialName("Visita residente")
    VISITA_RESIDENTE("Visita residente"),

    @SerialName("Servicio / técnico")
    SERVICIO_LIMPIEZA_TECNICO("Servicio / técnico"),
}

/** Estado del control de accesos con hora de ingreso y salida. */
@Serializable
enum class EstadoAcceso(val label: String) {
    @SerialName("En edificio")
    EN_EDIFICIO("En edificio"),

    @SerialName("Retirado")
    RETIRADO("Retirado"),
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

/** Resultado de la verificación post-uso del área reservada (conserje). */
@Serializable
enum class EstadoEntrega(val label: String) {
    @SerialName("Limpio y conforme")
    LIMPIO_CONFORME("Limpio y conforme"),

    @SerialName("Requiere limpieza adicional")
    REQUIERE_LIMPIEZA_ADICIONAL("Requiere limpieza adicional"),

    @SerialName("Con observaciones")
    CON_OBSERVACIONES("Con observaciones"),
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

/* ============ MEDIDORES ============ */

@Serializable
enum class TipoMedidor(val label: String) {
    @SerialName("Agua departamento")
    AGUA_DEPTO("Agua departamento"),

    @SerialName("Agua general")
    AGUA_GENERAL("Agua general"),

    @SerialName("Luz general")
    LUZ_GENERAL("Luz general"),
}

/* ============ DIRECTORIO Y SERVICIOS ============ */

@Serializable
enum class TipoDirectorio(val label: String) {
    @SerialName("Local / delivery")
    LOCAL_DELIVERY("Local / delivery"),

    @SerialName("Servicio del hogar")
    SERVICIO_HOGAR("Servicio del hogar"),
}

@Serializable
enum class EstadoSolicitud(val label: String) {
    @SerialName("Pendiente de contacto")
    PENDIENTE_CONTACTO("Pendiente de contacto"),

    @SerialName("En coordinación")
    EN_COORDINACION("En coordinación"),

    @SerialName("Programado")
    PROGRAMADO("Programado"),

    @SerialName("Finalizado")
    FINALIZADO("Finalizado"),
}

/* ============ INVENTARIO ============ */

@Serializable
enum class CategoriaInventario(val label: String) {
    @SerialName("Herramientas y equipos")
    HERRAMIENTAS_EQUIPOS("Herramientas y equipos"),

    @SerialName("Insumos de limpieza")
    INSUMOS_LIMPIEZA("Insumos de limpieza"),

    @SerialName("Piezas y repuestos")
    PIEZAS_REPUESTOS("Piezas y repuestos"),
}

@Serializable
enum class EstadoFisico(val label: String) {
    @SerialName("Bueno")
    BUENO("Bueno"),

    @SerialName("Regular")
    REGULAR("Regular"),

    @SerialName("Malo")
    MALO("Malo"),

    @SerialName("Incompleto")
    INCOMPLETO("Incompleto"),
}

@Serializable
enum class EstadoReposicion(val label: String) {
    @SerialName("Disponible")
    DISPONIBLE("Disponible"),

    @SerialName("Se está terminando")
    SE_ESTA_TERMINANDO("Se está terminando"),

    @SerialName("Por pedir")
    POR_PEDIR("Por pedir"),
}

/* ============ COMPRAS Y REEMBOLSOS ============ */

@Serializable
enum class TipoCompra(val label: String) {
    @SerialName("Compra directa")
    COMPRA_ADMIN("Compra directa"),

    @SerialName("Reembolso conserje")
    REEMBOLSO_CONSERJE("Reembolso conserje"),
}

@Serializable
enum class EstadoCompra(val label: String) {
    @SerialName("Por pagar")
    POR_PAGAR("Por pagar"),

    @SerialName("Pagado")
    PAGADO("Pagado"),
}

/* ============ USUARIOS Y PADRÓN ============ */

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

/** Ficha completa del padrón de residentes. */
@Serializable
data class Departamento(
    val numero: String,
    val propietario: String = "—",
    val ocupado: Boolean = false,
    val correo: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    val estacionamientos: Int = 0,
    val numerosEstacionamiento: String = "",
    val mascotas: String = "",
    val contactoEmergencia: String = "",
    val infoAdicional: String = "",
    val recomendacionesConserjeria: String = "",
)

/** Inquilino temporal delegado por el propietario (o por el admin en su propio depto.). */
@Serializable
data class Inquilino(
    val id: Long,
    val depto: String,
    val nombre: String,
    val email: String,
    /** Solo se usa en el prototipo local. En Supabase el inquilino activa su propia cuenta. */
    val password: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    val fechaInicio: String,
    val fechaFin: String,
    val recomendaciones: String = "",
    val activo: Boolean = true,
    val usuarioId: String? = null,
    val creado: String = "",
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
    val foto: FotoIncidencia? = null,
)

@Serializable
data class Visita(
    val id: Long,
    val visitante: String,
    val depto: String,
    val motivo: String = "",
    val fecha: String,
    val tipo: TipoAcceso = TipoAcceso.VISITA_RESIDENTE,
    val estado: EstadoAcceso = EstadoAcceso.EN_EDIFICIO,
    val horaIngreso: String = "",
    val horaSalida: String? = null,
    val registradoPor: String = "",
)

@Serializable
data class Reserva(
    val id: Long,
    val area: String,
    val depto: String,
    val fecha: String,
    /** Hora de inicio (se conserva el nombre para compatibilidad). */
    val hora: String,
    val horaFin: String = "",
    val estado: EstadoReserva = EstadoReserva.PENDIENTE,
    val solicitaLimpieza: Boolean = false,
    val estadoEntrega: EstadoEntrega? = null,
    val observacionesEntrega: String = "",
    val fotosEntrega: List<FotoIncidencia> = emptyList(),
    val entregaReportadaPor: String? = null,
    val entregaEl: String? = null,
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

/* ============ MEDIDORES Y CONSUMOS ============ */

@Serializable
data class Medidor(
    val id: Long,
    /** Periodo en formato AAAA-MM. */
    val periodo: String,
    val tipo: TipoMedidor,
    /** Departamento para AGUA_DEPTO; null para medidores generales. */
    val depto: String? = null,
    val lecturaAnterior: Double? = null,
    val lecturaActual: Double,
    val foto: FotoIncidencia? = null,
    /** Costo a pagar en soles (lo define el admin al publicar). */
    val costo: Double? = null,
    val notas: String = "",
    val publicado: Boolean = false,
    val registradoPor: String = "",
    val fecha: String = "",
)

/* ============ DIRECTORIO Y SERVICIOS ============ */

@Serializable
data class Directorio(
    val id: Long,
    val nombre: String,
    val categoria: String,
    val telefono: String = "",
    val whatsapp: String = "",
    val direccion: String = "",
    val notas: String = "",
    val tipo: TipoDirectorio = TipoDirectorio.LOCAL_DELIVERY,
    val activo: Boolean = true,
)

@Serializable
data class SolicitudServicio(
    val id: Long,
    val servicioId: Long,
    val servicioNombre: String,
    val depto: String,
    val detalle: String,
    val estado: EstadoSolicitud = EstadoSolicitud.PENDIENTE_CONTACTO,
    val fecha: String = "",
    val actualizado: String = "",
)

/* ============ INVENTARIO ============ */

@Serializable
data class InventarioItem(
    val id: Long,
    val nombre: String,
    val categoria: CategoriaInventario,
    val cantidad: Int = 0,
    val estadoFisico: EstadoFisico = EstadoFisico.BUENO,
    val estadoReposicion: EstadoReposicion = EstadoReposicion.DISPONIBLE,
    val foto: FotoIncidencia? = null,
    val notas: String = "",
)

/* ============ COMPRAS Y REEMBOLSOS ============ */

@Serializable
data class Compra(
    val id: Long,
    val tipo: TipoCompra,
    val concepto: String,
    val monto: Double,
    val fecha: String,
    val fotoProducto: FotoIncidencia? = null,
    val fotoBoleta: FotoIncidencia? = null,
    val estado: EstadoCompra = EstadoCompra.POR_PAGAR,
    val voucher: String = "",
    val numeroOperacion: String = "",
    val registradoPor: String = "",
    val pagadoPor: String? = null,
    val fechaPago: String? = null,
)

/* ============ MÓDULO PRIVADO DEL CONSERJE (100 % local) ============ */

@Serializable
data class RutinaTarea(
    val id: Long,
    val nombre: String,
    val acumuladoSeg: Long = 0,
    val enCurso: Boolean = false,
    val inicioMs: Long? = null,
    val creado: String = "",
)

@Serializable
data class RutinaRegistro(
    val id: Long,
    val tareaId: Long,
    val tareaNombre: String,
    val fecha: String,
    val duracionSeg: Long,
    val inicio: String = "",
    val fin: String = "",
)

@Serializable
data class ConserjePrivadoData(
    val tareas: List<RutinaTarea> = emptyList(),
    val historial: List<RutinaRegistro> = emptyList(),
)

/** Base de datos local completa del prototipo. */
@Serializable
data class AppData(
    val usuarios: List<Usuario> = emptyList(),
    val departamentos: List<Departamento> = emptyList(),
    val inquilinos: List<Inquilino> = emptyList(),
    val paquetes: List<Paquete> = emptyList(),
    val visitas: List<Visita> = emptyList(),
    val reservas: List<Reserva> = emptyList(),
    val gastos: List<Gasto> = emptyList(),
    val anuncios: List<Anuncio> = emptyList(),
    val incidencias: List<Incidencia> = emptyList(),
    val medidores: List<Medidor> = emptyList(),
    val directorio: List<Directorio> = emptyList(),
    val solicitudesServicio: List<SolicitudServicio> = emptyList(),
    val inventario: List<InventarioItem> = emptyList(),
    val compras: List<Compra> = emptyList(),
    val checklistPlantilla: List<String> = emptyList(),
    val checklistRegistros: List<ChecklistRegistro> = emptyList(),
    val eventos: List<Evento> = emptyList(),
)

object Catalogos {
    const val SIN_DEPTO = "—"

    val areasComunes = listOf(
        "Parrilla / Azotea",
        "Salón Social",
        "Sala de usos múltiples",
        "Gimnasio",
    )

    val categoriasGasto = listOf(
        "Cuota mensual",
        "Fondo de reserva",
        "Multa",
        "Mantenimiento",
        "Extraordinario",
        "Consumo de agua",
        "Consumo de luz",
    )

    val categoriasLocal = listOf(
        "Restaurante",
        "Bodega",
        "Farmacia",
        "Gas",
        "Delivery",
        "Comercio local",
    )

    val categoriasServicio = listOf(
        "Limpieza",
        "Pintura",
        "Gasfitería",
        "Electricidad",
        "Técnico",
        "Otro",
    )

    val turnos = Turno.entries

    const val DIAS_FOTO = 15L
}
