package pe.condominio.app.data.backend

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.ArticuloReglamento
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.EstadoEntrega
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.EstadoSolicitudReposicion
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Inquilino
import pe.condominio.app.data.model.InventarioItem
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.TelefonoEmergencia
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.VinculoInventarioCompra

/**
 * Fachada común para el prototipo local y Supabase.
 * La UI y el ViewModel no necesitan saber cuál está activo.
 */
interface CondominioBackend {
    val data: StateFlow<AppData>
    val sesion: StateFlow<Usuario?>
    val cargando: StateFlow<Boolean>

    /** Registros críticos del conserje pendientes de sincronizar (solo aplica en modo Supabase). */
    val pendientesOffline: StateFlow<Int>
    val sincronizandoOffline: StateFlow<Boolean>

    /** Avisos globales para la UI (guardado offline, sincronización completada). */
    val avisosOffline: SharedFlow<String>

    /** Reintenta subir la cola offline del usuario actual. Devuelve cuántas operaciones subió. */
    suspend fun sincronizarOffline(): Int

    suspend fun iniciar()
    suspend fun login(email: String, password: String): String?
    suspend fun logout()

    /** Autoregistro validado contra el padrón. Devuelve mensaje de error o null si tuvo éxito. */
    suspend fun registrarPropietario(nombre: String, email: String, password: String): String?

    suspend fun guardarDepartamento(departamento: Departamento): Boolean
    suspend fun crearInquilino(inquilino: Inquilino): Boolean
    suspend fun desactivarInquilino(id: Long): Boolean
    suspend fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: pe.condominio.app.data.model.Rol,
        depto: String?,
    ): Boolean

    /* ============ MI PERFIL ============ */

    /** Actualiza nombre y teléfono del usuario autenticado. */
    suspend fun actualizarPerfil(nombre: String, telefono: String): Boolean

    /** Sube (o reemplaza) la foto de perfil y la asocia al usuario autenticado. */
    suspend fun actualizarFotoPerfil(foto: FotoIncidencia): Boolean

    /** Cambia la contraseña del usuario autenticado. Devuelve mensaje de error o null si tuvo éxito. */
    suspend fun cambiarPassword(actual: String, nueva: String): String?

    suspend fun registrarPaquete(
        depto: String,
        tipo: TipoPaquete,
        destinatario: String,
        remitente: String,
        descripcion: String,
        foto: FotoIncidencia?,
        condicion: CondicionPaquete = CondicionPaquete.NO_PERECIBLE,
    ): Boolean
    suspend fun confirmarRecepcionPaquete(id: Long): Boolean
    suspend fun entregarPaquete(id: Long): Boolean
    suspend fun autorizarRecojoPaquete(id: Long, personaRecoge: String): Boolean

    suspend fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String = "",
        fotoDocumento: FotoIncidencia? = null,
    ): Boolean
    /** Devuelve el código de acceso de 4 dígitos del pase rápido, o null si falló. */
    suspend fun preRegistrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        programadoPara: String,
    ): String?
    suspend fun validarIngreso(id: Long, fotoDocumento: FotoIncidencia? = null): Boolean
    suspend fun marcarSalida(id: Long): Boolean

    suspend fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        solicitaLimpieza: Boolean,
    ): Boolean
    suspend fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean
    suspend fun registrarEntregaReserva(
        id: Long,
        estadoEntrega: EstadoEntrega,
        fotos: List<FotoIncidencia>,
        observaciones: String,
    ): Boolean

    suspend fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean
    suspend fun marcarPagado(id: Long): Boolean
    suspend fun publicarAnuncio(titulo: String, texto: String): Boolean
    suspend fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        horaIncidencia: String,
        fotos: List<FotoIncidencia>,
    ): Boolean
    suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean
    suspend fun cambiarEstadoIncidencia(id: Long, estado: EstadoIncidencia): Boolean

    suspend fun guardarArticuloReglamento(articulo: ArticuloReglamento): Boolean
    suspend fun eliminarArticuloReglamento(id: Long): Boolean
    suspend fun guardarTelefonoEmergencia(telefono: TelefonoEmergencia): Boolean
    suspend fun eliminarTelefonoEmergencia(id: Long): Boolean
    suspend fun registrarMonedasLavanderia(depto: String, cantidad: Int, notas: String): Boolean
    suspend fun liquidarMonedasLavanderia(depto: String, precioPorMoneda: Double): Boolean
    suspend fun reportarDano(
        objeto: String,
        ubicacion: String,
        descripcion: String,
        foto: FotoIncidencia,
    ): Boolean
    suspend fun marcarDanoReparado(id: Long): Boolean
    suspend fun registrarMantenimientoDetalle(
        categoria: String,
        servicio: String,
        detalle: String,
        fecha: String,
        proximaRecarga: String,
    ): Boolean

    suspend fun guardarMedidor(medidor: Medidor): Boolean
    suspend fun publicarMedidor(id: Long, costo: Double?, notas: String, generarCargo: Boolean): Boolean

    suspend fun guardarDirectorio(item: Directorio): Boolean
    suspend fun eliminarDirectorio(id: Long): Boolean
    suspend fun solicitarServicio(servicioId: Long, depto: String, detalle: String): Boolean
    suspend fun cambiarEstadoSolicitud(id: Long, estado: EstadoSolicitud): Boolean

    suspend fun guardarInventario(item: InventarioItem): Boolean
    suspend fun eliminarInventario(id: Long): Boolean
    suspend fun crearSolicitudReposicion(item: InventarioItem, cantidadSolicitada: Int): Boolean
    suspend fun actualizarEstadoSolicitudReposicion(id: Long, estado: EstadoSolicitudReposicion): Boolean

    suspend fun registrarCompra(
        compra: Compra,
        vinculoInventario: VinculoInventarioCompra = VinculoInventarioCompra.Ninguno,
    ): Boolean
    suspend fun actualizarPagoCompra(
        id: Long,
        voucher: String,
        numeroOperacion: String,
        pagado: Boolean,
    ): Boolean

    suspend fun iniciarTurno(fecha: String, turno: Turno): Boolean
    suspend fun toggleChecklistItem(registroId: Long, indice: Int): Boolean
    suspend fun guardarNotaChecklist(registroId: Long, nota: String): Boolean
    suspend fun finalizarTurno(registroId: Long, nota: String?): Boolean
    suspend fun agregarFuncionPlantilla(texto: String): Boolean

    /** El conserje puede agregar, editar o quitar ítems del turno en cualquier momento. */
    suspend fun agregarItemChecklist(registroId: Long, texto: String): Boolean
    suspend fun editarItemChecklist(registroId: Long, indice: Int, texto: String): Boolean
    suspend fun eliminarItemChecklist(registroId: Long, indice: Int): Boolean
}
