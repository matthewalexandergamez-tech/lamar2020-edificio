package pe.condominio.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.FireExtinguisher
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.MantenimientoDetalle
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.alertaExtintores
import pe.condominio.app.domain.mantenimientosDetalleVisibles
import pe.condominio.app.domain.puedeRegistrarMantenimientoDetalle
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AdminFab
import pe.condominio.app.ui.components.AdminFormSheet
import pe.condominio.app.ui.components.AdminGridCard
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.Pendiente
import pe.condominio.app.ui.theme.PendienteFondo
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

private const val SERVICIO_EXTINTORES = "EXTINTORES_RECARGA"
private const val SERVICIO_CAMARAS = "CAMARAS_VIGILANCIA"

private val tiposExtintor = listOf("PQS ABC", "CO2", "Agua", "Espuma", "Clase K")

@Composable
fun MantenimientosTecnicosScreen(
    data: AppData,
    sesion: Usuario,
    viewModel: CondominioViewModel,
) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarMantenimientoDetalle()
    val historial = remember(data.mantenimientosDetalle, sesion) {
        data.mantenimientosDetalleVisibles(sesion)
            .sortedWith(compareByDescending<MantenimientoDetalle> { it.fecha }.thenByDescending { it.id })
    }
    val mesActual = remember { Fechas.hoy().take(7) }
    val conteoMes = remember(historial, mesActual) {
        historial.filter { it.fecha.startsWith(mesActual) }.groupingBy { it.servicio }.eachCount()
    }
    val alerta = remember(data.mantenimientosDetalle) { data.alertaExtintores() }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var servicioCodigo by rememberSaveable { mutableStateOf(Catalogos.mantenimientosTecnicos.first().servicio) }
    var fecha by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var detalle by rememberSaveable { mutableStateOf("") }
    var extintorKg by rememberSaveable { mutableStateOf("10") }
    var extintorTipo by rememberSaveable { mutableStateOf(tiposExtintor.first()) }
    var extintorUbicacion by rememberSaveable { mutableStateOf("") }
    var proximaRecarga by rememberSaveable { mutableStateOf(Fechas.hoyMasDias(365)) }
    val estadosCamaras = remember { mutableStateMapOf<String, String>() }

    val servicioSeleccionado = Catalogos.mantenimientosTecnicos
        .firstOrNull { it.servicio == servicioCodigo } ?: Catalogos.mantenimientosTecnicos.first()

    fun abrirFormulario(codigo: String) {
        servicioCodigo = codigo
        fecha = Fechas.hoy()
        detalle = ""
        extintorKg = "10"
        extintorTipo = tiposExtintor.first()
        extintorUbicacion = ""
        proximaRecarga = Fechas.hoyMasDias(365)
        estadosCamaras.clear()
        Catalogos.camarasVigilancia.forEach { camara -> estadosCamaras[camara] = "OK" }
        mostrarFormulario = true
    }

    val categorias = remember { Catalogos.mantenimientosTecnicos.map { it.categoria }.distinct() }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenHeader(
                    titulo = "Mantenimientos técnicos",
                    icono = Icons.Rounded.BuildCircle,
                    subtitulo = if (puedeRegistrar) {
                        "Registra visitas técnicas por servicio. El contador mensual queda disponible para el reporte a administración."
                    } else {
                        "Reporte de visitas técnicas y contador mensual por servicio enviado por conserjería."
                    },
                )
            }

            if (alerta != null) {
                item {
                    AppCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "⚠ Alerta de extintores",
                                style = MaterialTheme.typography.titleSmall,
                                color = Pendiente,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Próxima recarga: ${alerta.proximaRecarga} · ${alerta.detalle.ifBlank { "Extintor" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextoPrincipal,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "La recarga está vencida o vence dentro de los próximos 30 días.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Catálogo de servicios · visitas de ${mesActual}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }

            categorias.forEach { categoria ->
                val servicios = Catalogos.mantenimientosTecnicos.filter { it.categoria == categoria }
                item(key = "cat-$categoria") {
                    Text(
                        text = categoria,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(servicios, key = { "srv-${it.servicio}" }) { servicio ->
                    val totalMes = conteoMes[servicio.servicio] ?: 0
                    AdminGridCard(
                        titulo = servicio.label,
                        subtitulo = "Visitas este mes: $totalMes",
                        detalle = if (puedeRegistrar) "Toca para registrar una visita técnica" else "Solo lectura",
                        estado = totalMes.toString(),
                        estadoTipo = if (totalMes > 0) EstadoPill.OK else EstadoPill.NEUTRAL,
                        icono = when {
                            servicio.categoria.contains("Piscina") -> Icons.Rounded.Pool
                            servicio.categoria.contains("Cámaras") -> Icons.Rounded.Videocam
                            servicio.categoria.contains("Extintores") -> Icons.Rounded.FireExtinguisher
                            else -> Icons.Rounded.BuildCircle
                        },
                        resaltado = servicio.servicio == SERVICIO_EXTINTORES && alerta != null,
                        onClick = {
                            if (puedeRegistrar) abrirFormulario(servicio.servicio)
                        },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Historial de visitas técnicas (${historial.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        texto = "${conteoMes.values.sum()} este mes",
                        tipo = EstadoPill.NEUTRAL,
                    )
                }
            }

            if (historial.isEmpty()) {
                item {
                    AppCard {
                        EmptyState(
                            "Aún no hay visitas técnicas registradas.",
                            icono = Icons.Rounded.BuildCircle,
                        )
                    }
                }
            } else {
                items(historial, key = { "hist-${it.id}" }) { item ->
                    val etiqueta = Catalogos.mantenimientosTecnicos
                        .firstOrNull { it.servicio == item.servicio }?.label ?: item.servicio
                    AppCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = etiqueta,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.categoria,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (item.detalle.isNotBlank()) {
                                Text(
                                    text = item.detalle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextoPrincipal,
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                text = "Visita: ${item.fecha}" +
                                    if (item.registradoPor.isNotBlank()) " · ${item.registradoPor}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                            if (item.proximaRecarga.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Próxima recarga: ${item.proximaRecarga}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.servicio == SERVICIO_EXTINTORES) Pendiente else TextoSecundario,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (puedeRegistrar) {
            AdminFab(
                texto = "Visita",
                onClick = { abrirFormulario(servicioCodigo) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }
    }

    if (mostrarFormulario && puedeRegistrar) {
        AdminFormSheet(
            titulo = "Registrar visita técnica",
            onDismiss = { mostrarFormulario = false },
        ) {
            SelectorField(
                label = "Servicio técnico *",
                selected = servicioSeleccionado.label,
                options = Catalogos.mantenimientosTecnicos.map { it.label },
                onSelect = { label ->
                    Catalogos.mantenimientosTecnicos.firstOrNull { it.label == label }?.let {
                        servicioCodigo = it.servicio
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = servicioSeleccionado.categoria,
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = fecha,
                onValueChange = { fecha = it },
                label = "Fecha de la visita (AAAA-MM-DD) *",
                placeholder = Fechas.hoy(),
            )
            Spacer(Modifier.height(12.dp))

            when (servicioSeleccionado.servicio) {
                SERVICIO_CAMARAS -> {
                    Text(
                        text = "Estado individual de cada cámara y del DVR *",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Catalogos.camarasVigilancia.forEach { camara ->
                        SelectorField(
                            label = camara,
                            selected = estadosCamaras[camara] ?: "OK",
                            options = Catalogos.estadosCamara,
                            onSelect = { estado -> estadosCamaras[camara] = estado },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    AppTextField(
                        value = detalle,
                        onValueChange = { detalle = it },
                        label = "Observaciones de la visita (opcional)",
                        placeholder = "Ej. Se limpiaron lentes y se ajustó enfoque",
                        singleLine = false,
                        minLines = 2,
                    )
                }

                SERVICIO_EXTINTORES -> {
                    AppTextField(
                        value = extintorKg,
                        onValueChange = { texto ->
                            extintorKg = texto.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = "Capacidad del extintor (kg) *",
                        placeholder = "Ej. 10",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Tipo de extintor *",
                        selected = extintorTipo,
                        options = tiposExtintor,
                        onSelect = { extintorTipo = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = extintorUbicacion,
                        onValueChange = { extintorUbicacion = it },
                        label = "Ubicación del extintor (opcional)",
                        placeholder = "Ej. Hall principal / Cochera",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = proximaRecarga,
                        onValueChange = { proximaRecarga = it },
                        label = "Fecha próxima recarga (AAAA-MM-DD) *",
                        placeholder = Fechas.hoyMasDias(365),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Se mostrará una alerta en el módulo cuando la próxima recarga esté vencida o dentro de 30 días.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }

                else -> {
                    AppTextField(
                        value = detalle,
                        onValueChange = { detalle = it },
                        label = "Detalle del trabajo / observaciones (opcional)",
                        placeholder = "Trabajo realizado, repuestos, proveedor…",
                        singleLine = false,
                        minLines = 3,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Guardar visita técnica",
                onClick = {
                    val detalleFinal = when (servicioSeleccionado.servicio) {
                        SERVICIO_CAMARAS -> {
                            val estados = Catalogos.camarasVigilancia.joinToString(" · ") { camara ->
                                "$camara: ${estadosCamaras[camara] ?: "OK"}"
                            }
                            if (detalle.isBlank()) estados else "$estados · Obs.: ${detalle.trim()}"
                        }
                        SERVICIO_EXTINTORES -> {
                            val base = "Extintor ${extintorKg.trim()} kg · $extintorTipo"
                            if (extintorUbicacion.isBlank()) base else "$base · ${extintorUbicacion.trim()}"
                        }
                        else -> detalle.trim()
                    }
                    val proxima = if (servicioSeleccionado.servicio == SERVICIO_EXTINTORES) {
                        proximaRecarga.trim()
                    } else {
                        ""
                    }
                    viewModel.registrarMantenimientoDetalle(
                        categoria = servicioSeleccionado.categoria,
                        servicio = servicioSeleccionado.servicio,
                        detalle = detalleFinal,
                        fecha = fecha.trim(),
                        proximaRecarga = proxima,
                    ) { ok ->
                        if (ok) {
                            mostrarFormulario = false
                            Toast.makeText(context, "Visita técnica registrada", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo guardar. Revisa la fecha, capacidad y próxima recarga.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = Fechas.esFechaValida(fecha) &&
                    (servicioSeleccionado.servicio != SERVICIO_EXTINTORES ||
                        (extintorKg.trim().replace(',', '.').toDoubleOrNull()?.let { it > 0 } == true &&
                            Fechas.esFechaValida(proximaRecarga))),
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
