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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Compra
import pe.condominio.app.data.model.EstadoCompra
import pe.condominio.app.data.model.FotoIncidencia
import pe.condominio.app.data.model.TipoCompra
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.comprasVisibles
import pe.condominio.app.domain.formatearSoles
import pe.condominio.app.domain.puedeGestionarCompras
import pe.condominio.app.domain.puedeRegistrarReembolso
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.EstadoPill
import pe.condominio.app.ui.components.FotoPickerButtons
import pe.condominio.app.ui.components.FotoThumb
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.LightboxDialog
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.components.rememberFotoPicker
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

@Composable
fun ComprasScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val esAdmin = sesion.rol.puedeGestionarCompras()
    val esConserje = sesion.rol.puedeRegistrarReembolso()
    if (!esAdmin && !esConserje) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            EmptyState(
                "Módulo solo para administración y conserjería.",
                icono = Icons.Rounded.ShoppingCart,
            )
        }
        return
    }

    val compras = data.comprasVisibles(sesion).sortedByDescending { it.id }
    val tipoNuevo = if (esAdmin) TipoCompra.COMPRA_ADMIN else TipoCompra.REEMBOLSO_CONSERJE

    var concepto by rememberSaveable { mutableStateOf("") }
    var monto by rememberSaveable { mutableStateOf("") }
    var fotoProducto by remember { mutableStateOf<FotoIncidencia?>(null) }
    var fotoBoleta by remember { mutableStateOf<FotoIncidencia?>(null) }
    var lightbox by remember { mutableStateOf<String?>(null) }

    val pickerProducto = rememberFotoPicker(viewModel) { nueva -> fotoProducto = nueva }
    val pickerBoleta = rememberFotoPicker(viewModel) { nueva -> fotoBoleta = nueva }

    val montoValor = monto.trim().replace(',', '.').toDoubleOrNull()
    val puedeGuardar = concepto.isNotBlank() && montoValor != null && montoValor > 0.0 &&
        fotoBoleta != null && (esAdmin || fotoProducto != null) &&
        !pickerProducto.procesando && !pickerBoleta.procesando

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Compras y reembolsos",
                icono = Icons.Rounded.ShoppingCart,
                subtitulo = if (esAdmin) {
                    "Registra compras directas con boleta y paga los reembolsos del conserje."
                } else {
                    "Sube tu compra con foto del producto y boleta; administración te reembolsa."
                },
            )
        }

        item {
            FormCard(if (esAdmin) "Registrar compra directa" else "Registrar reembolso (por pagar)") {
                AppTextField(
                    value = concepto,
                    onValueChange = { concepto = it },
                    label = if (esAdmin) "Concepto de compra" else "Producto / compra realizada",
                    placeholder = "Ej. Focos LED para pasillos",
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    label = "Monto en soles S/",
                    placeholder = "Ej. 54.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (!esAdmin) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Foto del producto",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                    Spacer(Modifier.height(6.dp))
                    FotoPickerButtons(pickerProducto)
                    if (fotoProducto != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FotoThumb(
                                archivo = fotoProducto!!.archivo,
                                tamano = 72.dp,
                                onClick = { lightbox = fotoProducto?.archivo },
                            )
                            Spacer(Modifier.size(8.dp))
                            IconButton(onClick = { fotoProducto = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar foto de producto")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Foto de la boleta",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(6.dp))
                FotoPickerButtons(pickerBoleta)
                if (fotoBoleta != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FotoThumb(
                            archivo = fotoBoleta!!.archivo,
                            tamano = 72.dp,
                            onClick = { lightbox = fotoBoleta?.archivo },
                        )
                        Spacer(Modifier.size(8.dp))
                        IconButton(onClick = { fotoBoleta = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Quitar foto de boleta")
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    texto = if (esAdmin) "Guardar compra directa" else "Enviar reembolso",
                    onClick = {
                        val montoFinal = monto.trim().replace(',', '.').toDoubleOrNull()
                        if (montoFinal == null || montoFinal <= 0.0) {
                            Toast.makeText(context, "Ingresa un monto válido", Toast.LENGTH_SHORT).show()
                            return@PrimaryButton
                        }
                        val compra = Compra(
                            id = 0L,
                            tipo = tipoNuevo,
                            concepto = concepto.trim(),
                            monto = montoFinal,
                            fecha = "",
                            fotoProducto = fotoProducto,
                            fotoBoleta = fotoBoleta,
                            estado = if (esAdmin) EstadoCompra.PAGADO else EstadoCompra.POR_PAGAR,
                            registradoPor = sesion.nombre,
                        )
                        viewModel.registrarCompra(compra) { ok ->
                            if (ok) {
                                concepto = ""
                                monto = ""
                                fotoProducto = null
                                fotoBoleta = null
                                Toast.makeText(context, "Registro guardado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No se pudo guardar el registro", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = puedeGuardar,
                )
            }
        }

        if (compras.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Sin compras ni reembolsos.", icono = Icons.Rounded.ShoppingCart)
                }
            }
        }

        items(compras, key = { it.id }) { compra ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = compra.tipo.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = compra.concepto,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatearSoles(compra.monto),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${compra.fecha} · ${compra.registradoPor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    StatusPill(
                        texto = compra.estado.label,
                        tipo = if (compra.estado == EstadoCompra.PAGADO) EstadoPill.OK else EstadoPill.PENDIENTE,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    compra.fotoProducto?.let { foto ->
                        Column {
                            Text(
                                text = "Producto",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                            Spacer(Modifier.height(4.dp))
                            FotoThumb(
                                archivo = foto.archivo,
                                tamano = 74.dp,
                                onClick = { lightbox = foto.archivo },
                            )
                        }
                    }
                    compra.fotoBoleta?.let { foto ->
                        Column {
                            Text(
                                text = "Boleta",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                            )
                            Spacer(Modifier.height(4.dp))
                            FotoThumb(
                                archivo = foto.archivo,
                                tamano = 74.dp,
                                onClick = { lightbox = foto.archivo },
                            )
                        }
                    }
                }

                if (compra.estado == EstadoCompra.PAGADO) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Borde)
                    Spacer(Modifier.height(8.dp))
                    if (compra.voucher.isNotBlank()) {
                        Text(
                            text = "Voucher: ${compra.voucher}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    if (compra.numeroOperacion.isNotBlank()) {
                        Text(
                            text = "N° operación: ${compra.numeroOperacion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                    val detallePago = listOfNotNull(
                        compra.pagadoPor?.let { "Pagado por $it" },
                        compra.fechaPago,
                    ).joinToString(" · ")
                    if (detallePago.isNotBlank()) {
                        Text(
                            text = detallePago,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                        )
                    }
                }

                val puedePagar = esAdmin || (esConserje && compra.tipo == TipoCompra.REEMBOLSO_CONSERJE)
                if (compra.estado == EstadoCompra.POR_PAGAR && puedePagar) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Borde)
                    Spacer(Modifier.height(10.dp))
                    PagoCompraForm(compra = compra, viewModel = viewModel)
                }
            }
        }
    }

    lightbox?.let { archivo ->
        LightboxDialog(archivo = archivo, onDismiss = { lightbox = null })
    }
}

@Composable
private fun PagoCompraForm(compra: Compra, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    var voucher by rememberSaveable(compra.id) { mutableStateOf(compra.voucher) }
    var numeroOperacion by rememberSaveable(compra.id) { mutableStateOf(compra.numeroOperacion) }

    AppTextField(
        value = voucher,
        onValueChange = { voucher = it },
        label = "Voucher / comprobante",
    )
    Spacer(Modifier.height(10.dp))
    AppTextField(
        value = numeroOperacion,
        onValueChange = { numeroOperacion = it },
        label = "N° de operación",
    )
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallSecondaryButton(
            texto = "Guardar datos",
            onClick = {
                viewModel.actualizarPagoCompra(compra.id, voucher, numeroOperacion, false) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Datos de pago guardados" else "No se pudieron guardar los datos",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
        SmallPrimaryButton(
            texto = "Marcar pagado",
            onClick = {
                viewModel.actualizarPagoCompra(compra.id, voucher, numeroOperacion, true) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Reembolso pagado" else "No se pudo marcar como pagado",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }
}
