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
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeConfirmarReservas
import pe.condominio.app.domain.reservasVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun ReservasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esPropietario = sesion.rol == Rol.PROPIETARIO
    val puedeConfirmar = sesion.rol.puedeConfirmarReservas()
    val reservas = data.reservasVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var area by rememberSaveable { mutableStateOf(Catalogos.areasComunes.first()) }
    var fecha by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var hora by rememberSaveable { mutableStateOf("17:00") }
    var depto by rememberSaveable {
        mutableStateOf(if (esPropietario) sesion.depto ?: "—" else departamentos.firstOrNull() ?: "101")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Reservas de áreas comunes",
                subtitulo = "Salón de usos múltiples, parrillas, etc.",
            )
        }

        item {
            FormCard("Nueva reserva") {
                SelectorField(
                    label = "Área",
                    selected = area,
                    options = Catalogos.areasComunes,
                    onSelect = { area = it },
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = "Fecha (AAAA-MM-DD)",
                    placeholder = Fechas.hoy(),
                )
                Spacer(Modifier.height(12.dp))
                if (esPropietario) {
                    SelectorField(
                        label = "Departamento",
                        selected = sesion.depto ?: "—",
                        options = listOf(sesion.depto ?: "—"),
                        onSelect = {},
                        enabled = false,
                    )
                } else {
                    SelectorField(
                        label = "Departamento",
                        selected = depto,
                        options = departamentos,
                        onSelect = { depto = it },
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = hora,
                    onValueChange = { hora = it },
                    label = "Hora (HH:MM)",
                    placeholder = "17:00",
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = "Solicitar reserva",
                    onClick = {
                        val deptoFinal = if (esPropietario) sesion.depto.orEmpty() else depto
                        viewModel.solicitarReserva(area, deptoFinal, fecha, hora) { ok ->
                            val mensaje = if (ok) {
                                "Reserva solicitada — espera confirmación"
                            } else {
                                "No se pudo solicitar la reserva. Revisa la fecha y hora (HH:MM)."
                            }
                            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = fecha.isNotBlank() && hora.isNotBlank() &&
                        (esPropietario || depto.isNotBlank()),
                )
            }
        }

        if (reservas.isEmpty()) {
            item { AppCard { EmptyState("Sin reservas.") } }
        }

        items(reservas, key = { it.id }) { reserva ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reserva.area,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Depto. ${reserva.depto}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${reserva.fecha} · ${reserva.hora}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(reserva.estado.label)
                }

                if (puedeConfirmar && reserva.estado == EstadoReserva.PENDIENTE) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallPrimaryButton(
                            texto = "Confirmar",
                            onClick = {
                                viewModel.cambiarEstadoReserva(reserva.id, EstadoReserva.CONFIRMADA) { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) "Actualizado: Confirmada" else "No se pudo actualizar la reserva",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        )
                        SmallSecondaryButton(
                            texto = "Cancelar",
                            onClick = {
                                viewModel.cambiarEstadoReserva(reserva.id, EstadoReserva.CANCELADA) { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) "Actualizado: Cancelada" else "No se pudo actualizar la reserva",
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
