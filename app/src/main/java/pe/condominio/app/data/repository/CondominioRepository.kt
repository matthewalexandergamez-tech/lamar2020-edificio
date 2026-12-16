package pe.condominio.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pe.condominio.app.data.local.SeedData
import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.ChecklistItem
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.EstadoGasto
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.EstadoPaquete
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.Evento
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Gasto
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Paquete
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.model.Visita
import pe.condominio.app.domain.fotoVencida
import pe.condominio.app.domain.formatearMonto
import pe.condominio.app.domain.puedeConfirmarReservas
import pe.condominio.app.domain.puedeEditarPlantilla
import pe.condominio.app.domain.puedeGestionarGastos
import pe.condominio.app.domain.puedeGestionarPaquetes
import pe.condominio.app.domain.puedePublicarAnuncios
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.puedeResolverIncidencias
import pe.condominio.app.domain.puedeVerChecklist
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.PhotoManager
import java.io.File
import java.time.Instant

/**
 * Repositorio único del prototipo.
 *
 * - Mantiene el estado en [data] y la sesión activa en [sesion].
 * - Persiste todo en filesDir/condominio_db.json (equivalente al localStorage web).
 * - Valida permisos en cada acción (no solo oculta botones).
 * - Genera la bitácora automáticamente en cada operación.
 *
 * Para producción se reemplaza por Supabase/Postgres + Auth + Storage + RLS
 * manteniendo esta misma interfaz de operaciones.
 */
class CondominioRepository(context: Context) {
    private val appContext: Context = context.applicationContext
    private val archivoDb = File(appContext.filesDir, "condominio_db.json")
    private val prefs = appContext.getSharedPreferences("condominio_sesion", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _data = MutableStateFlow(cargarDatosIniciales())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _sesion = MutableStateFlow(cargarSesionInicial(_data.value))
    val sesion: StateFlow<Usuario?> = _sesion.asStateFlow()

    private var ultimoId: Long = maxOf(System.currentTimeMillis(), maxId(_data.value))

    init {
        // Purga automática al abrir la app, aunque la sesión se haya restaurado.
        val quitadas = purgarFotosInterno()
        if (quitadas > 0) persistir()
    }

    /* ============ SESIÓN ============ */

    fun login(email: String, password: String): String? {
        val usuario = _data.value.usuarios.firstOrNull {
            it.email.equals(email.trim(), ignoreCase = true) && it.password == password
        } ?: return "Correo o contraseña incorrectos."

        _sesion.value = usuario
        prefs.edit().putString("usuario_id", usuario.id).apply()
        registrarEvento("Acceso", "${usuario.nombre} (${usuario.rol.label}) inició sesión")
        purgarFotosInterno()
        persistir()
        return null
    }

    fun logout() {
        _sesion.value = null
        prefs.edit().remove("usuario_id").apply()
    }

    /* ============ PAQUETES ============ */

    fun registrarPaquete(depto: String, remitente: String, descripcion: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val deptoLimpio = depto.trim().ifBlank { return false }
        val remLimpio = remitente.trim().ifBlank { return false }
        val descLimpia = descripcion.trim()

        val paquete = Paquete(
            id = nextId(),
            depto = deptoLimpio,
            remitente = remLimpio,
            descripcion = descLimpia,
            fecha = Fechas.ahora(),
            estado = EstadoPaquete.RECIBIDO,
            registradoPor = usuario.nombre,
        )
        actualizar { it.copy(paquetes = it.paquetes + paquete) }
        registrarEvento("Paquete", "Registró paquete para Depto. $deptoLimpio ($remLimpio)")
        persistir()
        return true
    }

    fun entregarPaquete(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (paquete.estado == EstadoPaquete.ENTREGADO) return true

        actualizar { datos ->
            datos.copy(
                paquetes = datos.paquetes.map {
                    if (it.id == id) it.copy(estado = EstadoPaquete.ENTREGADO) else it
                },
            )
        }
        registrarEvento("Paquete", "Entregó paquete del Depto. ${paquete.depto} (${paquete.remitente})")
        persistir()
        return true
    }

    /* ============ VISITAS ============ */

    fun registrarVisita(visitante: String, depto: String, motivo: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val nombre = visitante.trim().ifBlank { return false }
        val deptoLimpio = depto.trim().ifBlank { return false }

        val visita = Visita(
            id = nextId(),
            visitante = nombre,
            depto = deptoLimpio,
            motivo = motivo.trim(),
            fecha = Fechas.ahora(),
            estado = pe.condominio.app.data.model.EstadoVisita.REGISTRADA,
        )
        actualizar { it.copy(visitas = it.visitas + visita) }
        registrarEvento("Visita", "Registró visita de $nombre al Depto. $deptoLimpio")
        persistir()
        return true
    }

    /* ============ RESERVAS ============ */

    fun solicitarReserva(area: String, depto: String, fecha: String, hora: String): Boolean {
        val usuario = _sesion.value ?: return false
        val deptoFinal = if (usuario.rol == Rol.PROPIETARIO) {
            usuario.depto ?: return false
        } else {
            depto.trim().ifBlank { return false }
        }
        if (area.isBlank() || fecha.isBlank() || hora.isBlank()) return false

        val reserva = Reserva(
            id = nextId(),
            area = area.trim(),
            depto = deptoFinal,
            fecha = fecha.trim(),
            hora = hora.trim(),
            estado = EstadoReserva.PENDIENTE,
        )
        actualizar { it.copy(reservas = it.reservas + reserva) }
        registrarEvento(
            "Reserva",
            "Solicitó reserva: ${reserva.area} · Depto. $deptoFinal · ${reserva.fecha} ${reserva.hora}",
        )
        persistir()
        return true
    }

    fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeConfirmarReservas()) return false
        val reserva = _data.value.reservas.firstOrNull { it.id == id } ?: return false
        if (reserva.estado == estado) return true
        if (reserva.estado != EstadoReserva.PENDIENTE) return false

        actualizar { datos ->
            datos.copy(
                reservas = datos.reservas.map {
                    if (it.id == id) it.copy(estado = estado) else it
                },
            )
        }
        registrarEvento(
            "Reserva",
            "${reserva.estado.label} → ${estado.label}: ${reserva.area} · Depto. ${reserva.depto}",
        )
        persistir()
        return true
    }

    /* ============ GASTOS Y CUOTAS ============ */

    fun crearGasto(concepto: String, categoria: String, monto: Double, depto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val conceptoLimpio = concepto.trim().ifBlank { return false }
        if (categoria.isBlank() || monto <= 0.0) return false
        val deptoFinal = depto.trim().ifBlank { Catalogos.SIN_DEPTO }

        val gasto = Gasto(
            id = nextId(),
            concepto = conceptoLimpio,
            categoria = categoria.trim(),
            monto = monto,
            depto = deptoFinal,
            estado = EstadoGasto.PENDIENTE,
        )
        actualizar { it.copy(gastos = it.gastos + gasto) }
        registrarEvento(
            "Gasto",
            "Creó cargo \"$conceptoLimpio\" S/ ${formatearMonto(monto)} · Depto. $deptoFinal",
        )
        persistir()
        return true
    }

    fun marcarPagado(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val gasto = _data.value.gastos.firstOrNull { it.id == id } ?: return false
        if (gasto.estado == EstadoGasto.PAGADO) return true

        actualizar { datos ->
            datos.copy(
                gastos = datos.gastos.map {
                    if (it.id == id) it.copy(estado = EstadoGasto.PAGADO) else it
                },
            )
        }
        registrarEvento("Pago", "Pendiente → Pagado: ${gasto.concepto} · Depto. ${gasto.depto}")
        persistir()
        return true
    }

    /* ============ ANUNCIOS ============ */

    fun publicarAnuncio(titulo: String, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedePublicarAnuncios()) return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val textoLimpio = texto.trim().ifBlank { return false }

        val anuncio = Anuncio(
            id = nextId(),
            titulo = tituloLimpio,
            texto = textoLimpio,
            fecha = Fechas.hoy(),
            autor = usuario.nombre,
        )
        actualizar { it.copy(anuncios = it.anuncios + anuncio) }
        registrarEvento("Anuncio", "Publicó anuncio: $tituloLimpio")
        persistir()
        return true
    }

    /* ============ INCIDENCIAS Y FOTOS ============ */

    fun reportarIncidencia(titulo: String, ubicacion: String, fotos: List<FotoIncidencia>): Boolean {
        val usuario = _sesion.value ?: return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val lugar = ubicacion.trim().ifBlank { "Común" }

        val incidencia = Incidencia(
            id = nextId(),
            titulo = tituloLimpio,
            depto = lugar,
            estado = EstadoIncidencia.ABIERTA,
            fecha = Fechas.hoy(),
            fotos = fotos.toList(),
        )
        actualizar { it.copy(incidencias = it.incidencias + incidencia) }
        val sufijo = if (fotos.isNotEmpty()) " con ${fotos.size} foto(s)" else ""
        registrarEvento("Incidencia", "Reportó incidencia: $tituloLimpio ($lugar)$sufijo")
        persistir()
        return true
    }

    fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false

        actualizar { datos ->
            datos.copy(
                incidencias = datos.incidencias.map {
                    if (it.id == id) it.copy(fotos = it.fotos + foto) else it
                },
            )
        }
        registrarEvento("Incidencia", "Agregó foto(s) a incidencia: ${incidencia.titulo}")
        persistir()
        return true
    }

    fun resolverIncidencia(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverIncidencias()) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        if (incidencia.estado == EstadoIncidencia.RESUELTA) return true

        actualizar { datos ->
            datos.copy(
                incidencias = datos.incidencias.map {
                    if (it.id == id) it.copy(estado = EstadoIncidencia.RESUELTA) else it
                },
            )
        }
        registrarEvento(
            "Incidencia",
            "${EstadoIncidencia.ABIERTA.label} → ${EstadoIncidencia.RESUELTA.label}: " +
                "${incidencia.titulo} · Depto. ${incidencia.depto}",
        )
        persistir()
        return true
    }

    /** Purga manual desde el botón del admin. Devuelve cuántas fotos se eliminaron. */
    fun purgarFotosAhora(): Int {
        val usuario = _sesion.value ?: return 0
        if (usuario.rol != Rol.ADMIN) return 0
        val quitadas = purgarFotosInterno()
        persistir()
        return quitadas
    }

    /** Elimina fotos con más de 15 días; la incidencia y su texto permanecen. */
    private fun purgarFotosInterno(): Int {
        val ahora = Instant.now()
        var quitadas = 0

        val incidenciasActualizadas = _data.value.incidencias.map { incidencia ->
            val vencidas = incidencia.fotos.filter { fotoVencida(it, incidencia.fecha, ahora) }
            if (vencidas.isEmpty()) {
                incidencia
            } else {
                vencidas.forEach { PhotoManager.eliminarFoto(appContext, it.archivo) }
                quitadas += vencidas.size
                incidencia.copy(fotos = incidencia.fotos.filterNot { it in vencidas })
            }
        }

        if (quitadas > 0) {
            _data.value = _data.value.copy(incidencias = incidenciasActualizadas)
            registrarEvento(
                "Mantenimiento",
                "Se eliminaron $quitadas foto(s) antigua(s) (> ${Catalogos.DIAS_FOTO} días)",
                actor = "Sistema",
                rol = "sistema",
            )
        }
        return quitadas
    }

    /* ============ CHECKLIST DIARIO ============ */

    fun iniciarTurno(fecha: String, turno: Turno): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val fechaLimpia = fecha.trim().ifBlank { return false }
        if (_data.value.checklistRegistros.any { it.fecha == fechaLimpia && it.turno == turno }) return true

        val registro = ChecklistRegistro(
            id = nextId(),
            fecha = fechaLimpia,
            turno = turno,
            encargado = usuario.nombre,
            items = _data.value.checklistPlantilla.map { ChecklistItem(texto = it) },
            nota = "",
            estado = EstadoChecklist.EN_CURSO,
            creado = Fechas.ahora(),
        )
        actualizar { it.copy(checklistRegistros = it.checklistRegistros + registro) }
        registrarEvento("Checklist", "Inició checklist ${turno.label} del $fechaLimpia")
        persistir()
        return true
    }

    fun toggleChecklistItem(registroId: Long, indice: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false
        val item = registro.items.getOrNull(indice) ?: return false

        val ahoraHecho = !item.hecho
        val nuevoItem = item.copy(
            hecho = ahoraHecho,
            hora = if (ahoraHecho) Fechas.horaActual() else null,
        )
        val nuevosItems = registro.items.toMutableList().also { it[indice] = nuevoItem }
        val actualizado = registro.copy(items = nuevosItems)

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) actualizado else it
                },
            )
        }
        if (ahoraHecho && nuevosItems.isNotEmpty() && nuevosItems.all { it.hecho }) {
            registrarEvento(
                "Checklist",
                "Completó todas las tareas del turno ${registro.turno.label} (${registro.fecha})",
            )
        }
        persistir()
        return true
    }

    fun guardarNotaChecklist(registroId: Long, nota: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) it.copy(nota = nota) else it
                },
            )
        }
        registrarEvento(
            "Checklist",
            "Actualizó nota del turno ${registro.turno.label} (${registro.fecha}): ${nota.take(80)}",
        )
        persistir()
        return true
    }

    fun finalizarTurno(registroId: Long, nota: String?): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        val actualizado = registro.copy(
            nota = nota ?: registro.nota,
            estado = EstadoChecklist.FINALIZADO,
            cerradoPor = usuario.nombre,
            cerradoEl = Fechas.ahora(),
        )
        actualizar { datos ->
            datos.copy(
                checklistRegistros = datos.checklistRegistros.map {
                    if (it.id == registroId) actualizado else it
                },
            )
        }
        registrarEvento(
            "Checklist",
            "Finalizó turno ${registro.turno.label} del ${registro.fecha} " +
                "(${registro.items.count { it.hecho }}/${registro.items.size} tareas)",
        )
        persistir()
        return true
    }

    fun agregarFuncionPlantilla(texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeEditarPlantilla()) return false
        val funcion = texto.trim().ifBlank { return false }

        actualizar { it.copy(checklistPlantilla = it.checklistPlantilla + funcion) }
        registrarEvento("Checklist", "Agregó función a la plantilla: $funcion")
        persistir()
        return true
    }

    /* ============ INTERNOS ============ */

    private fun actualizar(transformacion: (AppData) -> AppData) {
        _data.value = transformacion(_data.value)
    }

    private fun registrarEvento(
        tipo: String,
        detalle: String,
        actor: String? = null,
        rol: String? = null,
    ) {
        val usuario = _sesion.value
        val evento = Evento(
            id = nextId(),
            fecha = Fechas.ahora(),
            actor = actor ?: usuario?.nombre ?: "—",
            rol = rol ?: usuario?.rol?.label ?: "—",
            tipo = tipo,
            detalle = detalle,
        )
        _data.value = _data.value.copy(eventos = _data.value.eventos + evento)
    }

    private fun nextId(): Long {
        val ahora = System.currentTimeMillis()
        ultimoId = maxOf(ahora, ultimoId + 1)
        return ultimoId
    }

    private fun cargarDatosIniciales(): AppData {
        val guardado = if (archivoDb.exists()) {
            runCatching { json.decodeFromString<AppData>(archivoDb.readText()) }.getOrNull()
        } else {
            null
        }
        if (guardado != null && guardado.usuarios.isNotEmpty()) return guardado

        val demo = SeedData.crear()
        guardarDatos(demo)
        return demo
    }

    private fun cargarSesionInicial(datos: AppData): Usuario? {
        val id = prefs.getString("usuario_id", null) ?: return null
        return datos.usuarios.firstOrNull { it.id == id }
    }

    private fun persistir() {
        guardarDatos(_data.value)
    }

    private fun guardarDatos(datos: AppData) {
        runCatching {
            val texto = json.encodeToString(datos)
            val temporal = File(appContext.filesDir, "condominio_db.json.tmp")
            temporal.writeText(texto)
            if (archivoDb.exists()) archivoDb.delete()
            if (!temporal.renameTo(archivoDb)) {
                archivoDb.writeText(texto)
                temporal.delete()
            }
        }
    }

    private fun maxId(datos: AppData): Long = listOfNotNull(
        datos.paquetes.maxOfOrNull { it.id },
        datos.visitas.maxOfOrNull { it.id },
        datos.reservas.maxOfOrNull { it.id },
        datos.gastos.maxOfOrNull { it.id },
        datos.anuncios.maxOfOrNull { it.id },
        datos.incidencias.maxOfOrNull { it.id },
        datos.checklistRegistros.maxOfOrNull { it.id },
        datos.eventos.maxOfOrNull { it.id },
    ).maxOrNull() ?: 0L
}
