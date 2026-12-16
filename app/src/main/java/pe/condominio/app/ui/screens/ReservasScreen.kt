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
import androidx.compose.material3.Switch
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
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.EstadoEntrega
import pe.condominio.app.data.model.EstadoReserva
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Reserva
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeConfirmarReservas
import pe.condominio.app.domain.puedeRegistrarEntregaReserva
import pe.condominio.app.domain.reservasVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FotosConQuitar
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun ReservasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esResidente = sesion.rol == Rol.PROPIETARIO || sesion.rol == Rol.INQUILINO
    val puedeConfirmar = sesion.rol.puedeConfirmarReservas()
    val puedeEntrega = sesion.rol.puedeRegistrarEntregaReserva()
    val reservas = data.reservasVisibles(sesion).sortedByDescending { it.id }
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }

    var area by rememberSaveable { mutableStateOf(Catalogos.areasComunes.first()) }
    var fecha by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var horaInicio by rememberSaveable { mutableStateOf("17:00") }
    var horaFin by rememberSaveable { mutableStateOf("22:00") }
    var solicitaLimpieza by rememberSaveable { mutableStateOf(false) }
    var depto by rememberSaveable {
        mutableStateOf(if (esResidente) sesion.depto ?: "—" else departamentos.firstOrNull() ?: "101")
    }
    var entregaAbierta by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Reservas de áreas comunes",
                subtitulo = "Solicita tu área, indica horario y si necesitas limpieza. Solo administración confirma.",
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
                if (esResidente) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        value = horaInicio,
                        onValueChange = { horaInicio = it },
                        label = "Hora inicio (HH:MM)",
                        placeholder = "17:00",
                        modifier = Modifier.weight(1f),
                    )
                    AppTextField(
                        value = horaFin,
                        onValueChange = { horaFin = it },
                        label = "Hora fin (HH:MM)",
                        placeholder = "22:00",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Solicita limpieza",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Conserjería hará la verificación post-uso.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    Switch(
                        checked = solicitaLimpieza,
                        onCheckedChange = { solicitaLimpieza = it },
                    )
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = "Solicitar reserva",
                    onClick = {
                        val deptoFinal = if (esResidente) sesion.depto.orEmpty() else depto
                        viewModel.solicitarReserva(
                            area,
                            deptoFinal,
                            fecha,
                            horaInicio,
                            horaFin,
                            solicitaLimpieza,
                        ) { ok ->
                            val mensaje = if (ok) {
                                "Reserva solicitada — espera confirmación"
                            } else {
                                "No se pudo solicitar. Revisa fecha y horas (HH:MM, fin mayor que inicio)."
                            }
                            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = fecha.isNotBlank() && horaInicio.isNotBlank() && horaFin.isNotBlank() &&
                        (esResidente || depto.isNotBlank()),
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
                            text = "${reserva.fecha} · ${reserva.hora}" +
                                if (reserva.horaFin.isNotBlank()) "–${reserva.horaFin}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        if (reserva.solicitaLimpieza) {
                            Text(
                                text = "🧽 Solicita limpieza",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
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

                reserva.estadoEntrega?.let { entrega ->
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Borde)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Acta de entrega post-uso",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusPill(
                        texto = entrega.label,
                        tipo = if (entrega == EstadoEntrega.LIMPIO_CONFORME) {
                            pe.condominio.app.ui.components.EstadoPill.OK
                        } else {
                            pe.condominio.app.ui.components.EstadoPill.PENDIENTE
                        },
                    )
                    if (reserva.observacionesEntrega.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = reserva.observacionesEntrega,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoSecundario,
                        )
                    }
                    val detalle = listOfNotNull(
                        reserva.entregaReportadaPor,
                        reserva.entregaEl,
                    ).joinToString(" · ")
                    if (detalle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Reportado por: $detalle",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    if (reserva.fotosEntrega.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            reserva.fotosEntrega.forEach { foto ->
                                FotoThumb(
                                    archivo = foto.archivo,
                                    tamano = 64.dp,
                                    onClick = { lightbox = foto.archivo },
                                )
                            }
                        }
                    }
                }

                if (puedeEntrega && reserva.estado == EstadoReserva.CONFIRMADA) {
                    Spacer(Modifier.height(10.dp))
                    if (entregaAbierta == reserva.id) {
                        HorizontalDivider(color = Borde)
                        Spacer(Modifier.height(10.dp))
                        EntregaForm(
                            reserva = reserva,
                            viewModel = viewModel,
                            onLightbox = { lightbox = it },
                            onCancelar = { entregaAbierta = null },
                            onGuardado = { entregaAbierta = null },
                        )
                    } else {
                        SmallSecondaryButton(
                            texto = if (reserva.estadoEntrega == null) {
                                "Registrar entrega / verificación"
                            } else {
                                "Actualizar entrega"
                            },
                            onClick = { entregaAbierta = reserva.id },
                        )
                    }
                }
            }
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun EntregaForm(
    reserva: Reserva,
    viewModel: CondominioViewModel,
    onLightbox: (String) -> Unit,
    onCancelar: () -> Unit,
    onGuardado: () -> Unit,
) {
    val context = LocalContext.current
    var estadoEntrega by rememberSaveable(reserva.id) {
        mutableStateOf(reserva.estadoEntrega ?: EstadoEntrega.LIMPIO_CONFORME)
    }
    var observaciones by rememberSaveable(reserva.id) {
        mutableStateOf(reserva.observacionesEntrega)
    }
    var fotos by remember(reserva.id) { mutableStateOf(listOf<FotoIncidencia>()) }

    val picker = rememberFotoPicker(viewModel) { nueva -> fotos = fotos + nueva }

    Text(
        text = "Verificación de entrega",
        style = MaterialTheme.typography.titleSmall,
        color = TextoPrincipal,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    SelectorField(
        label = "Estado del área",
        selected = estadoEntrega.label,
        options = EstadoEntrega.entries.map { it.label },
        onSelect = { elegido ->
            estadoEntrega = EstadoEntrega.entries.firstOrNull { it.label == elegido }
                ?: EstadoEntrega.LIMPIO_CONFORME
        },
    )
    Spacer(Modifier.height(10.dp))
    AppTextField(
        value = observaciones,
        onValueChange = { observaciones = it },
        label = "Observaciones",
        placeholder = "Ej. Parrilla limpia, se dejó carbón.",
        singleLine = false,
        minLines = 2,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = "Fotos del área post-uso",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )
    Spacer(Modifier.height(6.dp))
    FotoPickerButtons(picker)
    if (fotos.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        FotosConQuitar(
            fotos = fotos,
            onQuitar = { quitada -> fotos = fotos.filterNot { it.archivo == quitada.archivo } },
            onAbrir = onLightbox,
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallPrimaryButton(
            texto = "Guardar verificación",
            onClick = {
                viewModel.registrarEntregaReserva(reserva.id, estadoEntrega, fotos, observaciones) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Entrega registrada" else "No se pudo registrar la entrega",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (ok) onGuardado()
                }
            },
            enabled = !picker.procesando,
        )
        SmallSecondaryButton(
            texto = "Cerrar",
            onClick = onCancelar,
        )
    }
    Spacer(Modifier.height(4.dp))
}
