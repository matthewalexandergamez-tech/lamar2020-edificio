package pe.condominio.app.data.offline

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.TimeoutException

const val MENSAJE_GUARDADO_OFFLINE =
    "Guardado en modo sin conexión. Se subirá automáticamente al recuperar internet"

/** Operaciones críticas del conserje que se pueden encolar cuando no hay internet. */
@Serializable
enum class TipoOperacionOffline {
    MEDIDOR,
    DANO,
    MONEDAS_LAVANDERIA,
    MANTENIMIENTO_DETALLE,
    PAQUETE,
    VISITA,
}

/**
 * Datos planos de una operación pendiente. Cada tipo usa solo los campos que necesita;
 * el resto queda con sus valores por defecto.
 */
@Serializable
data class DatosOperacionOffline(
    // MEDIDOR
    val medidorId: Long = 0L,
    val periodo: String = "",
    val tipoMedidor: String = "",
    val depto: String? = null,
    val lecturaAnterior: Double? = null,
    val lecturaActual: Double? = null,
    val costo: Double? = null,
    val notas: String = "",
    val publicado: Boolean? = null,
    // DAÑO
    val objeto: String = "",
    val ubicacion: String = "",
    val descripcion: String = "",
    // MONEDAS DE LAVANDERÍA
    val cantidad: Int = 0,
    // MANTENIMIENTO DETALLE
    val categoria: String = "",
    val servicio: String = "",
    val detalle: String = "",
    val fecha: String = "",
    val proximaRecarga: String? = null,
    // PAQUETE
    val tipoPaquete: String = "",
    val destinatario: String = "",
    val remitente: String = "",
    val condicion: String = "",
    // VISITA
    val visitante: String = "",
    val motivo: String = "",
    val tipoAcceso: String = "",
    val autorizadoPor: String = "",
    val horaIngreso: String = "",
)

/**
 * Registro pendiente de sincronizar. [fotos] guarda solo los nombres de archivo
 * dentro de filesDir/photos (nunca base64).
 */
@Serializable
data class OperacionOffline(
    val id: String = UUID.randomUUID().toString(),
    val tipo: TipoOperacionOffline,
    val usuarioId: String,
    val usuarioNombre: String,
    val rol: String,
    val creado: String,
    val datos: DatosOperacionOffline = DatosOperacionOffline(),
    val fotos: List<String> = emptyList(),
)

/**
 * Cola offline persistida en JSON. Es Kotlin/JVM puro para poder probarla sin Android.
 * La escritura es atómica (archivo temporal + reemplazo) y tolera un JSON corrupto.
 */
class OfflineSyncQueue(val archivo: File) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Synchronized
    fun listar(): List<OperacionOffline> = leer()

    @Synchronized
    fun agregar(operacion: OperacionOffline): List<OperacionOffline> {
        val actuales = leer().toMutableList()
        actuales.add(operacion)
        guardar(actuales)
        return actuales
    }

    @Synchronized
    fun eliminar(id: String): List<OperacionOffline> {
        val actuales = leer().filterNot { it.id == id }
        guardar(actuales)
        return actuales
    }

    @Synchronized
    fun pendientesDe(usuarioId: String): List<OperacionOffline> =
        leer().filter { it.usuarioId == usuarioId }

    /** Si el archivo está corrupto se ignora (lista vacía) para no bloquear la app. */
    private fun leer(): List<OperacionOffline> {
        if (!archivo.exists()) return emptyList()
        return try {
            val texto = archivo.readText()
            if (texto.isBlank()) return emptyList()
            json.decodeFromString<List<OperacionOffline>>(texto)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun guardar(operaciones: List<OperacionOffline>) {
        try {
            archivo.parentFile?.mkdirs()
            val temporal = File(archivo.parentFile, "${archivo.name}.tmp")
            temporal.writeText(json.encodeToString(operaciones))
            try {
                Files.move(
                    temporal.toPath(),
                    archivo.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporal.toPath(), archivo.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Exception) {
            // Nunca debe tumbar la operación principal de la UI; se registra en stderr.
            System.err.println("OfflineSyncQueue: no se pudo guardar la cola: ${e.message}")
        }
    }

    companion object {
        const val ARCHIVO = "offline_queue.json"
    }
}

/**
 * Determina si una excepción corresponde a un fallo de red/timeout (recorriendo la cadena
 * de causas). Un [io.github.jan.supabase.exceptions.RestException] significa que el
 * servidor respondió con error, así que nunca se considera fallo de red.
 */
fun esErrorDeRed(error: Throwable?): Boolean {
    var actual = error
    val vistos = HashSet<Throwable>()
    while (actual != null && vistos.add(actual)) {
        val nombre = actual::class.java.simpleName
        if (nombre.endsWith("RestException")) return false
        if (actual is IOException || actual is TimeoutException) return true
        if (nombre in TIPOS_RED) return true
        actual = actual.cause
    }
    return false
}

private val TIPOS_RED = setOf(
    "HttpRequestTimeoutException",
    "ConnectTimeoutException",
    "SocketTimeoutException",
    "UnknownHostException",
    "ConnectException",
    "NoRouteToHostException",
    "UnresolvedAddressException",
    "ClosedReceiveChannelException",
)
