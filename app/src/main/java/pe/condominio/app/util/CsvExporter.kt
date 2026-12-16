package pe.condominio.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import pe.condominio.app.R
import pe.condominio.app.data.model.Evento
import java.io.File

/** Exportación de la bitácora a CSV (UTF-8 con BOM para que Excel reconozca los acentos). */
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

    private fun campoCsv(valor: String): String = "\"${valor.replace("\"", "\"\"")}\""

    /** Escribe el CSV en cache/exports y abre el diálogo para compartirlo o guardarlo. */
    fun compartir(context: Context, eventos: List<Evento>): Boolean = try {
        val carpeta = File(context.cacheDir, "exports").apply { mkdirs() }
        val archivo = File(carpeta, "bitacora.csv")
        archivo.writeText(generarCsv(eventos), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Bitácora — ${context.getString(R.string.app_name)}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Exportar bitácora"))
        true
    } catch (_: Exception) {
        false
    }
}
