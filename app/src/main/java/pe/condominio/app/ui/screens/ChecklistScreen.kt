package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeEditarPlantilla
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun ChecklistScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esAdmin = sesion.rol.puedeEditarPlantilla()

    var fechaForm by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var turnoForm by rememberSaveable { mutableStateOf(Turno.MANANA) }
    var fechaAplicada by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var turnoAplicado by rememberSaveable { mutableStateOf(Turno.MANANA) }

    val registro = data.checklistRegistros.lastOrNull {
        it.fecha == fechaAplicada && it.turno == turnoAplicado
    }
    var nota by remember(registro?.id) { mutableStateOf(registro?.nota.orEmpty()) }

    var nuevaFuncion by rememberSaveable { mutableStateOf("") }

    val historial = data.checklistRegistros.sortedByDescending { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Checklist diario",
                subtitulo = "Turnos Mañana, Tarde y Noche. El encargado marca cada tarea.",
            )
        }

        item {
            FormCard("Seleccionar turno") {
                AppTextField(
                    value = fechaForm,
                    onValueChange = { fechaForm = it },
                    label = "Fecha (AAAA-MM-DD)",
                    placeholder = Fechas.hoy(),
                )
                Spacer(Modifier.height(12.dp))
                SelectorField(
                    label = "Turno",
                    selected = turnoForm.label,
                    options = Turno.entries.map { it.label },
                    onSelect = { label ->
                        Turno.entries.firstOrNull { it.label == label }?.let { turnoForm = it }
                    },
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = "Ver / iniciar turno",
                    onClick = {
                        fechaAplicada = fechaForm.trim()
                        turnoAplicado = turnoForm
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = fechaForm.isNotBlank(),
                )
            }
        }

        if (registro == null) {
            item {
                AppCard {
                    Text(
                        text = "Aún no se inicia el turno ${turnoAplicado.label} del $fechaAplicada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        texto = "▶ Iniciar turno",
                        onClick = {
                            viewModel.iniciarTurno(fechaAplicada, turnoAplicado) { ok ->
                                val mensaje = if (ok) {
                                    "Turno ${turnoAplicado.label} iniciado"
                                } else {
                                    "No se pudo iniciar el turno. Revisa la fecha (AAAA-MM-DD)."
                                }
                                Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            val finalizado = registro.estado == EstadoChecklist.FINALIZADO
            val total = registro.items.size
            val hechos = registro.items.count { it.hecho }
            val porcentaje = if (total == 0) 0 else (hechos * 100) / total

            item {
                AppCard {
                    Text(
                        text = "Turno ${registro.turno.label} · ${registro.fecha}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${registro.encargado} · ",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        StatusPill(registro.estado.label)
                    }

                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { porcentaje / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50)),
                        color = Primario,
                        trackColor = AzulSuave,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$hechos/$total tareas ($porcentaje%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )

                    Spacer(Modifier.height(8.dp))
                    if (registro.items.isEmpty()) {
                        EmptyState("La plantilla de funciones está vacía. El admin debe agregar funciones.")
                    } else {
                        registro.items.forEachIndexed { indice, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.hecho,
                                    onCheckedChange = if (finalizado) {
                                        null
                                    } else {
                                        { viewModel.toggleChecklistItem(registro.id, indice) }
                                    },
                                    enabled = !finalizado,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Primario,
                                        uncheckedColor = Borde,
                                        checkmarkColor = Color.White,
                                    ),
                                )
                                Text(
                                    text = item.texto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !finalizado) {
                                            viewModel.toggleChecklistItem(registro.id, indice)
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.hecho) TextoSecundario else TextoPrincipal,
                                    textDecoration = if (item.hecho) TextDecoration.LineThrough else null,
                                )
                                if (!item.hora.isNullOrBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "✓ ${item.hora}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextoSecundario,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = nota,
                        onValueChange = { nota = it },
                        label = "Nota general del turno",
                        placeholder = "Novedades, incidencias, observaciones…",
                        enabled = !finalizado,
                        singleLine = false,
                        minLines = 2,
                    )

                    if (!finalizado) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SecondaryButton(
                                texto = "Guardar nota",
                                onClick = {
                                    viewModel.guardarNotaChecklist(registro.id, nota) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Nota guardada" else "No se pudo guardar la nota",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            PrimaryButton(
                                texto = "Finalizar turno",
                                onClick = {
                                    viewModel.finalizarTurno(registro.id, nota) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Turno finalizado" else "No se pudo finalizar el turno",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Turno finalizado por ${registro.cerradoPor ?: "—"} el ${registro.cerradoEl ?: "—"}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = "Historial de checklists",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                if (historial.isEmpty()) {
                    EmptyState("Sin registros aún.")
                } else {
                    historial.forEachIndexed { indice, itemHistorial ->
                        if (indice > 0) {
                            HorizontalDivider(
                                color = Borde,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${itemHistorial.fecha} · ${itemHistorial.turno.label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextoPrincipal,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${itemHistorial.encargado} · " +
                                        "${itemHistorial.items.count { it.hecho }}/${itemHistorial.items.size} tareas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                )
                            }
                            StatusPill(itemHistorial.estado.label)
                        }
                    }
                }
            }
        }

        if (esAdmin) {
            item {
                FormCard("Plantilla de funciones (solo admin)") {
                    if (data.checklistPlantilla.isEmpty()) {
                        EmptyState("Sin funciones en la plantilla.")
                    } else {
                        data.checklistPlantilla.forEachIndexed { indice, funcion ->
                            Text(
                                text = "${indice + 1}. $funcion",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextoPrincipal,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = nuevaFuncion,
                        onValueChange = { nuevaFuncion = it },
                        label = "Nueva función diaria",
                        placeholder = "Ej. Revisar llaves de áreas comunes",
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        texto = "Agregar a plantilla",
                        onClick = {
                            viewModel.agregarFuncionPlantilla(nuevaFuncion) { ok ->
                                if (ok) {
                                    nuevaFuncion = ""
                                    Toast.makeText(context, "Función agregada", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo agregar la función", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = nuevaFuncion.isNotBlank(),
                    )
                }
            }
        }
    }
}
