package pe.condominio.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OutdoorGrill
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
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FotosConQuitar
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

@Composable
fun ReservasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esResidente = sesion.rol == Rol.PROPIETARIO || sesion.rol == Rol.INQUILINO
    val puedeConfirmar = sesion.rol.puedeConfirmarReservas()
    val puedeEntrega = sesion.rol.puedeRegistrarEntregaReserva()
    val todas = data.reservasVisibles(sesion)
    // El conserje ve las reservas confirmadas para hacer el cierre tras la inspección.
    val reservas = remember(todas, sesion.rol) {
        (if (sesion.rol == Rol.CONSERJE) {
            todas.filter { it.estado == EstadoReserva.CONFIRMADA }
        } else {
            todas
        }).sortedByDescending { it.id }
    }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var reservaEntregaId by remember { mutableStateOf<Long?>(null) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    // Solicitud (propietario / inquilino). Catálogo limitado a Parrilla / Azotea.
    val area = Catalogos.areasComunes.first()
    var fecha by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var horaInicio by rememberSaveable { mutableStateOf("17:00") }
    var horaFin by rememberSaveable { mutableStateOf("22:00") }
    var solicitaLimpieza by rememberSaveable { mutableStateOf(false) }

    fun abrirFormulario() {
        fecha = Fechas.hoy()
        horaInicio = "17:00"
        horaFin = "22:00"
        solicitaLimpieza = false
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
                    titulo = "Reservas · Parrilla / Azotea",
                    icono = Icons.Rounded.OutdoorGrill,
                    subtitulo = when (sesion.rol) {
                        Rol.ADMIN -> "Solo administración aprueba o rechaza solicitudes. Toca una tarjeta para revisar y decidir."
                        Rol.CONSERJE -> "Reservas confirmadas. Toca una tarjeta para registrar el cierre tras la inspección con fotos."
                        else -> "Solicita la Parrilla / Azotea con horario y si requieres limpieza. Administración confirma; toca una tarjeta para ver el detalle."
                    },
                )
            }

            if (reservas.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            when (sesion.rol) {
                                Rol.CONSERJE -> "No hay reservas confirmadas por inspeccionar."
                                else -> "Sin reservas registradas."
                            },
                            icono = Icons.Rounded.OutdoorGrill,
                        )
                    }
                }
            }

            itemsIndexed(reservas, key = { _, reserva -> reserva.id }) { _, reserva ->
                val (estadoTexto, estadoTipo) = when (reserva.estado) {
                    EstadoReserva.PENDIENTE -> "Pendiente" to EstadoPill.PENDIENTE
                    EstadoReserva.CONFIRMADA -> if (reserva.estadoEntrega != null) {
                        "Confirmada · Cerrada" to EstadoPill.OK
                    } else {
                        "Confirmada" to EstadoPill.OK
                    }
                    EstadoReserva.CANCELADA -> "Rechazada" to EstadoPill.CANCELADO
                }
                val resaltado = when {
                    puedeConfirmar -> reserva.estado == EstadoReserva.PENDIENTE
                    sesion.rol == Rol.CONSERJE -> reserva.estado == EstadoReserva.CONFIRMADA &&
                        reserva.estadoEntrega == null
                    else -> reserva.estado == EstadoReserva.PENDIENTE
                }
                AdminGridCard(
                    titulo = reserva.area,
                    subtitulo = "Depto. ${reserva.depto}" +
                        if (reserva.solicitaLimpieza) " · Solicita limpieza" else "",
                    detalle = "Horario: ${reserva.hora}" +
                        if (reserva.horaFin.isNotBlank()) "–${reserva.horaFin}" else "",
                    fecha = reserva.fecha,
                    estado = estadoTexto,
                    estadoTipo = estadoTipo,
                    fotoArchivo = reserva.fotosEntrega.firstOrNull()?.archivo,
                    icono = Icons.Rounded.OutdoorGrill,
                    resaltado = resaltado,
                    onClick = { detalleId = reserva.id },
                )
            }
        }

        if (esResidente) {
            AdminFab(
                texto = "Reserva",
                onClick = { abrirFormulario() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario && esResidente) {
        AdminFormSheet(
            titulo = "Solicitar reserva",
            onDismiss = { mostrarFormulario = false },
        ) {
            SelectorField(
                label = "Área común",
                selected = area,
                options = Catalogos.areasComunes,
                onSelect = {},
                enabled = false,
            )
            Spacer(Modifier.height(12.dp))
            DetailRow("Departamento", sesion.depto ?: "—")
            Spacer(Modifier.height(8.dp))
            AppTextField(
                value = fecha,
                onValueChange = { fecha = it },
                label = "Fecha (AAAA-MM-DD) *",
                placeholder = Fechas.hoy(),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = horaInicio,
                    onValueChange = { horaInicio = it },
                    label = "Hora inicio (HH:MM) *",
                    placeholder = "17:00",
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = horaFin,
                    onValueChange = { horaFin = it },
                    label = "Hora fin (HH:MM) *",
                    placeholder = "22:00",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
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
                        text = "Conserjería hará la verificación post-uso con fotos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
                Switch(
                    checked = solicitaLimpieza,
                    onCheckedChange = { solicitaLimpieza = it },
                )
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Solicitar reserva",
                onClick = {
                    viewModel.solicitarReserva(
                        area,
                        sesion.depto.orEmpty(),
                        fecha.trim(),
                        horaInicio.trim(),
                        horaFin.trim(),
                        solicitaLimpieza,
                    ) { ok ->
                        if (ok) {
                            mostrarFormulario = false
                            Toast.makeText(
                                context,
                                "Reserva solicitada — espera confirmación de administración",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo solicitar. Revisa la fecha y las horas (HH:MM, fin mayor que inicio).",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = Fechas.esFechaValida(fecha) && horaInicio.isNotBlank() &&
                    horaFin.isNotBlank() && !sesion.depto.isNullOrBlank(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val reservaEntrega = reservaEntregaId?.let { id -> data.reservas.firstOrNull { it.id == id } }
    if (reservaEntrega != null && puedeEntrega) {
        FormularioEntregaReserva(
            reserva = reservaEntrega,
            viewModel = viewModel,
            onLightbox = { lightbox = it },
            onDismiss = { reservaEntregaId = null },
            onGuardado = { reservaEntregaId = null },
        )
    }

    val indiceDetalle = detalleId?.let { id -> reservas.indexOfFirst { it.id == id } } ?: -1
    if (indiceDetalle >= 0) {
        DetailPagerSheet(
            titulo = "Detalle de reserva",
            itemCount = reservas.size,
            initialIndex = indiceDetalle,
            onDismiss = { detalleId = null },
        ) { indice ->
            val reserva = reservas.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleReserva(
                reserva = reserva,
                puedeConfirmar = puedeConfirmar,
                puedeEntrega = puedeEntrega,
                onLightbox = { lightbox = it },
                onAprobar = {
                    viewModel.cambiarEstadoReserva(reserva.id, EstadoReserva.CONFIRMADA) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Reserva confirmada" else "No se pudo confirmar la reserva",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onRechazar = {
                    viewModel.cambiarEstadoReserva(reserva.id, EstadoReserva.CANCELADA) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Reserva rechazada" else "No se pudo rechazar la reserva",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onCerrarInspeccion = {
                    detalleId = null
                    reservaEntregaId = reserva.id
                },
            )
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun DetalleReserva(
    reserva: Reserva,
    puedeConfirmar: Boolean,
    puedeEntrega: Boolean,
    onLightbox: (String) -> Unit,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit,
    onCerrarInspeccion: () -> Unit,
) {
    val estadoTexto = when (reserva.estado) {
        EstadoReserva.PENDIENTE -> "Pendiente"
        EstadoReserva.CONFIRMADA -> "Confirmada"
        EstadoReserva.CANCELADA -> "Rechazada"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = reserva.area, modifier = Modifier.weight(1f))
        StatusPill(texto = estadoTexto)
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Departamento", reserva.depto)
    DetailRow("Fecha", reserva.fecha)
    DetailRow(
        "Horario",
        "${reserva.hora}" + if (reserva.horaFin.isNotBlank()) "–${reserva.horaFin}" else "",
    )
    DetailRow("Limpieza", if (reserva.solicitaLimpieza) "Sí, solicita limpieza" else "No solicita")

    if (puedeConfirmar && reserva.estado == EstadoReserva.PENDIENTE) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallPrimaryButton(
                texto = "Aprobar / Confirmar",
                onClick = onAprobar,
                modifier = Modifier.weight(1f),
            )
            SmallSecondaryButton(
                texto = "Rechazar",
                onClick = onRechazar,
                modifier = Modifier.weight(1f),
            )
        }
    }

    val entrega = reserva.estadoEntrega
    if (entrega != null) {
        DetailSeccion("Acta de cierre post-uso")
        StatusPill(
            texto = entrega.label,
            tipo = if (entrega == EstadoEntrega.LIMPIO_CONFORME) EstadoPill.OK else EstadoPill.PENDIENTE,
        )
        if (reserva.observacionesEntrega.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = reserva.observacionesEntrega,
                style = MaterialTheme.typography.bodyMedium,
                color = TextoPrincipal,
            )
        }
        val detalle = listOfNotNull(
            reserva.entregaReportadaPor,
            reserva.entregaEl?.let { Fechas.aFechaHoraVisible(it) },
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                reserva.fotosEntrega.forEach { foto ->
                    FotoThumb(
                        archivo = foto.archivo,
                        tamano = 72.dp,
                        onClick = { onLightbox(foto.archivo) },
                    )
                }
            }
        }
    }

    if (puedeEntrega && reserva.estado == EstadoReserva.CONFIRMADA) {
        DetailSeccion("Inspección de conserjería")
        Text(
            text = "Verifica el estado del área al terminar la reserva y adjunta fotos como evidencia del cierre.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            texto = if (entrega == null) {
                "Registrar cierre con inspección y fotos"
            } else {
                "Actualizar inspección y fotos"
            },
            onClick = onCerrarInspeccion,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FormularioEntregaReserva(
    reserva: Reserva,
    viewModel: CondominioViewModel,
    onLightbox: (String) -> Unit,
    onDismiss: () -> Unit,
    onGuardado: () -> Unit,
) {
    val context = LocalContext.current
    var estadoEntrega by rememberSaveable(reserva.id) {
        mutableStateOf(reserva.estadoEntrega ?: EstadoEntrega.LIMPIO_CONFORME)
    }
    var observaciones by rememberSaveable(reserva.id) {
        mutableStateOf(reserva.observacionesEntrega)
    }
    var fotosNuevas by remember(reserva.id) { mutableStateOf(listOf<FotoIncidencia>()) }
    val picker = rememberFotoPicker(viewModel) { nueva -> fotosNuevas = fotosNuevas + nueva }

    AdminFormSheet(
        titulo = "Cierre post-uso · ${reserva.area} (Depto. ${reserva.depto})",
        onDismiss = onDismiss,
    ) {
        SelectorField(
            label = "Estado del área tras la inspección",
            selected = estadoEntrega.label,
            options = EstadoEntrega.entries.map { it.label },
            onSelect = { elegido ->
                estadoEntrega = EstadoEntrega.entries.firstOrNull { it.label == elegido }
                    ?: EstadoEntrega.LIMPIO_CONFORME
            },
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(
            value = observaciones,
            onValueChange = { observaciones = it },
            label = "Observaciones de la inspección",
            placeholder = "Ej. Parrilla limpia, se recogió carbón y basura.",
            singleLine = false,
            minLines = 2,
        )
        if (reserva.fotosEntrega.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Fotos ya registradas (${reserva.fotosEntrega.size})",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                reserva.fotosEntrega.forEach { foto ->
                    FotoThumb(
                        archivo = foto.archivo,
                        tamano = 64.dp,
                        onClick = { onLightbox(foto.archivo) },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Fotos nuevas de la inspección (obligatorias para el cierre)",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(6.dp))
        FotoPickerButtons(picker)
        if (fotosNuevas.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FotosConQuitar(
                fotos = fotosNuevas,
                onQuitar = { quitada ->
                    fotosNuevas = fotosNuevas.filterNot { it.archivo == quitada.archivo }
                },
                onAbrir = onLightbox,
            )
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            texto = "Guardar cierre",
            onClick = {
                viewModel.registrarEntregaReserva(
                    reserva.id,
                    estadoEntrega,
                    fotosNuevas,
                    observaciones.trim(),
                ) { ok ->
                    if (ok) {
                        Toast.makeText(context, "Cierre registrado", Toast.LENGTH_SHORT).show()
                        onGuardado()
                    } else {
                        Toast.makeText(
                            context,
                            "No se pudo registrar el cierre. Adjunta al menos una foto.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !picker.procesando &&
                (fotosNuevas.isNotEmpty() || reserva.fotosEntrega.isNotEmpty() ||
                    reserva.estadoEntrega != null),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "El cierre queda registrado con tu nombre, fecha y hora. Se recomienda adjuntar foto del área inspeccionada.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
        )
        Spacer(Modifier.height(8.dp))
    }
}
