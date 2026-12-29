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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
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
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.RoleBadge
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SecondaryButton
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.CsvExporter
import pe.condominio.app.util.Fechas

@Composable
fun BitacoraScreen(data: AppData, @Suppress("UNUSED_PARAMETER") sesion: Usuario) {
    val context = LocalContext.current

    var tipo by rememberSaveable { mutableStateOf("Todos") }
    var fechaFiltro by rememberSaveable { mutableStateOf("") }

    val tipos = remember(data.eventos) {
        listOf("Todos") + data.eventos.map { it.tipo }.distinct()
    }

    val filtrados = data.eventos.filter { evento ->
        val coincideTipo = tipo == "Todos" || evento.tipo == tipo
        val coincideFecha = fechaFiltro.isBlank() || evento.fecha.take(10) == fechaFiltro.trim()
        coincideTipo && coincideFecha
    }.sortedByDescending { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Bitácora de auditoría",
                icono = Icons.Rounded.History,
                subtitulo = "Registro automático de cada acción. Solo visible para el administrador.",
            )
        }

        item {
            FormCard("Filtros") {
                SelectorField(
                    label = "Tipo de evento",
                    selected = tipo,
                    options = tipos,
                    onSelect = { tipo = it },
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = fechaFiltro,
                    onValueChange = { fechaFiltro = it },
                    label = "Fecha (opcional, AAAA-MM-DD)",
                    placeholder = Fechas.hoy(),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SecondaryButton(
                        texto = "Limpiar",
                        onClick = {
                            tipo = "Todos"
                            fechaFiltro = ""
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PrimaryButton(
                        texto = "Exportar CSV",
                        onClick = {
                            if (!CsvExporter.compartir(context, filtrados)) {
                                Toast.makeText(
                                    context,
                                    "No se pudo generar el archivo CSV",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            Text(
                text = "${filtrados.size} evento(s)",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }

        if (filtrados.isEmpty()) {
            item {
                AppCard {
                    EmptyState("No hay eventos que coincidan con el filtro.", icono = Icons.Rounded.History)
                }
            }
        }

        items(filtrados, key = { it.id }) { evento ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = evento.fecha,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = evento.actor,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(6.dp))
                            RoleBadge(evento.rol)
                        }
                    }
                    StatusPill(texto = evento.tipo, tipo = EstadoPill.PENDIENTE)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = evento.detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoPrincipal,
                )
            }
        }
    }
}
