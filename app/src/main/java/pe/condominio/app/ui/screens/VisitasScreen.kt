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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.EstadoAcceso
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoAcceso
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.visitasVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun VisitasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarVisitas()
    val visitas = data.visitasVisibles(sesion).sortedWith(
        compareByDescending<pe.condominio.app.data.model.Visita> { it.estado == EstadoAcceso.EN_EDIFICIO }
            .thenByDescending { it.id },
    )
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var visitante by rememberSaveable { mutableStateOf("") }
    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var motivo by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf(TipoAcceso.VISITA_RESIDENTE) }

    val dentro = visitas.count { it.estado == EstadoAcceso.EN_EDIFICIO }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Accesos y visitas",
                subtitulo = "Ingresos de visitas residentes y servicios técnicos. Ahora dentro: $dentro.",
            )
        }

        if (puedeRegistrar) {
            item {
                FormCard("Registrar ingreso") {
                    AppTextField(
                        value = visitante,
                        onValueChange = { visitante = it },
                        label = if (tipo == TipoAcceso.VISITA_RESIDENTE) "Visitante" else "Servicio / técnico",
                        placeholder = if (tipo == TipoAcceso.VISITA_RESIDENTE) "Nombre de la visita" else "Ej. Gasfitería López",
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Tipo de acceso",
                        selected = tipo.label,
                        options = TipoAcceso.entries.map { it.label },
                        onSelect = { elegido ->
                            tipo = TipoAcceso.entries.firstOrNull { it.label == elegido }
                                ?: TipoAcceso.VISITA_RESIDENTE
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Departamento",
                        selected = depto,
                        options = departamentos,
                        onSelect = { depto = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = motivo,
                        onValueChange = { motivo = it },
                        label = "Motivo",
                        placeholder = "Opcional",
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Registrar ingreso",
                        onClick = {
                            viewModel.registrarVisita(visitante, depto, motivo, tipo) { ok ->
                                if (ok) {
                                    visitante = ""
                                    motivo = ""
                                    Toast.makeText(context, "Ingreso registrado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo registrar el ingreso", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = visitante.isNotBlank(),
                    )
                }
            }
        }

        if (visitas.isEmpty()) {
            item { AppCard { EmptyState("Sin accesos registrados.") } }
        }

        items(visitas, key = { it.id }) { visita ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = visita.visitante,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Depto. ${visita.depto} · ${visita.tipo.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (visita.motivo.isNotBlank()) {
                            Text(
                                text = visita.motivo,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextoSecundario,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ingreso: ${visita.horaIngreso.ifBlank { visita.fecha }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        visita.horaSalida?.let { salida ->
                            Text(
                                text = "Salida: $salida",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                    }
                    StatusPill(
                        texto = visita.estado.label,
                        tipo = if (visita.estado == EstadoAcceso.EN_EDIFICIO) EstadoPill.PENDIENTE else EstadoPill.OK,
                    )
                }

                if (visita.estado == EstadoAcceso.EN_EDIFICIO) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "⚠ Sigue dentro del edificio",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (puedeRegistrar) {
                        Spacer(Modifier.height(10.dp))
                        SmallSecondaryButton(
                            texto = "Marcar salida",
                            onClick = {
                                viewModel.marcarSalida(visita.id) { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) "Salida registrada" else "No se pudo marcar la salida",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
