package pe.condominio.app.data.backend

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.repository.CondominioRepository

/** Envoltorio del prototipo local existente para que encaje en la fachada suspend. */
class LocalCondominioBackend(context: Context) : CondominioBackend {
    private val repo = CondominioRepository(context)
    private val _cargando = MutableStateFlow(false)

    override val data: StateFlow<AppData> = repo.data
    override val sesion: StateFlow<Usuario?> = repo.sesion
    override val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    override suspend fun iniciar() {
        // El repositorio local ya cargó datos y sesión en su constructor.
    }

    override suspend fun login(email: String, password: String): String? = repo.login(email, password)

    override suspend fun logout() = repo.logout()

    override suspend fun registrarPaquete(depto: String, remitente: String, descripcion: String): Boolean =
        repo.registrarPaquete(depto, remitente, descripcion)

    override suspend fun entregarPaquete(id: Long): Boolean = repo.entregarPaquete(id)

    override suspend fun registrarVisita(visitante: String, depto: String, motivo: String): Boolean =
        repo.registrarVisita(visitante, depto, motivo)

    override suspend fun solicitarReserva(area: String, depto: String, fecha: String, hora: String): Boolean =
        repo.solicitarReserva(area, depto, fecha, hora)

    override suspend fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean =
        repo.cambiarEstadoReserva(id, estado)

    override suspend fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean =
        repo.crearGasto(concepto, categoria, monto, depto)

    override suspend fun marcarPagado(id: Long): Boolean = repo.marcarPagado(id)

    override suspend fun publicarAnuncio(titulo: String, texto: String): Boolean =
        repo.publicarAnuncio(titulo, texto)

    override suspend fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        fotos: List<FotoIncidencia>,
    ): Boolean = repo.reportarIncidencia(titulo, ubicacion, fotos)

    override suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean =
        repo.agregarFotoIncidencia(id, foto)

    override suspend fun resolverIncidencia(id: Long): Boolean = repo.resolverIncidencia(id)

    override suspend fun purgarFotosAhora(): Int = repo.purgarFotosAhora()

    override suspend fun iniciarTurno(fecha: String, turno: Turno): Boolean = repo.iniciarTurno(fecha, turno)

    override suspend fun toggleChecklistItem(registroId: Long, indice: Int): Boolean =
        repo.toggleChecklistItem(registroId, indice)

    override suspend fun guardarNotaChecklist(registroId: Long, nota: String): Boolean =
        repo.guardarNotaChecklist(registroId, nota)

    override suspend fun finalizarTurno(registroId: Long, nota: String?): Boolean =
        repo.finalizarTurno(registroId, nota)

    override suspend fun agregarFuncionPlantilla(texto: String): Boolean =
        repo.agregarFuncionPlantilla(texto)
}
