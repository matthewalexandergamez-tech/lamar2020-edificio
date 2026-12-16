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
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeRegistrarVisitas
import pe.condominio.app.domain.visitasVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun VisitasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarVisitas()
    val visitas = data.visitasVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var visitante by rememberSaveable { mutableStateOf("") }
    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var motivo by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Visitas",
                subtitulo = "Registro de ingreso de visitantes.",
            )
        }

        if (puedeRegistrar) {
            item {
                FormCard("Registrar visita") {
                    AppTextField(
                        value = visitante,
                        onValueChange = { visitante = it },
                        label = "Visitante",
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
                        texto = "Guardar",
                        onClick = {
                            viewModel.registrarVisita(visitante, depto, motivo) { ok ->
                                if (ok) {
                                    visitante = ""
                                    motivo = ""
                                    Toast.makeText(context, "Visita registrada", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo registrar la visita", Toast.LENGTH_SHORT).show()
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
            item { AppCard { EmptyState("Sin visitas.") } }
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
                            text = "Depto. ${visita.depto}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = visita.motivo.ifBlank { "—" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = visita.fecha,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(visita.estado.label)
                }
            }
        }
    }
}
