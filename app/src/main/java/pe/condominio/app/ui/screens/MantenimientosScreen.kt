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
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.WaterDrop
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
import pe.condominio.app.data.model.AlarmaRapida
import pe.condominio.app.data.model.MantenimientoProgramado
import pe.condominio.app.data.model.TipoMantenimiento
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeVerMantenimientos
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
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

/**
 * "Mantenimientos y alarmas": módulo privado del conserje.
 * Cronograma preventivo (piscina verano/invierno, bombas anual, otros equipos)
 * y alarmas rápidas (llave de paso de agua / cisterna) con notificaciones locales reales.
 */
@Composable
fun MantenimientosScreen(viewModel: CondominioViewModel, sesion: Usuario) {
    val context = LocalContext.current
    if (!sesion.rol.puedeVerMantenimientos()) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            AppCard {
                EmptyState(
                    "Módulo privado del conserje.",
                    icono = Icons.Rounded.NotificationsActive,
                )
            }
        }
        return
    }

    val privado by viewModel.privado.collectAsStateWithLifecycle()
    val mantenimientos = remember(privado.mantenimientos) {
        privado.mantenimientos.sortedWith(
            compareBy<MantenimientoProgramado> { it.proximoServicio }.thenBy { it.id },
        )
    }
    val alarmas = remember(privado.alarmas) {
        privado.alarmas.sortedWith(compareBy<AlarmaRapida> { it.disparaEl }.thenBy { it.id })
    }
    val hoy = Fechas.hoy()
    val ahora = Fechas.ahora()

    var detalleMantenimientoId by remember { mutableStateOf<Long?>(null) }
    var detalleAlarmaId by remember { mutableStateOf<Long?>(null) }
    var servicioMantenimientoId by remember { mutableStateOf<Long?>(null) }

    /* ===== Formulario de alarma rápida ===== */
    var mostrarFormAlarma by rememberSaveable { mutableStateOf(false) }
    var alarmaTitulo by rememberSaveable { mutableStateOf("") }
    var alarmaDescripcion by rememberSaveable { mutableStateOf("") }
    var alarmaDias by rememberSaveable { mutableStateOf("0") }
    var alarmaHoras by rememberSaveable { mutableStateOf("0") }

    fun abrirFormAlarma() {
        alarmaTitulo = ""
        alarmaDescripcion = ""
        alarmaDias = "0"
        alarmaHoras = "0"
        mostrarFormAlarma = true
    }

    /* ===== Formulario de cronograma preventivo ===== */
    var mostrarFormMantenimiento by rememberSaveable { mutableStateOf(false) }
    var tipoMantenimiento by rememberSaveable { mutableStateOf(TipoMantenimiento.PISCINA) }
    var equipo by rememberSaveable { mutableStateOf("") }
    var frecuenciaDias by rememberSaveable { mutableStateOf("") }
    var ultimoServicio by rememberSaveable { mutableStateOf(Fechas.hoy()) }
    var proximoServicio by rememberSaveable { mutableStateOf("") }
    var notasMantenimiento by rememberSaveable { mutableStateOf("") }

    fun aplicarPreset(tipo: TipoMantenimiento) {
        tipoMantenimiento = tipo
        when (tipo) {
            TipoMantenimiento.PISCINA -> {
                equipo = "Piscina"
                frecuenciaDias = "30"
            }
            TipoMantenimiento.BOMBAS_AGUA -> {
                equipo = "Bombas de agua"
                frecuenciaDias = "365"
            }
            TipoMantenimiento.OTRO -> {
                if (equipo in listOf("Piscina", "Bombas de agua")) equipo = ""
                if (frecuenciaDias in listOf("30", "365")) frecuenciaDias = "90"
            }
        }
    }

    fun abrirFormMantenimiento() {
        aplicarPreset(TipoMantenimiento.PISCINA)
        equipo = "Piscina"
        frecuenciaDias = "30"
        ultimoServicio = Fechas.hoy()
        proximoServicio = ""
        notasMantenimiento = ""
        mostrarFormMantenimiento = true
    }

    var fechaServicio by rememberSaveable { mutableStateOf(Fechas.hoy()) }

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
                    titulo = "Mantenimientos y alarmas",
                    icono = Icons.Rounded.NotificationsActive,
                    subtitulo = "Cronograma preventivo del edificio y alarmas rápidas para llave de paso de agua o cisterna. " +
                        "Todo es privado del conserje y las alertas suenan en este teléfono.",
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                AppCard {
                    Text(
                        text = "Resumen local",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            texto = "${mantenimientos.size} equipo(s)",
                            tipo = EstadoPill.NEUTRAL,
                        )
                        StatusPill(
                            texto = "${alarmas.size} alarma(s)",
                            tipo = if (alarmas.isEmpty()) EstadoPill.NEUTRAL else EstadoPill.PENDIENTE,
                        )
                        Text(
                            text = "Notificaciones locales activas",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Cronograma preventivo (${mantenimientos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    SmallSecondaryButton(
                        texto = "＋ Equipo",
                        onClick = { abrirFormMantenimiento() },
                    )
                }
            }

            if (mantenimientos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Sin equipos programados. Agrega piscina (15 días verano / 30 invierno), " +
                                "bombas de agua (anual) u otro equipo.",
                            icono = Icons.Rounded.BuildCircle,
                        )
                    }
                }
            }

            itemsIndexed(mantenimientos, key = { _, m -> "mant-${m.id}" }) { _, m ->
                val vencido = m.proximoServicio.isNotBlank() && m.proximoServicio < hoy
                AdminGridCard(
                    titulo = m.equipo,
                    subtitulo = "${m.tipo.label} · cada ${m.frecuenciaDias} días",
                    detalle = "Último: ${m.ultimoServicio.ifBlank { "—" }}",
                    fecha = "Próximo: ${m.proximoServicio.ifBlank { "—" }}",
                    estado = if (vencido) "Vencido" else "Vigente",
                    estadoTipo = if (vencido) EstadoPill.CANCELADO else EstadoPill.OK,
                    icono = when (m.tipo) {
                        TipoMantenimiento.PISCINA -> Icons.Rounded.Pool
                        TipoMantenimiento.BOMBAS_AGUA -> Icons.Rounded.WaterDrop
                        TipoMantenimiento.OTRO -> Icons.Rounded.BuildCircle
                    },
                    resaltado = vencido,
                    onClick = { detalleMantenimientoId = m.id },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Alarmas rápidas (${alarmas.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Llave de paso / cisterna",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
            }

            if (alarmas.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AppCard {
                        EmptyState(
                            "Sin alarmas rápidas. Usa + Alarma para programar un recordatorio en X días u horas.",
                            icono = Icons.Rounded.NotificationsActive,
                        )
                    }
                }
            }

            itemsIndexed(alarmas, key = { _, a -> "alarma-${a.id}" }) { _, alarma ->
                val disparada = alarma.disparaEl < ahora
                AdminGridCard(
                    titulo = alarma.titulo,
                    subtitulo = alarma.descripcion.ifBlank { "Recordatorio local" },
                    fecha = "Dispara: ${alarma.disparaEl}",
                    estado = if (disparada) "Notificada" else "Programada",
                    estadoTipo = if (disparada) EstadoPill.NEUTRAL else EstadoPill.PENDIENTE,
                    icono = Icons.Rounded.NotificationsActive,
                    resaltado = !disparada,
                    onClick = { detalleAlarmaId = alarma.id },
                )
            }
        }

        AdminFab(
            texto = "Alarma",
            onClick = { abrirFormAlarma() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    /* ===== Formulario: alarma rápida ===== */
    if (mostrarFormAlarma) {
        val dias = alarmaDias.trim().toIntOrNull() ?: -1
        val horas = alarmaHoras.trim().toIntOrNull() ?: -1
        AdminFormSheet(
            titulo = "Programar alarma rápida",
            onDismiss = { mostrarFormAlarma = false },
        ) {
            Text(
                text = "Ideal para recordar cerrar o revisar la llave de paso de agua o la cisterna. " +
                    "Sonará como notificación en este teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmallSecondaryButton(
                    texto = "🔑 Llave de paso de agua",
                    onClick = {
                        alarmaTitulo = "Revisar llave de paso de agua"
                        if (alarmaDescripcion.isBlank()) {
                            alarmaDescripcion = "Verificar que la llave de paso quede cerrada / sin fugas."
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                SmallSecondaryButton(
                    texto = "💧 Cisterna",
                    onClick = {
                        alarmaTitulo = "Revisar cisterna"
                        if (alarmaDescripcion.isBlank()) {
                            alarmaDescripcion = "Controlar nivel, bomba y llave de la cisterna."
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = alarmaTitulo,
                onValueChange = { alarmaTitulo = it },
                label = "Título de la alarma *",
                placeholder = "Ej. Revisar llave de paso de agua",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = alarmaDescripcion,
                onValueChange = { alarmaDescripcion = it },
                label = "Descripción",
                placeholder = "Detalle de lo que debes recordar",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Dentro de (X días y X horas) *",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = alarmaDias,
                    onValueChange = { alarmaDias = it },
                    label = "Días",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = alarmaHoras,
                    onValueChange = { alarmaHoras = it },
                    label = "Horas",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Programar alarma",
                onClick = {
                    viewModel.agregarAlarmaRapida(
                        alarmaTitulo,
                        alarmaDescripcion,
                        dias,
                        horas,
                    ) { ok ->
                        if (ok) {
                            mostrarFormAlarma = false
                            Toast.makeText(context, "Alarma programada (notificación local)", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo programar. Escribe un título e indica días u horas.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = alarmaTitulo.isNotBlank() && dias >= 0 && horas >= 0 && (dias > 0 || horas > 0),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    /* ===== Formulario: cronograma preventivo ===== */
    if (mostrarFormMantenimiento) {
        val frecuencia = frecuenciaDias.trim().toIntOrNull() ?: 0
        AdminFormSheet(
            titulo = "Nuevo mantenimiento preventivo",
            onDismiss = { mostrarFormMantenimiento = false },
        ) {
            SelectorField(
                label = "Tipo de equipo",
                selected = tipoMantenimiento.label,
                options = TipoMantenimiento.entries.map { it.label },
                onSelect = { label ->
                    TipoMantenimiento.entries.firstOrNull { it.label == label }?.let { aplicarPreset(it) }
                },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Piscina: 15 días en verano y 30 en invierno (editable). Bombas de agua: 365 días (anual).",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = equipo,
                onValueChange = { equipo = it },
                label = "Equipo *",
                placeholder = "Ej. Piscina, Bombas de agua, Generador",
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = frecuenciaDias,
                    onValueChange = { frecuenciaDias = it },
                    label = "Frecuencia (días) *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = ultimoServicio,
                    onValueChange = { ultimoServicio = it },
                    label = "Último servicio *",
                    placeholder = Fechas.hoy(),
                    modifier = Modifier.weight(1.2f),
                )
            }
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = proximoServicio,
                onValueChange = { proximoServicio = it },
                label = "Próximo servicio (opcional)",
                placeholder = "Se calcula solo con la frecuencia",
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = notasMantenimiento,
                onValueChange = { notasMantenimiento = it },
                label = "Notas",
                placeholder = "Productos, proveedor, procedimiento…",
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Guardar mantenimiento",
                onClick = {
                    viewModel.agregarMantenimiento(
                        equipo.trim(),
                        tipoMantenimiento,
                        frecuencia,
                        ultimoServicio.trim(),
                        proximoServicio.trim(),
                        notasMantenimiento.trim(),
                    ) { ok ->
                        if (ok) {
                            mostrarFormMantenimiento = false
                            Toast.makeText(
                                context,
                                "Mantenimiento programado con alerta local",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo guardar. Revisa el equipo, la frecuencia y las fechas.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = equipo.isNotBlank() && frecuencia > 0 &&
                    Fechas.esFechaValida(ultimoServicio) &&
                    (proximoServicio.isBlank() || Fechas.esFechaValida(proximoServicio)),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Se programará una notificación local a las 09:00 del próximo servicio.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
        }
    }

    /* ===== Formulario: registrar servicio realizado ===== */
    val mantenimientoServicio = servicioMantenimientoId?.let { id ->
        privado.mantenimientos.firstOrNull { it.id == id }
    }
    if (mantenimientoServicio != null) {
        AdminFormSheet(
            titulo = "Registrar servicio · ${mantenimientoServicio.equipo}",
            onDismiss = { servicioMantenimientoId = null },
        ) {
            Text(
                text = "Al registrar el servicio se recalcula automáticamente el próximo: " +
                    "fecha + ${mantenimientoServicio.frecuenciaDias} días, y se reprograma la alarma local.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = fechaServicio,
                onValueChange = { fechaServicio = it },
                label = "Fecha del servicio (AAAA-MM-DD) *",
                placeholder = Fechas.hoy(),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                texto = "Registrar servicio",
                onClick = {
                    viewModel.registrarServicioMantenimiento(
                        mantenimientoServicio.id,
                        fechaServicio.trim(),
                    ) { ok ->
                        if (ok) {
                            servicioMantenimientoId = null
                            Toast.makeText(
                                context,
                                "Servicio registrado · próximo reprogramado",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "No se pudo registrar. Revisa la fecha (AAAA-MM-DD).",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = Fechas.esFechaValida(fechaServicio),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    /* ===== Detalle pager: cronograma ===== */
    val indiceMantenimiento = detalleMantenimientoId?.let { id ->
        mantenimientos.indexOfFirst { it.id == id }
    } ?: -1
    if (indiceMantenimiento >= 0) {
        DetailPagerSheet(
            titulo = "Detalle del mantenimiento",
            itemCount = mantenimientos.size,
            initialIndex = indiceMantenimiento,
            onDismiss = { detalleMantenimientoId = null },
        ) { indice ->
            val m = mantenimientos.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleMantenimiento(
                mantenimiento = m,
                hoy = hoy,
                onRegistrarServicio = {
                    fechaServicio = Fechas.hoy()
                    detalleMantenimientoId = null
                    servicioMantenimientoId = m.id
                },
                onEliminar = {
                    viewModel.eliminarMantenimiento(m.id)
                    detalleMantenimientoId = null
                    Toast.makeText(context, "Mantenimiento eliminado", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    /* ===== Detalle pager: alarmas ===== */
    val indiceAlarma = detalleAlarmaId?.let { id ->
        alarmas.indexOfFirst { it.id == id }
    } ?: -1
    if (indiceAlarma >= 0) {
        DetailPagerSheet(
            titulo = "Detalle de la alarma",
            itemCount = alarmas.size,
            initialIndex = indiceAlarma,
            onDismiss = { detalleAlarmaId = null },
        ) { indice ->
            val alarma = alarmas.getOrNull(indice) ?: return@DetailPagerSheet
            DetalleAlarma(
                alarma = alarma,
                ahora = ahora,
                onEliminar = {
                    viewModel.eliminarAlarmaRapida(alarma.id)
                    detalleAlarmaId = null
                    Toast.makeText(context, "Alarma eliminada", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }
}

@Composable
private fun DetalleMantenimiento(
    mantenimiento: MantenimientoProgramado,
    hoy: String,
    onRegistrarServicio: () -> Unit,
    onEliminar: () -> Unit,
) {
    val vencido = mantenimiento.proximoServicio.isNotBlank() && mantenimiento.proximoServicio < hoy
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = mantenimiento.equipo, modifier = Modifier.weight(1f))
        StatusPill(
            texto = if (vencido) "Vencido" else "Vigente",
            tipo = if (vencido) EstadoPill.CANCELADO else EstadoPill.OK,
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Tipo", mantenimiento.tipo.label)
    DetailRow("Frecuencia", "Cada ${mantenimiento.frecuenciaDias} días")
    DetailRow("Último servicio", mantenimiento.ultimoServicio.ifBlank { "—" })
    DetailRow("Próximo servicio", mantenimiento.proximoServicio.ifBlank { "—" })
    if (mantenimiento.notas.isNotBlank()) DetailRow("Notas", mantenimiento.notas)
    if (mantenimiento.creado.isNotBlank()) DetailRow("Creado", mantenimiento.creado)

    DetailSeccion("Alerta local")
    Text(
        text = "Notificación programada para las 09:00 del ${mantenimiento.proximoServicio.ifBlank { "próximo servicio" }}. " +
            "Al registrar el servicio se recalcula la siguiente fecha según la frecuencia.",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )

    DetailSeccion("Acciones")
    PrimaryButton(
        texto = "Registrar servicio realizado",
        onClick = onRegistrarServicio,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    SmallSecondaryButton(
        texto = "Eliminar mantenimiento",
        onClick = onEliminar,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun DetalleAlarma(
    alarma: AlarmaRapida,
    ahora: String,
    onEliminar: () -> Unit,
) {
    val disparada = alarma.disparaEl < ahora
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailTitulo(texto = alarma.titulo, modifier = Modifier.weight(1f))
        StatusPill(
            texto = if (disparada) "Notificada" else "Programada",
            tipo = if (disparada) EstadoPill.NEUTRAL else EstadoPill.PENDIENTE,
        )
    }
    Spacer(Modifier.height(8.dp))
    DetailRow("Dispara el", alarma.disparaEl)
    if (alarma.descripcion.isNotBlank()) DetailRow("Descripción", alarma.descripcion)
    if (alarma.creada.isNotBlank()) DetailRow("Creada", alarma.creada)
    DetailRow("Estado", if (alarma.activa) "Activa" else "Inactiva")

    DetailSeccion("Recordatorio")
    Text(
        text = "Esta alarma pertenece solo a tu teléfono. Suena como notificación local aunque la app esté cerrada, " +
            "siempre que el permiso de notificaciones esté concedido.",
        style = MaterialTheme.typography.bodySmall,
        color = TextoSecundario,
    )

    DetailSeccion("Acciones")
    SmallSecondaryButton(
        texto = "Eliminar alarma",
        onClick = onEliminar,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
}
