package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoIncidencia
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Incidencia
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.incidenciasVisibles
import pe.condominio.app.domain.puedeResolverIncidencias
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
import pe.condominio.app.ui.components.FotosConQuitar
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun IncidenciasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esAdmin = sesion.rol.puedeResolverIncidencias()

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    var titulo by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var horaIncidencia by rememberSaveable { mutableStateOf(Fechas.horaActual()) }
    var fotosNuevas by remember { mutableStateOf(listOf<FotoIncidencia>()) }

    val picker = rememberFotoPicker(viewModel) { nueva -> fotosNuevas = fotosNuevas + nueva }
    val puedeReportar = sesion.rol != Rol.CONSERJE
    val incidencias = remember(data.incidencias, sesion) {
        data.incidenciasVisibles(sesion).sortedByDescending { it.id }
    }

    fun abrirFormulario() {
        titulo = ""
        ubicacion = ""
        horaIncidencia = Fechas.horaActual()
        fotosNuevas = emptyList()
        mostrarFormulario = true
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
                    titulo = "Incidencias",
                    subtitulo = if (esAdmin) {
                        "Vista de administración: todas las incidencias del edificio. Solo administración cambia el estado (Pendiente → En revisión → Resuelto)."
                    } else {
                        "Tus incidencias son privadas: solo tú y administración pueden verlas. Reporta con hora obligatoria y evidencia fotográfica."
                    },
                )
            }

            if (esAdmin) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SecondaryButton(
                        texto = "🧹 Purgar ahora fotos de más de 15 días",
                        onClick = {
                            viewModel.purgarFotosAhora { quitadas ->
                                val mensaje = if (quitadas > 0) {
                                    "Se eliminaron $quitadas foto(s) antigua(s)"
                                } else {
                                    "No hay fotos de más de 15 días"
                                }
                                Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (incidencias.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard { EmptyState("Sin incidencias reportadas.") }
                }
            }

            itemsIndexed(incidencias, key = { _, incidencia -> incidencia.id }) { _, incidencia ->
                AdminGridCard(
                    titulo = incidencia.titulo,
                    subtitulo = "Ubicación: ${incidencia.depto}",
                    detalle = "Hora: ${incidencia.horaIncidencia.ifBlank { "—" }}" +
                        if (esAdmin && incidencia.reportadoPorNombre.isNotBlank()) {
                            " · ${incidencia.reportadoPorNombre}"
                        } else {
                            ""
                        },
                    fecha = "Reportada: ${incidencia.fecha}",
                    estado = incidencia.estado.label,
                    estadoTipo = when (incidencia.estado) {
                        EstadoIncidencia.RESUELTO -> EstadoPill.OK
                        EstadoIncidencia.EN_REVISION -> EstadoPill.PENDIENTE
                        EstadoIncidencia.PENDIENTE -> EstadoPill.CANCELADO
                    },
                    fotoArchivo = incidencia.fotos.firstOrNull()?.archivo,
                    icono = Icons.Filled.Warning,
                    resaltado = incidencia.estado == EstadoIncidencia.PENDIENTE,
                    onClick = { detalleId = incidencia.id },
                )
            }
        }

        if (puedeReportar) {
            AdminFab(
                texto = "Incidencia",
                onClick = { abrirFormulario() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario && puedeReportar) {
        AdminFormSheet(
            titulo = "Reportar incidencia",
            onDismiss = { mostrarFormulario = false },
        ) {
            AppTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = "Título *",
                placeholder = "Ej. Fuga de agua en pasillo",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = ubicacion,
                onValueChange = { ubicacion = it },
                label = "Ubicación / departamento",
                placeholder = "Ej. Común, 201, estacionamiento",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = horaIncidencia,
                onValueChange = { horaIncidencia = it },
                label = "Hora de la incidencia (HH:MM) *",
                placeholder = "HH:MM",
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "La hora se completa automáticamente con la hora actual; puedes editarla.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Fotos / evidencia (opcional)",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(6.dp))
            FotoPickerButtons(picker)
            if (picker.procesando) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Procesando foto…",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            if (fotosNuevas.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FotosConQuitar(
                    fotos = fotosNuevas,
                    onQuitar = { quitada ->
                        fotosNuevas = fotosNuevas.filterNot { it.archivo == quitada.archivo }
                    },
                    onAbrir = { lightbox = it },
                )
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Reportar incidencia",
                onClick = {
                    viewModel.reportarIncidencia(
                        titulo,
                        ubicacion,
                        horaIncidencia.trim(),
                        fotosNuevas,
                    ) { ok ->
                        if (ok) {
                            Toast.makeText(context, "Incidencia registrada", Toast.LENGTH_SHORT).show()
                            titulo = ""
                            ubicacion = ""
                            horaIncidencia = Fechas.horaActual()
                            fotosNuevas = emptyList()
                            mostrarFormulario = false
                        } else {
                            Toast.makeText(context, "No se pudo registrar la incidencia", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = titulo.isNotBlank() && horaIncidencia.isNotBlank() && !picker.procesando,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> incidencias.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle de incidencia",
            itemCount = incidencias.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val incidencia = incidencias.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleIncidencia(
                incidencia = incidencia,
                esAdmin = esAdmin,
                viewModel = viewModel,
                onLightbox = { lightbox = it },
            )
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun DetalleIncidencia(
    incidencia: Incidencia,
    esAdmin: Boolean,
    viewModel: CondominioViewModel,
    onLightbox: (String) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = incidencia.titulo, modifier = Modifier.weight(1f))
        StatusPill(incidencia.estado.label)
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Ubicación", incidencia.depto)
    DetailRow("Hora incidencia", incidencia.horaIncidencia.ifBlank { "—" })
    DetailRow("Reportada", incidencia.fecha)
    if (esAdmin) {
        DetailRow("Reportado por", incidencia.reportadoPorNombre.ifBlank { "—" })
        DetailRow("Depto. del reportante", incidencia.deptoReportante.ifBlank { "—" })
    }

    DetailSeccion("Evidencia fotográfica (${incidencia.fotos.size})")
    if (incidencia.fotos.isEmpty()) {
        Text(
            text = "Sin fotos registradas.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            incidencia.fotos.forEach { foto ->
                FotoThumb(
                    archivo = foto.archivo,
                    tamano = 84.dp,
                    onClick = { onLightbox(foto.archivo) },
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    val pickerExtra = rememberFotoPicker(viewModel) { nueva ->
        viewModel.agregarFotoIncidencia(incidencia.id, nueva) { ok ->
            Toast.makeText(
                context,
                if (ok) "Foto agregada a la incidencia" else "No se pudo subir la foto",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    Text(
        text = "Agregar más fotos a esta incidencia",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )
    Spacer(Modifier.height(6.dp))
    FotoPickerButtons(pickerExtra)

    if (esAdmin) {
        Spacer(Modifier.height(16.dp))
        DetailSeccion("Estado de la incidencia (solo administración)")
        Text(
            text = "Estado actual: ${incidencia.estado.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextoPrincipal,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EstadoIncidencia.entries.forEach { estado ->
                val actual = estado == incidencia.estado
                if (actual) {
                    SmallPrimaryButton(
                        texto = estado.label,
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmallSecondaryButton(
                        texto = estado.label,
                        onClick = {
                            viewModel.cambiarEstadoIncidencia(incidencia.id, estado) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Estado actualizado: ${estado.label}" else "No se pudo cambiar el estado",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
