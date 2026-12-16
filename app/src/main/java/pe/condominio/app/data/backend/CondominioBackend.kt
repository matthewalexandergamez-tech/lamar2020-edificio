package pe.condominio.app.data.backend

import kotlinx.coroutines.flow.StateFlow
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario

/**
 * Fachada común para el prototipo local y Supabase.
 * La UI y el ViewModel no necesitan saber cuál está activo.
 */
interface CondominioBackend {
    val data: StateFlow<AppData>
    val sesion: StateFlow<Usuario?>
    val cargando: StateFlow<Boolean>

    suspend fun iniciar()
    suspend fun login(email: String, password: String): String?
    suspend fun logout()

    suspend fun registrarPaquete(depto: String, remitente: String, descripcion: String): Boolean
    suspend fun entregarPaquete(id: Long): Boolean
    suspend fun registrarVisita(visitante: String, depto: String, motivo: String): Boolean
    suspend fun solicitarReserva(area: String, depto: String, fecha: String, hora: String): Boolean
    suspend fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean
    suspend fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean
    suspend fun marcarPagado(id: Long): Boolean
    suspend fun publicarAnuncio(titulo: String, texto: String): Boolean
    suspend fun reportarIncidencia(titulo: String, ubicacion: String, fotos: List<FotoIncidencia>): Boolean
    suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean
    suspend fun resolverIncidencia(id: Long): Boolean
    suspend fun purgarFotosAhora(): Int
    suspend fun iniciarTurno(fecha: String, turno: Turno): Boolean
    suspend fun toggleChecklistItem(registroId: Long, indice: Int): Boolean
    suspend fun guardarNotaChecklist(registroId: Long, nota: String): Boolean
    suspend fun finalizarTurno(registroId: Long, nota: String?): Boolean
    suspend fun agregarFuncionPlantilla(texto: String): Boolean
}
