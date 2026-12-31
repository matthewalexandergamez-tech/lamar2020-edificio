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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pe.condominio.app.R
import pe.condominio.app.data.model.*
import pe.condominio.app.data.offline.DatosOperacionOffline
import pe.condominio.app.data.offline.MENSAJE_GUARDADO_OFFLINE
import pe.condominio.app.data.offline.OfflineSyncQueue
import pe.condominio.app.data.offline.OperacionOffline
import pe.condominio.app.data.offline.TipoOperacionOffline
import pe.condominio.app.data.offline.esErrorDeRed
import pe.condominio.app.data.remote.*
import pe.condominio.app.domain.*
import pe.condominio.app.util.Fechas
import pe.condominio.app.util.PhotoManager
import java.io.File
import kotlin.math.abs

/**
 * Backend real con Supabase:
 * - Auth (correo/contraseña) y sesión persistente.
 * - PostgREST sobre el esquema aislado "condominio".
 * - Storage privado para todas las fotos (bucket "incidencias").
 * - La app mantiene la misma forma de AppData; RLS filtra los datos por rol/depto.
 */
class SupabaseCondominioBackend(context: Context) : CondominioBackend {
    private val appContext: Context = context.applicationContext
    private val supabase: SupabaseClient = SupabaseClientProvider.obtener()

    private val _data = MutableStateFlow(AppData())
    private val _sesion = MutableStateFlow<Usuario?>(null)
    private val _cargando = MutableStateFlow(true)
    private val _pendientesOffline = MutableStateFlow(0)
    private val _sincronizandoOffline = MutableStateFlow(false)
    private val _avisosOffline = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /** Cola persistente de operaciones críticas del conserje cuando falla la red. */
    private val colaOffline = OfflineSyncQueue(File(appContext.filesDir, OfflineSyncQueue.ARCHIVO))

    /** Último perfil conocido para poder reabrir la app sin conexión y no perder la cola. */
    private val prefsSesion by lazy {
        appContext.getSharedPreferences(PREFS_SESION_CACHE, Context.MODE_PRIVATE)
    }

    /** False si los datos aún no se pudieron descargar (p. ej. la app se abrió sin internet). */
    @Volatile
    private var datosCargados = false

    /** Última copia de AppData para poder abrir la app sin conexión y seguir encolando registros. */
    private val archivoDatosCache = File(appContext.filesDir, "datos_cache.json")
    private val jsonCache = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val data: StateFlow<AppData> = _data.asStateFlow()
    override val sesion: StateFlow<Usuario?> = _sesion.asStateFlow()
    override val cargando: StateFlow<Boolean> = _cargando.asStateFlow()
    override val pendientesOffline: StateFlow<Int> = _pendientesOffline.asStateFlow()
    override val sincronizandoOffline: StateFlow<Boolean> = _sincronizandoOffline.asStateFlow()
    override val avisosOffline: SharedFlow<String> = _avisosOffline.asSharedFlow()

    /** Evita volver a descargar la misma foto en cada recarga. */
    private val cacheFotos = mutableMapOf<String, FotoIncidencia?>()

    init {
        actualizarPendientes()
    }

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

            var sinRed = false
            val perfil: PerfilDto? = try {
                var p = obtenerPerfil(userId)
                if (p == null) {
                    // Cuenta creada por autoregistro pero sin perfil (p. ej. correo recién confirmado).
                    activarCuenta(null)
                    p = obtenerPerfil(userId)
                }
                p
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!esErrorDeRed(e)) throw e
                sinRed = true
                null
            }

            // Sin red se usa el último perfil guardado en el dispositivo para conservar la sesión
            // y poder subir la cola offline en cuanto vuelva la conexión.
            val usuarioBase = perfil?.aUsuario() ?: if (sinRed) leerUsuarioCache(userId) else null
            if (usuarioBase == null) {
                if (!sinRed) runCatching { supabase.auth.signOut() }
                _cargando.value = false
                return
            }
            val usuario = if (!sinRed) prepararFotoPerfil(usuarioBase) else usuarioBase
            guardarUsuarioCache(usuario)

            if (!sinRed) {
                try {
                    cargarDatos()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!esErrorDeRed(e)) throw e
                    Log.w(TAG, "Sin conexión al abrir la app: se conserva la sesión en modo offline", e)
                    sinRed = true
                }
            }
            if (!sinRed && usuario.rol == Rol.INQUILINO && !tieneAccesoInquilino(usuario)) {
                runCatching { supabase.auth.signOut() }
                _sesion.value = null
                _data.value = AppData()
                limpiarUsuarioCache()
                return
            }
            if (sinRed) {
                // Sin conexión: mostrar los últimos datos conocidos para que la UI siga operativa.
                leerDatosCache()?.let { _data.value = it }
            }
            _sesion.value = usuario
            actualizarPendientes()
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
            var perfil = obtenerPerfil(userId)
            if (perfil == null) {
                activarCuenta(null)
                perfil = obtenerPerfil(userId)
            }
            if (perfil == null) {
                runCatching { supabase.auth.signOut() }
                return "Tu cuenta no figura en el padrón del edificio. Pide al conserje que te registre."
            }

            val usuario = prepararFotoPerfil(perfil.aUsuario())
            guardarUsuarioCache(usuario)
            cargarDatos()
            if (usuario.rol == Rol.INQUILINO && !tieneAccesoInquilino(usuario)) {
                runCatching { supabase.auth.signOut() }
                _sesion.value = null
                _data.value = AppData()
                limpiarUsuarioCache()
                return "Tu acceso como inquilino temporal venció. Contacta al propietario."
            }
            registrarEvento("Acceso", "${usuario.nombre} (${usuario.rol.label}) inició sesión")
            _sesion.value = usuario
            actualizarPendientes()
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
            cacheFotos.clear()
            datosCargados = false
            limpiarUsuarioCache()
            runCatching { archivoDatosCache.delete() }
            actualizarPendientes()
        }
    }

    /**
     * Autoregistro: crea la cuenta Auth y activa el perfil contra el padrón.
     * Si Supabase exige confirmar el correo, el perfil se activa en el primer login.
     */
    override suspend fun registrarPropietario(nombre: String, email: String, password: String): String? {
        val nombreLimpio = nombre.trim()
        val correoLimpio = email.trim().lowercase()
        if (nombreLimpio.isBlank()) return "Ingresa tu nombre completo."
        if (correoLimpio.isBlank() || !correoLimpio.contains("@")) return "Ingresa un correo válido."
        if (password.length < 6) return "La contraseña debe tener al menos 6 caracteres."

        return try {
            supabase.auth.signUpWith(Email) {
                this.email = correoLimpio
                this.password = password
            }
            val userId = supabase.auth.currentUserOrNull()?.id
            if (userId == null) {
                return "Cuenta creada. Confirma tu correo y luego inicia sesión."
            }

            activarCuenta(nombreLimpio)
            val perfil = obtenerPerfil(userId)
            if (perfil == null) {
                return "Ese correo no figura en el padrón del edificio. Pide al conserje que te registre."
            }

            val usuario = prepararFotoPerfil(perfil.aUsuario())
            guardarUsuarioCache(usuario)
            registrarEvento("Acceso", "Activó su cuenta de ${usuario.rol.label} ($correoLimpio)")
            cargarDatos()
            _sesion.value = usuario
            actualizarPendientes()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Autoregistro falló", e)
            runCatching { supabase.auth.signOut() }
            mensajeErrorLogin(e)
        }
    }

    private suspend fun obtenerPerfil(userId: String): PerfilDto? =
        supabase.postgrest.from("perfiles")
            .select { filter { eq("id", userId) } }
            .decodeSingleOrNull<PerfilDto>()

    private fun guardarUsuarioCache(usuario: Usuario) {
        prefsSesion.edit()
            .putString(CACHE_ID, usuario.id)
            .putString(CACHE_NOMBRE, usuario.nombre)
            .putString(CACHE_EMAIL, usuario.email)
            .putString(CACHE_ROL, usuario.rol.label)
            .putString(CACHE_DEPTO, usuario.depto)
            .putString(CACHE_FOTO_URL, usuario.fotoUrl)
            .putString(CACHE_TELEFONO, usuario.telefono)
            .apply()
    }

    private fun leerUsuarioCache(userId: String): Usuario? {
        val prefs = prefsSesion
        if (prefs.getString(CACHE_ID, null) != userId) return null
        val rol = Rol.fromKey(prefs.getString(CACHE_ROL, null).orEmpty()) ?: return null
        val nombre = prefs.getString(CACHE_NOMBRE, null)?.takeIf { it.isNotBlank() } ?: return null
        val email = prefs.getString(CACHE_EMAIL, null).orEmpty()
        val fotoUrl = prefs.getString(CACHE_FOTO_URL, null)?.takeIf { it.isNotBlank() }
        val archivoLocal = fotoUrl?.let { rutaLocalFotoPerfil(it) }?.takeIf {
            PhotoManager.archivoDeFoto(appContext, it).exists()
        }
        return Usuario(
            id = userId,
            nombre = nombre,
            email = email,
            password = "",
            rol = rol,
            depto = prefs.getString(CACHE_DEPTO, null),
            fotoUrl = fotoUrl,
            telefono = prefs.getString(CACHE_TELEFONO, null),
            fotoArchivo = archivoLocal,
        )
    }

    /** Nombre estable en la caché local para la foto de perfil de una ruta de Storage. */
    private fun rutaLocalFotoPerfil(storagePath: String): String =
        "perfil_${abs(storagePath.hashCode())}.jpg"

    /** Descarga la foto de perfil a la caché local (una vez) para mostrarla sin red. */
    private suspend fun prepararFotoPerfil(usuario: Usuario, forzarDescarga: Boolean = false): Usuario {
        val path = usuario.fotoUrl?.takeIf { it.isNotBlank() } ?: return usuario.copy(fotoArchivo = null)
        val nombreLocal = rutaLocalFotoPerfil(path)
        val archivo = PhotoManager.archivoDeFoto(appContext, nombreLocal)
        if (forzarDescarga || !archivo.exists()) {
            try {
                val bytes = supabase.storage.from(BUCKET_FOTOS).downloadAuthenticated(path)
                if (!PhotoManager.guardarBytes(appContext, bytes, nombreLocal)) {
                    return usuario.copy(fotoArchivo = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo descargar la foto de perfil $path", e)
                return usuario.copy(fotoArchivo = null)
            }
        }
        return usuario.copy(fotoArchivo = nombreLocal, fotoVersion = System.currentTimeMillis())
    }

    private fun limpiarUsuarioCache() {
        prefsSesion.edit().clear().apply()
    }

    private suspend fun guardarDatosCache(data: AppData) {
        withContext(Dispatchers.IO) {
            try {
                archivoDatosCache.writeText(jsonCache.encodeToString(data))
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo guardar la copia local de datos", e)
            }
        }
    }

    private suspend fun leerDatosCache(): AppData? = withContext(Dispatchers.IO) {
        if (!archivoDatosCache.exists()) return@withContext null
        try {
            jsonCache.decodeFromString<AppData>(archivoDatosCache.readText())
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo leer la copia local de datos", e)
            null
        }
    }

    private suspend fun activarCuenta(nombre: String?): Boolean = try {
        supabase.postgrest.rpc(
            "activar_cuenta",
            buildJsonObject { put("p_nombre", nombre) },
        )
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo activar la cuenta contra el padrón", e)
        false
    }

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
        val inquilinos = async { cargarSeguro("inquilinos") { supabase.postgrest.from("inquilinos").select { order("id", Order.DESCENDING) }.decodeList<InquilinoDto>() } }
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
        val reservaFotos = async { cargarSeguro("reserva_fotos") { supabase.postgrest.from("reserva_fotos").select { order("ts", Order.DESCENDING) }.decodeList<ReservaFotoDto>() } }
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
        val medidores = async { cargarSeguro("medidores") { supabase.postgrest.from("medidores").select { order("id", Order.DESCENDING) }.decodeList<MedidorDto>() } }
        val directorio = async { cargarSeguro("directorio") { supabase.postgrest.from("directorio").select { order("id", Order.DESCENDING) }.decodeList<DirectorioDto>() } }
        val solicitudes = async { cargarSeguro("solicitudes_servicio") { supabase.postgrest.from("solicitudes_servicio").select { order("id", Order.DESCENDING) }.decodeList<SolicitudServicioDto>() } }
        val inventario = async { cargarSeguro("inventario") { supabase.postgrest.from("inventario").select { order("id", Order.DESCENDING) }.decodeList<InventarioDto>() } }
        val compras = async { cargarSeguro("compras") { supabase.postgrest.from("compras").select { order("id", Order.DESCENDING) }.decodeList<CompraDto>() } }
        val solicitudesReposicion = async {
            cargarSeguro("solicitudes_reposicion") {
                supabase.postgrest.from("solicitudes_reposicion").select { order("id", Order.DESCENDING) }
                    .decodeList<SolicitudReposicionDto>()
            }
        }
        val integrantes = async {
            cargarSeguro("integrantes") {
                supabase.postgrest.from("integrantes").select { order("id", Order.ASCENDING) }
                    .decodeList<IntegranteDto>()
            }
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
        val reglamento = async {
            cargarSeguro("reglamento_convivencia") {
                supabase.postgrest.from("reglamento_convivencia").select { order("orden", Order.ASCENDING) }
                    .decodeList<ReglamentoDto>()
            }
        }
        val telefonos = async {
            cargarSeguro("telefonos_emergencia") {
                supabase.postgrest.from("telefonos_emergencia").select { order("orden", Order.ASCENDING) }
                    .decodeList<TelefonoEmergenciaDto>()
            }
        }
        val monedas = async {
            cargarSeguro("monedas_lavanderia") {
                supabase.postgrest.from("monedas_lavanderia").select { order("id", Order.DESCENDING) }
                    .decodeList<MonedaLavanderiaDto>()
            }
        }
        val reportesDanos = async {
            cargarSeguro("reporte_danos_reparaciones") {
                supabase.postgrest.from("reporte_danos_reparaciones").select { order("id", Order.DESCENDING) }
                    .decodeList<ReporteDanoDto>()
            }
        }
        val mantenimientosDetalle = async {
            cargarSeguro("mantenimientos_detalle") {
                supabase.postgrest.from("mantenimientos_detalle").select { order("id", Order.DESCENDING) }
                    .decodeList<MantenimientoDetalleDto>()
            }
        }

        val fotosPreparadas = prepararFotos(fotos.await())
        val fotosReserva = reservaFotos.await().groupBy { it.reservaId }
        val itemsPorRegistro = items.await().groupBy { it.registroId }
        val integrantesPorDepto = integrantes.await().groupBy { it.depto }.mapValues { (_, lista) ->
            lista.map { dto ->
                Integrante(
                    id = dto.id,
                    nombre = dto.nombre,
                    rolParentesco = dto.rolParentesco,
                    correo = dto.correo,
                    telefono = dto.telefono,
                    whatsapp = dto.whatsapp,
                    foto = fotoDe(dto.fotoStoragePath, null),
                    activo = dto.activo,
                )
            }
        }

        _data.value = AppData(
            usuarios = perfiles.await().map { it.aUsuario() },
            departamentos = departamentos.await().map {
                it.aDepartamento(integrantesPorDepto[it.numero].orEmpty())
            },
            inquilinos = inquilinos.await().map { it.aInquilino() },
            paquetes = paquetes.await().map { dto ->
                Paquete(
                    id = dto.id,
                    depto = dto.depto,
                    remitente = dto.remitente,
                    descripcion = dto.descripcion,
                    fecha = Fechas.aFechaHoraVisible(dto.fecha),
                    estado = EstadoPaquete.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoPaquete.RECIBIDO,
                    registradoPor = dto.registradoPorNombre,
                    foto = fotoDe(dto.fotoStoragePath, dto.fecha),
                    tipo = TipoPaquete.entries.firstOrNull { e -> e.label == dto.tipo }
                        ?: TipoPaquete.PAQUETE,
                    destinatario = dto.destinatario,
                    confirmadoPorResidente = dto.confirmadoPorResidente,
                    fechaConfirmacion = dto.fechaConfirmacion?.let { Fechas.aFechaHoraVisible(it) },
                    confirmadoPorNombre = dto.confirmadoPorNombre,
                    entregadoEl = dto.entregadoEl?.let { Fechas.aFechaHoraVisible(it) },
                    condicion = CondicionPaquete.entries.firstOrNull { c -> c.label == dto.condicion }
                        ?: CondicionPaquete.NO_PERECIBLE,
                    personaRecoge = dto.personaRecoge,
                    autorizadoRecojoPor = dto.autorizadoRecojoPor,
                    fechaAutorizacionRecojo = dto.fechaAutorizacionRecojo?.let { Fechas.aFechaHoraVisible(it) },
                )
            },
            visitas = visitas.await().map {
                Visita(
                    id = it.id,
                    visitante = it.visitante,
                    depto = it.depto,
                    motivo = it.motivo,
                    fecha = Fechas.aFechaHoraVisible(it.fecha),
                    tipo = TipoAcceso.entries.firstOrNull { e -> e.label == it.tipo }
                        ?: TipoAcceso.VISITA_RESIDENTE,
                    estado = EstadoAcceso.entries.firstOrNull { e -> e.label == it.estado }
                        ?: EstadoAcceso.EN_EDIFICIO,
                    horaIngreso = it.horaIngreso?.let { h -> Fechas.horaVisible(h) }.orEmpty(),
                    horaSalida = it.horaSalida?.let { h -> Fechas.horaVisible(h) },
                    registradoPor = it.registradoPorNombre,
                    autorizadoPor = it.autorizadoPor,
                    programadoPara = it.programadoPara?.let { p -> Fechas.aFechaHoraVisible(p) }.orEmpty(),
                    registradoPorRol = it.registradoPorRol,
                    codigoAcceso = it.codigoAcceso.orEmpty(),
                    fotoDocumento = fotoDe(it.fotoDocumento, it.fecha),
                )
            },
            reservas = reservas.await().map { dto ->
                Reserva(
                    id = dto.id,
                    area = dto.area,
                    depto = dto.depto,
                    fecha = dto.fecha.take(10),
                    hora = Fechas.horaVisible(dto.hora),
                    horaFin = dto.horaFin?.let { h -> Fechas.horaVisible(h) }.orEmpty(),
                    estado = EstadoReserva.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoReserva.PENDIENTE,
                    solicitaLimpieza = dto.solicitaLimpieza,
                    estadoEntrega = dto.estadoEntrega?.let { texto ->
                        EstadoEntrega.entries.firstOrNull { e -> e.label == texto }
                    },
                    observacionesEntrega = dto.observacionesEntrega,
                    fotosEntrega = fotosReserva[dto.id].orEmpty().mapNotNull { foto ->
                        fotoDe(foto.storagePath, foto.ts)
                    },
                    entregaReportadaPor = dto.entregaReportadaPorNombre,
                    entregaEl = dto.entregaEl?.let { Fechas.aFechaHoraVisible(it) },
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
                        ?: EstadoIncidencia.PENDIENTE,
                    fecha = Fechas.aFechaVisible(dto.fecha),
                    fotos = fotosPreparadas[dto.id].orEmpty(),
                    horaIncidencia = dto.horaIncidencia,
                    reportadoPorId = dto.reportadoPor.orEmpty(),
                    reportadoPorNombre = dto.reportadoPorNombre,
                    deptoReportante = dto.deptoReportante,
                )
            },
            medidores = medidores.await().map { dto ->
                Medidor(
                    id = dto.id,
                    periodo = dto.periodo,
                    tipo = TipoMedidor.entries.firstOrNull { e -> e.label == dto.tipo }
                        ?: TipoMedidor.AGUA_DEPTO,
                    depto = dto.depto,
                    lecturaAnterior = dto.lecturaAnterior,
                    lecturaActual = dto.lecturaActual,
                    foto = fotoDe(dto.fotoStoragePath, dto.fecha),
                    costo = dto.costo,
                    notas = dto.notas,
                    publicado = dto.publicado,
                    registradoPor = dto.registradoPorNombre,
                    fecha = Fechas.aFechaHoraVisible(dto.fecha),
                )
            },
            directorio = directorio.await().map {
                Directorio(
                    id = it.id,
                    nombre = it.nombre,
                    categoria = it.categoria,
                    telefono = it.telefono,
                    whatsapp = it.whatsapp,
                    direccion = it.direccion,
                    notas = it.notas,
                    tipo = TipoDirectorio.entries.firstOrNull { t -> t.label == it.tipo }
                        ?: TipoDirectorio.LOCAL_DELIVERY,
                    activo = it.activo,
                    rubro = it.rubro,
                    latitud = it.latitud,
                    longitud = it.longitud,
                    foto = fotoDe(it.fotoUrl, null),
                )
            },
            solicitudesServicio = solicitudes.await().map {
                SolicitudServicio(
                    id = it.id,
                    servicioId = it.servicioId,
                    servicioNombre = it.servicioNombre,
                    depto = it.depto,
                    detalle = it.detalle,
                    estado = EstadoSolicitud.entries.firstOrNull { e -> e.label == it.estado }
                        ?: EstadoSolicitud.PENDIENTE_CONTACTO,
                    fecha = Fechas.aFechaHoraVisible(it.fecha),
                    actualizado = Fechas.aFechaHoraVisible(it.actualizado),
                )
            },
            inventario = inventario.await().map { dto ->
                InventarioItem(
                    id = dto.id,
                    nombre = dto.nombre,
                    categoria = CategoriaInventario.entries.firstOrNull { e -> e.label == dto.categoria }
                        ?: CategoriaInventario.HERRAMIENTAS_EQUIPOS,
                    cantidad = dto.cantidad,
                    estadoFisico = EstadoFisico.entries.firstOrNull { e -> e.label == dto.estadoFisico }
                        ?: EstadoFisico.BUENO,
                    estadoReposicion = EstadoReposicion.entries.firstOrNull { e -> e.label == dto.estadoReposicion }
                        ?: EstadoReposicion.DISPONIBLE,
                    foto = fotoDe(dto.fotoStoragePath, null),
                    notas = dto.notas,
                )
            },
            compras = compras.await().map { dto ->
                Compra(
                    id = dto.id,
                    tipo = TipoCompra.entries.firstOrNull { e -> e.label == dto.tipo }
                        ?: TipoCompra.REEMBOLSO_CONSERJE,
                    concepto = dto.concepto,
                    monto = dto.monto,
                    fecha = Fechas.aFechaHoraVisible(dto.fecha),
                    fotoProducto = fotoDe(dto.fotoProductoPath, dto.fecha),
                    fotoBoleta = fotoDe(dto.fotoBoletaPath, dto.fecha),
                    estado = EstadoCompra.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoCompra.POR_PAGAR,
                    voucher = dto.voucher,
                    numeroOperacion = dto.numeroOperacion,
                    registradoPor = dto.registradoPorNombre,
                    pagadoPor = dto.pagadoPorNombre,
                    fechaPago = dto.fechaPago?.let { Fechas.aFechaHoraVisible(it) },
                )
            },
            solicitudesReposicion = solicitudesReposicion.await().map { dto ->
                SolicitudReposicion(
                    id = dto.id,
                    itemId = dto.itemId,
                    nombreProducto = dto.nombreProducto,
                    categoria = CategoriaInventario.entries.firstOrNull { e -> e.label == dto.categoria }
                        ?: CategoriaInventario.HERRAMIENTAS_EQUIPOS,
                    fotoUrl = dto.fotoUrl,
                    cantidadSolicitada = dto.cantidadSolicitada,
                    fecha = Fechas.aFechaHoraVisible(dto.fecha),
                    estado = EstadoSolicitudReposicion.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoSolicitudReposicion.PENDIENTE,
                    solicitadoPorId = dto.solicitadoPor.orEmpty(),
                    solicitadoPorNombre = dto.solicitadoPorNombre,
                    foto = fotoDe(dto.fotoUrl, dto.fecha),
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
            reglamento = reglamento.await().map { dto ->
                ArticuloReglamento(
                    id = dto.id,
                    seccion = dto.seccion,
                    titulo = dto.titulo,
                    contenido = dto.contenido,
                    orden = dto.orden,
                    actualizado = dto.actualizado?.let { Fechas.aFechaHoraVisible(it) }.orEmpty(),
                )
            },
            telefonosEmergencia = telefonos.await().map { dto ->
                TelefonoEmergencia(
                    id = dto.id,
                    nombre = dto.nombre,
                    telefono = dto.telefono,
                    categoria = dto.categoria,
                    notas = dto.notas,
                    orden = dto.orden,
                )
            },
            monedasLavanderia = monedas.await().map { dto ->
                MonedaLavanderia(
                    id = dto.id,
                    depto = dto.depto,
                    cantidad = dto.cantidad,
                    fecha = Fechas.aFechaHoraVisible(dto.fecha),
                    notas = dto.notas,
                    precioUnitario = dto.precioUnitario,
                    liquidado = dto.liquidado,
                    liquidadoEl = dto.liquidadoEl?.let { Fechas.aFechaHoraVisible(it) },
                    liquidadoPor = dto.liquidadoPor,
                    gastoId = dto.gastoId,
                    registradoPor = dto.registradoPorNombre,
                )
            },
            reportesDanos = reportesDanos.await().map { dto ->
                ReporteDano(
                    id = dto.id,
                    objeto = dto.objeto,
                    ubicacion = dto.ubicacion,
                    descripcion = dto.descripcion,
                    foto = fotoDe(dto.fotoStoragePath, dto.fechaReporte),
                    estado = EstadoDano.entries.firstOrNull { e -> e.label == dto.estado }
                        ?: EstadoDano.REPORTADO,
                    fechaReporte = Fechas.aFechaHoraVisible(dto.fechaReporte),
                    fechaReparacion = dto.fechaReparacion?.let { Fechas.aFechaHoraVisible(it) },
                    reportadoPor = dto.reportadoPorNombre,
                    reparadoPor = dto.reparadoPorNombre.orEmpty(),
                    creado = dto.creado?.let { Fechas.aFechaHoraVisible(it) }.orEmpty(),
                )
            },
            mantenimientosDetalle = mantenimientosDetalle.await().map { dto ->
                MantenimientoDetalle(
                    id = dto.id,
                    categoria = dto.categoria,
                    servicio = dto.servicio,
                    detalle = dto.detalle,
                    fecha = dto.fecha.take(10),
                    proximaRecarga = dto.proximaRecarga?.take(10).orEmpty(),
                    registradoPor = dto.registradoPorNombre,
                )
            },
        )
        datosCargados = true
        guardarDatosCache(_data.value)
    }

    /** Carga opcional de tablas nuevas: si aún no se ejecutó la migración, no rompe la app. */
    private suspend fun <T> cargarSeguro(nombre: String, bloque: suspend () -> List<T>): List<T> = try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo cargar la tabla $nombre (¿falta la migración?)", e)
        emptyList()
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

    /** Descarga (una sola vez) una foto de cualquiera de los módulos nuevos. */
    private suspend fun fotoDe(storagePath: String?, ts: String? = null): FotoIncidencia? {
        if (storagePath.isNullOrBlank()) return null
        if (cacheFotos.containsKey(storagePath)) return cacheFotos[storagePath]

        val nombreOriginal = storagePath.substringAfterLast('/').ifBlank { "foto.jpg" }
        val nombreLocal = "${abs(storagePath.hashCode())}_${File(nombreOriginal).name}"
        val archivo = PhotoManager.archivoDeFoto(appContext, nombreLocal)
        if (!archivo.exists()) {
            try {
                val bytes = supabase.storage.from(BUCKET_FOTOS).downloadAuthenticated(storagePath)
                PhotoManager.guardarBytes(appContext, bytes, nombreLocal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo descargar la foto $storagePath", e)
                cacheFotos[storagePath] = null
                return null
            }
        }

        val foto = FotoIncidencia(
            archivo = nombreLocal,
            ts = ts?.let { Fechas.parseIso(it)?.toString() ?: it } ?: Fechas.ahoraIso(),
            storagePath = storagePath,
        )
        cacheFotos[storagePath] = foto
        return foto
    }

    private suspend fun subirFotoPara(
        usuario: Usuario,
        carpeta: String,
        foto: FotoIncidencia,
    ): String? {
        val nombre = File(foto.archivo).name
        if (nombre.isBlank()) return null
        val archivo = PhotoManager.archivoDeFoto(appContext, nombre)
        if (!archivo.exists()) {
            Log.w(TAG, "No existe la foto local $nombre")
            return null
        }
        val path = "${usuario.id}/$carpeta/${System.currentTimeMillis()}_$nombre"
        return try {
            supabase.storage.from(BUCKET_FOTOS).upload(path, archivo.readBytes())
            path
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Los fallos de red se propagan para que la operación crítica se encole offline.
            if (esErrorDeRed(e)) throw e
            Log.w(TAG, "No se pudo subir la foto $path", e)
            null
        }
    }

    /** Sube la foto de un local a directorio/<timestamp>.jpg (bucket incidencias). */
    private suspend fun subirFotoDirectorio(foto: FotoIncidencia): String? {
        val nombre = File(foto.archivo).name
        if (nombre.isBlank()) return null
        val archivo = PhotoManager.archivoDeFoto(appContext, nombre)
        if (!archivo.exists()) {
            Log.w(TAG, "No existe la foto local del local $nombre")
            return null
        }
        val path = "directorio/${System.currentTimeMillis()}.jpg"
        return try {
            supabase.storage.from(BUCKET_FOTOS).upload(path, archivo.readBytes())
            cacheFotos[path] = FotoIncidencia(
                archivo = nombre,
                ts = foto.ts,
                storagePath = path,
            )
            path
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (esErrorDeRed(e)) throw e
            Log.w(TAG, "No se pudo subir la foto del local $path", e)
            null
        }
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

    /* ============ PADRÓN E INQUILINOS ============ */

    override suspend fun guardarDepartamento(departamento: Departamento): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPadron()) return false
        val numero = departamento.numero.trim().ifBlank { return false }

        return ejecutar("guardarDepartamento") {
            supabase.postgrest.from("departamentos").upsert(
                DepartamentoUpsert(
                    numero = numero,
                    propietario = departamento.propietario.ifBlank { "—" },
                    ocupado = departamento.ocupado,
                    correo = departamento.correo.trim(),
                    telefono = departamento.telefono.trim(),
                    whatsapp = departamento.whatsapp.trim(),
                    estacionamientos = departamento.estacionamientos,
                    numerosEstacionamiento = departamento.numerosEstacionamiento.trim(),
                    mascotas = departamento.mascotas.trim(),
                    contactoEmergencia = departamento.contactoEmergencia.trim(),
                    infoAdicional = departamento.infoAdicional.trim(),
                    recomendacionesConserjeria = departamento.recomendacionesConserjeria.trim(),
                ),
            ) { select() }.decodeSingle<DepartamentoDto>()
            sincronizarIntegrantes(usuario, numero, departamento.integrantes)
            registrarEvento("Padrón", "Actualizó la ficha del Depto. $numero")
            recargarSilencioso()
            true
        }
    }

    /**
     * Refleja la lista editada de integrantes del departamento en la tabla `integrantes`:
     * inserta los nuevos (con su foto subida a Storage), actualiza los existentes y
     * elimina los que ya no figuran en la ficha.
     */
    private suspend fun sincronizarIntegrantes(
        usuario: Usuario,
        depto: String,
        integrantes: List<Integrante>,
    ) {
        val existentes = cargarSeguro("integrantes") {
            supabase.postgrest.from("integrantes").select { filter { eq("depto", depto) } }
                .decodeList<IntegranteDto>()
        }
        val idsExistentes = existentes.map { it.id }.toSet()
        val conservados = mutableSetOf<Long>()

        for (integrante in integrantes) {
            val nombre = integrante.nombre.trim().ifBlank { continue }
            val rol = integrante.rolParentesco.trim().ifBlank { "Propietario" }
            val pathFoto = when {
                integrante.foto == null -> null
                !integrante.foto.storagePath.isNullOrBlank() -> integrante.foto.storagePath
                else -> subirFotoPara(usuario, "integrantes/$depto", integrante.foto)
            }

            if (integrante.id != 0L && integrante.id in idsExistentes) {
                conservados += integrante.id
                supabase.postgrest.from("integrantes").update(
                    {
                        set("nombre", nombre)
                        set("rol_parentesco", rol)
                        set("correo", integrante.correo.trim())
                        set("telefono", integrante.telefono.trim())
                        set("whatsapp", integrante.whatsapp.trim())
                        set("activo", integrante.activo)
                        if (pathFoto != null) set("foto_storage_path", pathFoto)
                        else setToNull("foto_storage_path")
                    },
                ) {
                    select()
                    filter { eq("id", integrante.id) }
                }.decodeSingle<IntegranteDto>()
            } else {
                val insertado = supabase.postgrest.from("integrantes").insert(
                    IntegranteInsert(
                        depto = depto,
                        nombre = nombre,
                        rolParentesco = rol,
                        correo = integrante.correo.trim(),
                        telefono = integrante.telefono.trim(),
                        whatsapp = integrante.whatsapp.trim(),
                        fotoStoragePath = pathFoto,
                        activo = integrante.activo,
                    ),
                ) { select() }.decodeSingle<IntegranteDto>()
                conservados += insertado.id
            }
        }

        for (id in idsExistentes - conservados) {
            supabase.postgrest.from("integrantes").delete { filter { eq("id", id) } }
        }
    }

    override suspend fun crearInquilino(inquilino: Inquilino): Boolean {
        val usuario = _sesion.value ?: return false
        val depto = inquilino.depto.trim()
        val permitido = when (usuario.rol) {
            Rol.ADMIN, Rol.CONSERJE -> true
            Rol.PROPIETARIO -> usuario.depto == depto
            else -> false
        }
        if (!permitido) return false
        if (inquilino.nombre.isBlank() || inquilino.email.isBlank()) return false
        if (inquilino.fechaInicio.isBlank() || inquilino.fechaFin.isBlank()) return false
        if (inquilino.fechaFin < inquilino.fechaInicio) return false

        return ejecutar("crearInquilino") {
            supabase.postgrest.rpc(
                "crear_inquilino_temporal",
                buildJsonObject {
                    put("p_depto", depto)
                    put("p_nombre", inquilino.nombre.trim())
                    put("p_email", inquilino.email.trim().lowercase())
                    put("p_password", inquilino.password.ifBlank { "inquilino123" })
                    put("p_telefono", inquilino.telefono.trim())
                    put("p_whatsapp", inquilino.whatsapp.trim())
                    put("p_fecha_inicio", inquilino.fechaInicio.trim())
                    put("p_fecha_fin", inquilino.fechaFin.trim())
                    put("p_recomendaciones", inquilino.recomendaciones.trim())
                },
            )
            registrarEvento(
                "Inquilino",
                "Registró inquilino temporal en Depto. $depto: ${inquilino.nombre} " +
                    "(${inquilino.fechaInicio} → ${inquilino.fechaFin})",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: Rol,
        depto: String?,
    ): Boolean {
        val actual = _sesion.value ?: return false
        if (!actual.rol.puedeCrearUsuarios()) return false
        if (actual.rol == Rol.CONSERJE && rol == Rol.ADMIN) return false
        val nombreLimpio = nombre.trim().ifBlank { return false }
        val correoLimpio = email.trim().lowercase()
        if (!correoLimpio.contains("@")) return false
        if (password.length < 6) return false
        val deptoLimpio = depto?.trim()?.takeIf { it.isNotBlank() }

        return ejecutar("crearUsuario") {
            supabase.postgrest.rpc(
                "crear_usuario_manual",
                buildJsonObject {
                    put("p_nombre", nombreLimpio)
                    put("p_email", correoLimpio)
                    put("p_password", password)
                    put("p_rol", rol.label)
                    if (deptoLimpio != null) put("p_depto", deptoLimpio)
                },
            )
            registrarEvento("Usuario", "Creó cuenta manual (${rol.label}) para $correoLimpio")
            recargarSilencioso()
            true
        }
    }

    /* ============ MI PERFIL ============ */

    override suspend fun actualizarPerfil(nombre: String, telefono: String): Boolean {
        val usuario = _sesion.value ?: return false
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isBlank()) return false
        val telefonoLimpio = telefono.trim().takeIf { it.isNotBlank() }
        return try {
            val actualizado = supabase.postgrest.from("perfiles").update(
                {
                    set("nombre", nombreLimpio)
                    if (telefonoLimpio != null) set("telefono", telefonoLimpio) else setToNull("telefono")
                },
            ) {
                select()
                filter { eq("id", usuario.id) }
            }.decodeSingle<PerfilDto>()
            val nuevoUsuario = usuario.copy(
                nombre = actualizado.nombre,
                telefono = actualizado.telefono,
            )
            _sesion.value = nuevoUsuario
            guardarUsuarioCache(nuevoUsuario)
            _data.value = _data.value.copy(
                usuarios = _data.value.usuarios.map {
                    if (it.id == usuario.id) {
                        it.copy(nombre = actualizado.nombre, telefono = actualizado.telefono)
                    } else {
                        it
                    }
                },
            )
            registrarEvento("Perfil", "${usuario.nombre} actualizó sus datos personales")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo actualizar el perfil", e)
            false
        }
    }

    override suspend fun actualizarFotoPerfil(foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        val nombre = File(foto.archivo).name
        if (nombre.isBlank()) return false
        val archivo = PhotoManager.archivoDeFoto(appContext, nombre)
        if (!archivo.exists()) return false
        val path = "perfiles/${usuario.id}.jpg"
        return try {
            val bytes = archivo.readBytes()
            supabase.storage.from(BUCKET_FOTOS).upload(path, bytes) {
                upsert = true
            }
            supabase.postgrest.from("perfiles").update(
                { set("foto_url", path) },
            ) {
                select()
                filter { eq("id", usuario.id) }
            }.decodeSingle<PerfilDto>()
            val nombreLocal = rutaLocalFotoPerfil(path)
            PhotoManager.guardarBytes(appContext, bytes, nombreLocal)
            val nuevoUsuario = usuario.copy(
                fotoUrl = path,
                fotoArchivo = nombreLocal,
                fotoVersion = System.currentTimeMillis(),
            )
            _sesion.value = nuevoUsuario
            guardarUsuarioCache(nuevoUsuario)
            _data.value = _data.value.copy(
                usuarios = _data.value.usuarios.map {
                    if (it.id == usuario.id) it.copy(fotoUrl = path) else it
                },
            )
            registrarEvento("Perfil", "${usuario.nombre} actualizó su foto de perfil")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo actualizar la foto de perfil", e)
            false
        }
    }

    override suspend fun cambiarPassword(actual: String, nueva: String): String? {
        val usuario = _sesion.value ?: return "Sesión no disponible."
        if (nueva.length < 6) return "La nueva contraseña debe tener al menos 6 caracteres."
        if (actual.isBlank()) return "Ingresa tu contraseña actual."
        if (usuario.email.isBlank()) return "Tu cuenta no tiene correo asociado."
        return try {
            // Verifica la contraseña actual volviendo a autenticar con el correo de la cuenta.
            supabase.auth.signInWith(Email) {
                email = usuario.email
                password = actual
            }
            supabase.auth.updateUser { password = nueva }
            registrarEvento("Perfil", "${usuario.nombre} cambió su contraseña")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo cambiar la contraseña", e)
            val mensaje = e.message.orEmpty()
            if (mensaje.contains("Invalid login credentials", ignoreCase = true)) {
                "La contraseña actual no es correcta."
            } else {
                "No se pudo cambiar la contraseña. Revisa tu conexión e inténtalo de nuevo."
            }
        }
    }

    private fun tieneAccesoInquilino(usuario: Usuario): Boolean {
        val registro = _data.value.inquilinos.firstOrNull {
            it.usuarioId == usuario.id || it.email.equals(usuario.email, ignoreCase = true)
        } ?: return false
        return registro.activo && registro.vigente()
    }

    override suspend fun desactivarInquilino(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        val inquilino = _data.value.inquilinos.firstOrNull { it.id == id } ?: return false
        val permitido = when (usuario.rol) {
            Rol.ADMIN, Rol.CONSERJE -> true
            Rol.PROPIETARIO -> usuario.depto == inquilino.depto
            else -> false
        }
        if (!permitido) return false

        return ejecutar("desactivarInquilino") {
            supabase.postgrest.rpc(
                "desactivar_inquilino",
                buildJsonObject { put("p_id", id) },
            )
            registrarEvento(
                "Inquilino",
                "Desactivó el acceso del inquilino ${inquilino.nombre} (Depto. ${inquilino.depto})",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ PAQUETES ============ */

    override suspend fun registrarPaquete(
        depto: String,
        tipo: TipoPaquete,
        destinatario: String,
        remitente: String,
        descripcion: String,
        foto: FotoIncidencia?,
        condicion: CondicionPaquete,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarPaquetes()) return false
        val deptoLimpio = depto.trim()
        val remLimpio = remitente.trim()
        val destinatarioLimpio = destinatario.trim()
        if (deptoLimpio.isBlank() || remLimpio.isBlank() || destinatarioLimpio.isBlank()) return false

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.PAQUETE,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                depto = deptoLimpio,
                tipoPaquete = tipo.label,
                destinatario = destinatarioLimpio,
                remitente = remLimpio,
                descripcion = descripcion.trim(),
                condicion = condicion.label,
            ),
            fotos = listOfNotNull(foto?.archivo?.let { File(it).name }?.takeIf { it.isNotBlank() }),
        )
        return ejecutarConCola(operacion) {
            val path = foto?.let { subirFotoPara(usuario, "paquetes", it) }
            supabase.postgrest.from("paquetes").insert(
                PaqueteInsert(
                    depto = deptoLimpio,
                    remitente = remLimpio,
                    descripcion = descripcion.trim(),
                    tipo = tipo.label,
                    destinatario = destinatarioLimpio,
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                    fotoStoragePath = path,
                    condicion = condicion.label,
                ),
            ) { select() }.decodeSingle<PaqueteDto>()
            registrarEvento(
                "Paquete",
                "Registró ${tipo.label.lowercase()} (${condicion.label}) para Depto. $deptoLimpio ($remLimpio) · destinatario: $destinatarioLimpio",
            )
            recargarSilencioso()
            true
        }
    }

    /** El propietario indica quién recogerá su paquete (integrante, inquilino o tercero). */
    override suspend fun autorizarRecojoPaquete(id: Long, personaRecoge: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeAutorizarRecojoPaquete()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (usuario.depto != paquete.depto) return false
        if (paquete.estado == EstadoPaquete.ENTREGADO) return false
        val persona = personaRecoge.trim().ifBlank { return false }

        return ejecutar("autorizarRecojoPaquete") {
            supabase.postgrest.rpc(
                "autorizar_recojo_paquete",
                buildJsonObject {
                    put("p_id", id)
                    put("p_persona", persona)
                },
            )
            registrarEvento(
                "Paquete",
                "${usuario.nombre} autorizó recojo del paquete del Depto. ${paquete.depto}: $persona",
            )
            recargarSilencioso()
            true
        }
    }

    /** El residente destinatario confirma la recepción de su paquete o correspondencia. */
    override suspend fun confirmarRecepcionPaquete(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeConfirmarRecepcionPaquete()) return false
        val paquete = _data.value.paquetes.firstOrNull { it.id == id } ?: return false
        if (usuario.depto != paquete.depto) return false
        if (paquete.confirmadoPorResidente) return true

        return ejecutar("confirmarRecepcionPaquete") {
            // RPC SECURITY DEFINER: valida en el servidor que el paquete sea del depto del residente.
            supabase.postgrest.rpc(
                "confirmar_recepcion_paquete",
                buildJsonObject { put("p_id", id) },
            )
            registrarEvento(
                "Paquete",
                "El residente ${usuario.nombre} confirmó recepción del ${paquete.tipo.label.lowercase()} del Depto. ${paquete.depto}",
            )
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
                {
                    set("estado", EstadoPaquete.ENTREGADO.label)
                    set("entregado_el", Fechas.ahoraIso())
                },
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

    /* ============ CONTROL DE ACCESOS ============ */

    override suspend fun registrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        fotoDocumento: FotoIncidencia?,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val nombre = visitante.trim()
        val deptoLimpio = depto.trim()
        if (nombre.isBlank() || deptoLimpio.isBlank()) return false
        val horaIngreso = Fechas.horaActualDb()

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.VISITA,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                depto = deptoLimpio,
                visitante = nombre,
                motivo = motivo.trim(),
                tipoAcceso = tipo.label,
                autorizadoPor = autorizadoPor.trim(),
                horaIngreso = horaIngreso,
            ),
            fotos = listOfNotNull(
                fotoDocumento?.archivo?.let { File(it).name }?.takeIf { it.isNotBlank() },
            ),
        )
        return ejecutarConCola(operacion) {
            val pathDocumento = fotoDocumento?.let { subirFotoPara(usuario, "verificacion", it) }
            supabase.postgrest.from("visitas").insert(
                VisitaInsert(
                    visitante = nombre,
                    depto = deptoLimpio,
                    motivo = motivo.trim(),
                    tipo = tipo.label,
                    estado = EstadoAcceso.EN_EDIFICIO.label,
                    horaIngreso = horaIngreso,
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                    autorizadoPor = autorizadoPor.trim(),
                    registradoPorRol = usuario.rol.label,
                    fotoDocumento = pathDocumento,
                ),
            ) { select() }.decodeSingle<VisitaDto>()
            registrarEvento(
                "Acceso",
                "Ingreso de $nombre (${tipo.label}) al Depto. $deptoLimpio" +
                    if (autorizadoPor.isNotBlank()) " · autoriza ${autorizadoPor.trim()}" else "",
            )
            recargarSilencioso()
            true
        }
    }

    /** Propietario/inquilino (o staff) pre-registra una visita o servicio programado. */
    override suspend fun preRegistrarVisita(
        visitante: String,
        depto: String,
        motivo: String,
        tipo: TipoAcceso,
        autorizadoPor: String,
        programadoPara: String,
    ): String? {
        val usuario = _sesion.value ?: return null
        if (!usuario.rol.puedePreRegistrarVisitas()) return null
        val nombre = visitante.trim()
        val autoriza = autorizadoPor.trim()
        if (nombre.isBlank() || autoriza.isBlank() || programadoPara.isBlank()) return null
        val deptoFinal = if (usuario.rol.veTodoElEdificio()) {
            depto.trim().ifBlank { return null }
        } else {
            usuario.depto ?: return null
        }
        val programadoIso = Fechas.parseFechaHora(programadoPara)?.toString()
            ?: return null

        return try {
            // RPC SECURITY DEFINER: permite a propietarios/inquilinos programar visitas de su depto
            // aunque la RLS de visitas reserve la inserción directa al staff. Genera el código
            // único de 4 dígitos del pase rápido en el servidor.
            val respuesta = supabase.postgrest.rpc(
                "pre_registrar_visita_codigo",
                buildJsonObject {
                    put("p_visitante", nombre)
                    put("p_depto", deptoFinal)
                    put("p_motivo", motivo.trim())
                    put("p_tipo", tipo.label)
                    put("p_autorizado_por", autoriza)
                    put("p_programado_para", programadoIso)
                },
            ).decodeList<CodigoPaseDto>()
            val codigo = respuesta.firstOrNull()?.codigo?.trim().orEmpty()
            if (codigo.isBlank()) return null
            registrarEvento(
                "Acceso",
                "Pre-registró ${tipo.label.lowercase()} programado: $nombre · Depto. $deptoFinal · " +
                    "$programadoPara (autoriza $autoriza) · Pase rápido $codigo",
            )
            recargarSilencioso()
            codigo
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "preRegistrarVisita falló", e)
            null
        }
    }

    /** El conserje valida el ingreso de una visita pre-registrada (con foto opcional del DNI). */
    override suspend fun validarIngreso(id: Long, fotoDocumento: FotoIncidencia?): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeValidarIngreso()) return false
        val visita = _data.value.visitas.firstOrNull { it.id == id } ?: return false
        if (visita.estado != EstadoAcceso.PROGRAMADO) return false

        return ejecutar("validarIngreso") {
            val pathDocumento = fotoDocumento?.let { subirFotoPara(usuario, "verificacion", it) }
            supabase.postgrest.from("visitas").update(
                {
                    set("estado", EstadoAcceso.EN_EDIFICIO.label)
                    set("hora_ingreso", Fechas.horaActualDb())
                    if (pathDocumento != null) set("foto_documento", pathDocumento)
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<VisitaDto>()
            registrarEvento(
                "Acceso",
                "Validó ingreso de ${visita.visitante} (${visita.tipo.label}) al Depto. ${visita.depto}" +
                    if (fotoDocumento != null) " · documento fotografiado" else "",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun marcarSalida(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarVisitas()) return false
        val visita = _data.value.visitas.firstOrNull { it.id == id } ?: return false
        if (visita.estado == EstadoAcceso.RETIRADO) return true

        return ejecutar("marcarSalida") {
            supabase.postgrest.from("visitas").update(
                {
                    set("estado", EstadoAcceso.RETIRADO.label)
                    set("hora_salida", Fechas.horaActualDb())
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<VisitaDto>()
            registrarEvento("Acceso", "Salida de ${visita.visitante} del Depto. ${visita.depto}")
            recargarSilencioso()
            true
        }
    }

    /* ============ RESERVAS ============ */

    override suspend fun solicitarReserva(
        area: String,
        depto: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        solicitaLimpieza: Boolean,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val deptoFinal = when (usuario.rol) {
            Rol.PROPIETARIO, Rol.INQUILINO -> usuario.depto ?: return false
            else -> depto.trim().ifBlank { return false }
        }
        val fechaDb = Fechas.fechaParaDb(fecha) ?: return false
        val horaInicioDb = Fechas.horaParaDb(horaInicio) ?: return false
        val horaFinDb = Fechas.horaParaDb(horaFin) ?: return false
        if (horaFinDb <= horaInicioDb) return false
        val areaLimpia = area.trim().ifBlank { return false }

        return ejecutar("solicitarReserva") {
            supabase.postgrest.from("reservas").insert(
                ReservaInsert(
                    area = areaLimpia,
                    depto = deptoFinal,
                    fecha = fechaDb,
                    hora = horaInicioDb,
                    horaFin = horaFinDb,
                    solicitaLimpieza = solicitaLimpieza,
                    solicitadoPor = usuario.id,
                    solicitadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<ReservaDto>()
            registrarEvento(
                "Reserva",
                "Solicitó reserva: $areaLimpia · Depto. $deptoFinal · $fechaDb " +
                    "${Fechas.horaVisible(horaInicioDb)}–${Fechas.horaVisible(horaFinDb)}" +
                    if (solicitaLimpieza) " · pidió limpieza" else "",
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

    override suspend fun registrarEntregaReserva(
        id: Long,
        estadoEntrega: EstadoEntrega,
        fotos: List<FotoIncidencia>,
        observaciones: String,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarEntregaReserva()) return false
        val reserva = _data.value.reservas.firstOrNull { it.id == id } ?: return false
        if (reserva.estado != EstadoReserva.CONFIRMADA) return false

        return ejecutar("registrarEntregaReserva") {
            var subidas = 0
            for (foto in fotos) {
                val path = subirFotoPara(usuario, "reservas/$id", foto) ?: continue
                supabase.postgrest.from("reserva_fotos").insert(
                    ReservaFotoInsert(
                        reservaId = id,
                        storagePath = path,
                        ts = Fechas.parseIso(foto.ts)?.toString() ?: foto.ts,
                    ),
                )
                subidas++
            }

            supabase.postgrest.from("reservas").update(
                {
                    set("estado_entrega", estadoEntrega.label)
                    set("observaciones_entrega", observaciones.trim())
                    set("entrega_reportada_por_nombre", usuario.nombre)
                    set("entrega_el", Fechas.ahoraIso())
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<ReservaDto>()
            registrarEvento(
                "Reserva",
                "Reportó entrega de ${reserva.area} (Depto. ${reserva.depto}): " +
                    "${estadoEntrega.label} · $subidas foto(s)",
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
        horaIncidencia: String,
        fotos: List<FotoIncidencia>,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (usuario.rol == Rol.CONSERJE) return false
        val tituloLimpio = titulo.trim().ifBlank { return false }
        val lugar = ubicacion.trim().ifBlank { "Común" }
        val horaLimpia = horaIncidencia.trim().ifBlank { return false }

        return ejecutar("reportarIncidencia") {
            val incidencia = supabase.postgrest.from("incidencias").insert(
                IncidenciaInsert(
                    titulo = tituloLimpio,
                    depto = lugar,
                    reportadoPor = usuario.id,
                    reportadoPorNombre = usuario.nombre,
                    horaIncidencia = horaLimpia,
                    deptoReportante = usuario.depto.orEmpty(),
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
            registrarEvento("Incidencia", "Reportó incidencia: $tituloLimpio ($lugar) a las $horaLimpia$sufijo")
            recargarSilencioso()
            true
        }
    }

    override suspend fun agregarFotoIncidencia(id: Long, foto: FotoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (usuario.rol == Rol.CONSERJE) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        val esSuya = usuario.rol == Rol.ADMIN || incidencia.reportadoPorId == usuario.id ||
            (usuario.depto != null && incidencia.deptoReportante == usuario.depto)
        if (!esSuya) return false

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

    /** Solo el administrador cambia el estado de una incidencia. */
    override suspend fun cambiarEstadoIncidencia(id: Long, estado: EstadoIncidencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverIncidencias()) return false
        val incidencia = _data.value.incidencias.firstOrNull { it.id == id } ?: return false
        if (incidencia.estado == estado) return true

        return ejecutar("cambiarEstadoIncidencia") {
            supabase.postgrest.from("incidencias").update(
                { set("estado", estado.label) },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<IncidenciaDto>()
            registrarEvento(
                "Incidencia",
                "${incidencia.estado.label} → ${estado.label}: " +
                    "${incidencia.titulo} · Depto. ${incidencia.depto}",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ MEDIDORES ============ */

    override suspend fun guardarMedidor(medidor: Medidor): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMedidores()) return false
        if (medidor.periodo.isBlank()) return false
        if (medidor.tipo == TipoMedidor.AGUA_DEPTO && medidor.depto.isNullOrBlank()) return false

        val anterior = medidor.lecturaAnterior ?: _data.value.medidores
            .filter { it.id != medidor.id && it.tipo == medidor.tipo && it.depto == medidor.depto }
            .maxByOrNull { it.id }
            ?.lecturaActual

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.MEDIDOR,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                medidorId = medidor.id,
                periodo = medidor.periodo.trim(),
                tipoMedidor = medidor.tipo.label,
                depto = medidor.depto?.takeIf { it.isNotBlank() },
                lecturaAnterior = anterior,
                lecturaActual = medidor.lecturaActual,
                costo = medidor.costo,
                notas = medidor.notas.trim(),
                publicado = medidor.publicado,
            ),
            fotos = listOfNotNull(
                medidor.foto?.archivo?.let { File(it).name }?.takeIf { it.isNotBlank() },
            ),
        )
        return ejecutarConCola(operacion) {
            val path = medidor.foto?.let { subirFotoPara(usuario, "medidores", it) }
            if (medidor.id == 0L) {
                supabase.postgrest.from("medidores").insert(
                    MedidorInsert(
                        periodo = medidor.periodo.trim(),
                        tipo = medidor.tipo.label,
                        depto = medidor.depto?.takeIf { it.isNotBlank() },
                        lecturaAnterior = anterior,
                        lecturaActual = medidor.lecturaActual,
                        fotoStoragePath = path,
                        costo = medidor.costo,
                        notas = medidor.notas.trim(),
                        publicado = medidor.publicado,
                        registradoPor = usuario.id,
                        registradoPorNombre = usuario.nombre,
                    ),
                ) { select() }.decodeSingle<MedidorDto>()
            } else {
                supabase.postgrest.from("medidores").update(
                    {
                        set("periodo", medidor.periodo.trim())
                        set("tipo", medidor.tipo.label)
                        set("depto", medidor.depto)
                        set("lectura_anterior", anterior)
                        set("lectura_actual", medidor.lecturaActual)
                        if (path != null) set("foto_storage_path", path)
                        set("notas", medidor.notas.trim())
                    },
                ) {
                    select()
                    filter { eq("id", medidor.id) }
                }.decodeSingle<MedidorDto>()
            }
            registrarEvento(
                "Medidor",
                "Registró lectura ${medidor.tipo.label} ${medidor.depto ?: "general"} · ${medidor.periodo}: " +
                    "${medidor.lecturaActual}",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun publicarMedidor(
        id: Long,
        costo: Double?,
        notas: String,
        generarCargo: Boolean,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedePublicarMedidores()) return false
        val medidor = _data.value.medidores.firstOrNull { it.id == id } ?: return false
        val costoFinal = costo?.takeIf { it > 0.0 }

        return ejecutar("publicarMedidor") {
            supabase.postgrest.from("medidores").update(
                {
                    set("costo", costoFinal)
                    set("notas", notas.trim())
                    set("publicado", true)
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<MedidorDto>()

            if (generarCargo && costoFinal != null && !medidor.depto.isNullOrBlank()) {
                crearGasto(
                    concepto = "${medidor.tipo.label} ${medidor.periodo}",
                    categoria = if (medidor.tipo == TipoMedidor.LUZ_GENERAL) "Consumo de luz" else "Consumo de agua",
                    monto = costoFinal,
                    depto = medidor.depto,
                )
            }
            registrarEvento(
                "Medidor",
                "Publicó ${medidor.tipo.label} ${medidor.depto ?: "general"} ${medidor.periodo}" +
                    (costoFinal?.let { " · S/ ${formatearMonto(it)}" } ?: ""),
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ DIRECTORIO Y SERVICIOS ============ */

    override suspend fun guardarDirectorio(item: Directorio): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        if (item.nombre.isBlank() || item.categoria.isBlank()) return false

        return ejecutar("guardarDirectorio") {
            val fotoEntrante = item.foto
            val fotoUrl = when {
                fotoEntrante == null -> null
                !fotoEntrante.storagePath.isNullOrBlank() -> fotoEntrante.storagePath
                else -> subirFotoDirectorio(fotoEntrante)
            }
            if (item.id == 0L) {
                supabase.postgrest.from("directorio").insert(
                    DirectorioInsert(
                        nombre = item.nombre.trim(),
                        categoria = item.categoria.trim(),
                        telefono = item.telefono.trim(),
                        whatsapp = item.whatsapp.trim(),
                        direccion = item.direccion.trim(),
                        notas = item.notas.trim(),
                        tipo = item.tipo.label,
                        activo = item.activo,
                        rubro = item.rubro.trim(),
                        latitud = item.latitud,
                        longitud = item.longitud,
                        fotoUrl = fotoUrl,
                    ),
                ) { select() }.decodeSingle<DirectorioDto>()
            } else {
                supabase.postgrest.from("directorio").update(
                    {
                        set("nombre", item.nombre.trim())
                        set("categoria", item.categoria.trim())
                        set("telefono", item.telefono.trim())
                        set("whatsapp", item.whatsapp.trim())
                        set("direccion", item.direccion.trim())
                        set("notas", item.notas.trim())
                        set("tipo", item.tipo.label)
                        set("activo", item.activo)
                        set("rubro", item.rubro.trim())
                        if (item.latitud != null) set("latitud", item.latitud) else setToNull("latitud")
                        if (item.longitud != null) set("longitud", item.longitud) else setToNull("longitud")
                        if (fotoUrl != null) set("foto_url", fotoUrl) else setToNull("foto_url")
                    },
                ) {
                    select()
                    filter { eq("id", item.id) }
                }.decodeSingle<DirectorioDto>()
            }
            registrarEvento("Directorio", "Guardó contacto: ${item.nombre} (${item.tipo.label})")
            recargarSilencioso()
            true
        }
    }

    override suspend fun eliminarDirectorio(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        val item = _data.value.directorio.firstOrNull { it.id == id } ?: return false

        return ejecutar("eliminarDirectorio") {
            supabase.postgrest.from("directorio").delete { filter { eq("id", id) } }
            registrarEvento("Directorio", "Eliminó contacto: ${item.nombre}")
            recargarSilencioso()
            true
        }
    }

    /* ============ REGLAMENTO Y POLÍTICAS DE CONVIVENCIA ============ */

    override suspend fun guardarArticuloReglamento(articulo: ArticuloReglamento): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarReglamento()) return false
        val seccion = articulo.seccion.trim().ifBlank { "General" }
        val titulo = articulo.titulo.trim().ifBlank { return false }
        val contenido = articulo.contenido.trim().ifBlank { return false }
        val orden = if (articulo.orden == 0) {
            (_data.value.reglamento.maxOfOrNull { it.orden } ?: 0) + 1
        } else {
            articulo.orden
        }

        return ejecutar("guardarArticuloReglamento") {
            if (articulo.id == 0L) {
                supabase.postgrest.from("reglamento_convivencia").insert(
                    ReglamentoUpsert(
                        seccion = seccion,
                        titulo = titulo,
                        contenido = contenido,
                        orden = orden,
                    ),
                ) { select() }.decodeSingle<ReglamentoDto>()
            } else {
                supabase.postgrest.from("reglamento_convivencia").update(
                    {
                        set("seccion", seccion)
                        set("titulo", titulo)
                        set("contenido", contenido)
                        set("orden", orden)
                        set("actualizado", Fechas.ahoraIso())
                    },
                ) {
                    select()
                    filter { eq("id", articulo.id) }
                }.decodeSingle<ReglamentoDto>()
            }
            registrarEvento("Reglamento", "Guardó artículo: $titulo")
            recargarSilencioso()
            true
        }
    }

    override suspend fun eliminarArticuloReglamento(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarReglamento()) return false
        val articulo = _data.value.reglamento.firstOrNull { it.id == id } ?: return false

        return ejecutar("eliminarArticuloReglamento") {
            supabase.postgrest.from("reglamento_convivencia").delete { filter { eq("id", id) } }
            registrarEvento("Reglamento", "Eliminó artículo: ${articulo.titulo}")
            recargarSilencioso()
            true
        }
    }

    /* ============ TELÉFONOS DE EMERGENCIA ============ */

    override suspend fun guardarTelefonoEmergencia(telefono: TelefonoEmergencia): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarTelefonosEmergencia()) return false
        val nombre = telefono.nombre.trim().ifBlank { return false }
        val numero = telefono.telefono.trim().ifBlank { return false }
        val orden = if (telefono.orden == 0) {
            (_data.value.telefonosEmergencia.maxOfOrNull { it.orden } ?: 0) + 1
        } else {
            telefono.orden
        }

        return ejecutar("guardarTelefonoEmergencia") {
            if (telefono.id == 0L) {
                supabase.postgrest.from("telefonos_emergencia").insert(
                    TelefonoEmergenciaUpsert(
                        nombre = nombre,
                        telefono = numero,
                        categoria = telefono.categoria.trim().ifBlank { "Emergencia" },
                        notas = telefono.notas.trim(),
                        orden = orden,
                    ),
                ) { select() }.decodeSingle<TelefonoEmergenciaDto>()
            } else {
                supabase.postgrest.from("telefonos_emergencia").update(
                    {
                        set("nombre", nombre)
                        set("telefono", numero)
                        set("categoria", telefono.categoria.trim().ifBlank { "Emergencia" })
                        set("notas", telefono.notas.trim())
                        set("orden", orden)
                    },
                ) {
                    select()
                    filter { eq("id", telefono.id) }
                }.decodeSingle<TelefonoEmergenciaDto>()
            }
            registrarEvento("Emergencias", "Guardó teléfono: $nombre")
            recargarSilencioso()
            true
        }
    }

    override suspend fun eliminarTelefonoEmergencia(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarTelefonosEmergencia()) return false
        val telefono = _data.value.telefonosEmergencia.firstOrNull { it.id == id } ?: return false

        return ejecutar("eliminarTelefonoEmergencia") {
            supabase.postgrest.from("telefonos_emergencia").delete { filter { eq("id", id) } }
            registrarEvento("Emergencias", "Eliminó teléfono: ${telefono.nombre}")
            recargarSilencioso()
            true
        }
    }

    /* ============ MONEDAS DE LAVANDERÍA ============ */

    override suspend fun registrarMonedasLavanderia(depto: String, cantidad: Int, notas: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMonedasLavanderia()) return false
        val deptoLimpio = depto.trim().ifBlank { return false }
        if (cantidad <= 0) return false
        if (_data.value.departamentos.none { it.numero == deptoLimpio }) return false

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.MONEDAS_LAVANDERIA,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                depto = deptoLimpio,
                cantidad = cantidad,
                notas = notas.trim(),
            ),
        )
        return ejecutarConCola(operacion) {
            supabase.postgrest.from("monedas_lavanderia").insert(
                MonedaLavanderiaInsert(
                    depto = deptoLimpio,
                    cantidad = cantidad,
                    notas = notas.trim(),
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<MonedaLavanderiaDto>()
            registrarEvento("Lavandería", "Registró $cantidad moneda(s) para Depto. $deptoLimpio")
            recargarSilencioso()
            true
        }
    }

    override suspend fun liquidarMonedasLavanderia(depto: String, precioPorMoneda: Double): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeLiquidarMonedasLavanderia()) return false
        if (precioPorMoneda <= 0.0) return false
        val pendientes = _data.value.monedasLavanderia.filter { it.depto == depto && !it.liquidado }
        if (pendientes.isEmpty()) return false
        val totalMonedas = pendientes.sumOf { it.cantidad }
        val monto = totalMonedas * precioPorMoneda

        return ejecutar("liquidarMonedasLavanderia") {
            // RPC SECURITY DEFINER: genera la cuota en gastos y marca el lote como liquidado.
            supabase.postgrest.rpc(
                "liquidar_monedas_lavanderia",
                buildJsonObject {
                    put("p_depto", depto)
                    put("p_precio", precioPorMoneda)
                },
            )
            registrarEvento(
                "Lavandería",
                "Liquidó $totalMonedas moneda(s) del Depto. $depto · S/ ${formatearMonto(monto)} (cuota generada)",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ LUMINARIAS DAÑADAS / OBJETOS AVERIADOS ============ */

    override suspend fun reportarDano(
        objeto: String,
        ubicacion: String,
        descripcion: String,
        foto: FotoIncidencia,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeReportarDanos()) return false
        val objetoLimpio = objeto.trim().ifBlank { return false }
        val ubicacionLimpia = ubicacion.trim().ifBlank { return false }
        if (foto.archivo.isBlank()) return false

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.DANO,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                objeto = objetoLimpio,
                ubicacion = ubicacionLimpia,
                descripcion = descripcion.trim(),
            ),
            fotos = listOf(File(foto.archivo).name),
        )
        return ejecutarConCola(operacion) {
            val path = subirFotoPara(usuario, "danos", foto) ?: return@ejecutarConCola false
            supabase.postgrest.from("reporte_danos_reparaciones").insert(
                ReporteDanoInsert(
                    objeto = objetoLimpio,
                    ubicacion = ubicacionLimpia,
                    descripcion = descripcion.trim(),
                    fotoStoragePath = path,
                    reportadoPor = usuario.id,
                    reportadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<ReporteDanoDto>()
            registrarEvento("Daños", "Reportó daño: $objeto"
                + " ($ubicacionLimpia) con foto")
            recargarSilencioso()
            true
        }
    }

    override suspend fun marcarDanoReparado(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeResolverDanos()) return false
        val reporte = _data.value.reportesDanos.firstOrNull { it.id == id } ?: return false
        if (reporte.estado == EstadoDano.REPARADO) return true

        return ejecutar("marcarDanoReparado") {
            supabase.postgrest.from("reporte_danos_reparaciones").update(
                {
                    set("estado", EstadoDano.REPARADO.label)
                    set("fecha_reparacion", Fechas.ahoraIso())
                    set("reparado_por", usuario.id)
                    set("reparado_por_nombre", usuario.nombre)
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<ReporteDanoDto>()
            registrarEvento("Daños", "Marcó como REPARADO: ${reporte.objeto} (${reporte.ubicacion})")
            recargarSilencioso()
            true
        }
    }

    /* ============ MANTENIMIENTOS TÉCNICOS DETALLADOS ============ */

    override suspend fun registrarMantenimientoDetalle(
        categoria: String,
        servicio: String,
        detalle: String,
        fecha: String,
        proximaRecarga: String,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeRegistrarMantenimientoDetalle()) return false
        if (servicio.isBlank()) return false
        val fechaDb = Fechas.fechaParaDb(fecha) ?: Fechas.hoy()
        val proximaDb = if (servicio == "EXTINTORES_RECARGA") {
            Fechas.fechaParaDb(proximaRecarga) ?: return false
        } else {
            null
        }
        if (servicio == "EXTINTORES_RECARGA" && detalle.isBlank()) return false

        val operacion = OperacionOffline(
            tipo = TipoOperacionOffline.MANTENIMIENTO_DETALLE,
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            rol = usuario.rol.label,
            creado = Fechas.ahoraIso(),
            datos = DatosOperacionOffline(
                categoria = categoria.trim(),
                servicio = servicio.trim(),
                detalle = detalle.trim(),
                fecha = fechaDb,
                proximaRecarga = proximaDb,
            ),
        )
        return ejecutarConCola(operacion) {
            supabase.postgrest.from("mantenimientos_detalle").insert(
                MantenimientoDetalleInsert(
                    categoria = categoria.trim(),
                    servicio = servicio.trim(),
                    detalle = detalle.trim(),
                    fecha = fechaDb,
                    proximaRecarga = proximaDb,
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<MantenimientoDetalleDto>()
            registrarEvento("Mantenimientos", "Registró visita técnica: $servicio ($fechaDb)")
            recargarSilencioso()
            true
        }
    }

    override suspend fun solicitarServicio(servicioId: Long, depto: String, detalle: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeSolicitarServicios()) return false
        val servicio = _data.value.directorio.firstOrNull { it.id == servicioId } ?: return false
        val deptoFinal = if (usuario.rol.veTodoElEdificio()) {
            depto.trim().ifBlank { usuario.depto ?: return false }
        } else {
            usuario.depto ?: return false
        }
        if (detalle.isBlank()) return false

        return ejecutar("solicitarServicio") {
            supabase.postgrest.from("solicitudes_servicio").insert(
                SolicitudServicioInsert(
                    servicioId = servicio.id,
                    servicioNombre = servicio.nombre,
                    depto = deptoFinal,
                    detalle = detalle.trim(),
                ),
            ) { select() }.decodeSingle<SolicitudServicioDto>()
            registrarEvento("Servicio", "Solicitó ${servicio.nombre} para Depto. $deptoFinal")
            recargarSilencioso()
            true
        }
    }

    override suspend fun cambiarEstadoSolicitud(id: Long, estado: EstadoSolicitud): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarDirectorio()) return false
        val solicitud = _data.value.solicitudesServicio.firstOrNull { it.id == id } ?: return false

        return ejecutar("cambiarEstadoSolicitud") {
            supabase.postgrest.from("solicitudes_servicio").update(
                {
                    set("estado", estado.label)
                    set("actualizado", Fechas.ahoraIso())
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<SolicitudServicioDto>()
            registrarEvento("Servicio", "Solicitud #$id (${solicitud.servicioNombre}) → ${estado.label}")
            recargarSilencioso()
            true
        }
    }

    /* ============ INVENTARIO ============ */

    override suspend fun guardarInventario(item: InventarioItem): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarInventario()) return false
        if (item.nombre.isBlank()) return false

        return ejecutar("guardarInventario") {
            val path = item.foto?.let { subirFotoPara(usuario, "inventario", it) }
            if (item.id == 0L) {
                supabase.postgrest.from("inventario").insert(
                    InventarioInsert(
                        nombre = item.nombre.trim(),
                        categoria = item.categoria.label,
                        cantidad = item.cantidad,
                        estadoFisico = item.estadoFisico.label,
                        estadoReposicion = item.estadoReposicion.label,
                        fotoStoragePath = path,
                        notas = item.notas.trim(),
                    ),
                ) { select() }.decodeSingle<InventarioDto>()
            } else {
                supabase.postgrest.from("inventario").update(
                    {
                        set("nombre", item.nombre.trim())
                        set("categoria", item.categoria.label)
                        set("cantidad", item.cantidad)
                        set("estado_fisico", item.estadoFisico.label)
                        set("estado_reposicion", item.estadoReposicion.label)
                        if (path != null) set("foto_storage_path", path)
                        set("notas", item.notas.trim())
                    },
                ) {
                    select()
                    filter { eq("id", item.id) }
                }.decodeSingle<InventarioDto>()
            }
            registrarEvento("Inventario", "Guardó ítem: ${item.nombre} (${item.categoria.label})")
            recargarSilencioso()
            true
        }
    }

    override suspend fun eliminarInventario(id: Long): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeGestionarInventario()) return false
        val item = _data.value.inventario.firstOrNull { it.id == id } ?: return false

        return ejecutar("eliminarInventario") {
            supabase.postgrest.from("inventario").delete { filter { eq("id", id) } }
            registrarEvento("Inventario", "Eliminó ítem: ${item.nombre}")
            recargarSilencioso()
            true
        }
    }

    override suspend fun crearSolicitudReposicion(item: InventarioItem, cantidadSolicitada: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeSolicitarReposicion()) return false
        if (cantidadSolicitada <= 0) return false
        val actual = _data.value.inventario.firstOrNull { it.id == item.id } ?: return false
        if (actual.estadoReposicion != EstadoReposicion.POR_PEDIR) return false
        if (_data.value.solicitudesReposicionVisibles(usuario).pendienteDe(actual) != null) return false

        return ejecutar("crearSolicitudReposicion") {
            val fotoPath = actual.foto?.storagePath
                ?: actual.foto?.let { subirFotoPara(usuario, "solicitudes", it) }
            supabase.postgrest.from("solicitudes_reposicion").insert(
                SolicitudReposicionInsert(
                    itemId = actual.id,
                    nombreProducto = actual.nombre,
                    categoria = actual.categoria.label,
                    fotoUrl = fotoPath,
                    cantidadSolicitada = cantidadSolicitada,
                    solicitadoPor = usuario.id,
                    solicitadoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<SolicitudReposicionDto>()
            registrarEvento(
                "Inventario",
                "Solicitó reposición: ${actual.nombre} × $cantidadSolicitada",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun actualizarEstadoSolicitudReposicion(
        id: Long,
        estado: EstadoSolicitudReposicion,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeAtenderSolicitudReposicion()) return false
        val solicitud = _data.value.solicitudesReposicion.firstOrNull { it.id == id } ?: return false
        if (!solicitud.puedeCambiarA(estado)) return false

        return ejecutar("actualizarEstadoSolicitudReposicion") {
            supabase.postgrest.from("solicitudes_reposicion").update(
                {
                    set("estado", estado.label)
                    set("actualizado", Fechas.ahoraIso())
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<SolicitudReposicionDto>()
            registrarEvento(
                "Inventario",
                "Solicitud de reposición #$id (${solicitud.nombreProducto}) → ${estado.label}",
            )
            recargarSilencioso()
            true
        }
    }

    /* ============ COMPRAS Y REEMBOLSOS ============ */

    override suspend fun registrarCompra(
        compra: Compra,
        vinculoInventario: VinculoInventarioCompra,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val esAdmin = usuario.rol.puedeGestionarCompras()
        val esReembolso = usuario.rol.puedeRegistrarReembolso()
        if (!esAdmin && !esReembolso) return false
        if (compra.concepto.isBlank() || compra.monto <= 0.0) return false
        if (esReembolso && !esAdmin && compra.tipo != TipoCompra.REEMBOLSO_CONSERJE) return false

        val aplicaInventario = esReembolso && !esAdmin &&
            compra.tipo == TipoCompra.REEMBOLSO_CONSERJE &&
            vinculoInventario != VinculoInventarioCompra.Ninguno
        if (vinculoInventario != VinculoInventarioCompra.Ninguno && !aplicaInventario) return false
        if (aplicaInventario && !vinculoInventarioValido(vinculoInventario, _data.value.inventario)) {
            return false
        }

        return ejecutar("registrarCompra") {
            val producto = compra.fotoProducto?.let { subirFotoPara(usuario, "compras/producto", it) }
            val boleta = compra.fotoBoleta?.let { subirFotoPara(usuario, "compras/boleta", it) }
            supabase.postgrest.from("compras").insert(
                CompraInsert(
                    tipo = compra.tipo.label,
                    concepto = compra.concepto.trim(),
                    monto = compra.monto,
                    fotoProductoPath = producto,
                    fotoBoletaPath = boleta,
                    estado = if (compra.tipo == TipoCompra.COMPRA_ADMIN) EstadoCompra.PAGADO.label else EstadoCompra.POR_PAGAR.label,
                    registradoPor = usuario.id,
                    registradoPorNombre = usuario.nombre,
                ),
            ) { select() }.decodeSingle<CompraDto>()
            registrarEvento(
                "Compra",
                "Registró ${compra.tipo.label}: ${compra.concepto.trim()} · S/ ${formatearMonto(compra.monto)}",
            )
            when (val vinculo = vinculoInventario) {
                is VinculoInventarioCompra.SumarExistente -> {
                    val actual = _data.value.inventario.firstOrNull { it.id == vinculo.itemId }
                    if (actual != null) {
                        supabase.postgrest.from("inventario").update(
                            {
                                set("cantidad", actual.cantidad + vinculo.cantidad)
                                set("estado_reposicion", EstadoReposicion.DISPONIBLE.label)
                            },
                        ) {
                            select()
                            filter { eq("id", actual.id) }
                        }.decodeSingleOrNull<InventarioDto>()
                        registrarEvento(
                            "Inventario",
                            "Ingreso por reembolso: ${actual.nombre} +${vinculo.cantidad}",
                        )
                    }
                }
                is VinculoInventarioCompra.CrearNuevo -> {
                    val nombreNuevo = compra.concepto.trim()
                    supabase.postgrest.from("inventario").insert(
                        InventarioInsert(
                            nombre = nombreNuevo,
                            categoria = vinculo.categoria.label,
                            cantidad = vinculo.cantidad,
                            estadoFisico = EstadoFisico.BUENO.label,
                            estadoReposicion = EstadoReposicion.DISPONIBLE.label,
                            fotoStoragePath = producto,
                            notas = "Ingresado desde compra de reembolso.",
                        ),
                    ) { select() }.decodeSingleOrNull<InventarioDto>()
                    registrarEvento(
                        "Inventario",
                        "Ingreso por reembolso: $nombreNuevo +${vinculo.cantidad}",
                    )
                }
                VinculoInventarioCompra.Ninguno -> Unit
            }
            recargarSilencioso()
            true
        }
    }

    override suspend fun actualizarPagoCompra(
        id: Long,
        voucher: String,
        numeroOperacion: String,
        pagado: Boolean,
    ): Boolean {
        val usuario = _sesion.value ?: return false
        val compra = _data.value.compras.firstOrNull { it.id == id } ?: return false
        val permitido = usuario.rol.puedeGestionarCompras() ||
            (usuario.rol == Rol.CONSERJE && compra.tipo == TipoCompra.REEMBOLSO_CONSERJE)
        if (!permitido) return false

        return ejecutar("actualizarPagoCompra") {
            supabase.postgrest.from("compras").update(
                {
                    set("voucher", voucher.trim())
                    set("numero_operacion", numeroOperacion.trim())
                    if (pagado) {
                        set("estado", EstadoCompra.PAGADO.label)
                        set("pagado_por_nombre", usuario.nombre)
                        set("fecha_pago", Fechas.ahoraIso())
                    }
                },
            ) {
                select()
                filter { eq("id", id) }
            }.decodeSingle<CompraDto>()
            registrarEvento(
                "Compra",
                "Actualizó ${compra.tipo.label} #$id" + if (pagado) " → Pagado" else " (datos de pago)",
            )
            recargarSilencioso()
            true
        }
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

    override suspend fun agregarItemChecklist(registroId: Long, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val limpio = texto.trim().ifBlank { return false }

        return ejecutar("agregarItemChecklist") {
            supabase.postgrest.from("checklist_items").insert(
                ChecklistItemInsert(
                    registroId = registroId,
                    texto = limpio,
                    orden = registro.items.size + 1,
                ),
            ) { select() }.decodeSingle<ChecklistItemDto>()
            registrarEvento("Checklist", "Agregó tarea al turno ${registro.turno.label}: $limpio")
            recargarSilencioso()
            true
        }
    }

    override suspend fun editarItemChecklist(registroId: Long, indice: Int, texto: String): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val item = registro.items.getOrNull(indice) ?: return false
        if (item.id == 0L) return false
        val limpio = texto.trim().ifBlank { return false }

        return ejecutar("editarItemChecklist") {
            supabase.postgrest.from("checklist_items").update(
                { set("texto", limpio) },
            ) {
                select()
                filter { eq("id", item.id) }
            }.decodeSingle<ChecklistItemDto>()
            registrarEvento(
                "Checklist",
                "Editó tarea del turno ${registro.turno.label}: \"${item.texto}\" → \"$limpio\"",
            )
            recargarSilencioso()
            true
        }
    }

    override suspend fun eliminarItemChecklist(registroId: Long, indice: Int): Boolean {
        val usuario = _sesion.value ?: return false
        if (!usuario.rol.puedeVerChecklist()) return false
        val registro = _data.value.checklistRegistros.firstOrNull { it.id == registroId } ?: return false
        val item = registro.items.getOrNull(indice) ?: return false
        if (item.id == 0L) return false

        return ejecutar("eliminarItemChecklist") {
            supabase.postgrest.from("checklist_items").delete { filter { eq("id", item.id) } }
            registrarEvento("Checklist", "Quitó tarea del turno ${registro.turno.label}: ${item.texto}")
            recargarSilencioso()
            true
        }
    }

    /* ============ COLA OFFLINE ============ */

    override suspend fun sincronizarOffline(): Int {
        if (!_sincronizandoOffline.compareAndSet(false, true)) return 0
        var sincronizadas = 0
        try {
            val usuario = _sesion.value ?: return 0
            val pendientes = colaOffline.pendientesDe(usuario.id)
            for (operacion in pendientes) {
                if (_sesion.value?.id != usuario.id) break
                try {
                    ejecutarOperacionOffline(usuario, operacion)
                    colaOffline.eliminar(operacion.id)
                    operacion.fotos.forEach { PhotoManager.eliminarFoto(appContext, it) }
                    sincronizadas++
                    actualizarPendientes()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (esErrorDeRed(e)) {
                        Log.w(TAG, "Sin red al sincronizar ${operacion.tipo}; se conserva en la cola", e)
                        break
                    }
                    Log.w(TAG, "Operación offline ${operacion.tipo} rechazada; se descarta", e)
                    colaOffline.eliminar(operacion.id)
                    operacion.fotos.forEach { PhotoManager.eliminarFoto(appContext, it) }
                    actualizarPendientes()
                }
            }
            // También recarga si la app se abrió sin internet y aún no tenía datos en memoria.
            if (sincronizadas > 0 || !datosCargados) {
                recargarSilencioso()
            }
            if (sincronizadas > 0) {
                _avisosOffline.tryEmit(
                    if (sincronizadas == 1) {
                        "Se sincronizó 1 registro pendiente."
                    } else {
                        "Se sincronizaron $sincronizadas registros pendientes."
                    },
                )
            }
            return sincronizadas
        } finally {
            _sincronizandoOffline.value = false
            actualizarPendientes()
        }
    }

    private fun actualizarPendientes() {
        val usuarioId = _sesion.value?.id
        _pendientesOffline.value = if (usuarioId == null) {
            colaOffline.listar().size
        } else {
            colaOffline.pendientesDe(usuarioId).size
        }
    }

    /**
     * Ejecuta una operación crítica; si falla por red y el usuario es CONSERJE, la guarda
     * en la cola offline y devuelve true para que la UI continúe su flujo normal de éxito.
     */
    private suspend fun ejecutarConCola(
        operacion: OperacionOffline,
        bloque: suspend () -> Boolean,
    ): Boolean = try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val usuario = _sesion.value
        if (esErrorDeRed(e) && usuario != null && usuario.rol == Rol.CONSERJE) {
            Log.w(TAG, "Sin red en ${operacion.tipo}: se guarda en la cola offline", e)
            encolarOffline(
                operacion.copy(
                    usuarioId = usuario.id,
                    usuarioNombre = usuario.nombre,
                    rol = usuario.rol.label,
                ),
            )
            true
        } else {
            Log.w(TAG, "${operacion.tipo} falló", e)
            false
        }
    }

    private fun encolarOffline(operacion: OperacionOffline) {
        colaOffline.agregar(operacion)
        actualizarPendientes()
        _avisosOffline.tryEmit(MENSAJE_GUARDADO_OFFLINE)
    }

    private suspend fun ejecutarOperacionOffline(usuario: Usuario, operacion: OperacionOffline) {
        val d = operacion.datos
        when (operacion.tipo) {
            TipoOperacionOffline.MEDIDOR -> {
                val path = operacion.fotos.firstOrNull()?.let { subirFotoOffline(usuario, "medidores", it) }
                val lectura = d.lecturaActual ?: error("Medidor sin lectura")
                if (d.medidorId == 0L) {
                    supabase.postgrest.from("medidores").insert(
                        MedidorInsert(
                            periodo = d.periodo,
                            tipo = d.tipoMedidor,
                            depto = d.depto?.takeIf { it.isNotBlank() },
                            lecturaAnterior = d.lecturaAnterior,
                            lecturaActual = lectura,
                            fotoStoragePath = path,
                            costo = d.costo,
                            notas = d.notas,
                            publicado = d.publicado,
                            registradoPor = usuario.id,
                            registradoPorNombre = operacion.usuarioNombre,
                        ),
                    ) { select() }.decodeSingle<MedidorDto>()
                } else {
                    supabase.postgrest.from("medidores").update(
                        {
                            set("periodo", d.periodo)
                            set("tipo", d.tipoMedidor)
                            set("depto", d.depto)
                            set("lectura_anterior", d.lecturaAnterior)
                            set("lectura_actual", lectura)
                            if (path != null) set("foto_storage_path", path)
                            set("notas", d.notas)
                        },
                    ) {
                        select()
                        filter { eq("id", d.medidorId) }
                    }.decodeSingle<MedidorDto>()
                }
                registrarEvento(
                    "Medidor",
                    "Registró lectura ${d.tipoMedidor} ${d.depto ?: "general"} · ${d.periodo}: $lectura",
                )
            }

            TipoOperacionOffline.DANO -> {
                val archivo = operacion.fotos.firstOrNull() ?: error("Daño sin foto local")
                val path = subirFotoOffline(usuario, "danos", archivo)
                    ?: error("No se pudo subir la foto del daño")
                supabase.postgrest.from("reporte_danos_reparaciones").insert(
                    ReporteDanoInsert(
                        objeto = d.objeto,
                        ubicacion = d.ubicacion,
                        descripcion = d.descripcion,
                        fotoStoragePath = path,
                        reportadoPor = usuario.id,
                        reportadoPorNombre = operacion.usuarioNombre,
                    ),
                ) { select() }.decodeSingle<ReporteDanoDto>()
                registrarEvento("Daños", "Reportó daño: ${d.objeto} (${d.ubicacion}) con foto")
            }

            TipoOperacionOffline.MONEDAS_LAVANDERIA -> {
                val depto = d.depto.orEmpty()
                supabase.postgrest.from("monedas_lavanderia").insert(
                    MonedaLavanderiaInsert(
                        depto = depto,
                        cantidad = d.cantidad,
                        notas = d.notas,
                        registradoPor = usuario.id,
                        registradoPorNombre = operacion.usuarioNombre,
                    ),
                ) { select() }.decodeSingle<MonedaLavanderiaDto>()
                registrarEvento("Lavandería", "Registró ${d.cantidad} moneda(s) para Depto. $depto")
            }

            TipoOperacionOffline.MANTENIMIENTO_DETALLE -> {
                supabase.postgrest.from("mantenimientos_detalle").insert(
                    MantenimientoDetalleInsert(
                        categoria = d.categoria,
                        servicio = d.servicio,
                        detalle = d.detalle,
                        fecha = d.fecha,
                        proximaRecarga = d.proximaRecarga,
                        registradoPor = usuario.id,
                        registradoPorNombre = operacion.usuarioNombre,
                    ),
                ) { select() }.decodeSingle<MantenimientoDetalleDto>()
                registrarEvento(
                    "Mantenimientos",
                    "Registró visita técnica: ${d.servicio} (${d.fecha})",
                )
            }

            TipoOperacionOffline.PAQUETE -> {
                val depto = d.depto.orEmpty()
                val path = operacion.fotos.firstOrNull()?.let { subirFotoOffline(usuario, "paquetes", it) }
                supabase.postgrest.from("paquetes").insert(
                    PaqueteInsert(
                        depto = depto,
                        remitente = d.remitente,
                        descripcion = d.descripcion,
                        tipo = d.tipoPaquete,
                        destinatario = d.destinatario,
                        registradoPor = usuario.id,
                        registradoPorNombre = operacion.usuarioNombre,
                        fotoStoragePath = path,
                        condicion = d.condicion,
                    ),
                ) { select() }.decodeSingle<PaqueteDto>()
                registrarEvento(
                    "Paquete",
                    "Registró ${d.tipoPaquete.lowercase()} (${d.condicion}) para Depto. $depto " +
                        "(${d.remitente}) · destinatario: ${d.destinatario}",
                )
            }

            TipoOperacionOffline.VISITA -> {
                val depto = d.depto.orEmpty()
                val pathDocumento = operacion.fotos.firstOrNull()?.let {
                    subirFotoOffline(usuario, "verificacion", it)
                }
                supabase.postgrest.from("visitas").insert(
                    VisitaInsert(
                        visitante = d.visitante,
                        depto = depto,
                        motivo = d.motivo,
                        tipo = d.tipoAcceso,
                        estado = EstadoAcceso.EN_EDIFICIO.label,
                        horaIngreso = d.horaIngreso.ifBlank { Fechas.horaActualDb() },
                        registradoPor = usuario.id,
                        registradoPorNombre = operacion.usuarioNombre,
                        autorizadoPor = d.autorizadoPor,
                        registradoPorRol = operacion.rol,
                        fotoDocumento = pathDocumento,
                    ),
                ) { select() }.decodeSingle<VisitaDto>()
                registrarEvento(
                    "Acceso",
                    "Ingreso de ${d.visitante} (${d.tipoAcceso}) al Depto. $depto" +
                        if (d.autorizadoPor.isNotBlank()) " · autoriza ${d.autorizadoPor}" else "",
                )
            }
        }
    }

    private suspend fun subirFotoOffline(usuario: Usuario, carpeta: String, archivo: String): String? {
        val nombre = File(archivo).name
        if (nombre.isBlank()) return null
        val local = PhotoManager.archivoDeFoto(appContext, nombre)
        if (!local.exists()) return null
        val path = "${usuario.id}/$carpeta/${System.currentTimeMillis()}_$nombre"
        supabase.storage.from(BUCKET_FOTOS).upload(path, local.readBytes())
        return path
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
        fotoUrl = fotoUrl,
        telefono = telefono,
    )

    private fun DepartamentoDto.aDepartamento(integrantes: List<Integrante> = emptyList()): Departamento =
        Departamento(
            numero = numero,
            propietario = propietario,
            ocupado = ocupado,
            correo = correo,
            telefono = telefono,
            whatsapp = whatsapp,
            estacionamientos = estacionamientos,
            numerosEstacionamiento = numerosEstacionamiento,
            mascotas = mascotas,
            contactoEmergencia = contactoEmergencia,
            infoAdicional = infoAdicional,
            recomendacionesConserjeria = recomendacionesConserjeria,
            integrantes = integrantes,
        )

    private fun InquilinoDto.aInquilino(): Inquilino = Inquilino(
        id = id,
        depto = depto,
        nombre = nombre,
        email = email,
        telefono = telefono,
        whatsapp = whatsapp,
        fechaInicio = fechaInicio.take(10),
        fechaFin = fechaFin.take(10),
        recomendaciones = recomendaciones,
        activo = activo,
        usuarioId = usuarioId,
    )

    private fun mensajeErrorLogin(error: Exception): String {
        val mensaje = error.message.orEmpty()
        return when {
            mensaje.contains("Invalid login credentials", ignoreCase = true) ->
                "Correo o contraseña incorrectos."
            mensaje.contains("Email not confirmed", ignoreCase = true) ->
                "El correo aún no está confirmado. Revisa tu bandeja y luego inicia sesión."
            mensaje.contains("already registered", ignoreCase = true) ||
                mensaje.contains("already been registered", ignoreCase = true) ->
                "Ya existe una cuenta con ese correo. Inicia sesión."
            mensaje.contains("Unable to resolve host", ignoreCase = true) ||
                mensaje.contains("Failed to connect", ignoreCase = true) ||
                mensaje.contains("timeout", ignoreCase = true) ->
                "No se pudo conectar con Supabase. Revisa tu conexión."
            mensaje.contains("schema", ignoreCase = true) ||
                mensaje.contains("permission denied", ignoreCase = true) ||
                mensaje.contains("relation", ignoreCase = true) ->
                "No se pudo leer el esquema condominio. Revisa la migración y que el esquema esté expuesto en Supabase."
            else -> "No se pudo completar la operación. Inténtalo de nuevo."
        }
    }

    companion object {
        private const val TAG = "SupabaseBackend"
        private const val BUCKET_FOTOS = "incidencias"
        private const val PREFS_SESION_CACHE = "condominio_sesion_cache"
        private const val CACHE_ID = "id"
        private const val CACHE_NOMBRE = "nombre"
        private const val CACHE_EMAIL = "email"
        private const val CACHE_ROL = "rol"
        private const val CACHE_DEPTO = "depto"
        private const val CACHE_FOTO_URL = "foto_url"
        private const val CACHE_TELEFONO = "telefono"
    }
}
