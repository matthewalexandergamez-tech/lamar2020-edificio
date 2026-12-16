package pe.condominio.app.data.backend

import android.content.Context
import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pe.condominio.app.R
import pe.condominio.app.data.model.Anuncio
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.ChecklistItem
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Departamento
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
import pe.condominio.app.data.remote.AnuncioDto
import pe.condominio.app.data.remote.AnuncioInsert
import pe.condominio.app.data.remote.ChecklistItemDto
import pe.condominio.app.data.remote.ChecklistItemInsert
import pe.condominio.app.data.remote.ChecklistPlantillaDto
import pe.condominio.app.data.remote.ChecklistPlantillaInsert
import pe.condominio.app.data.remote.ChecklistRegistroDto
import pe.condominio.app.data.remote.ChecklistRegistroInsert
import pe.condominio.app.data.remote.DepartamentoDto
import pe.condominio.app.data.remote.EventoDto
import pe.condominio.app.data.remote.GastoDto
import pe.condominio.app.data.remote.GastoInsert
import pe.condominio.app.data.remote.IncidenciaDto
import pe.condominio.app.data.remote.IncidenciaFotoDto
import pe.condominio.app.data.remote.IncidenciaFotoInsert
import pe.condominio.app.data.remote.IncidenciaInsert
import pe.condominio.app.data.remote.PaqueteDto
import pe.condominio.app.data.remote.PaqueteInsert
import pe.condominio.app.data.remote.PerfilDto
import pe.condominio.app.data.remote.ReservaDto
import pe.condominio.app.data.remote.ReservaInsert
import pe.condominio.app.data.remote.VisitaDto
import pe.condominio.app.data.remote.VisitaInsert
import pe.condominio.app.data.remote.SupabaseClientProvider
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
 * Backend real con Supabase:
 * - Auth (correo/contraseña) y sesión persistente.
 * - PostgREST sobre el esquema aislado "condominio".
 * - Storage privado para fotos de incidencias.
 * - La app mantiene la misma forma de AppData; RLS filtra los datos por rol/depto.
 */
class SupabaseCondominioBackend(context: Context) : CondominioBackend {
    private val appContext: Context = context.applicationContext
    private val supabase: SupabaseClient = SupabaseClientProvider.obtener()

    private val _data = MutableStateFlow(AppData())
    private val _sesion = MutableStateFlow<Usuario?>(null)
    private val _cargando = MutableStateFlow(true)

    override val data: StateFlow<AppData> = _data.asStateFlow()
    override val sesion: StateFlow<Usuario?> = _sesion.asStateFlow()
    override val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    /* ============ SESIÓN ============ */

    override suspend fun iniciar() {
        _cargando.value = true
        try {
            supabase.auth.awaitInitialization()
            val userId = supabase.auth.currentUserOrNull()?.id
            if (userId == null) {
                _cargando.value = false
                return
            }

            val perfil = obtenerPerfil(userId)
            if (perfil == null) {
                runCatching { supabase.auth.signOut() }
                _cargando.value = false
                return
            }

            val usuario = perfil.aUsuario()
            cargarDatos()
            _sesion.value = usuario
            purgarAutomaticoSiAdmin(usuario)
        } catch (e: CancellationException) {
            _cargando.value = false
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo restaurar la sesión de Supabase", e)
            runCatching { supabase.auth.signOut() }
            _sesion.value = null
        } finally {
            _cargando.value = false
        }
    }

    override suspend fun login(email: String, password: String): String? {
        if (email.isBlank() || password.isBlank()) {
            return "Ingresa tu correo y contraseña."
        }
        return try {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }

            val userId = supabase.auth.currentUserOrNull()?.id
                ?: return "No se pudo obtener el usuario autenticado."
            val perfil = obtenerPerfil(userId)
            if (perfil == null) {
                runCatching { supabase.auth.signOut() }
                return "Tu cuenta no tiene perfil de ${appContext.getString(R.string.app_name)}. Pide al administrador que ejecute el seed."
            }

            val usuario = perfil.aUsuario()
            registrarEvento("Acceso", "${usuario.nombre} (${usuario.rol.label}) inició sesión")
            cargarDatos()
            _sesion.value = usuario
            purgarAutomaticoSiAdmin(usuario)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Login falló", e)
            runCatching { supabase.auth.signOut() }
            mensajeErrorLogin(e)
        }
    }

    override suspend fun logout() {
        try {
            supabase.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo cerrar sesión en Supabase", e)
        } finally {
            _sesion.value = null
            _data.value = AppData()
        }
    }

    private suspend fun obtenerPerfil(userId: String): PerfilDto? =
        supabase.postgrest.from("perfiles")
            .select { filter { eq("id", userId) } }
            .decodeSingleOrNull<PerfilDto>()

    /* ============ CARGA DE DATOS ============ */

    private suspend fun cargarDatos() = coroutineScope {
        val perfiles = async {
            supabase.postgrest.from("perfiles").select { order("nombre", Order.ASCENDING) }
                .decodeList<PerfilDto>()
        }
        val departamentos = async {
            supabase.postgrest.from("departamentos").select { order("numero", Order.ASCENDING) }
                .decodeList<DepartamentoDto>()
        }
        val paquetes = async {
            supabase.postgrest.from("paquetes").select { order("id", Order.DESCENDING) }
                .decodeList<PaqueteDto>()
        }
        val visitas = async {
            supabase.postgrest.from("visitas").select { order("id", Order.DESCENDING) }
                .decodeList<VisitaDto>()
        }
        val reservas = async {
            supabase.postgrest.from("reservas").select { order("id", Order.DESCENDING) }
                .decodeList<ReservaDto>()
        }
        val gastos = async {
            supabase.postgrest.from("gastos").select { order("id", Order.DESCENDING) }
                .decodeList<GastoDto>()
        }
        val anuncios = async {
            supabase.postgrest.from("anuncios").select { order("id", Order.DESCENDING) }
                .decodeList<AnuncioDto>()
        }
        val incidencias = async {
            supabase.postgrest.from("incidencias").select { order("id", Order.DESCENDING) }
                .decodeList<IncidenciaDto>()
        }
        val fotos = async {
            supabase.postgrest.from("incidencia_fotos").select { order("ts", Order.DESCENDING) }
                .decodeList<IncidenciaFotoDto>()
        }
        val plantilla = async {
            supabase.postgrest.from("checklist_plantilla").select { order("orden", Order.ASCENDING) }
                .decodeList<ChecklistPlantillaDto>()
        }
        val registros = async {
            supabase.postgrest.from("checklist_registros").select { order("id", Order.DESCENDING) }
                .decodeList<ChecklistRegistroDto>()
        }
        val items = async {
            supabase.postgrest.from("checklist_items").select { order("orden", Order.ASCENDING) }
                .decodeList<ChecklistItemDto>()
        }
        val eventos = async {
            supabase.postgrest.from("eventos").select { order("id", Order.DESCENDING) }
                .decodeList<EventoDto>()
        }

        val fotosPreparadas = prepararFotos(fotos.await())
        val itemsPorRegistro = items.await().groupBy { it.registroId }

        _data.value = AppData(
            usuarios = perfiles.await().map { it.aUsuario() },
            departamentos = departamentos.await().map {
                Departamento(numero = it.numero, propietario = it.propietario, ocupado = it.ocupado)
            },
            paquetes = paquetes.await().map {
                Paquete(
                    id = it.id,
                    depto = it.depto,
                    remitente = it.remitente,
                    descripcion = it.descripcion,
                    fecha = Fechas.aFechaHoraVisible(it.fecha),
                    estado = EstadoPaquete.entries.firstOrNull { e -> e.label == it.estado }
                        ?: EstadoPaquete.RECIBIDO,
                    registradoPor = it.registradoPorNombre,
                )
            },
            visitas = visitas.await().map {
                Visita(
                    id = it.id,
                    visitante = it.visitante,
                    depto = it.depto,
                    motivo = it.motivo,
                    fecha = Fechas.aFechaHoraVisible(it.fecha),
                )
            },
            reservas = reservas.await().map {
                Reserva(
                    id = it.id,
                    area = it.area,
                    depto = it.depto,
                    fecha = it.fecha.take(10),
                    hora = Fechas.horaVisible(it.hora),
                    estado = EstadoReserva.entries.firstOrNull { e -> e.label == it.estado }
                        ?: EstadoReserva.PENDIENTE,
                )
            },
            gastos = gastos.await().map {
                Gasto(
                    id = it.id,
                    concepto = it.concepto,
                    categoria = it.categoria,
                    monto = it.monto,
                    depto = it.depto ?: Catalogos.SIN_DEPTO,
                    estado = EstadoGasto.entries.firstOrNull { e -> e.label == it.estado }
                        ?: EstadoGasto.PENDIENTE,
                )
            },
            anuncios = anuncios.await().map {
                Anuncio(
                    id = it.id,
                    titulo = it.titulo,
                    texto = it.texto,
                    fecha = Fechas.aFechaVisible(it.fecha),
                    autor = it.autorNombre,
                )
            },
            incidencias = incidencias.await().map { dto ->
                Incidencia(
                    id = dto.id,
                    titulo = dto.titulo,
                    depto = dto.depto,
                    estado = EstadoIncidencia.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoIncidencia.ABIERTA,
                    fecha = Fechas.aFechaVisible(dto.fecha),
                    fotos = fotosPreparadas[dto.id].orEmpty(),
                )
            },
            checklistPlantilla = plantilla.await()
                .filter { it.activo }
                .sortedBy { it.orden }
                .map { it.texto },
            checklistRegistros = registros.await().map { dto ->
                ChecklistRegistro(
                    id = dto.id,
                    fecha = dto.fecha.take(10),
                    turno = Turno.entries.firstOrNull { it.label == dto.turno } ?: Turno.MANANA,
                    encargado = dto.encargadoNombre,
                    items = itemsPorRegistro[dto.id].orEmpty()
                        .sortedBy { it.orden }
                        .map { item ->
                            ChecklistItem(
                                texto = item.texto,
                                hecho = item.hecho,
                                hora = item.hora?.let { Fechas.horaVisible(it) },
                                id = item.id,
                            )
                        },
                    nota = dto.nota,
                    estado = EstadoChecklist.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoChecklist.EN_CURSO,
                    creado = Fechas.aFechaHoraVisible(dto.creado),
                    cerradoPor = dto.cerradoPorNombre,
                    cerradoEl = dto.cerradoEl?.let { Fechas.aFechaHoraVisible(it) },
                )
            },
            eventos = eventos.await().map {
                Evento(
                    id = it.id,
                    fecha = Fechas.aFechaHoraVisible(it.fecha),
                    actor = it.actorNombre,
                    rol = it.rol,
                    tipo = it.tipo,
                    detalle = it.detalle,
                )
            },
        )
    }

    private suspend fun prepararFotos(fotos: List<IncidenciaFotoDto>): Map<Long, List<FotoIncidencia>> =
        coroutineScope {
            fotos.map { dto ->
                async { dto.incidenciaId to prepararFoto(dto) }
            }.awaitAll().groupBy({ it.first }, { it.second })
        }

    private suspend fun prepararFoto(dto: IncidenciaFotoDto): FotoIncidencia {
        val nombreLocal = dto.storagePath.substringAfterLast('/')
            .ifBlank { "${dto.id}.jpg" }
            .let { File(it).name }

        val archivo = PhotoManager.archivoDeFoto(appContext, nombreLocal)
        if (!archivo.exists()) {
            try {
                val bytes = supabase.storage.from(BUCKET_FOTOS).downloadAuthenticated(dto.storagePath)
                PhotoManager.guardarBytes(appContext, bytes, nombreLocal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo descargar la foto ${dto.storagePath}", e)
            }
        }

        return FotoIncidencia(
            archivo = nombreLocal,
            ts = Fechas.parseIso(dto.ts)?.toString() ?: dto.ts,
            storagePath = dto.storagePath,
            remoteId = dto.id,
        )
    }

    private suspend fun recargarSilencioso() {
        try {
            cargarDatos()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudieron recargar los datos tras la operación", e)
        }
    }

    /* ============ PAQUETES ============ */

    override suspend fun registrarPaquete(depto: String, remitente: String, descripcion: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val deptoLimpio = depto.trim()
        val remLimpio = remitente.trim()
        if (deptoLimpio.isBlank() || remLimpio.isBlank()) return false

        return ejecutar("registrarPaquete") {
            supabase.postgrest.from("paquetes").insert(
                PaqueteInsert(
                    depto = deptoLimpio,
                    remitente = remLimpio,
                    descripcion = descripcion.trim(),
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<PaqueteDto>()
            registrarEvento("Paquete", "Registró paquete para Depto. $deptoLimpio ($remLimpio)")
            recargarSilencioso()
            true
        }
    }

    override suspend fun entregarPaquete(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (paquete.estado == EstadoPaquete.ENTREGADO) return true

        return ejecutar("entregarPaquete") {
            supabase.postgrest.from("paquetes").update(
                { set("estado", EstadoPaquete.ENTREGADO.label) },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<PaqueteDto>()
            registrarEvento(
                "Paquete",
                "Entregó paquete del Depto. ${paquete.depto} (${paquete.remitente})",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ VISITAS ============ */

    override suspend fun registrarVisita(visitante: String, depto: String, motivo: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val nombre = visitante.trim()
        val deptoLimpio = depto.trim()
        if (nombre.isBlank() || deptoLimpio.isBlank()) return false

        return ejecutar("registrarVisita") {
            supabase.postgrest.from("visitas").insert(
                VisitaInsert(
                    visitante = nombre,
                    depto = deptoLimpio,
                    motivo = motivo.trim(),
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<VisitaDto>()
            registrarEvento("Visita", "Registró visita de $nombre al Depto. $deptoLimpio")
            recargarSilencioso()
            true
        }
    }

    /* ============ RESERVAS ============ */

    override suspend fun solicitarReserva(area: String, depto: String, fecha: String, hora: String): Boolean {
        val usuario = _sesion.value ?: return false
        val deptoFinal = if (usuario.rol == Rol.PROPIETARIO) {
            usuario.depto ?: return false
        } else {
            depto.trim().ifBlank { return false }
        }
        val fechaDb = Fechas.fechaParaDb(fecha) ?: return false
        val horaDb = Fechas.horaParaDb(hora) ?: return false
        val areaLimpia = area.trim().ifBlank { return false }

        return ejecutar("solicitarReserva") {
            supabase.postgrest.from("reservas").insert(
                ReservaInsert(
                    area = areaLimpia,
                    depto = deptoFinal,
                    fecha = fechaDb,
                    hora = horaDb,
                    solicitadoPor = usuario.id,
                    solicitadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<ReservaDto>()
            registrarEvento(
                "Reserva",
                "Solicitó reserva: $areaLimpia · Depto. $deptoFinal · $fechaDb ${Fechas.horaVisible(horaDb)}",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun cambiarEstadoReserva(id: Long, estado: EstadoReserva): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeConfirmarReservas()) return false
        val reserva = _data.value.reservas.firstOrNull { it.id == id } ?: return false
        if (reserva.estado == estado) return true
        if (reserva.estado != EstadoReserva.PENDIENTE) return false

        return ejecutar("cambiarEstadoReserva") {
            supabase.postgrest.from("reservas").update(
                { set("estado", estado.label) },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<ReservaDto>()
            registrarEvento(
                "Reserva",
                "${reserva.estado.label} → ${estado.label}: ${reserva.area} · Depto. ${reserva.depto}",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ GASTOS Y CUOTAS ============ */

    override suspend fun crearGasto(
        concepto: String,
        categoria: String,
        monto: Double,
        depto: String,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val conceptoLimpio = concepto.trim().ifBlank { return false }
        if (categoria.isBlank() || monto <= 0.0) return false
        val deptoLimpio = depto.trim()
        val deptoFinal = if (deptoLimpio.isBlank() || deptoLimpio == Catalogos.SIN_DEPTO) null else deptoLimpio

        return ejecutar("crearGasto") {
            supabase.postgrest.from("gastos").insert(
                GastoInsert(
                    concepto = conceptoLimpio,
                    categoria = categoria.trim(),
                    monto = monto,
                    depto = deptoFinal,
                    creadoPor = usuario.id,
                    creadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<GastoDto>()
            registrarEvento(
                "Gasto",
                "Creó cargo \"$conceptoLimpio\" S/ ${formatearMonto(monto)} · Depto. ${deptoFinal ?: Catalogos.SIN_DEPTO}",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun marcarPagado(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarGastos()) return false
        val gasto = _data.value.gastos.firstOrNull { it.id == id } ?: return false
        if (gasto.estado == EstadoGasto.PAGADO) return true

        return ejecutar("marcarPagado") {
            supabase.postgrest.from("gastos").update(
                { set("estado", EstadoGasto.PAGADO.label) },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<GastoDto>()
            registrarEvento("Pago", "Pendiente → Pagado: ${gasto.concepto} · Depto. ${gasto.depto}")
            recargarSilencioso()
            true
        }
    }

    /* ============ ANUNCIOS ============ */

    override suspend fun publicarAnuncio(titulo: String, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedePublicarAnuncios()) return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val textoLimpio = texto.trim().ifBlank { return false }

        return ejecutar("publicarAnuncio") {
            supabase.postgrest.from("anuncios").insert(
                AnuncioInsert(
                    titulo = tituloLimpio,
                    texto = textoLimpio,
                    autor = usuario.id,
                    autorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<AnuncioDto>()
            registrarEvento("Anuncio", "Publicó anuncio: $tituloLimpio")
            recargarSilencioso()
            true
        }
    }

    /* ============ INCIDENCIAS Y FOTOS ============ */

    override suspend fun reportarIncidencia(
        titulo: String,
        ubicacion: String,
        fotos: List<FotoIncidencia>,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val lugar = ubicacion.trim().ifBlank { "Común" }

        return ejecutar("reportarIncidencia") {
            val incidencia = supabase.postgrest.from("incidencias").insert(
                IncidenciaInsert(
                    titulo = tituloLimpio,
                    depto = lugar,
                    reportadoPor = usuario.id,
                    reportadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<IncidenciaDto>()

            var subidas = 0
            for (foto in fotos) {
                if (subirYRegistrarFoto(incidencia.id, foto, usuario)) subidas++
            }
            val fallidas = fotos.size - subidas

            val sufijo = buildString {
                if (subidas > 0) append(" con $subidas foto(s)")
                if (fallidas > 0) append(" ($fallidas foto(s) no se pudieron subir)")
            }
            registrarEvento("Incidencia", "Reportó incidencia: $tituloLimpio ($lugar)$sufijo")
            recargarSilencioso()
            true
        }
    }

    override suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false

        return ejecutar("agregarFotoIncidencia") {
            if (!subirYRegistrarFoto(id, foto, usuario)) return@ejecutar false
            registrarEvento("Incidencia", "Agregó foto(s) a incidencia: ${incidencia.titulo}")
            recargarSilencioso()
            true
        }
    }

    private suspend fun subirYRegistrarFoto(
        incidenciaId: Long,
        foto: FotoIncidencia,
        usuario: Usuario,
    ): Boolean {
        val nombreLocal = File(foto.archivo).name
        val archivo = PhotoManager.archivoDeFoto(appContext, nombreLocal)
        if (!archivo.exists()) {
            Log.w(TAG, "No existe la foto local $nombreLocal")
            return false
        }
        val storagePath = "${usuario.id}/$incidenciaId/$nombreLocal"

        return try {
            supabase.storage.from(BUCKET_FOTOS).upload(storagePath, archivo.readBytes())
            supabase.postgrest.from("incidencia_fotos").insert(
                IncidenciaFotoInsert(
                    incidenciaId = incidenciaId,
                    storagePath = storagePath,
                    ts = Fechas.parseIso(foto.ts)?.toString() ?: foto.ts,
                    subidoPor = usuario.id,
                    subidoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<IncidenciaFotoDto>()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo subir la foto de la incidencia $incidenciaId", e)
            false
        }
    }

    override suspend fun resolverIncidencia(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverIncidencias()) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        if (incidencia.estado == EstadoIncidencia.RESUELTA) return true

        return ejecutar("resolverIncidencia") {
            supabase.postgrest.from("incidencias").update(
                { set("estado", EstadoIncidencia.RESUELTA.label) },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<IncidenciaDto>()
            registrarEvento(
                "Incidencia",
                "${EstadoIncidencia.ABIERTA.label} → ${EstadoIncidencia.RESUELTA.label}: " +
                    "${incidencia.titulo} · Depto. ${incidencia.depto}",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun purgarFotosAhora(): Int {
        if (_sesion.value?.rol != Rol.ADMIN) return 0
        val quitadas = try {
            purgarFotosAdmin()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Purga de fotos falló", e)
            0
        }
        if (quitadas > 0) recargarSilencioso()
        return quitadas
    }

    private suspend fun purgarAutomaticoSiAdmin(usuario: Usuario) {
        if (usuario.rol != Rol.ADMIN) return
        val quitadas = purgarFotosAdmin()
        if (quitadas > 0) recargarSilencioso()
    }

    /** Elimina de Storage y de la tabla las fotos con más de 15 días. Solo admin por RLS. */
    private suspend fun purgarFotosAdmin(): Int {
        val admin = _sesion.value ?: return 0
        if (admin.rol != Rol.ADMIN) return 0

        val ahora = Instant.now()
        var quitadas = 0

        for (incidencia in _data.value.incidencias) {
            val vencidas = incidencia.fotos.filter { fotoVencida(it, incidencia.fecha, ahora) }
            for (foto in vencidas) {
                val storagePath = foto.storagePath ?: continue
                val remoteId = foto.remoteId ?: continue
                try {
                    supabase.storage.from(BUCKET_FOTOS).delete(storagePath)
                    supabase.postgrest.from("incidencia_fotos").delete {
                        filter { eq("id", remoteId) }
                    }
                    PhotoManager.eliminarFoto(appContext, foto.archivo)
                    quitadas++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo purgar la foto $storagePath", e)
                }
            }
        }

        if (quitadas > 0) {
            try {
                supabase.postgrest.rpc(
                    "registrar_mantenimiento",
                    buildJsonObject {
                        put(
                            "p_detalle",
                            "Se eliminaron $quitadas foto(s) antigua(s) (> ${Catalogos.DIAS_FOTO} días)",
                        )
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo registrar el evento de purga", e)
            }
        }
        return quitadas
    }

    /* ============ CHECKLIST DIARIO ============ */

    override suspend fun iniciarTurno(fecha: String, turno: Turno): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val fechaDb = Fechas.fechaParaDb(fecha) ?: return false
        if (_data.value.checklistRegistros.any { it.fecha == fechaDb && it.turno == turno }) return true

        return ejecutar("iniciarTurno") {
            val registro = supabase.postgrest.from("checklist_registros").insert(
                ChecklistRegistroInsert(
                    fecha = fechaDb,
                    turno = turno.label,
                    encargado = usuario.id,
                    encargadoNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<ChecklistRegistroDto>()

            val items = _data.value.checklistPlantilla.mapIndexed { indice, texto ->
                ChecklistItemInsert(
                    registroId = registro.id,
                    texto = texto,
                    orden = indice + 1,
                )
            }
            if (items.isNotEmpty()) {
                supabase.postgrest.from("checklist_items").insert(items)
            }

            registrarEvento("Checklist", "Inició checklist ${turno.label} del $fechaDb")
            recargarSilencioso()
            true
        }
    }

    override suspend fun toggleChecklistItem(registroId: Long, indice: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false
        val item = registro.items.getOrNull(indice) ?: return false
        if (item.id == 0L) return false
        val nuevoHecho = !item.hecho

        return ejecutar("toggleChecklistItem") {
            supabase.postgrest.from("checklist_items").update(
                {
                    set("hecho", nuevoHecho)
                    if (nuevoHecho) {
                        set("hora", Fechas.horaActualDb())
                    } else {
                        setToNull("hora")
                    }
                },
            ) {
                select()
                filter { eq("id", item.id) }
            }.decodeSingle<ChecklistItemDto>()

            val todosHechos = registro.items.isNotEmpty() &&
                registro.items.mapIndexed { i, actual ->
                    if (i == indice) nuevoHecho else actual.hecho
                }.all { it }

            if (nuevoHecho && todosHechos) {
                registrarEvento(
                    "Checklist",
                    "Completó todas las tareas del turno ${registro.turno.label} (${registro.fecha})",
                )
            }
            recargarSilencioso()
            true
        }
    }

    override suspend fun guardarNotaChecklist(registroId: Long, nota: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        return ejecutar("guardarNotaChecklist") {
            supabase.postgrest.from("checklist_registros").update(
                { set("nota", nota) },
            ) {
                select()
                filter { eq("id", registroId) }
            }.decodeSingle<ChecklistRegistroDto>()
            registrarEvento(
                "Checklist",
                "Actualizó nota del turno ${registro.turno.label} (${registro.fecha}): ${nota.take(80)}",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun finalizarTurno(registroId: Long, nota: String?): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        if (registro.estado == EstadoChecklist.FINALIZADO) return false

        return ejecutar("finalizarTurno") {
            supabase.postgrest.from("checklist_registros").update(
                {
                    set("nota", nota ?: registro.nota)
                    set("estado", EstadoChecklist.FINALIZADO.label)
                    set("cerrado_por", usuario.id)
                    set("cerrado_por_nombre", usuario.nombre)
                    set("cerrado_el", Fechas.ahoraIso())
                },
            ) {
                select()
                filter { eq("id", registroId) }
            }.decodeSingle<ChecklistRegistroDto>()
            registrarEvento(
                "Checklist",
                "Finalizó turno ${registro.turno.label} del ${registro.fecha} " +
                    "(${registro.items.count { it.hecho }}/${registro.items.size} tareas)",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun agregarFuncionPlantilla(texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeEditarPlantilla()) return false
        val funcion = texto.trim().ifBlank { return false }

        return ejecutar("agregarFuncionPlantilla") {
            supabase.postgrest.from("checklist_plantilla").insert(
                ChecklistPlantillaInsert(
                    texto = funcion,
                    orden = _data.value.checklistPlantilla.size + 1,
                ),
            ) { select() }.decodeSingle<ChecklistPlantillaDto>()
            registrarEvento("Checklist", "Agregó función a la plantilla: $funcion")
            recargarSilencioso()
            true
        }
    }

    /* ============ APOYO ============ */

    private suspend fun registrarEvento(tipo: String, detalle: String) {
        try {
            supabase.postgrest.rpc(
                "registrar_evento",
                buildJsonObject {
                    put("p_tipo", tipo)
                    put("p_detalle", detalle)
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo registrar el evento de bitácora ($tipo)", e)
        }
    }

    private suspend fun ejecutar(nombre: String, bloque: suspend () -> Boolean): Boolean = try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "$nombre falló", e)
        false
    }

    private fun PerfilDto.aUsuario(): Usuario = Usuario(
        id = id,
        nombre = nombre,
        email = email,
        password = "",
        rol = Rol.fromKey(rol) ?: Rol.PROPIETARIO,
        depto = depto,
    )

    private fun mensajeErrorLogin(error: Exception): String {
        val mensaje = error.message.orEmpty()
        return when {
            mensaje.contains("Invalid login credentials", ignoreCase = true) ->
                "Correo o contraseña incorrectos."
            mensaje.contains("Email not confirmed", ignoreCase = true) ->
                "El correo aún no está confirmado. Confírmalo en Supabase Auth."
            mensaje.contains("Unable to resolve host", ignoreCase = true) ||
                mensaje.contains("Failed to connect", ignoreCase = true) ||
                mensaje.contains("timeout", ignoreCase = true) ->
                "No se pudo conectar con Supabase. Revisa tu conexión."
            mensaje.contains("schema", ignoreCase = true) ||
                mensaje.contains("permission denied", ignoreCase = true) ||
                mensaje.contains("relation", ignoreCase = true) ->
                "No se pudo leer el esquema condominio. Revisa la migración y que el esquema esté expuesto en Supabase."
            else -> "No se pudo iniciar sesión. Inténtalo de nuevo."
        }
    }

    companion object {
        private const val TAG = "SupabaseBackend"
        private const val BUCKET_FOTOS = "incidencias"
    }
}
