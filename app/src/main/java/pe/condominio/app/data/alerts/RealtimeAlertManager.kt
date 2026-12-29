package pe.condominio.app.data.alerts

import android.content.Context
import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.data.remote.CompraDto
import pe.condominio.app.data.remote.PaqueteDto
import pe.condominio.app.data.remote.ReporteDanoDto
import pe.condominio.app.data.remote.ReservaDto
import pe.condominio.app.data.remote.SolicitudReposicionDto
import pe.condominio.app.data.remote.SolicitudServicioDto
import pe.condominio.app.data.remote.SupabaseClientProvider
import pe.condominio.app.data.remote.VisitaDto
import pe.condominio.app.util.AlarmasLocales
import pe.condominio.app.util.Fechas
import java.time.Instant

/**
 * Alertas en tiempo real con notificaciones locales.
 *
 * - Se suscribe a los cambios (Postgres Changes) de las tablas relevantes para el rol
 *   mientras la sesión esté activa.
 * - Cada evento dispara una verificación por PostgREST (consultas `gte` desde el último
 *   timestamp revisado) para notificar de forma unificada y deduplicada.
 * - El último timestamp y las claves ya notificadas se guardan en SharedPreferences.
 */
class RealtimeAlertManager(
    context: Context,
    private val supabase: SupabaseClient = SupabaseClientProvider.obtener(),
) {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var usuarioActual: Usuario? = null

    @Volatile
    private var canal: RealtimeChannel? = null

    private var trabajoSuscripcion: Job? = null
    private var trabajoVerificacion: Job? = null
    private var trabajosFlujos: List<Job> = emptyList()

    /** Activa las alertas para el usuario de la sesión (idempotente si ya está activo). */
    fun iniciar(usuario: Usuario) {
        val actual = usuarioActual
        if (actual?.id == usuario.id && actual.rol == usuario.rol &&
            trabajoSuscripcion?.isActive == true
        ) {
            scope.launch { verificarAhora() }
            return
        }
        detener()
        usuarioActual = usuario
        trabajoSuscripcion = scope.launch {
            verificarAhora()
            suscribir(usuario)
            // Respaldo por si el websocket se cae o falta ejecutar la migración de realtime.
            while (isActive) {
                delay(INTERVALO_RESPALDO_MS)
                verificarAhora()
            }
        }
    }

    /** Detiene la suscripción y cualquier verificación pendiente. */
    fun detener() {
        usuarioActual = null
        trabajoSuscripcion?.cancel()
        trabajoSuscripcion = null
        trabajoVerificacion?.cancel()
        trabajoVerificacion = null
        trabajosFlujos.forEach { it.cancel() }
        trabajosFlujos = emptyList()
        val actual = canal
        canal = null
        if (actual != null) {
            scope.launch {
                runCatching { supabase.realtime.removeChannel(actual) }
                    .onFailure { Log.w(TAG, "No se pudo quitar el canal realtime", it) }
            }
        }
    }

    /** Libera por completo el manager (al destruirse el ViewModel). */
    fun liberar() {
        detener()
        scope.cancel()
    }

    /** Fuerza una verificación inmediata (al abrir/reanudar la app o volver la red). */
    suspend fun verificarAhora() {
        val usuario = usuarioActual ?: return
        mutex.withLock {
            try {
                verificarPara(usuario)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudieron verificar las alertas", e)
            }
        }
    }

    private suspend fun suscribir(usuario: Usuario) {
        val tablas = tablasPorRol(usuario.rol)
        if (tablas.isEmpty()) return
        val canalNuevo = supabase.realtime.channel("alertas_${usuario.id}_${System.currentTimeMillis()}")
        canal = canalNuevo

        // Se registran los cambios antes de suscribir el canal (requisito de realtime-kt).
        val flujos = tablas.map { tabla ->
            canalNuevo.postgresChangeFlow<PostgresAction>(schema = "condominio") {
                this.table = tabla
            }
        }
        trabajosFlujos = flujos.map { flujo ->
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    flujo.collect { programarVerificacion() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Suscripción realtime interrumpida", e)
                }
            }
        }
        try {
            canalNuevo.subscribe()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo suscribir al canal realtime (se mantiene la verificación periódica)", e)
        }
    }

    private fun programarVerificacion() {
        trabajoVerificacion?.cancel()
        trabajoVerificacion = scope.launch {
            delay(REBOTE_MS)
            verificarAhora()
        }
    }

    private suspend fun verificarPara(usuario: Usuario) {
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val claveTs = "ultimo_ts_${usuario.id}"
        val claveClaves = "claves_${usuario.id}"
        val claveInit = "inicializado_${usuario.id}"

        val inicializado = prefs.getBoolean(claveInit, false)
        val ahora = Instant.now()
        val ultimo = prefs.getString(claveTs, null)?.let { Fechas.parseIso(it) } ?: ahora
        val desde = if (inicializado) {
            ultimo.minusSeconds(OVERLAP_SEGUNDOS).toString()
        } else {
            ahora.minusSeconds(LOOKBACK_INICIAL_SEGUNDOS).toString()
        }

        val notificadas = leerClaves(prefs.getString(claveClaves, null)).toMutableList()
        val setNotificadas = notificadas.toMutableSet()
        var falloConsulta = false

        suspend fun <T> cargarSeguro(bloque: suspend () -> List<T>): List<T> = try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            falloConsulta = true
            Log.w(TAG, "No se pudo consultar alertas; se reintentará en la próxima verificación", e)
            emptyList()
        }

        suspend fun procesar(alertas: List<AlertaRealtime>) {
            for (alerta in alertas) {
                if (!setNotificadas.add(alerta.clave)) continue
                notificadas.add(alerta.clave)
                notificar(alerta)
            }
        }

        when (usuario.rol) {
            Rol.PROPIETARIO, Rol.INQUILINO -> {
                val paquetes = cargarSeguro {
                    supabase.postgrest.from("paquetes").select {
                        filter { gte("fecha", desde) }
                        order("fecha", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<PaqueteDto>()
                }
                procesar(paquetes.mapNotNull { ReglasAlertasRealtime.paqueteResidente(it, usuario.rol) })

                // Las reservas no tienen columna de actualización: se revisan por ID/estado.
                val reservas = cargarSeguro {
                    supabase.postgrest.from("reservas").select {
                        order("id", Order.DESCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<ReservaDto>()
                }
                val alertasReservas = reservas
                    .sortedBy { it.id }
                    .mapNotNull { ReglasAlertasRealtime.reservaResidente(it, usuario.rol) }
                if (!inicializado) {
                    // Primera verificación: lo ya aprobado/cancelado no debe sonar como nuevo.
                    for (alerta in alertasReservas) {
                        if (setNotificadas.add(alerta.clave)) notificadas.add(alerta.clave)
                    }
                } else {
                    procesar(alertasReservas)
                }
            }

            Rol.CONSERJE -> {
                val visitas = cargarSeguro {
                    supabase.postgrest.from("visitas").select {
                        filter { gte("fecha", desde) }
                        order("fecha", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<VisitaDto>()
                }
                procesar(visitas.mapNotNull { ReglasAlertasRealtime.visitaConserje(it) })

                val solicitudes = cargarSeguro {
                    supabase.postgrest.from("solicitudes_servicio").select {
                        filter { gte("fecha", desde) }
                        order("fecha", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<SolicitudServicioDto>()
                }
                procesar(solicitudes.mapNotNull { ReglasAlertasRealtime.solicitudServicioConserje(it) })

                val reposicion = cargarSeguro {
                    supabase.postgrest.from("solicitudes_reposicion").select {
                        filter { gte("actualizado", desde) }
                        order("actualizado", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<SolicitudReposicionDto>()
                }
                procesar(reposicion.mapNotNull { ReglasAlertasRealtime.solicitudReposicionConserje(it) })
            }

            Rol.ADMIN -> {
                val danos = cargarSeguro {
                    supabase.postgrest.from("reporte_danos_reparaciones").select {
                        filter { gte("creado", desde) }
                        order("creado", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<ReporteDanoDto>()
                }
                procesar(danos.mapNotNull { ReglasAlertasRealtime.danoAdmin(it) })

                val compras = cargarSeguro {
                    supabase.postgrest.from("compras").select {
                        filter { gte("fecha", desde) }
                        order("fecha", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<CompraDto>()
                }
                procesar(compras.mapNotNull { ReglasAlertasRealtime.compraAdmin(it) })

                val reposicion = cargarSeguro {
                    supabase.postgrest.from("solicitudes_reposicion").select {
                        filter { gte("fecha", desde) }
                        order("fecha", Order.ASCENDING)
                        limit(REGISTROS_MAX)
                    }.decodeList<SolicitudReposicionDto>()
                }
                procesar(reposicion.mapNotNull { ReglasAlertasRealtime.solicitudReposicionAdmin(it) })
            }
        }

        // Mantiene solo las últimas claves para que el archivo no crezca sin límite.
        // El timestamp solo avanza si todas las consultas tuvieron éxito: así, tras una caída
        // de red, la próxima verificación recupera lo ocurrido mientras tanto.
        val recorte = notificadas.takeLast(MAX_CLAVES)
        val editor = prefs.edit().putString(claveClaves, json.encodeToString(recorte))
        if (!falloConsulta) {
            editor.putString(claveTs, ahora.toString())
                .putBoolean(claveInit, true)
        }
        editor.apply()
    }

    private fun notificar(alerta: AlertaRealtime) {
        val id = ID_BASE + (alerta.clave.hashCode().toLong() and 0x3FFFFFFFL)
        AlarmasLocales.notificarAhora(appContext, id, alerta.titulo, alerta.texto)
    }

    private fun leerClaves(texto: String?): List<String> {
        if (texto.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<String>>(texto)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun tablasPorRol(rol: Rol): List<String> = when (rol) {
        Rol.PROPIETARIO, Rol.INQUILINO -> listOf("paquetes", "reservas")
        Rol.CONSERJE -> listOf("visitas", "solicitudes_servicio", "solicitudes_reposicion")
        Rol.ADMIN -> listOf("reporte_danos_reparaciones", "compras", "solicitudes_reposicion")
    }

    companion object {
        private const val TAG = "RealtimeAlertas"
        const val PREFS = "condominio_alertas_realtime"
        private const val OVERLAP_SEGUNDOS = 120L
        private const val LOOKBACK_INICIAL_SEGUNDOS = 300L
        private const val INTERVALO_RESPALDO_MS = 60_000L
        private const val REGISTROS_MAX = 100L
        private const val MAX_CLAVES = 200
        private const val REBOTE_MS = 350L
        private const val ID_BASE = 1_000_000_000L
    }
}
