package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.RutinaRegistro
import pe.condominio.app.data.model.RutinaTarea
import pe.condominio.app.data.model.Usuario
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
import pe.condominio.app.ui.components.GlowProgressBar
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

private fun formatearDuracion(segundos: Long): String {
    val total = segundos.coerceAtLeast(0)
    val horas = total / 3600
    val minutos = (total % 3600) / 60
    val seg = total % 60
    return if (horas > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", horas, minutos, seg)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutos, seg)
    }
}

private fun duracionTotal(tarea: RutinaTarea, ahoraMs: Long): Long {
    val transcurrido = if (tarea.enCurso && tarea.inicioMs != null) {
        ((ahoraMs - tarea.inicioMs) / 1000L).coerceAtLeast(0L)
    } else {
        0L
    }
    return tarea.acumuladoSeg + transcurrido
}

@Composable
fun RutinasScreen(viewModel: CondominioViewModel, sesion: Usuario) {
    val context = LocalContext.current
    if (sesion.rol != Rol.CONSERJE) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            AppCard { EmptyState("Módulo privado de conserjería.", icono = Icons.Rounded.Timer) }
        }
        return
    }

    val privado by viewModel.privado.collectAsStateWithLifecycle()
    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var nuevaTarea by rememberSaveable { mutableStateOf("") }
    var detalleId by remember { mutableStateOf<Long?>(null) }

    // Reloj local para mostrar el tiempo en vivo de la tarea activa.
    var ahoraMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hayTareaActiva = privado.tareas.any { it.enCurso }
    LaunchedEffect(hayTareaActiva) {
        while (hayTareaActiva) {
            ahoraMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val tareas = privado.tareas
    val historial = privado.historial.take(60)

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
                    titulo = "Mis rutinas",
                    icono = Icons.Rounded.Timer,
                    subtitulo = "Registro privado de tus tareas y tiempos. Se guarda solo en este teléfono (conserje_privado.json) y nunca se envía al edificio.",
                )
            }

            if (tareas.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Aún no tienes tareas registradas. Usa + Tarea para crear la primera.",
                            icono = Icons.Rounded.Timer,
                        )
                    }
                }
            }

            itemsIndexed(tareas, key = { _, tarea -> "tarea-${tarea.id}" }) { _, tarea ->
                val total = duracionTotal(tarea, ahoraMs)
                AdminGridCard(
                    titulo = tarea.nombre,
                    subtitulo = if (tarea.enCurso) "En curso" else "Pausada",
                    detalle = "Acumulado: ${formatearDuracion(total)}",
                    estado = if (tarea.enCurso) "En curso" else "Pausada",
                    estadoTipo = if (tarea.enCurso) EstadoPill.PENDIENTE else EstadoPill.NEUTRAL,
                    icono = Icons.Rounded.Timer,
                    resaltado = tarea.enCurso,
                    onClick = { detalleId = tarea.id },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Historial de tiempos (${privado.historial.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (privado.historial.isNotEmpty()) {
                        SmallSecondaryButton(
                            texto = "Limpiar",
                            onClick = { viewModel.limpiarHistorialRutinas() },
                        )
                    }
                }
            }

            if (historial.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState("Sin sesiones registradas todavía.", icono = Icons.Rounded.Timer)
                    }
                }
            }

            itemsIndexed(historial, key = { _, registro -> "hist-${registro.id}" }) { _, registro ->
                HistorialCard(registro = registro)
            }
        }

        AdminFab(
            texto = "Tarea",
            onClick = {
                nuevaTarea = ""
                mostrarFormulario = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    if (mostrarFormulario) {
        AdminFormSheet(
            titulo = "Nueva tarea de rutina",
            onDismiss = { mostrarFormulario = false },
        ) {
            AppTextField(
                value = nuevaTarea,
                onValueChange = { nuevaTarea = it },
                label = "Nombre de la tarea *",
                placeholder = "Ej. Repaso de escaleras",
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Agregar tarea",
                onClick = {
                    viewModel.agregarTareaRutina(nuevaTarea) { ok ->
                        if (ok) {
                            nuevaTarea = ""
                            mostrarFormulario = false
                            Toast.makeText(context, "Tarea agregada", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Escribe un nombre distinto de las tareas existentes",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nuevaTarea.isNotBlank(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Todo se guarda localmente en tu teléfono. Nada se sincroniza con administración.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
    }

    val indiceDetalle = detalleId?.let { id -> tareas.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle de la tarea",
            itemCount = tareas.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val tarea = tareas.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleTarea(
                tarea = tarea,
                ahoraMs = ahoraMs,
                onIniciar = { viewModel.iniciarTareaRutina(tarea.id) },
                onPausar = { viewModel.pausarTareaRutina(tarea.id) },
                onEliminar = {
                    viewModel.eliminarTareaRutina(tarea.id)
                    detalleId = null
                    Toast.makeText(context, "Tarea eliminada", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }
}

@Composable
private fun HistorialCard(registro: RutinaRegistro) {
    AppCard {
        Text(
            text = registro.tareaNombre,
            style = MaterialTheme.typography.titleSmall,
            color = TextoPrincipal,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${registro.fecha} · ${registro.inicio}–${registro.fin}",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = formatearDuracion(registro.duracionSeg),
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DetalleTarea(
    tarea: RutinaTarea,
    ahoraMs: Long,
    onIniciar: () -> Unit,
    onPausar: () -> Unit,
    onEliminar: () -> Unit,
) {
    val total = duracionTotal(tarea, ahoraMs)
    val transcurrido = if (tarea.enCurso && tarea.inicioMs != null) {
        ((ahoraMs - tarea.inicioMs) / 1000L).coerceAtLeast(0L)
    } else {
        0L
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = tarea.nombre, modifier = Modifier.weight(1f))
        StatusPill(
            texto = if (tarea.enCurso) "En curso" else "Pausada",
            tipo = if (tarea.enCurso) EstadoPill.PENDIENTE else EstadoPill.NEUTRAL,
        )
    }
    Spacer(Modifier.height(10.dp))
    Text(
        text = formatearDuracion(total),
        style = MaterialTheme.typography.headlineMedium,
        color = TextoPrincipal,
        fontWeight = FontWeight.Bold,
    )
    Text(
        text = if (tarea.enCurso) "Tiempo en curso" else "Tiempo acumulado",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )
    Spacer(Modifier.height(10.dp))
    GlowProgressBar(
        progreso = (total.toFloat() / 3600f).coerceIn(0f, 1f),
        modifier = Modifier.fillMaxWidth(),
        height = 8.dp,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Avance de la referencia horaria (1 h)",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )

    DetailSeccion("Resumen")
    DetailRow("Estado", if (tarea.enCurso) "En curso" else "Pausada")
    DetailRow("Acumulado previo", formatearDuracion(tarea.acumuladoSeg))
    if (tarea.enCurso) {
        DetailRow("Sesión actual", formatearDuracion(transcurrido))
    }
    if (tarea.creado.isNotBlank()) DetailRow("Creada", tarea.creado)

    if (tarea.enCurso) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Al iniciar otra tarea, esta se pausa automáticamente y suma su tiempo al historial.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }

    DetailSeccion("Acciones")
    PrimaryButton(
        texto = if (tarea.enCurso) "Pausar tarea" else "Iniciar tarea",
        onClick = if (tarea.enCurso) onPausar else onIniciar,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    SmallSecondaryButton(
        texto = "Eliminar tarea",
        onClick = onEliminar,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
}
