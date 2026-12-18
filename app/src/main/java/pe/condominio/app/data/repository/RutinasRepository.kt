package pe.condominio.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pe.condominio.app.data.model.AlarmaRapida
import pe.condominio.app.data.model.ConserjePrivadoData
import pe.condominio.app.data.model.MantenimientoProgramado
import pe.condominio.app.data.model.RutinaRegistro
import pe.condominio.app.data.model.RutinaTarea
import pe.condominio.app.data.model.TipoMantenimiento
import pe.condominio.app.data.model.TrabajoAdicional
import pe.condominio.app.util.Fechas
import java.io.File
import java.time.LocalDate

/**
 * Módulo estrictamente local del conserje (rutinas/tiempos).
 * Se guarda en filesDir/conserje_privado.json y NUNCA se sincroniza con Supabase.
 */
class RutinasRepository(context: Context) {
    private val appContext = context.applicationContext
    private val archivo = File(appContext.filesDir, "conserje_privado.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _data = MutableStateFlow(cargar())
    val data: StateFlow<ConserjePrivadoData> = _data.asStateFlow()

    private var ultimoId: Long = maxOf(System.currentTimeMillis(), maxId(_data.value))

    fun agregarTarea(nombre: String): Boolean {
        val limpio = nombre.trim().ifBlank { return false }
        if (_data.value.tareas.any { it.nombre.equals(limpio, ignoreCase = true) }) return false
        val tarea = RutinaTarea(
            id = nextId(),
            nombre = limpio,
            creado = Fechas.ahora(),
        )
        actualizar { it.copy(tareas = it.tareas + tarea) }
        persistir()
        return true
    }

    fun eliminarTarea(id: Long) {
        val datos = _data.value
        val tarea = datos.tareas.firstOrNull { it.id == id } ?: return
        val registro = if (tarea.enCurso) {
            val (_, cerrada) = cerrarSesion(tarea, System.currentTimeMillis())
            cerrada
        } else {
            null
        }
        actualizar { actual ->
            actual.copy(
                tareas = actual.tareas.filterNot { it.id == id },
                historial = listOfNotNull(registro) + actual.historial,
            )
        }
        persistir()
    }

    /** Inicia una tarea; si otra estaba en curso, la pausa y registra su sesión. */
    fun iniciarTarea(id: Long) {
        val datos = _data.value
        val objetivo = datos.tareas.firstOrNull { it.id == id } ?: return
        if (objetivo.enCurso) return

        val ahora = System.currentTimeMillis()
        val nuevasTareas = mutableListOf<RutinaTarea>()
        val nuevosRegistros = mutableListOf<RutinaRegistro>()

        datos.tareas.forEach { tarea ->
            when {
                tarea.enCurso -> {
                    val (actualizada, registro) = cerrarSesion(tarea, ahora)
                    nuevasTareas += actualizada
                    registro?.let { nuevosRegistros += it }
                }
                tarea.id == id -> {
                    nuevasTareas += tarea.copy(enCurso = true, inicioMs = ahora)
                }
                else -> nuevasTareas += tarea
            }
        }
        actualizar {
            it.copy(
                tareas = nuevasTareas,
                historial = nuevosRegistros + it.historial,
            )
        }
        persistir()
    }

    /** Pausa/detiene una tarea en curso y registra la sesión en el historial. */
    fun pausarTarea(id: Long) {
        val tarea = _data.value.tareas.firstOrNull { it.id == id } ?: return
        if (!tarea.enCurso) return
        val (actualizada, registro) = cerrarSesion(tarea, System.currentTimeMillis())
        actualizar { datos ->
            datos.copy(
                tareas = datos.tareas.map { if (it.id == id) actualizada else it },
                historial = listOfNotNull(registro) + datos.historial,
            )
        }
        persistir()
    }

    fun limpiarHistorial() {
        actualizar { it.copy(historial = emptyList()) }
        persistir()
    }

    /* ============ MIS TRABAJOS ADICIONALES (privado, soles) ============ */

    fun agregarTrabajo(
        descripcion: String,
        deptoCliente: String,
        fecha: String,
        notas: String,
        monto: Double,
    ): Boolean {
        val limpio = descripcion.trim().ifBlank { return false }
        if (monto < 0.0) return false
        val trabajo = TrabajoAdicional(
            id = nextId(),
            descripcion = limpio,
            deptoCliente = deptoCliente.trim(),
            fecha = fecha.trim().ifBlank { Fechas.hoy() },
            notas = notas.trim(),
            monto = monto,
            creado = Fechas.ahora(),
        )
        actualizar { it.copy(trabajos = it.trabajos + trabajo) }
        persistir()
        return true
    }

    fun eliminarTrabajo(id: Long) {
        actualizar { datos -> datos.copy(trabajos = datos.trabajos.filterNot { it.id == id }) }
        persistir()
    }

    /* ============ MANTENIMIENTOS PREVENTIVOS (privado) ============ */

    fun agregarMantenimiento(
        equipo: String,
        tipo: TipoMantenimiento,
        frecuenciaDias: Int,
        ultimoServicio: String,
        proximoServicio: String,
        notas: String,
    ): Boolean {
        val nombre = equipo.trim().ifBlank { return false }
        if (frecuenciaDias <= 0) return false
        val inicio = ultimoServicio.trim().ifBlank { Fechas.hoy() }
        val proximo = proximoServicio.trim().ifBlank {
            runCatching { LocalDate.parse(inicio).plusDays(frecuenciaDias.toLong()).toString() }
                .getOrDefault(Fechas.hoy())
        }
        val registro = MantenimientoProgramado(
            id = nextId(),
            equipo = nombre,
            tipo = tipo,
            frecuenciaDias = frecuenciaDias,
            ultimoServicio = inicio,
            proximoServicio = proximo,
            notas = notas.trim(),
            activo = true,
            creado = Fechas.ahora(),
        )
        actualizar { it.copy(mantenimientos = it.mantenimientos + registro) }
        persistir()
        return true
    }

    /** Marca un mantenimiento como realizado y calcula la próxima fecha según su frecuencia. */
    fun registrarServicioMantenimiento(id: Long, fecha: String): MantenimientoProgramado? {
        val actual = _data.value.mantenimientos.firstOrNull { it.id == id } ?: return null
        val fechaLimpia = fecha.trim().ifBlank { Fechas.hoy() }
        val proximo = runCatching {
            LocalDate.parse(fechaLimpia).plusDays(actual.frecuenciaDias.toLong()).toString()
        }.getOrNull() ?: return null
        val actualizado = actual.copy(
            ultimoServicio = fechaLimpia,
            proximoServicio = proximo,
            activo = true,
        )
        actualizar { datos ->
            datos.copy(
                mantenimientos = datos.mantenimientos.map {
                    if (it.id == id) actualizado else it
                },
            )
        }
        persistir()
        return actualizado
    }

    fun eliminarMantenimiento(id: Long) {
        actualizar { datos -> datos.copy(mantenimientos = datos.mantenimientos.filterNot { it.id == id }) }
        persistir()
    }

    /* ============ ALARMAS RÁPIDAS (privado + notificación local) ============ */

    fun agregarAlarma(titulo: String, descripcion: String, disparaEl: String): AlarmaRapida? {
        val nombre = titulo.trim().ifBlank { return null }
        val cuando = disparaEl.trim().ifBlank { return null }
        val alarma = AlarmaRapida(
            id = nextId(),
            titulo = nombre,
            descripcion = descripcion.trim(),
            disparaEl = cuando,
            creada = Fechas.ahora(),
            activa = true,
        )
        actualizar { it.copy(alarmas = it.alarmas + alarma) }
        persistir()
        return alarma
    }

    fun eliminarAlarma(id: Long) {
        actualizar { datos -> datos.copy(alarmas = datos.alarmas.filterNot { it.id == id }) }
        persistir()
    }

    private fun cerrarSesion(tarea: RutinaTarea, ahoraMs: Long): Pair<RutinaTarea, RutinaRegistro?> {
        val inicio = tarea.inicioMs ?: ahoraMs
        val duracion = ((ahoraMs - inicio) / 1000L).coerceAtLeast(0L)
        val actualizada = tarea.copy(
            acumuladoSeg = tarea.acumuladoSeg + duracion,
            enCurso = false,
            inicioMs = null,
        )
        val registro = if (duracion > 0) {
            RutinaRegistro(
                id = nextId(),
                tareaId = tarea.id,
                tareaNombre = tarea.nombre,
                fecha = Fechas.hoy(),
                duracionSeg = duracion,
                inicio = millisAHora(inicio),
                fin = millisAHora(ahoraMs),
            )
        } else {
            null
        }
        return actualizada to registro
    }

    private fun millisAHora(ms: Long): String =
        runCatching {
            java.time.Instant.ofEpochMilli(ms)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalTime()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
        }.getOrDefault("")

    private fun actualizar(transformacion: (ConserjePrivadoData) -> ConserjePrivadoData) {
        _data.value = transformacion(_data.value)
    }

    private fun nextId(): Long {
        val ahora = System.currentTimeMillis()
        ultimoId = maxOf(ahora, ultimoId + 1)
        return ultimoId
    }

    private fun cargar(): ConserjePrivadoData {
        if (!archivo.exists()) return ConserjePrivadoData()
        return runCatching {
            json.decodeFromString<ConserjePrivadoData>(archivo.readText())
        }.getOrElse { ConserjePrivadoData() }
    }

    private fun persistir() {
        runCatching {
            val temporal = File(appContext.filesDir, "conserje_privado.json.tmp")
            temporal.writeText(json.encodeToString(_data.value))
            if (archivo.exists()) archivo.delete()
            if (!temporal.renameTo(archivo)) {
                archivo.writeText(json.encodeToString(_data.value))
                temporal.delete()
            }
        }
    }

    private fun maxId(datos: ConserjePrivadoData): Long = listOfNotNull(
        datos.tareas.maxOfOrNull { it.id },
        datos.historial.maxOfOrNull { it.id },
        datos.trabajos.maxOfOrNull { it.id },
        datos.mantenimientos.maxOfOrNull { it.id },
        datos.alarmas.maxOfOrNull { it.id },
    ).maxOrNull() ?: 0L
}
