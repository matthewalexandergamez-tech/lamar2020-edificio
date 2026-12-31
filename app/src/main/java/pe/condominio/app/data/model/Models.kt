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

/** Tipo obligatorio de cada envío recibido en conserjería. */
@Serializable
enum class TipoPaquete(val label: String) {
    @SerialName("Paquete")
    PAQUETE("Paquete"),

    @SerialName("Correspondencia")
    CORRESPONDENCIA("Correspondencia"),
}

/** Condición obligatoria del paquete (los perecibles se destacan con alerta). */
@Serializable
enum class CondicionPaquete(val label: String) {
    @SerialName("PERECIBLE")
    PERECIBLE("PERECIBLE"),

    @SerialName("NO_PERECIBLE")
    NO_PERECIBLE("NO_PERECIBLE"),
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
    @SerialName("Programado")
    PROGRAMADO("Programado"),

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
    @SerialName("Pendiente")
    PENDIENTE("Pendiente"),

    @SerialName("En revisión")
    EN_REVISION("En revisión"),

    @SerialName("Resuelto")
    RESUELTO("Resuelto"),
}

/** Estado del reporte de luminarias / objetos averiados del edificio. */
@Serializable
enum class EstadoDano(val label: String) {
    @SerialName("Reportado")
    REPORTADO("Reportado"),

    @SerialName("Reparado")
    REPARADO("Reparado"),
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

/* ============ SOLICITUDES DE REPOSICIÓN ============ */

@Serializable
enum class EstadoSolicitudReposicion(val label: String) {
    @SerialName("Pendiente")
    PENDIENTE("Pendiente"),

    @SerialName("Comprado")
    COMPRADO("Comprado"),

    @SerialName("Entregado")
    ENTREGADO("Entregado"),
}

@Serializable
data class SolicitudReposicion(
    val id: Long,
    val itemId: Long? = null,
    val nombreProducto: String,
    val categoria: CategoriaInventario,
    val fotoUrl: String? = null,
    val cantidadSolicitada: Int = 1,
    val fecha: String = "",
    val estado: EstadoSolicitudReposicion = EstadoSolicitudReposicion.PENDIENTE,
    val solicitadoPorId: String = "",
    val solicitadoPorNombre: String = "",
    val foto: FotoIncidencia? = null,
)

/** Forma en que la compra de reembolso del conserje alimenta su inventario privado. */
sealed interface VinculoInventarioCompra {
    data object Ninguno : VinculoInventarioCompra
    data class SumarExistente(val itemId: Long, val cantidad: Int) : VinculoInventarioCompra
    data class CrearNuevo(val categoria: CategoriaInventario, val cantidad: Int) : VinculoInventarioCompra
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
    /** Ruta de la foto de perfil en Storage (perfiles/<uid>.jpg). */
    val fotoUrl: String? = null,
    /** Teléfono / WhatsApp del perfil. */
    val telefono: String? = null,
    /** Nombre del archivo local en caché para mostrar la foto de perfil. */
    val fotoArchivo: String? = null,
    /** Cambia cuando se reemplaza la foto para recargar la imagen en pantalla. */
    val fotoVersion: Long = 0L,
)

/**
 * Integrante del departamento (propietario, cónyuge, hijos, familiares, etc.).
 * Un mismo departamento puede tener 2, 3, 4 o más integrantes, cada uno con su foto de perfil.
 */
@Serializable
data class Integrante(
    val id: Long = 0L,
    val nombre: String,
    val rolParentesco: String = "Propietario",
    val correo: String = "",
    val telefono: String = "",
    val whatsapp: String = "",
    val foto: FotoIncidencia? = null,
    val activo: Boolean = true,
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
    /** Múltiples integrantes / propietarios del departamento. */
    val integrantes: List<Integrante> = emptyList(),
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
    val tipo: TipoPaquete = TipoPaquete.PAQUETE,
    /** Integrante / inquilino destinatario dentro del departamento. */
    val destinatario: String = "",
    /** El residente confirmó la recepción del paquete. */
    val confirmadoPorResidente: Boolean = false,
    val fechaConfirmacion: String? = null,
    val confirmadoPorNombre: String = "",
    /** Marca de tiempo de la entrega física realizada por conserjería. */
    val entregadoEl: String? = null,
    /** Condición obligatoria definida por conserjería. */
    val condicion: CondicionPaquete = CondicionPaquete.NO_PERECIBLE,
    /** Persona autorizada por el propietario para recoger el paquete. */
    val personaRecoge: String = "",
    val autorizadoRecojoPor: String = "",
    val fechaAutorizacionRecojo: String? = null,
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
    /** Integrante que autorizó o solicitó la visita. */
    val autorizadoPor: String = "",
    /** Fecha/hora esperada cuando la visita fue pre-registrada por un residente. */
    val programadoPara: String = "",
    val registradoPorRol: String = "",
    /** Código único de 4 dígitos generado al pre-registrar un pase rápido. */
    val codigoAcceso: String = "",
    /** Foto opcional del documento/DNI cotejado en portería. */
    val fotoDocumento: FotoIncidencia? = null,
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
    val estado: EstadoIncidencia = EstadoIncidencia.PENDIENTE,
    val fecha: String,
    val fotos: List<FotoIncidencia> = emptyList(),
    /** Hora del evento (obligatoria, autocompletada y editable). */
    val horaIncidencia: String = "",
    /** Autor del reporte (para privacidad: solo admin y su departamento lo ven). */
    val reportadoPorId: String = "",
    val reportadoPorNombre: String = "",
    /** Departamento real del residente que reportó (distinto de la ubicación libre). */
    val deptoReportante: String = "",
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
    /** Rubro del local comercial para el plano interactivo de Punta Hermosa. */
    val rubro: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    /** Foto opcional del local (descargada de Storage o recién elegida). */
    val foto: FotoIncidencia? = null,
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

/** Trabajo particular realizado por el conserje (registro 100 % local, en soles). */
@Serializable
data class TrabajoAdicional(
    val id: Long,
    val descripcion: String,
    val deptoCliente: String = "",
    val fecha: String = "",
    val notas: String = "",
    val monto: Double = 0.0,
    val creado: String = "",
)

/** Categoría del cronograma preventivo del edificio. */
@Serializable
enum class TipoMantenimiento(val label: String) {
    @SerialName("Piscina")
    PISCINA("Piscina"),

    @SerialName("Bombas de agua")
    BOMBAS_AGUA("Bombas de agua"),

    @SerialName("Otro equipo")
    OTRO("Otro equipo"),
}

/** Cronograma preventivo recurrente (piscina verano/invierno, bombas anual, etc.). */
@Serializable
data class MantenimientoProgramado(
    val id: Long,
    val equipo: String,
    val tipo: TipoMantenimiento = TipoMantenimiento.OTRO,
    /** Cada cuántos días toca el servicio (p. ej. 15 verano, 30 invierno, 365 bombas). */
    val frecuenciaDias: Int = 30,
    /** Fecha AAAA-MM-DD del último servicio o del próximo si es nuevo. */
    val ultimoServicio: String = "",
    val proximoServicio: String = "",
    val notas: String = "",
    val activo: Boolean = true,
    val creado: String = "",
)

/** Alarma rápida (llave de paso de agua / cisterna) que dispara una notificación local. */
@Serializable
data class AlarmaRapida(
    val id: Long,
    val titulo: String,
    val descripcion: String = "",
    /** Momento del disparo "yyyy-MM-dd HH:mm". */
    val disparaEl: String,
    val creada: String = "",
    val activa: Boolean = true,
)

/* ============ REGLAMENTO Y POLÍTICAS DE CONVIVENCIA ============ */

@Serializable
data class ArticuloReglamento(
    val id: Long,
    val seccion: String,
    val titulo: String,
    val contenido: String,
    val orden: Int = 0,
    val actualizado: String = "",
)

/* ============ TELÉFONOS DE EMERGENCIA ============ */

@Serializable
data class TelefonoEmergencia(
    val id: Long,
    val nombre: String,
    val telefono: String,
    val categoria: String = "Emergencia",
    val notas: String = "",
    val orden: Int = 0,
)

/* ============ MONEDAS DE LAVANDERÍA ============ */

@Serializable
data class MonedaLavanderia(
    val id: Long,
    val depto: String,
    val cantidad: Int,
    val fecha: String,
    val notas: String = "",
    val precioUnitario: Double? = null,
    val liquidado: Boolean = false,
    val liquidadoEl: String? = null,
    val liquidadoPor: String = "",
    val gastoId: Long? = null,
    val registradoPor: String = "",
)

/* ============ LUMINARIAS DAÑADAS / OBJETOS AVERIADOS ============ */

@Serializable
data class ReporteDano(
    val id: Long,
    val objeto: String,
    val ubicacion: String,
    val descripcion: String = "",
    val foto: FotoIncidencia? = null,
    val estado: EstadoDano = EstadoDano.REPORTADO,
    val fechaReporte: String = "",
    val fechaReparacion: String? = null,
    val reportadoPor: String = "",
    val reparadoPor: String = "",
    val creado: String = "",
)

/* ============ MANTENIMIENTOS TÉCNICOS DETALLADOS ============ */

@Serializable
data class MantenimientoDetalle(
    val id: Long,
    val categoria: String,
    val servicio: String,
    val detalle: String = "",
    val fecha: String = "",
    val proximaRecarga: String = "",
    val registradoPor: String = "",
)

@Serializable
data class ConserjePrivadoData(
    val tareas: List<RutinaTarea> = emptyList(),
    val historial: List<RutinaRegistro> = emptyList(),
    val trabajos: List<TrabajoAdicional> = emptyList(),
    val mantenimientos: List<MantenimientoProgramado> = emptyList(),
    val alarmas: List<AlarmaRapida> = emptyList(),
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
    val solicitudesReposicion: List<SolicitudReposicion> = emptyList(),
    val checklistPlantilla: List<String> = emptyList(),
    val checklistRegistros: List<ChecklistRegistro> = emptyList(),
    val eventos: List<Evento> = emptyList(),
    val reglamento: List<ArticuloReglamento> = emptyList(),
    val telefonosEmergencia: List<TelefonoEmergencia> = emptyList(),
    val monedasLavanderia: List<MonedaLavanderia> = emptyList(),
    val reportesDanos: List<ReporteDano> = emptyList(),
    val mantenimientosDetalle: List<MantenimientoDetalle> = emptyList(),
)

object Catalogos {
    const val SIN_DEPTO = "—"

    /** Catálogo de reservas limitado exclusivamente a Parrilla / Azotea. */
    val areasComunes = listOf(
        "Parrilla / Azotea",
    )

    val rolesIntegrante = listOf(
        "Propietario",
        "Cónyuge",
        "Hijo/a",
        "Familiar",
        "Inquilino",
        "Otro",
    )

    val categoriasGasto = listOf(
        "Cuota mensual",
        "Fondo de reserva",
        "Multa",
        "Mantenimiento",
        "Extraordinario",
        "Consumo de agua",
        "Consumo de luz",
        "Lavandería",
    )

    /** Rubros táctiles del plano comercial de Punta Hermosa (TODOS se agrega en UI). */
    val rubrosComerciales = listOf(
        "COMIDA_RESTAURANTES" to "Comida / Restaurantes",
        "ABASTOS_BODEGAS" to "Abastos / Bodegas",
        "FARMACIAS" to "Farmacias",
        "FERRETERIAS" to "Ferreterías",
        "GAS_AGUA" to "Gas / Agua",
    )

    val categoriasEmergencia = listOf("Emergencia", "Servicios", "Edificio")

    const val EDIFICIO_LAT = -12.3335
    const val EDIFICIO_LNG = -76.8245
    const val EDIFICIO_NOMBRE = "Edificio La Mar 2020"

    val camarasVigilancia = (1..10).map { "Cámara $it" } + "DVR"

    data class ServicioTecnico(
        val categoria: String,
        val servicio: String,
        val label: String,
    )

    /** Catálogo técnico exacto de mantenimientos del edificio. */
    val mantenimientosTecnicos: List<ServicioTecnico> = listOf(
        ServicioTecnico("Piscina", "PISCINA_LIMPIEZA_BASICA", "Mantenimiento filtro de piscina · Limpieza básica"),
        ServicioTecnico("Piscina", "PISCINA_LIMPIEZA_PROFUNDA", "Mantenimiento filtro de piscina · Limpieza profunda"),
        ServicioTecnico("Piscina", "PISCINA_BOMBA", "Mantenimiento de bomba de piscina"),
        ServicioTecnico("Piscina", "PISCINA_LUCES", "Mantenimiento luces de piscina"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_LIMPIEZA_CISTERNA", "Limpieza de cisterna"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_ACCESORIOS_CISTERNA", "Cambio de accesorios de cisterna"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_TABLERO_BOMBA_DESAGUE", "Revisión de tablero de bomba de desagüe"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_TABLERO_BOMBA_AGUA", "Revisión de tablero de bomba de agua"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_BOMBA_1_DESAGUE", "Bomba 1 de desagüe"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_BOMBA_2_DESAGUE", "Bomba 2 de desagüe"),
        ServicioTecnico("Sótano y Sistemas Hidráulicos", "SOTANO_ACCESORIOS_BOMBAS", "Accesorio de bombas"),
        ServicioTecnico("Cámaras y Seguridad", "CAMARAS_VIGILANCIA", "Mantenimiento de cámaras de videovigilancia (10 cámaras + DVR)"),
        ServicioTecnico("Equipos y Accesos", "EQUIPOS_ASCENSOR", "Mantenimiento del ascensor"),
        ServicioTecnico("Equipos y Accesos", "EQUIPOS_LAVADORA", "Mantenimiento de lavadora"),
        ServicioTecnico("Equipos y Accesos", "EQUIPOS_PUERTA_1", "Aperturas de puerta · Puerta 1 (Izquierda cochera)"),
        ServicioTecnico("Equipos y Accesos", "EQUIPOS_PUERTA_2", "Aperturas de puerta · Puerta 2 (Derecha cochera)"),
        ServicioTecnico("Equipos y Accesos", "EQUIPOS_PUERTA_3", "Aperturas de puerta · Puerta 3 (Sótano)"),
        ServicioTecnico("Extintores", "EXTINTORES_RECARGA", "Recarga de extintores"),
    )

    val estadosCamara = listOf("OK", "Con observación", "Fallando", "Sin señal", "No aplica")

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
}
