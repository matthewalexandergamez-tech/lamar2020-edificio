package pe.condominio.app.data.backend

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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
import pe.condominio.app.data.repository.CondominioRepository

/** Envoltorio del prototipo local existente para que encaje en la fachada suspend. */
class LocalCondominioBackend(context: Context) : CondominioBackend {
    private val repo = CondominioRepository(context)
    private val _cargando = MutableStateFlow(false)

    private val _pendientesOffline = MutableStateFlow(0)
    private val _sincronizandoOffline = MutableStateFlow(false)
    private val _avisosOffline = MutableSharedFlow<String>(extraBufferCapacity = 4)

    override val data: StateFlow<AppData> = repo.data
    override val sesion: StateFlow<Usuario?> = repo.sesion
    override val cargando: StateFlow<Boolean> = _cargando.asStateFlow()
    override val pendientesOffline: StateFlow<Int> = _pendientesOffline.asStateFlow()
    override val sincronizandoOffline: StateFlow<Boolean> = _sincronizandoOffline.asStateFlow()
    override val avisosOffline: SharedFlow<String> = _avisosOffline.asSharedFlow()

    override suspend fun sincronizarOffline(): Int = 0

    override suspend fun iniciar() {
        // El repositorio local ya cargó datos y sesión en su constructor.
    }

    override suspend fun login(email: String, password: String): String? = repo.login(email, password)

    override suspend fun logout() = repo.logout()

    override suspend fun registrarPropietario(nombre: String, email: String, password: String): String? =
        repo.registrarPropietario(nombre, email, password)

    override suspend fun guardarDepartamento(departamento: Departamento): Boolean =
        repo.guardarDepartamento(departamento)

    override suspend fun crearInquilino(inquilino: Inquilino): Boolean = repo.crearInquilino(inquilino)

    override suspend fun desactivarInquilino(id: Long): Boolean = repo.desactivarInquilino(id)

    override suspend fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: pe.condominio.app.data.model.Rol,
        depto: String?,
    ): Boolean = repo.crearUsuario(nombre, email, password, rol, depto)

    override suspend fun actualizarPerfil(nombre: String, telefono: String): Boolean =
        repo.actualizarPerfil(nombre, telefono)

    override suspend fun actualizarFotoPerfil(foto: FotoIncidencia): Boolean =
        repo.actualizarFotoPerfil(foto.archivo)

    override suspend fun cambiarPassword(actual: String, nueva: String): String? =
        repo.cambiarPassword(actual, nueva)

    override suspend fun registrarPaquete(
        depto: String,
        tipo: TipoPaquete,
        destinatario: String,
        remitente: String,
        descripcion: String,
        foto: FotoIncidencia?,
        condicion: CondicionPaquete,
    ): Boolean = repo.registrarPaquete(depto, tipo, destinatario, remitente, descripcion, foto, condicion)

    override suspend fun confirmarRecepcionPaquete(id: Long): Boolean =
        repo.confirmarRecepcionPaquete(id)

    override suspend fun entregarPaquete(id: Long): Boolean = repo.entregarPaquete(id)

    override suspend fun autorizarRecojoPaquete(id: Long, personaRecoge: String): Boolean =
        repo.autorizarRecojoPaquete(id, personaRecoge)

    override suspend fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        fotoDocumento: FotoIncidencia?,
    ): Boolean = repo.registrarVisita(visitante, depto, motivo, tipo, autorizadoPor, fotoDocumento)

    override suspend fun preRegistrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        programadoPara: String,
    ): String? = repo.preRegistrarVisita(visitante, depto, motivo, tipo, autorizadoPor, programadoPara)

    override suspend fun validarIngreso(id: Long, fotoDocumento: FotoIncidencia?): Boolean =
        repo.validarIngreso(id, fotoDocumento)

    override suspend fun marcarSalida(id: Long): Boolean = repo.marcarSalida(id)

    override suspend fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        solicitaLimpieza: Boolean,
    ): Boolean = repo.solicitarReserva(area, depto, fecha, horaInicio, horaFin, solicitaLimpieza)

    override suspend fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean =
        repo.cambiarEstadoReserva(id, estado)

    override suspend fun registrarEntregaReserva(
        id: Long,
        estadoEntrega: EstadoEntrega,
        fotos: List<FotoIncidencia>,
        observaciones: String,
    ): Boolean = repo.registrarEntregaReserva(id, estadoEntrega, fotos, observaciones)

    override suspend fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean =
        repo.crearGasto(concepto, categoria, monto, depto)

    override suspend fun marcarPagado(id: Long): Boolean = repo.marcarPagado(id)

    override suspend fun publicarAnuncio(titulo: String, texto: String): Boolean =
        repo.publicarAnuncio(titulo, texto)

    override suspend fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        horaIncidencia: String,
        fotos: List<FotoIncidencia>,
    ): Boolean = repo.reportarIncidencia(titulo, ubicacion, horaIncidencia, fotos)

    override suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean =
        repo.agregarFotoIncidencia(id, foto)

    override suspend fun cambiarEstadoIncidencia(id: Long, estado: EstadoIncidencia): Boolean =
        repo.cambiarEstadoIncidencia(id, estado)

    override suspend fun guardarArticuloReglamento(articulo: ArticuloReglamento): Boolean =
        repo.guardarArticuloReglamento(articulo)

    override suspend fun eliminarArticuloReglamento(id: Long): Boolean = repo.eliminarArticuloReglamento(id)

    override suspend fun guardarTelefonoEmergencia(telefono: TelefonoEmergencia): Boolean =
        repo.guardarTelefonoEmergencia(telefono)

    override suspend fun eliminarTelefonoEmergencia(id: Long): Boolean = repo.eliminarTelefonoEmergencia(id)

    override suspend fun registrarMonedasLavanderia(depto: String, cantidad: Int, notas: String): Boolean =
        repo.registrarMonedasLavanderia(depto, cantidad, notas)

    override suspend fun liquidarMonedasLavanderia(depto: String, precioPorMoneda: Double): Boolean =
        repo.liquidarMonedasLavanderia(depto, precioPorMoneda)

    override suspend fun reportarDano(
        objeto: String,
        ubicacion: String,
        descripcion: String,
        foto: FotoIncidencia,
    ): Boolean = repo.reportarDano(objeto, ubicacion, descripcion, foto)

    override suspend fun marcarDanoReparado(id: Long): Boolean = repo.marcarDanoReparado(id)

    override suspend fun registrarMantenimientoDetalle(
        categoria: String,
        servicio: String,
        detalle: String,
        fecha: String,
        proximaRecarga: String,
    ): Boolean = repo.registrarMantenimientoDetalle(categoria, servicio, detalle, fecha, proximaRecarga)

    override suspend fun guardarMedidor(medidor: Medidor): Boolean = repo.guardarMedidor(medidor)

    override suspend fun publicarMedidor(
        id: Long,
        costo: Double?,
        notas: String,
        generarCargo: Boolean,
    ): Boolean = repo.publicarMedidor(id, costo, notas, generarCargo)

    override suspend fun guardarDirectorio(item: Directorio): Boolean = repo.guardarDirectorio(item)

    override suspend fun eliminarDirectorio(id: Long): Boolean = repo.eliminarDirectorio(id)

    override suspend fun solicitarServicio(servicioId: Long, depto: String, detalle: String): Boolean =
        repo.solicitarServicio(servicioId, depto, detalle)

    override suspend fun cambiarEstadoSolicitud(id: Long, estado: EstadoSolicitud): Boolean =
        repo.cambiarEstadoSolicitud(id, estado)

    override suspend fun guardarInventario(item: InventarioItem): Boolean = repo.guardarInventario(item)

    override suspend fun eliminarInventario(id: Long): Boolean = repo.eliminarInventario(id)

    override suspend fun crearSolicitudReposicion(item: InventarioItem, cantidadSolicitada: Int): Boolean =
        repo.crearSolicitudReposicion(item, cantidadSolicitada)

    override suspend fun actualizarEstadoSolicitudReposicion(
        id: Long,
        estado: EstadoSolicitudReposicion,
    ): Boolean = repo.actualizarEstadoSolicitudReposicion(id, estado)

    override suspend fun registrarCompra(
        compra: Compra,
        vinculoInventario: VinculoInventarioCompra,
    ): Boolean = repo.registrarCompra(compra, vinculoInventario)

    override suspend fun actualizarPagoCompra(
        id: Long,
        voucher: String,
        numeroOperacion: String,
        pagado: Boolean,
    ): Boolean = repo.actualizarPagoCompra(id, voucher, numeroOperacion, pagado)

    override suspend fun iniciarTurno(fecha: String, turno: Turno): Boolean = repo.iniciarTurno(fecha, turno)

    override suspend fun toggleChecklistItem(registroId: Long, indice: Int): Boolean =
        repo.toggleChecklistItem(registroId, indice)

    override suspend fun guardarNotaChecklist(registroId: Long, nota: String): Boolean =
        repo.guardarNotaChecklist(registroId, nota)

    override suspend fun finalizarTurno(registroId: Long, nota: String?): Boolean =
        repo.finalizarTurno(registroId, nota)

    override suspend fun agregarFuncionPlantilla(texto: String): Boolean =
        repo.agregarFuncionPlantilla(texto)

    override suspend fun agregarItemChecklist(registroId: Long, texto: String): Boolean =
        repo.agregarItemChecklist(registroId, texto)

    override suspend fun editarItemChecklist(registroId: Long, indice: Int, texto: String): Boolean =
        repo.editarItemChecklist(registroId, indice, texto)

    override suspend fun eliminarItemChecklist(registroId: Long, indice: Int): Boolean =
        repo.eliminarItemChecklist(registroId, indice)
}
