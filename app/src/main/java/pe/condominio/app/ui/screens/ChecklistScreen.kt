package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import pe.condominio.app.data.model.ChecklistRegistro
import pe.condominio.app.data.model.EstadoChecklist
import pe.condominio.app.data.model.Turno
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeEditarPlantilla
import pe.condominio.app.domain.puedeVerChecklist
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.DetailPagerSheet
import pe.condominio.app.ui.components.DetailRow
import pe.condominio.app.ui.components.DetailSeccion
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.Error
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.CsvExporter
import pe.condominio.app.util.Fechas

@Composable
fun ChecklistScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    if (!sesion.rol.puedeVerChecklist()) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            AppCard {
                EmptyState(
                    "El checklist diario es una herramienta exclusiva de conserjería.",
                    icono = Icons.Rounded.CheckCircle,
                )
            }
        }
        return
    }
    val esConserje = sesion.rol.puedeEditarPlantilla()

    val registros = remember(data.checklistRegistros) {
        data.checklistRegistros.sortedByDescending { it.id }
    }

    var detalleId by remember { mutableStateOf<Long?>(null) }
    var mostrarFormularioTarea by rememberSaveable { mutableStateOf(false) }

    // Iniciar / abrir turno
    var fechaForm by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var turnoForm by rememberSaveable { mutableStateOf(Turno.MANANA) }

    // Agregar tarea (FAB)
    var registroTareaLabel by rememberSaveable { mutableStateOf("") }
    var textoNuevaTarea by rememberSaveable { mutableStateOf("") }

    // Plantilla de funciones
    var nuevaFuncion by rememberSaveable { mutableStateOf("") }

    val etiquetaRegistro: (ChecklistRegistro) -> String = { "${it.fecha} · ${it.turno.label}" }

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
                    titulo = "Checklist diario",
                    icono = Icons.Rounded.CheckCircle,
                    subtitulo = "Turnos Mañana, Tarde y Noche. Toca un turno para marcar tareas, agregar o editar ítems en cualquier momento y descargar el reporte semanal.",
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SecondaryButton(
                    texto = "📊 Exportar Reporte Semanal (CSV/Excel)",
                    onClick = {
                        val exportado = CsvExporter.compartirReporteSemanal(context, data.checklistRegistros)
                        if (!exportado) {
                            Toast.makeText(
                                context,
                                "No se pudo generar el reporte semanal",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                FormCard("Abrir o iniciar turno") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppTextField(
                            value = fechaForm,
                            onValueChange = { fechaForm = it },
                            label = "Fecha (AAAA-MM-DD) *",
                            placeholder = Fechas.hoy(),
                            modifier = Modifier.weight(1f),
                        )
                        SelectorField(
                            label = "Turno",
                            selected = turnoForm.label,
                            options = Turno.entries.map { it.label },
                            onSelect = { label ->
                                Turno.entries.firstOrNull { it.label == label }?.let { turnoForm = it }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        texto = "Ver / iniciar turno",
                        onClick = {
                            val fechaLimpia = fechaForm.trim()
                            val existente = data.checklistRegistros.lastOrNull {
                                it.fecha == fechaLimpia && it.turno == turnoForm
                            }
                            if (existente != null) {
                                detalleId = existente.id
                            } else {
                                viewModel.iniciarTurno(fechaLimpia, turnoForm) { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) {
                                            "Turno ${turnoForm.label} iniciado · ${fechaLimpia}"
                                        } else {
                                            "No se pudo iniciar el turno. Revisa la fecha (AAAA-MM-DD)."
                                        },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = Fechas.esFechaValida(fechaForm),
                    )
                }
            }

            if (registros.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Aún no hay turnos de checklist registrados.",
                            icono = Icons.Rounded.CheckCircle,
                        )
                    }
                }
            }

            itemsIndexed(registros, key = { _, registro -> registro.id }) { _, registro ->
                val finalizado = registro.estado == EstadoChecklist.FINALIZADO
                val total = registro.items.size
                val hechos = registro.items.count { it.hecho }
                val porcentaje = if (total == 0) 0 else (hechos * 100) / total
                AdminGridCard(
                    titulo = "Turno ${registro.turno.label}",
                    subtitulo = "${registro.fecha} · ${registro.encargado}",
                    detalle = "$hechos/$total tareas ($porcentaje%)",
                    fecha = registro.cerradoEl?.let { "Cerrado: $it" },
                    estado = registro.estado.label,
                    estadoTipo = if (finalizado) EstadoPill.OK else EstadoPill.PENDIENTE,
                    icono = Icons.Rounded.CheckCircle,
                    resaltado = !finalizado,
                    onClick = { detalleId = registro.id },
                )
            }

            if (esConserje) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FormCard("Plantilla de funciones (solo conserjería)") {
                        if (data.checklistPlantilla.isEmpty()) {
                            EmptyState("Sin funciones en la plantilla.", icono = Icons.Rounded.CheckCircle)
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

        AdminFab(
            texto = "Tarea",
            onClick = {
                if (registros.isNotEmpty() && registroTareaLabel !in registros.map(etiquetaRegistro)) {
                    registroTareaLabel = etiquetaRegistro(registros.first())
                }
                textoNuevaTarea = ""
                mostrarFormularioTarea = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    // FAB: agregar tarea a un turno existente (en cualquier estado)
    if (mostrarFormularioTarea) {
        AdminFormSheet(
            titulo = "Agregar tarea al checklist",
            onDismiss = { mostrarFormularioTarea = false },
        ) {
            if (registros.isEmpty()) {
                Text(
                    text = "Todavía no hay turnos. Usa «Abrir o iniciar turno» para crear el primero y luego agrega sus tareas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario,
                )
            } else {
                val etiquetas = registros.map(etiquetaRegistro)
                val etiquetaElegida = registroTareaLabel.takeIf { it in etiquetas } ?: etiquetas.first()
                val registroElegido = registros.firstOrNull { etiquetaRegistro(it) == etiquetaElegida }
                SelectorField(
                    label = "Turno",
                    selected = etiquetaElegida,
                    options = etiquetas,
                    onSelect = { registroTareaLabel = it },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Puedes agregar o editar tareas aunque el turno ya esté finalizado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = textoNuevaTarea,
                    onValueChange = { textoNuevaTarea = it },
                    label = "Nueva tarea *",
                    placeholder = "Ej. Limpiar rejillas de pasillo",
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    texto = "Agregar tarea",
                    onClick = {
                        val id = registroElegido?.id ?: return@PrimaryButton
                        viewModel.agregarItemChecklist(id, textoNuevaTarea) { ok ->
                            if (ok) {
                                textoNuevaTarea = ""
                                mostrarFormularioTarea = false
                                Toast.makeText(context, "Tarea agregada al turno", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No se pudo agregar la tarea", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = textoNuevaTarea.isNotBlank(),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    val indiceDetalle = detalleId?.let { id -> registros.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del checklist",
            itemCount = registros.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val registro = registros.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleChecklist(
                registro = registro,
                viewModel = viewModel,
                context = context,
            )
        }
    }
}

@Composable
private fun DetalleChecklist(
    registro: ChecklistRegistro,
    viewModel: CondominioViewModel,
    context: android.content.Context,
) {
    val finalizado = registro.estado == EstadoChecklist.FINALIZADO
    val total = registro.items.size
    val hechos = registro.items.count { it.hecho }
    val porcentaje = if (total == 0) 0 else (hechos * 100) / total

    var nota by remember(registro.id) { mutableStateOf(registro.nota) }
    var nuevaTarea by remember(registro.id) { mutableStateOf("") }
    var editandoIndice by remember(registro.id) { mutableStateOf<Int?>(null) }
    var textoEdicion by remember(registro.id) { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Turno ${registro.turno.label} · ${registro.fecha}",
            style = MaterialTheme.typography.titleLarge,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        StatusPill(registro.estado.label)
    }
    Spacer(Modifier.height(4.dp))
    DetailRow("Encargado", registro.encargado)

    Spacer(Modifier.height(10.dp))
    LinearProgressIndicator(
        progress = { porcentaje / 100f },
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50)),
        color = Primario,
        trackColor = AzulSuave,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "$hechos/$total tareas ($porcentaje%)",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )

    DetailSeccion("Tareas (${registro.items.size})")
    if (registro.items.isEmpty()) {
        EmptyState("Sin tareas en este turno. Agrega la primera abajo.", icono = Icons.Rounded.CheckCircle)
    }
    registro.items.forEachIndexed { indice, item ->
        val indiceEnEdicion = editandoIndice?.takeIf { it in registro.items.indices }
        if (indiceEnEdicion == indice) {
            Spacer(Modifier.height(4.dp))
            AppTextField(
                value = textoEdicion,
                onValueChange = { textoEdicion = it },
                label = "Editar tarea ${indice + 1}",
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallPrimaryButton(
                    texto = "Guardar",
                    onClick = {
                        viewModel.editarItemChecklist(registro.id, indice, textoEdicion) { ok ->
                            if (ok) {
                                editandoIndice = null
                                Toast.makeText(context, "Tarea actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No se pudo actualizar la tarea", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = textoEdicion.isNotBlank(),
                )
                SmallSecondaryButton(
                    texto = "Cancelar",
                    onClick = { editandoIndice = null },
                )
            }
            Spacer(Modifier.height(6.dp))
        } else {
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !finalizado) {
                            viewModel.toggleChecklistItem(registro.id, indice)
                        },
                ) {
                    Text(
                        text = item.texto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.hecho) TextoSecundario else TextoPrincipal,
                        textDecoration = if (item.hecho) TextDecoration.LineThrough else null,
                    )
                    if (!item.hora.isNullOrBlank()) {
                        Text(
                            text = "✓ ${item.hora}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        editandoIndice = indice
                        textoEdicion = item.texto
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar tarea",
                        tint = Primario,
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.eliminarItemChecklist(registro.id, indice) { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "Tarea eliminada" else "No se pudo eliminar la tarea",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Eliminar tarea",
                        tint = Error,
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    AppTextField(
        value = nuevaTarea,
        onValueChange = { nuevaTarea = it },
        label = "Agregar tarea en cualquier momento",
        placeholder = "Ej. Verificar luces de estacionamiento",
    )
    Spacer(Modifier.height(8.dp))
    SmallPrimaryButton(
        texto = "＋ Agregar tarea",
        onClick = {
            viewModel.agregarItemChecklist(registro.id, nuevaTarea) { ok ->
                if (ok) {
                    nuevaTarea = ""
                    Toast.makeText(context, "Tarea agregada", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "No se pudo agregar la tarea", Toast.LENGTH_SHORT).show()
                }
            }
        },
        enabled = nuevaTarea.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    )

    DetailSeccion("Nota general del turno")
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
        Spacer(Modifier.height(10.dp))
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Turno finalizado por ${registro.cerradoPor ?: "—"} el ${registro.cerradoEl ?: "—"}. " +
                "Puedes seguir agregando o editando tareas.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
    }
    Spacer(Modifier.height(8.dp))
}
