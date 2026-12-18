package pe.condominio.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import pe.condominio.app.R
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.Evento
import java.io.File
import java.time.LocalDate

/** Exportación de bitácora y reportes del conserje a CSV (UTF-8 con BOM para que Excel reconozca los acentos). */
object CsvExporter {
    fun generarCsv(eventos: List<Evento>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("Fecha,Actor,Rol,Tipo,Detalle\n")
        eventos.forEach { evento ->
            val campos = listOf(
                evento.fecha,
                evento.actor,
                evento.rol,
                evento.tipo,
                evento.detalle,
            ).map(::campoCsv)
            sb.append(campos.joinToString(",")).append('\n')
        }
        return sb.toString()
    }

    /** Reporte semanal del checklist (últimos [dias] días, hoy incluido) listo para Excel. */
    fun generarReporteSemanal(
        registros: List<ChecklistRegistro>,
        dias: Long = 7,
        hoy: LocalDate = LocalDate.now(),
    ): String {
        val desde = hoy.minusDays((dias - 1).coerceAtLeast(0))
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("Fecha,Turno,Encargado,Estado,Tarea,Realizado,Hora,Nota\n")

        val enRango = registros
            .filter { registro ->
                runCatching { LocalDate.parse(registro.fecha.trim()) }
                    .getOrNull()
                    ?.let { !it.isBefore(desde) && !it.isAfter(hoy) } == true
            }
            .sortedWith(
                compareBy<ChecklistRegistro> { it.fecha }
                    .thenBy { it.turno.ordinal }
                    .thenBy { it.id },
            )

        enRango.forEach { registro ->
            val items = registro.items.ifEmpty { null }
            if (items == null) {
                val campos = listOf(
                    registro.fecha,
                    registro.turno.label,
                    registro.encargado,
                    registro.estado.label,
                    "",
                    "",
                    "",
                    registro.nota,
                ).map(::campoCsv)
                sb.append(campos.joinToString(",")).append('\n')
            } else {
                items.forEach { item ->
                    val campos = listOf(
                        registro.fecha,
                        registro.turno.label,
                        registro.encargado,
                        registro.estado.label,
                        item.texto,
                        if (item.hecho) "Sí" else "No",
                        item.hora.orEmpty(),
                        registro.nota,
                    ).map(::campoCsv)
                    sb.append(campos.joinToString(",")).append('\n')
                }
            }
        }
        return sb.toString()
    }

    private fun campoCsv(valor: String): String = "\"${valor.replace("\"", "\"\"")}\""

    /** Escribe el CSV en cache/exports y abre el diálogo para compartirlo o guardarlo. */
    fun compartir(context: Context, eventos: List<Evento>): Boolean = compartirArchivo(
        context = context,
        nombreArchivo = "bitacora.csv",
        contenido = generarCsv(eventos),
        asunto = "Bitácora — ${context.getString(R.string.app_name)}",
        tituloChooser = "Exportar bitácora",
    )

    /** Exporta el reporte semanal del checklist (CSV/Excel UTF-8 con BOM). */
    fun compartirReporteSemanal(context: Context, registros: List<ChecklistRegistro>): Boolean = compartirArchivo(
        context = context,
        nombreArchivo = "reporte_semanal_${Fechas.hoy()}.csv",
        contenido = generarReporteSemanal(registros),
        asunto = "Reporte semanal de checklist — ${context.getString(R.string.app_name)}",
        tituloChooser = "Exportar reporte semanal",
    )

    private fun compartirArchivo(
        context: Context,
        nombreArchivo: String,
        contenido: String,
        asunto: String,
        tituloChooser: String,
    ): Boolean = try {
        val carpeta = File(context.cacheDir, "exports").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivo)
        archivo.writeText(contenido, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, asunto)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, tituloChooser))
        true
    } catch (_: Exception) {
        false
    }
}
