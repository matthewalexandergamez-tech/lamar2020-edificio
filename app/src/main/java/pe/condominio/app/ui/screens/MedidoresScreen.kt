package pe.condominio.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.Medidor
import pe.condominio.app.data.model.MonedaLavanderia
import pe.condominio.app.data.model.Rol
import pe.condominio.app.data.model.TipoMedidor
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.enPeriodo
import pe.condominio.app.domain.formatearConsumo
import pe.condominio.app.domain.formatearMonto
import pe.condominio.app.domain.formatearSoles
import pe.condominio.app.domain.medidoresVisibles
import pe.condominio.app.domain.monedasLavanderiaVisibles
import pe.condominio.app.domain.periodoCorte
import pe.condominio.app.domain.puedeLiquidarMonedasLavanderia
import pe.condominio.app.domain.puedePublicarMedidores
import pe.condominio.app.domain.puedeRegistrarMedidores
import pe.condominio.app.domain.puedeRegistrarMonedasLavanderia
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.GlassFilterChip
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario
import pe.condominio.app.util.Fechas

private const val TAB_MEDIDORES = "Medidores"
private const val TAB_LAVANDERIA = "Monedas de lavandería"

@Composable
fun MedidoresScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    var seccion by rememberSaveable { mutableStateOf(TAB_MEDIDORES) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassFilterChip(
                texto = TAB_MEDIDORES,
                seleccionado = seccion == TAB_MEDIDORES,
                onClick = { seccion = TAB_MEDIDORES },
                modifier = Modifier.weight(1f),
            )
            GlassFilterChip(
                texto = TAB_LAVANDERIA,
                seleccionado = seccion == TAB_LAVANDERIA,
                onClick = { seccion = TAB_LAVANDERIA },
                modifier = Modifier.weight(1f),
            )
        }
        AnimatedContent(
            targetState = seccion,
            transitionSpec = {
                (
                    fadeIn(animationSpec = tween(260)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(260))
                    ) togetherWith (
                    fadeOut(animationSpec = tween(160)) +
                        scaleOut(targetScale = 1.02f, animationSpec = tween(160))
                    )
            },
            label = "medidoresSeccion",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { seccionVisible ->
            if (seccionVisible == TAB_LAVANDERIA) {
                LavanderiaContenido(data = data, sesion = sesion, viewModel = viewModel)
            } else {
                MedidoresContenido(data = data, sesion = sesion, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LavanderiaContenido(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }
    val corte = remember { periodoCorte() }
    val monedas = remember(data.monedasLavanderia, sesion) {
        data.monedasLavanderiaVisibles(sesion).sortedByDescending { it.id }
    }
    val monedasCorte = remember(monedas, corte) { monedas.enPeriodo(corte) }
    val pendientesCorte = remember(monedasCorte) { monedasCorte.filter { !it.liquidado } }
    val pendientesPorDepto = remember(pendientesCorte) {
        pendientesCorte.groupBy { it.depto }
            .mapValues { (_, lista) -> lista.sumOf { it.cantidad } }
            .toSortedMap()
    }
    val puedeRegistrar = sesion.rol.puedeRegistrarMonedasLavanderia()
    val puedeLiquidar = sesion.rol.puedeLiquidarMonedasLavanderia()

    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var cantidad by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }
    var precio by rememberSaveable { mutableStateOf("1.00") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Medidores y consumos",
                icono = Icons.Rounded.MonetizationOn,
                subtitulo = "Monedas de lavandería · corte mensual del 13 del mes anterior al 12 del mes actual.",
            )
        }
        item {
            AppCard {
                Text(
                    text = "Periodo de corte vigente",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Del ${corte.inicio} al ${corte.fin} (hasta el día 12)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Conserjería registra cada entrega de monedas por departamento; administración liquida el lote (" +
                        "genera la cuota en Gastos y cuotas) y reinicia el contador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
        }

        if (puedeRegistrar) {
            item {
                FormCard("Registrar entrega de monedas") {
                    SelectorField(
                        label = "Departamento",
                        selected = depto,
                        options = departamentos,
                        onSelect = { depto = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = cantidad,
                        onValueChange = { texto -> cantidad = texto.filter { it.isDigit() } },
                        label = "Cantidad de monedas *",
                        placeholder = "Ej. 4",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = notas,
                        onValueChange = { notas = it },
                        label = "Notas (opcional)",
                        placeholder = "Ej. Lavado y secado",
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        texto = "Registrar entrega",
                        onClick = {
                            val n = cantidad.trim().toIntOrNull()
                            if (n == null || n <= 0) {
                                Toast.makeText(context, "Ingresa una cantidad mayor a cero", Toast.LENGTH_SHORT).show()
                                return@PrimaryButton
                            }
                            viewModel.registrarMonedasLavanderia(depto, n, notas) { ok ->
                                if (ok) {
                                    cantidad = ""
                                    notas = ""
                                    Toast.makeText(context, "Entrega registrada", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo registrar la entrega", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = cantidad.isNotBlank(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "La fecha y hora se registran automáticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
            }
        }

        if (puedeLiquidar) {
            item {
                FormCard("Resumen contable y liquidación") {
                    val precioValor = precio.trim().replace(',', '.').toDoubleOrNull()
                    Text(
                        text = "Monedas pendientes del periodo: ${pendientesPorDepto.values.sum()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    val totalLiquidado = monedasCorte.filter { it.liquidado }.sumOf { it.cantidad }
                    Text(
                        text = "Monedas liquidadas en el periodo: $totalLiquidado",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(10.dp))
                    AppTextField(
                        value = precio,
                        onValueChange = { precio = it },
                        label = "Precio por moneda S/ *",
                        placeholder = "Ej. 1.00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (pendientesPorDepto.isEmpty()) {
                        Text(
                            text = "No hay monedas pendientes por liquidar en este corte.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    } else {
                        pendientesPorDepto.forEach { (deptoPend, total) ->
                            val monto = if (precioValor != null && precioValor > 0) total * precioValor else 0.0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Depto. $deptoPend · $total moneda(s)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextoPrincipal,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (monto > 0) "Cargo estimado: ${formatearSoles(monto)}" else "Define el precio por moneda",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextoSecundario,
                                    )
                                }
                                SmallPrimaryButton(
                                    texto = "Liquidar",
                                    onClick = {
                                        val p = precioValor
                                        if (p == null || p <= 0) {
                                            Toast.makeText(context, "Ingresa un precio por moneda válido", Toast.LENGTH_SHORT).show()
                                            return@SmallPrimaryButton
                                        }
                                        viewModel.liquidarMonedasLavanderia(deptoPend, p) { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) {
                                                    "Lote liquidado: cuota de ${formatearSoles(total * p)} agregada a Gastos"
                                                } else {
                                                    "No se pudo liquidar el lote"
                                                },
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    },
                                    enabled = precioValor != null && precioValor > 0,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (sesion.rol == Rol.PROPIETARIO) {
            item {
                FormCard("Tus monedas de lavandería") {
                    val pendientesPropias = pendientesPorDepto[sesion.depto] ?: 0
                    Text(
                        text = "Monedas acumuladas pendientes de liquidar: $pendientesPropias",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextoPrincipal,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cuando administración liquida el periodo, el monto se suma a tu cuota mensual y el contador vuelve a cero.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
            }
        }

        if (monedasCorte.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        "Sin monedas registradas en este periodo de corte.",
                        icono = Icons.Rounded.MonetizationOn,
                    )
                }
            }
        }

        val tituloHistorial = if (sesion.rol == Rol.PROPIETARIO) {
            "Historial de consumos de lavandería"
        } else {
            "Entregas registradas en el periodo"
        }
        if (monedasCorte.isNotEmpty()) {
            item {
                Text(
                    text = tituloHistorial,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        items(monedasCorte, key = { it.id }) { moneda ->
            MonedaLavanderiaCard(moneda = moneda, mostrarDepto = sesion.rol != Rol.PROPIETARIO)
        }
        if (monedas.any { !monedasCorte.contains(it) }) {
            item {
                Text(
                    text = "Historial anterior",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(monedas.filter { m -> monedasCorte.none { it.id == m.id } }, key = { it.id }) { moneda ->
                MonedaLavanderiaCard(moneda = moneda, mostrarDepto = sesion.rol != Rol.PROPIETARIO)
            }
        }
    }
}

@Composable
private fun MonedaLavanderiaCard(moneda: MonedaLavanderia, mostrarDepto: Boolean) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mostrarDepto) "Depto. ${moneda.depto} · ${moneda.cantidad} moneda(s)" else "${moneda.cantidad} moneda(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = moneda.fecha + if (moneda.registradoPor.isNotBlank()) " · ${moneda.registradoPor}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                if (moneda.notas.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = moneda.notas,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
                if (moneda.liquidado) {
                    Spacer(Modifier.height(2.dp))
                    val unitario = moneda.precioUnitario
                    val textoMonto = if (unitario != null) " · ${formatearSoles(unitario * moneda.cantidad)}" else ""
                    Text(
                        text = "Liquidado ${moneda.liquidadoEl.orEmpty()}$textoMonto",
                        style = MaterialTheme.typography.bodySmall,
                        color = pe.condominio.app.ui.theme.ExitoTexto,
                    )
                }
            }
            StatusPill(
                texto = if (moneda.liquidado) "Liquidado" else "Pendiente",
                tipo = if (moneda.liquidado) EstadoPill.OK else EstadoPill.PENDIENTE,
            )
        }
    }
}

@Composable
private fun MedidoresContenido(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeRegistrar = sesion.rol.puedeRegistrarMedidores()
    val puedePublicar = sesion.rol.puedePublicarMedidores()
    val departamentos = remember(data.departamentos) { data.departamentos.map { it.numero } }
    val medidores = data.medidoresVisibles(sesion).sortedWith(
        compareByDescending<Medidor> { it.periodo }
            .thenBy { it.tipo.ordinal }
            .thenBy { it.depto ?: "" },
    )

    var periodo by rememberSaveable { mutableStateOf(Fechas.hoy().take(7)) }
    var tipo by rememberSaveable { mutableStateOf(TipoMedidor.AGUA_DEPTO) }
    var depto by rememberSaveable { mutableStateOf(departamentos.firstOrNull() ?: "101") }
    var lectura by rememberSaveable { mutableStateOf("") }
    var foto by remember { mutableStateOf<FotoIncidencia?>(null) }
    var publicarAbierto by remember { mutableStateOf<Long?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    val picker = rememberFotoPicker(viewModel) { nueva -> foto = nueva }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Medidores y consumos",
                icono = Icons.Rounded.Speed,
                subtitulo = when {
                    puedeRegistrar -> "Registra lecturas con foto por periodo. Administración contrasta, fija costo y publica."
                    puedePublicar -> "Solo lectura de lecturas y fotos. Como administración fijas costos, publicas y " +
                        "liquidas monedas de lavandería; las lecturas las registra conserjería."
                    else -> "Historial de agua de tu departamento."
                },
            )
        }

        if (puedeRegistrar) {
            item {
                FormCard("Registrar lectura") {
                    AppTextField(
                        value = periodo,
                        onValueChange = { periodo = it },
                        label = "Periodo (AAAA-MM)",
                        placeholder = Fechas.hoy().take(7),
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Tipo de medidor",
                        selected = tipo.label,
                        options = TipoMedidor.entries.map { it.label },
                        onSelect = { elegido ->
                            tipo = TipoMedidor.entries.firstOrNull { it.label == elegido }
                                ?: TipoMedidor.AGUA_DEPTO
                        },
                    )
                    if (tipo == TipoMedidor.AGUA_DEPTO) {
                        Spacer(Modifier.height(12.dp))
                        SelectorField(
                            label = "Departamento",
                            selected = depto,
                            options = departamentos,
                            onSelect = { depto = it },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = lectura,
                        onValueChange = { lectura = it },
                        label = "Lectura actual (m³ / kWh)",
                        placeholder = "Ej. 126.8",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Foto del medidor",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(6.dp))
                    FotoPickerButtons(picker)
                    if (foto != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FotoThumb(
                                archivo = foto!!.archivo,
                                tamano = 72.dp,
                                onClick = { lightbox = foto?.archivo },
                            )
                            Spacer(Modifier.size(8.dp))
                            IconButton(onClick = { foto = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar foto")
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Guardar lectura",
                        onClick = {
                            val valor = lectura.trim().replace(',', '.').toDoubleOrNull()
                            if (valor == null || valor < 0.0) {
                                Toast.makeText(context, "Ingresa una lectura válida", Toast.LENGTH_SHORT).show()
                                return@PrimaryButton
                            }
                            val nuevo = Medidor(
                                id = 0L,
                                periodo = periodo.trim(),
                                tipo = tipo,
                                depto = if (tipo == TipoMedidor.AGUA_DEPTO) depto else null,
                                lecturaActual = valor,
                                foto = foto,
                                registradoPor = sesion.nombre,
                                fecha = Fechas.ahora(),
                            )
                            viewModel.guardarMedidor(nuevo) { ok ->
                                if (ok) {
                                    lectura = ""
                                    foto = null
                                    Toast.makeText(context, "Lectura registrada", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo guardar la lectura", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = periodo.isNotBlank() && lectura.isNotBlank() && !picker.procesando,
                    )
                }
            }
        }

        if (medidores.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Sin lecturas registradas.", icono = Icons.Rounded.WaterDrop)
                }
            }
        }

        items(medidores, key = { it.id }) { medidor ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${medidor.tipo.label} · ${medidor.depto ?: "General"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Periodo ${medidor.periodo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Lectura: ${medidor.lecturaActual}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Consumo: ${formatearConsumo(medidor.lecturaAnterior, medidor.lecturaActual)}" +
                                (medidor.lecturaAnterior?.let { " (anterior: $it)" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                        if (medidor.registradoPor.isNotBlank()) {
                            Text(
                                text = "${medidor.registradoPor} · ${medidor.fecha}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                        }
                    }
                    StatusPill(
                        texto = if (medidor.publicado) "Publicado" else "Pendiente",
                        tipo = if (medidor.publicado) EstadoPill.OK else EstadoPill.PENDIENTE,
                    )
                }

                if (medidor.foto != null) {
                    Spacer(Modifier.height(10.dp))
                    FotoThumb(
                        archivo = medidor.foto.archivo,
                        tamano = 80.dp,
                        onClick = { lightbox = medidor.foto.archivo },
                    )
                }

                if (medidor.publicado) {
                    if (medidor.costo != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Costo: ${formatearSoles(medidor.costo)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (medidor.notas.isNotBlank()) {
                        Text(
                            text = "Notas: ${medidor.notas}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }

                if (puedePublicar && !medidor.publicado) {
                    Spacer(Modifier.height(10.dp))
                    if (publicarAbierto == medidor.id) {
                        HorizontalDivider(color = Borde)
                        Spacer(Modifier.height(10.dp))
                        PublicarMedidorForm(
                            medidor = medidor,
                            viewModel = viewModel,
                            onCerrar = { publicarAbierto = null },
                        )
                    } else {
                        SmallPrimaryButton(
                            texto = "Revisar y publicar",
                            onClick = { publicarAbierto = medidor.id },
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
private fun PublicarMedidorForm(
    medidor: Medidor,
    viewModel: CondominioViewModel,
    onCerrar: () -> Unit,
) {
    val context = LocalContext.current
    var costo by rememberSaveable(medidor.id) {
        mutableStateOf(medidor.costo?.let { formatearMonto(it) } ?: "")
    }
    var notas by rememberSaveable(medidor.id) { mutableStateOf(medidor.notas) }
    var generarCargo by rememberSaveable(medidor.id) { mutableStateOf(false) }

    Text(
        text = "Contraste y publicación",
        style = MaterialTheme.typography.titleSmall,
        color = TextoPrincipal,
        fontWeight = FontWeight.SemiBold,
    )
    Spacer(Modifier.height(8.dp))
    AppTextField(
        value = costo,
        onValueChange = { costo = it },
        label = "Costo en soles S/ (opcional)",
        placeholder = "Ej. 45.50",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    Spacer(Modifier.height(10.dp))
    AppTextField(
        value = notas,
        onValueChange = { notas = it },
        label = "Notas para el residente",
        singleLine = false,
        minLines = 2,
    )
    if (!medidor.depto.isNullOrBlank()) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Generar cargo en Cuotas",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoPrincipal,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = generarCargo,
                onCheckedChange = { generarCargo = it },
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallPrimaryButton(
            texto = "Publicar",
            onClick = {
                val costoValor = costo.trim().replace(',', '.').toDoubleOrNull()
                if (costo.isNotBlank() && (costoValor == null || costoValor < 0.0)) {
                    Toast.makeText(context, "Ingresa un costo válido", Toast.LENGTH_SHORT).show()
                    return@SmallPrimaryButton
                }
                viewModel.publicarMedidor(
                    medidor.id,
                    costoValor,
                    notas,
                    generarCargo && costoValor != null && costoValor > 0.0,
                ) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Medidor publicado" else "No se pudo publicar",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (ok) onCerrar()
                }
            },
        )
        SmallSecondaryButton(
            texto = "Cancelar",
            onClick = onCerrar,
        )
    }
}
