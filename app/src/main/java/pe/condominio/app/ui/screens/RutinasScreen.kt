package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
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
import pe.condominio.app.data.model.ConserjePrivadoData
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.RutinaTarea
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.theme.Borde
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

@Composable
fun RutinasScreen(viewModel: CondominioViewModel, sesion: Usuario) {
    val context = LocalContext.current
    if (sesion.rol != Rol.CONSERJE) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            EmptyState("Módulo privado de conserjería.")
        }
        return
    }

    val privado by viewModel.privado.collectAsStateWithLifecycle()
    var nuevaTarea by rememberSaveable { mutableStateOf("") }

    // Reloj local para mostrar el tiempo en vivo de la tarea activa.
    var ahoraMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hayTareaActiva = privado.tareas.any { it.enCurso }
    LaunchedEffect(hayTareaActiva) {
        while (hayTareaActiva) {
            ahoraMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Mis rutinas",
                subtitulo = "Registro privado de tus tareas y tiempos. Se guarda solo en este teléfono y nunca se envía al edificio.",
            )
        }

        item {
            FormCard("Nueva tarea") {
                AppTextField(
                    value = nuevaTarea,
                    onValueChange = { nuevaTarea = it },
                    label = "Nombre de la tarea",
                    placeholder = "Ej. Repaso de escaleras",
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    texto = "Agregar tarea",
                    onClick = {
                        viewModel.agregarTareaRutina(nuevaTarea) { ok ->
                            if (ok) {
                                nuevaTarea = ""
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
            }
        }

        if (privado.tareas.isEmpty()) {
            item { AppCard { EmptyState("Aún no tienes tareas registradas.") } }
        }

        items(privado.tareas, key = { it.id }) { tarea ->
            RutinaTareaCard(
                tarea = tarea,
                ahoraMs = ahoraMs,
                onIniciar = { viewModel.iniciarTareaRutina(tarea.id) },
                onPausar = { viewModel.pausarTareaRutina(tarea.id) },
                onEliminar = {
                    viewModel.eliminarTareaRutina(tarea.id)
                    Toast.makeText(context, "Tarea eliminada", Toast.LENGTH_SHORT).show()
                },
            )
        }

        item {
            HorizontalDivider(color = Borde)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Historial de tiempos",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                if (privado.historial.isNotEmpty()) {
                    SmallSecondaryButton(
                        texto = "Limpiar",
                        onClick = { viewModel.limpiarHistorialRutinas() },
                    )
                }
            }
        }

        if (privado.historial.isEmpty()) {
            item { AppCard { EmptyState("Sin sesiones registradas todavía.") } }
        } else {
            items(privado.historial.take(60), key = { "hist-${it.id}" }) { registro ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = registro.tareaNombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${registro.fecha} · ${registro.inicio}–${registro.fin}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                        Text(
                            text = formatearDuracion(registro.duracionSeg),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RutinaTareaCard(
    tarea: RutinaTarea,
    ahoraMs: Long,
    onIniciar: () -> Unit,
    onPausar: () -> Unit,
    onEliminar: () -> Unit,
) {
    val transcurrido = if (tarea.enCurso && tarea.inicioMs != null) {
        ((ahoraMs - tarea.inicioMs) / 1000L).coerceAtLeast(0L)
    } else {
        0L
    }
    val total = tarea.acumuladoSeg + transcurrido

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tarea.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (tarea.enCurso) "En curso" else "Acumulado",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            Text(
                text = formatearDuracion(total),
                style = MaterialTheme.typography.titleMedium,
                color = TextoPrincipal,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (tarea.enCurso) {
                SmallPrimaryButton(texto = "Pausar", onClick = onPausar)
            } else {
                SmallPrimaryButton(texto = "Iniciar", onClick = onIniciar)
            }
            SmallSecondaryButton(texto = "Eliminar", onClick = onEliminar)
        }
        if (tarea.enCurso) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Al iniciar otra tarea, esta se pausa y suma su tiempo.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
