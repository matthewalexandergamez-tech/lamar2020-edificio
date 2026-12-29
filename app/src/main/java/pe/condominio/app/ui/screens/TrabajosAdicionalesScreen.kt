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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkHistory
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.condominio.app.data.model.TrabajoAdicional
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.formatearSoles
import pe.condominio.app.domain.puedeVerTrabajosAdicionales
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
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.AzulSuave
import pe.condominio.app.ui.theme.Primario
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

/**
 * "Mis trabajos adicionales": registro 100 % local del conserje en soles.
 * Vive en filesDir/conserje_privado.json, invisible para administración y residentes.
 */
@Composable
fun TrabajosAdicionalesScreen(viewModel: CondominioViewModel, sesion: Usuario) {
    val context = LocalContext.current
    if (!sesion.rol.puedeVerTrabajosAdicionales()) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            AppCard {
                EmptyState("Módulo privado del conserje.", icono = Icons.Rounded.WorkHistory)
            }
        }
        return
    }

    val privado by viewModel.privado.collectAsStateWithLifecycle()
    val trabajos = remember(privado.trabajos) { privado.trabajos.sortedByDescending { it.id } }
    val mesActual = Fechas.hoy().take(7)
    val trabajosDelMes = trabajos.filter { it.fecha.trim().take(7) == mesActual }
    val totalMes = trabajosDelMes.sumOf { it.monto }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var detalleId by remember { mutableStateOf<Long?>(null) }

    var descripcion by rememberSaveable { mutableStateOf("") }
    var deptoCliente by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var notas by rememberSaveable { mutableStateOf("") }
    var monto by rememberSaveable { mutableStateOf("") }

    fun abrirFormulario() {
        descripcion = ""
        deptoCliente = ""
        fecha = Fechas.hoy()
        notas = ""
        monto = ""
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
                    titulo = "Mis trabajos adicionales",
                    icono = Icons.Rounded.WorkHistory,
                    subtitulo = "Trabajos extra que haces fuera de tus funciones, con lo que ganas en soles. " +
                        "Registro 100 % privado y local: no se envía al edificio ni lo ve administración.",
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AppCard {
                    Text(
                        text = "Total ganado del mes · $mesActual",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatearSoles(totalMes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Primario,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${trabajosDelMes.size} trabajo(s) este mes",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.weight(1f),
                        )
                        StatusPill(
                            texto = "${trabajos.size} en total",
                            tipo = EstadoPill.NEUTRAL,
                        )
                    }
                }
            }

            if (trabajos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Aún no registras trabajos adicionales. Usa + Trabajo para agregar el primero.",
                            icono = Icons.Rounded.WorkHistory,
                        )
                    }
                }
            }

            itemsIndexed(trabajos, key = { _, trabajo -> trabajo.id }) { _, trabajo ->
                AdminGridCard(
                    titulo = trabajo.descripcion,
                    subtitulo = "Depto. / Cliente: ${trabajo.deptoCliente.ifBlank { "—" }}",
                    detalle = trabajo.notas.takeIf { it.isNotBlank() },
                    fecha = "Fecha: ${trabajo.fecha.ifBlank { "—" }}",
                    estado = formatearSoles(trabajo.monto),
                    estadoTipo = EstadoPill.OK,
                    icono = Icons.Rounded.WorkHistory,
                    resaltado = trabajo.fecha.trim().take(7) == mesActual,
                    onClick = { detalleId = trabajo.id },
                )
            }
        }

        AdminFab(
            texto = "Trabajo",
            onClick = { abrirFormulario() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    if (mostrarFormulario) {
        AdminFormSheet(
            titulo = "Registrar trabajo adicional",
            onDismiss = { mostrarFormulario = false },
        ) {
            AppTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = "Trabajo realizado *",
                placeholder = "Ej. Instalación de repisa, gasfitería",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = deptoCliente,
                onValueChange = { deptoCliente = it },
                label = "Departamento / Cliente",
                placeholder = "Ej. Depto. 302, Sra. Pérez",
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = "Fecha (AAAA-MM-DD) *",
                    placeholder = Fechas.hoy(),
                    modifier = Modifier.weight(1.3f),
                )
                AppTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    label = "Monto ganado (S/) *",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = notas,
                onValueChange = { notas = it },
                label = "Notas",
                placeholder = "Detalles, materiales, acuerdo con el cliente…",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Guardar trabajo",
                onClick = {
                    val montoValor = monto.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
                    viewModel.agregarTrabajoAdicional(
                        descripcion,
                        deptoCliente,
                        fecha.trim(),
                        notas,
                        montoValor,
                    ) { ok ->
                        if (ok) {
                            mostrarFormulario = false
                            Toast.makeText(context, "Trabajo guardado (solo en tu teléfono)", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo guardar. Revisa la descripción, la fecha y el monto.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = descripcion.isNotBlank() && Fechas.esFechaValida(fecha) &&
                    (monto.trim().replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Este registro es estrictamente personal: se guarda solo en este dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
    }

    val indiceDetalle = detalleId?.let { id -> trabajos.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del trabajo adicional",
            itemCount = trabajos.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val trabajo = trabajos.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleTrabajo(
                trabajo = trabajo,
                onEliminar = {
                    viewModel.eliminarTrabajoAdicional(trabajo.id)
                    detalleId = null
                    Toast.makeText(context, "Trabajo eliminado", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }
}

@Composable
private fun DetalleTrabajo(
    trabajo: TrabajoAdicional,
    onEliminar: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = trabajo.descripcion, modifier = Modifier.weight(1f))
        StatusPill(texto = formatearSoles(trabajo.monto), tipo = EstadoPill.OK)
    }
    Spacer(Modifier.height(10.dp))
    AppCard {
        Text(
            text = "Monto ganado",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Text(
            text = formatearSoles(trabajo.monto),
            style = MaterialTheme.typography.headlineSmall,
            color = Primario,
            fontWeight = FontWeight.Bold,
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Depto. / Cliente", trabajo.deptoCliente.ifBlank { "—" })
    DetailRow("Fecha", trabajo.fecha.ifBlank { "—" })
    if (trabajo.notas.isNotBlank()) DetailRow("Notas", trabajo.notas)
    if (trabajo.creado.isNotBlank()) DetailRow("Registrado", trabajo.creado)

    DetailSeccion("Privacidad")
    Text(
        text = "Este trabajo vive únicamente en tu teléfono (conserje_privado.json). Administración y residentes no pueden verlo.",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )
    Spacer(Modifier.height(12.dp))
    SmallSecondaryButton(
        texto = "Eliminar trabajo",
        onClick = onEliminar,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
}
