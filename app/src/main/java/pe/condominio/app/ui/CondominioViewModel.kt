package pe.condominio.app.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.condominio.app.data.backend.CondominioBackend
import pe.condominio.app.data.backend.LocalCondominioBackend
import pe.condominio.app.data.backend.SupabaseCondominioBackend
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.remote.SupabaseConfig
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.PhotoManager
import java.io.File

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

    private val _loginCargando = MutableStateFlow(false)
    val loginCargando: StateFlow<Boolean> = _loginCargando.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { backend.iniciar() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo iniciar el backend", e)
            }
        }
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

    /* ============ PAQUETES ============ */

    fun registrarPaquete(
        depto: String,
        remitente: String,
        descripcion: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarPaquete", onResult) {
        backend.registrarPaquete(depto, remitente, descripcion)
    }

    fun entregarPaquete(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("entregarPaquete", onResult) { backend.entregarPaquete(id) }

    /* ============ VISITAS ============ */

    fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("registrarVisita", onResult) {
        backend.registrarVisita(visitante, depto, motivo)
    }

    /* ============ RESERVAS ============ */

    fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        hora: String,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("solicitarReserva", onResult) {
        backend.solicitarReserva(area, depto, fecha, hora)
    }

    fun cambiarEstadoReserva(
        id: Long,
        estado: EstadoReserva,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("cambiarEstadoReserva", onResult) {
        backend.cambiarEstadoReserva(id, estado)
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
        fotos: List<FotoIncidencia>,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("reportarIncidencia", onResult) {
        backend.reportarIncidencia(titulo, ubicacion, fotos)
    }

    fun agregarFotoIncidencia(
        id: Long,
        foto: FotoIncidencia,
        onResult: (Boolean) -> Unit,
    ) = ejecutarBooleano("agregarFotoIncidencia", onResult) {
        backend.agregarFotoIncidencia(id, foto)
    }

    fun resolverIncidencia(id: Long, onResult: (Boolean) -> Unit) =
        ejecutarBooleano("resolverIncidencia", onResult) { backend.resolverIncidencia(id) }

    fun purgarFotosAhora(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val quitadas = try {
                withContext(Dispatchers.IO) { backend.purgarFotosAhora() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "purgarFotosAhora falló", e)
                0
            }
            onResult(quitadas)
        }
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
