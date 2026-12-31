package pe.condominio.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.condominio.app.data.alerts.RealtimeAlertManager
import pe.condominio.app.data.backend.CondominioBackend
import pe.condominio.app.data.backend.LocalCondominioBackend
import pe.condominio.app.data.backend.SupabaseCondominioBackend
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.ArticuloReglamento
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.CondicionPaquete
import pe.condominio.app.data.model.ConserjePrivadoData
import pe.condominio.app.data.model.Departamento
import pe.condominio.app.data.repository.RutinasRepository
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
import pe.condominio.app.data.model.MantenimientoProgramado
import pe.condominio.app.data.model.TelefonoEmergencia
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.TipoMantenimiento
import pe.condominio.app.data.model.TipoPaquete
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.VinculoInventarioCompra
import pe.condominio.app.data.remote.SupabaseConfig
import pe.condominio.app.util.AlarmasLocales
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.PhotoManager
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class CondominioViewModel(application: Application) : AndroidViewModel(application) {
    private val app: Application = application

    /**
     * Si hay Project URL + anon key en local.properties, se usa Supabase.
     * Si faltan, la app conserva el prototipo local con JSON en filesDir.
     */
    private val backend: CondominioBackend =
        if (SupabaseConfig.configurado) {
            SupabaseCondominioBackend(application)
        } else {
            LocalCondominioBackend(application)
        }

    val data: StateFlow<AppData> = backend.data
    val sesion: StateFlow<Usuario?> = backend.sesion
    val cargando: StateFlow<Boolean> = backend.cargando
    val pendientesOffline: StateFlow<Int> = backend.pendientesOffline
    val sincronizandoOffline: StateFlow<Boolean> = backend.sincronizandoOffline
    val avisosOffline: SharedFlow<String> = backend.avisosOffline

    /** Alertas en tiempo real (solo en modo Supabase). */
    private val alertasRealtime: RealtimeAlertManager? =
        if (SupabaseConfig.configurado) RealtimeAlertManager(application) else null

    private var callbackRed: ConnectivityManager.NetworkCallback? = null

    /** Módulo privado del conserje: archivo local, nunca se sincroniza. */
    private val rutinasRepo = RutinasRepository(application)
    val privado: StateFlow<ConserjePrivadoData> = rutinasRepo.data

    private val _loginCargando = MutableStateFlow(false)
    val loginCargando: StateFlow<Boolean> = _loginCargando.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    init {
        AlarmasLocales.crearCanal(app)

        // Alertas mientras la sesión esté activa; al iniciar sesión también se reintenta la cola.
        viewModelScope.launch {
            backend.sesion.collect { usuario ->
                if (usuario == null) {
                    alertasRealtime?.detener()
                } else {
                    alertasRealtime?.iniciar(usuario)
                    sincronizarOfflineEnSegundoPlano()
                }
            }
        }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.iniciar() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo iniciar el backend", e)
            }
            // Si la sesión ya estaba restaurada, subir pendientes al abrir la app.
            if (backend.sesion.value != null) sincronizarOfflineEnSegundoPlano()
        }

        registrarCallbackRed()
    }

    /** Reintenta la cola offline y las alertas al volver la conexión. */
    private fun registrarCallbackRed() {
        try {
            val manager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    viewModelScope.launch {
                        sincronizarOfflineEnSegundoPlano()
                        verificarAlertas()
                    }
                }
            }
            manager.registerNetworkCallback(request, callback)
            callbackRed = callback
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo registrar el callback de red", e)
        }
    }

    /** Llamado por la actividad al reanudar la app: revisa alertas y cola offline. */
    fun alReanudar() {
        val usuario = backend.sesion.value ?: return
        // iniciar() ya dispara una verificación inmediata si el manager está activo.
        alertasRealtime?.iniciar(usuario)
        sincronizarOfflineEnSegundoPlano()
    }

    private suspend fun verificarAlertas() {
        try {
            alertasRealtime?.verificarAhora()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudieron verificar las alertas", e)
        }
    }

    /** Botón manual «Sincronizar ahora» del banner de pendientes. */
    fun sincronizarOffline() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.sincronizarOffline() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "sincronizarOffline falló", e)
            }
        }
    }

    private fun sincronizarOfflineEnSegundoPlano() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.sincronizarOffline() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "sincronizarOffline falló", e)
            }
        }
    }

    override fun onCleared() {
        callbackRed?.let { callback ->
            runCatching {
                (app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
                    ?.unregisterNetworkCallback(callback)
            }
        }
        callbackRed = null
        alertasRealtime?.liberar()
        super.onCleared()
    }

    /* ============ SESIÓN ============ */

    fun login(email: String, password: String) {
        if (_loginCargando.value) return
        viewModelScope.launch {
            _loginCargando.value = true
            _loginError.value = null
            try {
                val error = withContext(Dispatchers.IO) {
                    try {
                        backend.login(email, password)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Login falló", e)
                        "No se pudo conectar. Revisa tu conexión e inténtalo de nuevo."
                    }
                }
                _loginError.value = error
            } finally {
                _loginCargando.value = false
            }
        }
    }

    fun registrarPropietario(nombre: String, email: String, password: String) {
        if (_loginCargando.value) return
        viewModelScope.launch {
            _loginCargando.value = true
            _loginError.value = null
            try {
                val error = withContext(Dispatchers.IO) {
                    try {
                        backend.registrarPropietario(nombre, email, password)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Autoregistro falló", e)
                        "No se pudo conectar. Revisa tu conexión e inténtalo de nuevo."
                    }
                }
                _loginError.value = error
            } finally {
                _loginCargando.value = false
            }
        }
    }

    fun limpiarErrorLogin() {
        _loginError.value = null
    }

    fun logout() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.logout() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Logout falló", e)
            }
        }
    }

    /* ============ PADRÓN E INQUILINOS ============ */

    fun guardarDepartamento(departamento: Departamento, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("guardarDepartamento", onResult) {
            backend.guardarDepartamento(departamento)
        }

    fun crearInquilino(inquilino: Inquilino, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("crearInquilino", onResult) {
            backend.crearInquilino(inquilino)
        }

    fun desactivarInquilino(id: Long, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("desactivarInquilino", onResult) {
            backend.desactivarInquilino(id)
        }

    fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: pe.condominio.app.data.model.Rol,
        depto: String?,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("crearUsuario", onResult) {
        backend.crearUsuario(nombre, email, password, rol, depto)
    }

    /* ============ MI PERFIL ============ */

    fun actualizarPerfil(nombre: String, telefono: String, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("actualizarPerfil", onResult) {
            backend.actualizarPerfil(nombre, telefono)
        }

    fun actualizarFotoPerfil(foto: FotoIncidencia, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("actualizarFotoPerfil", onResult) {
            backend.actualizarFotoPerfil(foto)
        }

    fun cambiarPassword(actual: String, nueva: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val error = try {
                withContext(Dispatchers.IO) { backend.cambiarPassword(actual, nueva) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "cambiarPassword falló", e)
                "No se pudo cambiar la contraseña. Revisa tu conexión e inténtalo de nuevo."
            }
            onResult(error)
        }
    }

    /* ============ RUTINAS PRIVADAS DEL CONSERJE (solo local) ============ */

    private fun esConserje(): Boolean = backend.sesion.value?.rol == pe.condominio.app.data.model.Rol.CONSERJE

    fun agregarTareaRutina(nombre: String, onResult: (Boolean) -> Unit = {}) {
        if (!esConserje()) {
            onResult(false)
            return
        }
        onResult(rutinasRepo.agregarTarea(nombre))
    }

    fun iniciarTareaRutina(id: Long) {
        if (esConserje()) rutinasRepo.iniciarTarea(id)
    }

    fun pausarTareaRutina(id: Long) {
        if (esConserje()) rutinasRepo.pausarTarea(id)
    }

    fun eliminarTareaRutina(id: Long) {
        if (esConserje()) rutinasRepo.eliminarTarea(id)
    }

    fun limpiarHistorialRutinas() {
        if (esConserje()) rutinasRepo.limpiarHistorial()
    }

    /* ============ MIS TRABAJOS ADICIONALES (privado, solo local) ============ */

    fun agregarTrabajoAdicional(
        descripcion: String,
        deptoCliente: String,
        fecha: String,
        notas: String,
        monto: Double,
        onResult: (Boolean) -> Unit = {},
    ) {
        if (!esConserje()) {
            onResult(false)
            return
        }
        onResult(rutinasRepo.agregarTrabajo(descripcion, deptoCliente, fecha, notas, monto))
    }

    fun eliminarTrabajoAdicional(id: Long) {
        if (esConserje()) rutinasRepo.eliminarTrabajo(id)
    }

    /* ============ MANTENIMIENTOS Y ALARMAS (privado + notificación local) ============ */

    fun agregarMantenimiento(
        equipo: String,
        tipo: TipoMantenimiento,
        frecuenciaDias: Int,
        ultimoServicio: String,
        proximoServicio: String,
        notas: String,
        onResult: (Boolean) -> Unit = {},
    ) {
        if (!esConserje()) {
            onResult(false)
            return
        }
        val ok = rutinasRepo.agregarMantenimiento(
            equipo, tipo, frecuenciaDias, ultimoServicio, proximoServicio, notas,
        )
        if (ok) {
            rutinasRepo.data.value.mantenimientos.lastOrNull()?.let(::programarAlarmaMantenimiento)
        }
        onResult(ok)
    }

    fun registrarServicioMantenimiento(id: Long, fecha: String, onResult: (Boolean) -> Unit = {}) {
        if (!esConserje()) {
            onResult(false)
            return
        }
        AlarmasLocales.cancelar(app, id)
        val actualizado = rutinasRepo.registrarServicioMantenimiento(id, fecha)
        if (actualizado != null) programarAlarmaMantenimiento(actualizado)
        onResult(actualizado != null)
    }

    fun eliminarMantenimiento(id: Long) {
        if (!esConserje()) return
        AlarmasLocales.cancelar(app, id)
        rutinasRepo.eliminarMantenimiento(id)
    }

    private fun programarAlarmaMantenimiento(mantenimiento: MantenimientoProgramado) {
        val dispara = "${mantenimiento.proximoServicio} 09:00"
        val texto = buildString {
            append("Toca servicio de ${mantenimiento.equipo} (cada ${mantenimiento.frecuenciaDias} días).")
            if (mantenimiento.notas.isNotBlank()) append(" ${mantenimiento.notas}")
        }
        AlarmasLocales.programar(
            app,
            mantenimiento.id,
            "Mantenimiento preventivo: ${mantenimiento.equipo}",
            texto,
            dispara,
        )
    }

    /**
     * Alarma rápida (llave de paso de agua / cisterna) que se dispara en X días y X horas.
     * Todo queda en el dispositivo, sin backend.
     */
    fun agregarAlarmaRapida(
        titulo: String,
        descripcion: String,
        dias: Int,
        horas: Int,
        onResult: (Boolean) -> Unit = {},
    ) {
        if (!esConserje()) {
            onResult(false)
            return
        }
        if (dias < 0 || horas < 0 || (dias == 0 && horas == 0)) {
            onResult(false)
            return
        }
        val cuando = LocalDateTime.now()
            .plusDays(dias.toLong())
            .plusHours(horas.toLong())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val alarma = rutinasRepo.agregarAlarma(titulo, descripcion, cuando)
        if (alarma != null) {
            AlarmasLocales.programar(
                app,
                alarma.id,
                "Alarma: ${alarma.titulo}",
                alarma.descripcion.ifBlank { "Recordatorio programado para ${alarma.disparaEl}" },
                alarma.disparaEl,
            )
        }
        onResult(alarma != null)
    }

    fun eliminarAlarmaRapida(id: Long) {
        if (!esConserje()) return
        AlarmasLocales.cancelar(app, id)
        rutinasRepo.eliminarAlarma(id)
    }

    /* ============ PAQUETES ============ */

    fun registrarPaquete(
        depto: String,
        tipo: TipoPaquete,
        destinatario: String,
        remitente: String,
        descripcion: String,
        foto: FotoIncidencia?,
        condicion: CondicionPaquete,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarPaquete", onResult) {
        backend.registrarPaquete(depto, tipo, destinatario, remitente, descripcion, foto, condicion)
    }

    fun confirmarRecepcionPaquete(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("confirmarRecepcionPaquete", onResult) {
            backend.confirmarRecepcionPaquete(id)
        }

    fun entregarPaquete(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("entregarPaquete", onResult) { backend.entregarPaquete(id) }

    fun autorizarRecojoPaquete(id: Long, personaRecoge: String, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("autorizarRecojoPaquete", onResult) {
            backend.autorizarRecojoPaquete(id, personaRecoge)
        }

    /* ============ ACCESOS ============ */

    fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        fotoDocumento: FotoIncidencia? = null,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarVisita", onResult) {
        backend.registrarVisita(visitante, depto, motivo, tipo, autorizadoPor, fotoDocumento)
    }

    fun preRegistrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        programadoPara: String,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val codigo = try {
                withContext(Dispatchers.IO) {
                    backend.preRegistrarVisita(visitante, depto, motivo, tipo, autorizadoPor, programadoPara)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "preRegistrarVisita falló", e)
                null
            }
            onResult(codigo)
        }
    }

    fun validarIngreso(
        id: Long,
        fotoDocumento: FotoIncidencia? = null,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("validarIngreso", onResult) { backend.validarIngreso(id, fotoDocumento) }

    fun marcarSalida(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("marcarSalida", onResult) { backend.marcarSalida(id) }

    /* ============ RESERVAS ============ */

    fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        solicitaLimpieza: Boolean,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("solicitarReserva", onResult) {
        backend.solicitarReserva(area, depto, fecha, horaInicio, horaFin, solicitaLimpieza)
    }

    fun cambiarEstadoReserva(
        id: Long,
        estado: EstadoReserva,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("cambiarEstadoReserva", onResult) {
        backend.cambiarEstadoReserva(id, estado)
    }

    fun registrarEntregaReserva(
        id: Long,
        estadoEntrega: EstadoEntrega,
        fotos: List<FotoIncidencia>,
        observaciones: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarEntregaReserva", onResult) {
        backend.registrarEntregaReserva(id, estadoEntrega, fotos, observaciones)
    }

    /* ============ MEDIDORES ============ */

    fun guardarMedidor(medidor: Medidor, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("guardarMedidor", onResult) { backend.guardarMedidor(medidor) }

    fun publicarMedidor(
        id: Long,
        costo: Double?,
        notas: String,
        generarCargo: Boolean,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("publicarMedidor", onResult) {
        backend.publicarMedidor(id, costo, notas, generarCargo)
    }

    /* ============ DIRECTORIO Y SERVICIOS ============ */

    fun guardarDirectorio(item: Directorio, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("guardarDirectorio", onResult) { backend.guardarDirectorio(item) }

    fun eliminarDirectorio(id: Long, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("eliminarDirectorio", onResult) { backend.eliminarDirectorio(id) }

    fun solicitarServicio(
        servicioId: Long,
        depto: String,
        detalle: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("solicitarServicio", onResult) {
        backend.solicitarServicio(servicioId, depto, detalle)
    }

    fun cambiarEstadoSolicitud(
        id: Long,
        estado: EstadoSolicitud,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("cambiarEstadoSolicitud", onResult) {
        backend.cambiarEstadoSolicitud(id, estado)
    }

    /* ============ INVENTARIO ============ */

    fun guardarInventario(item: InventarioItem, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("guardarInventario", onResult) { backend.guardarInventario(item) }

    fun eliminarInventario(id: Long, onResult: (Boolean) -> Unit = {}) =
        ejecutarBooleano("eliminarInventario", onResult) { backend.eliminarInventario(id) }

    fun crearSolicitudReposicion(
        item: InventarioItem,
        cantidadSolicitada: Int,
        onResult: (Boolean) -> Unit = {},
    ) = ejecutarBooleano("crearSolicitudReposicion", onResult) {
        backend.crearSolicitudReposicion(item, cantidadSolicitada)
    }

    fun crearSolicitudesReposicion(
        items: List<InventarioItem>,
        cantidadSolicitada: Int,
        onResult: (Int) -> Unit = {},
    ) {
        viewModelScope.launch {
            val enviadas = try {
                withContext(Dispatchers.IO) {
                    var total = 0
                    for (item in items) {
                        if (backend.crearSolicitudReposicion(item, cantidadSolicitada)) total++
                    }
                    total
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "crearSolicitudesReposicion falló", e)
                0
            }
            onResult(enviadas)
        }
    }

    fun actualizarEstadoSolicitudReposicion(
        id: Long,
        estado: EstadoSolicitudReposicion,
        onResult: (Boolean) -> Unit = {},
    ) = ejecutarBooleano("actualizarEstadoSolicitudReposicion", onResult) {
        backend.actualizarEstadoSolicitudReposicion(id, estado)
    }

    /* ============ COMPRAS Y REEMBOLSOS ============ */

    fun registrarCompra(
        compra: Compra,
        vinculoInventario: VinculoInventarioCompra = VinculoInventarioCompra.Ninguno,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarCompra", onResult) {
        backend.registrarCompra(compra, vinculoInventario)
    }

    fun actualizarPagoCompra(
        id: Long,
        voucher: String,
        numeroOperacion: String,
        pagado: Boolean,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("actualizarPagoCompra", onResult) {
        backend.actualizarPagoCompra(id, voucher, numeroOperacion, pagado)
    }

    /* ============ GASTOS ============ */

    fun crearGasto(
        concepto: String,
        categoria: String,
        monto: Double,
        depto: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("crearGasto", onResult) {
        backend.crearGasto(concepto, categoria, monto, depto)
    }

    fun marcarPagado(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("marcarPagado", onResult) { backend.marcarPagado(id) }

    /* ============ ANUNCIOS ============ */

    fun publicarAnuncio(
        titulo: String,
        texto: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("publicarAnuncio", onResult) {
        backend.publicarAnuncio(titulo, texto)
    }

    /* ============ INCIDENCIAS Y FOTOS ============ */

    fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        horaIncidencia: String,
        fotos: List<FotoIncidencia>,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("reportarIncidencia", onResult) {
        backend.reportarIncidencia(titulo, ubicacion, horaIncidencia, fotos)
    }

    fun agregarFotoIncidencia(
        id: Long,
        foto: FotoIncidencia,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("agregarFotoIncidencia", onResult) {
        backend.agregarFotoIncidencia(id, foto)
    }

    fun cambiarEstadoIncidencia(id: Long, estado: EstadoIncidencia, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("cambiarEstadoIncidencia", onResult) {
            backend.cambiarEstadoIncidencia(id, estado)
        }

    /* ============ REGLAMENTO ============ */

    fun guardarArticuloReglamento(articulo: ArticuloReglamento, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("guardarArticuloReglamento", onResult) {
            backend.guardarArticuloReglamento(articulo)
        }

    fun eliminarArticuloReglamento(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("eliminarArticuloReglamento", onResult) {
            backend.eliminarArticuloReglamento(id)
        }

    /* ============ TELÉFONOS DE EMERGENCIA ============ */

    fun guardarTelefonoEmergencia(telefono: TelefonoEmergencia, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("guardarTelefonoEmergencia", onResult) {
            backend.guardarTelefonoEmergencia(telefono)
        }

    fun eliminarTelefonoEmergencia(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("eliminarTelefonoEmergencia", onResult) {
            backend.eliminarTelefonoEmergencia(id)
        }

    /* ============ MONEDAS DE LAVANDERÍA ============ */

    fun registrarMonedasLavanderia(depto: String, cantidad: Int, notas: String, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("registrarMonedasLavanderia", onResult) {
            backend.registrarMonedasLavanderia(depto, cantidad, notas)
        }

    fun liquidarMonedasLavanderia(depto: String, precioPorMoneda: Double, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("liquidarMonedasLavanderia", onResult) {
            backend.liquidarMonedasLavanderia(depto, precioPorMoneda)
        }

    /* ============ DAÑOS Y REPARACIONES ============ */

    fun reportarDano(
        objeto: String,
        ubicacion: String,
        descripcion: String,
        foto: FotoIncidencia,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("reportarDano", onResult) {
        backend.reportarDano(objeto, ubicacion, descripcion, foto)
    }

    fun marcarDanoReparado(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("marcarDanoReparado", onResult) { backend.marcarDanoReparado(id) }

    /* ============ MANTENIMIENTOS TÉCNICOS ============ */

    fun registrarMantenimientoDetalle(
        categoria: String,
        servicio: String,
        detalle: String,
        fecha: String,
        proximaRecarga: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarMantenimientoDetalle", onResult) {
        backend.registrarMantenimientoDetalle(categoria, servicio, detalle, fecha, proximaRecarga)
    }

    suspend fun crearFotoDesdeUri(uri: Uri): FotoIncidencia? = withContext(Dispatchers.IO) {
        PhotoManager.comprimirDesdeUri(app, uri)?.let { archivo ->
            FotoIncidencia(archivo = archivo, ts = Fechas.ahoraIso())
        }
    }

    suspend fun crearFotoDesdeArchivo(archivo: File): FotoIncidencia? = withContext(Dispatchers.IO) {
        PhotoManager.comprimirDesdeArchivo(app, archivo)?.let { nombre ->
            FotoIncidencia(archivo = nombre, ts = Fechas.ahoraIso())
        }
    }

    /* ============ CHECKLIST ============ */

    fun iniciarTurno(
        fecha: String,
        turno: Turno,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("iniciarTurno", onResult) { backend.iniciarTurno(fecha, turno) }

    fun toggleChecklistItem(registroId: Long, indice: Int) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.toggleChecklistItem(registroId, indice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "toggleChecklistItem falló", e)
            }
        }
    }

    fun guardarNotaChecklist(
        registroId: Long,
        nota: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("guardarNotaChecklist", onResult) {
        backend.guardarNotaChecklist(registroId, nota)
    }

    fun finalizarTurno(
        registroId: Long,
        nota: String?,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("finalizarTurno", onResult) {
        backend.finalizarTurno(registroId, nota)
    }

    fun agregarFuncionPlantilla(texto: String, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("agregarFuncionPlantilla", onResult) {
            backend.agregarFuncionPlantilla(texto)
        }

    fun agregarItemChecklist(registroId: Long, texto: String, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("agregarItemChecklist", onResult) {
            backend.agregarItemChecklist(registroId, texto)
        }

    fun editarItemChecklist(
        registroId: Long,
        indice: Int,
        texto: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("editarItemChecklist", onResult) {
        backend.editarItemChecklist(registroId, indice, texto)
    }

    fun eliminarItemChecklist(registroId: Long, indice: Int, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("eliminarItemChecklist", onResult) {
            backend.eliminarItemChecklist(registroId, indice)
        }

    /* ============ APOYO ============ */

    private fun ejecutarBooleano(
        nombre: String,
        onResult: (Boolean) -> Unit,
        accion: suspend () -> Boolean,
    ) {
        viewModelScope.launch {
            val ok = try {
                withContext(Dispatchers.IO) { accion() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "$nombre falló", e)
                false
            }
            onResult(ok)
        }
    }

    companion object {
        private const val TAG = "CondominioViewModel"
    }
}
