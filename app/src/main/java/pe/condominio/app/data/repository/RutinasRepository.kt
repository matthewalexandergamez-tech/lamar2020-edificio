package pe.condominio.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pe.condominio.app.data.model.ConserjePrivadoData
import pe.condominio.app.data.model.RutinaRegistro
import pe.condominio.app.data.model.RutinaTarea
import pe.condominio.app.util.Fechas
import java.io.File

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
    ).maxOrNull() ?: 0L
}
