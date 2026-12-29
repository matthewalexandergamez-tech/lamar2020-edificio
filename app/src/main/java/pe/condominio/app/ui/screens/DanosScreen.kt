package pe.condominio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoDano
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.ReporteDano
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeReportarDanos
import pe.condominio.app.domain.puedeResolverDanos
import pe.condominio.app.domain.reportesDanosVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.DetailTitulo
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

/**
 * Reporte de luminarias dañadas u objetos averiados (Conserjería -> Administración).
 * Conserjería registra con foto obligatoria; administración marca REPARADO y el
 * caso pasa al Histórico de Reparaciones con fechas y foto.
 */
@Composable
fun DanosScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeReportar = sesion.rol.puedeReportarDanos()
    val puedeResolver = sesion.rol.puedeResolverDanos()
    val todos = remember(data.reportesDanos, sesion) {
        data.reportesDanosVisibles(sesion).sortedByDescending { it.id }
    }
    val reportados = remember(todos) { todos.filter { it.estado == EstadoDano.REPORTADO } }
    val reparados = remember(todos) { todos.filter { it.estado == EstadoDano.REPARADO } }
    val historial = remember(reportados, reparados) { reportados + reparados }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var objeto by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }

    fun limpiar() {
        objeto = ""
        ubicacion = ""
        descripcion = ""
        foto = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ScreenHeader(
                    titulo = "Daños y reparaciones",
                    icono = Icons.Rounded.Lightbulb,
                    subtitulo = if (puedeReportar) {
                        "Reporta luminarias dañadas u objetos averiados con foto obligatoria, ubicación exacta y descripción. " +
                            "Administración marca REPARADO y pasa al histórico."
                    } else {
                        "Casos reportados por conserjería. Marca REPARADO para enviarlos al Histórico de Reparaciones."
                    },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill("${reportados.size} reportado(s)", EstadoPill.CANCELADO)
                    StatusPill("${reparados.size} reparado(s)", EstadoPill.OK)
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Pendientes de reparación (${reportados.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (reportados.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "No hay daños reportados pendientes de reparación.",
                            icono = Icons.Rounded.Lightbulb,
                        )
                    }
                }
            } else {
                itemsIndexed(reportados, key = { _, d -> "rep-${d.id}" }) { _, dano ->
                    AdminGridCard(
                        titulo = dano.objeto,
                        subtitulo = "Ubicación: ${dano.ubicacion}",
                        detalle = dano.descripcion.ifBlank { "Sin descripción adicional" },
                        fecha = "Reportado: ${dano.fechaReporte.ifBlank { "—" }}",
                        estado = dano.estado.label,
                        estadoTipo = EstadoPill.CANCELADO,
                        fotoArchivo = dano.foto?.archivo,
                        icono = Icons.Rounded.Lightbulb,
                        resaltado = true,
                        onClick = { detalleId = dano.id },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Histórico de reparaciones (${reparados.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            if (reparados.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Aún no hay reparaciones en el histórico.",
                            icono = Icons.Rounded.Lightbulb,
                        )
                    }
                }
            } else {
                itemsIndexed(reparados, key = { _, d -> "hist-${d.id}" }) { _, dano ->
                    AdminGridCard(
                        titulo = dano.objeto,
                        subtitulo = "Ubicación: ${dano.ubicacion}",
                        detalle = "Reparado: ${dano.fechaReparacion?.take(16)?.replace('T', ' ') ?: "—"}",
                        fecha = "Reportado: ${dano.fechaReporte.ifBlank { "—" }}",
                        estado = dano.estado.label,
                        estadoTipo = EstadoPill.OK,
                        fotoArchivo = dano.foto?.archivo,
                        icono = Icons.Rounded.Lightbulb,
                        onClick = { detalleId = dano.id },
                    )
                }
            }
        }

        if (puedeReportar) {
            AdminFab(
                texto = "Daño",
                onClick = {
                    limpiar()
                    mostrarFormulario = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario && puedeReportar) {
        AdminFormSheet(
            titulo = "Reportar luminaria dañada u objeto averiado",
            onDismiss = { mostrarFormulario = false },
        ) {
            AppTextField(
                value = objeto,
                onValueChange = { objeto = it },
                label = "Luminaria u objeto *",
                placeholder = "Ej. Luminaria pasillo piso 3 / Portón cochera",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = ubicacion,
                onValueChange = { ubicacion = it },
                label = "Ubicación exacta *",
                placeholder = "Ej. Pasillo piso 3, frente al Depto. 302",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = "Descripción del daño *",
                placeholder = "Qué está dañado, desde cuándo y riesgo que representa",
                singleLine = false,
                minLines = 3,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Foto obligatoria del daño *",
                style = MaterialTheme.typography.bodySmall,
                color = if (foto == null) Error else TextoSecundario,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            FotoPickerButtons(picker)
            if (foto != null) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoThumb(
                        archivo = foto!!.archivo,
                        tamano = 76.dp,
                        onClick = { lightbox = foto?.archivo },
                    )
                    Spacer(Modifier.size(8.dp))
                    IconButton(onClick = { foto = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Quitar foto")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Enviar reporte a administración",
                onClick = {
                    val f = foto ?: return@PrimaryButton
                    viewModel.reportarDano(objeto, ubicacion, descripcion, f) { ok ->
                        if (ok) {
                            limpiar()
                            mostrarFormulario = false
                            Toast.makeText(context, "Daño reportado", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo reportar. Revisa objeto, ubicación, descripción y foto.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = objeto.isNotBlank() && ubicacion.isNotBlank() &&
                    descripcion.isNotBlank() && foto != null && !picker.procesando,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> historial.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del daño",
            itemCount = historial.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val dano = historial.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleDano(
                dano = dano,
                puedeResolver = puedeResolver,
                onLightbox = { lightbox = it },
                onReparar = {
                    viewModel.marcarDanoReparado(dano.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Marcado como REPARADO · enviado al histórico" else "No se pudo marcar como reparado",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun DetalleDano(
    dano: ReporteDano,
    puedeResolver: Boolean,
    onLightbox: (String) -> Unit,
    onReparar: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = dano.objeto, modifier = Modifier.weight(1f))
        StatusPill(
            texto = dano.estado.label,
            tipo = if (dano.estado == EstadoDano.REPARADO) EstadoPill.OK else EstadoPill.CANCELADO,
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Ubicación exacta", dano.ubicacion)
    if (dano.descripcion.isNotBlank()) DetailRow("Descripción", dano.descripcion)
    DetailRow("Fecha de reporte", dano.fechaReporte.ifBlank { "—" })
    if (dano.reportadoPor.isNotBlank()) DetailRow("Reportado por", dano.reportadoPor)
    if (dano.estado == EstadoDano.REPARADO) {
        DetailRow("Fecha de reparación", dano.fechaReparacion?.replace('T', ' ')?.take(19) ?: "—")
        if (dano.reparadoPor.isNotBlank()) DetailRow("Reparado por", dano.reparadoPor)
    }

    DetailSeccion("Evidencia fotográfica")
    if (dano.foto != null) {
        FotoThumb(
            archivo = dano.foto.archivo,
            tamano = 150.dp,
            onClick = { onLightbox(dano.foto.archivo) },
        )
    } else {
        Text(
            text = "Foto no disponible en este dispositivo.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }

    if (puedeResolver && dano.estado == EstadoDano.REPORTADO) {
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            texto = "Marcar como REPARADO",
            onClick = onReparar,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Al marcarlo como reparado se registra la fecha y pasa al Histórico de Reparaciones.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
}
