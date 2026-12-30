package pe.condominio.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.condominio.app.data.model.AppData
import pe.condominio.app.data.model.Catalogos
import pe.condominio.app.data.model.Directorio
import pe.condominio.app.data.model.EstadoSolicitud
import pe.condominio.app.data.model.SolicitudServicio
import pe.condominio.app.data.model.TipoDirectorio
import pe.condominio.app.data.model.Usuario
import pe.condominio.app.domain.puedeGestionarDirectorio
import pe.condominio.app.domain.puedeSolicitarServicios
import pe.condominio.app.domain.solicitudesVisibles
import pe.condominio.app.ui.CondominioViewModel
import pe.condominio.app.ui.components.AppCard
import pe.condominio.app.ui.components.AppTextField
import pe.condominio.app.ui.components.ChipEtiqueta
import pe.condominio.app.ui.components.EmptyState
import pe.condominio.app.ui.components.FormCard
import pe.condominio.app.ui.components.PrimaryButton
import pe.condominio.app.ui.components.ScreenHeader
import pe.condominio.app.ui.components.SelectorField
import pe.condominio.app.ui.components.SmallPrimaryButton
import pe.condominio.app.ui.components.SmallSecondaryButton
import pe.condominio.app.ui.components.StatusPill
import pe.condominio.app.ui.theme.Borde
import pe.condominio.app.ui.theme.TextoPrincipal
import pe.condominio.app.ui.theme.TextoSecundario

private fun soloDigitos(texto: String): String = texto.filter { it.isDigit() }

private fun abrirIntent(context: android.content.Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

@Composable
fun DirectorioScreen(data: AppData, sesion: Usuario, viewModel: CondominioViewModel) {
    val context = LocalContext.current
    val puedeGestionar = sesion.rol.puedeGestionarDirectorio()
    val puedeSolicitar = sesion.rol.puedeSolicitarServicios()

    var tab by rememberSaveable { mutableStateOf(0) }
    val tipoTab = if (tab == 0) TipoDirectorio.LOCAL_DELIVERY else TipoDirectorio.SERVICIO_HOGAR
    val contactos = data.directorio
        .filter { it.tipo == tipoTab && (it.activo || puedeGestionar) }
        .sortedBy { it.nombre }
    val solicitudes = data.solicitudesVisibles(sesion).sortedByDescending { it.id }

    var solicitudAbierta by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                titulo = "Directorio y servicios",
                icono = Icons.Rounded.Storefront,
                subtitulo = "Locales y delivery para llamar o escribir; servicios del hogar coordinados por conserjería.",
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (tab == 0) {
                    SmallPrimaryButton(
                        texto = "Locales / Delivery",
                        onClick = { tab = 0 },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmallSecondaryButton(
                        texto = "Locales / Delivery",
                        onClick = { tab = 0 },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (tab == 1) {
                    SmallPrimaryButton(
                        texto = "Servicios del hogar",
                        onClick = { tab = 1 },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    SmallSecondaryButton(
                        texto = "Servicios del hogar",
                        onClick = { tab = 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (puedeGestionar) {
            item {
                var nombre by rememberSaveable { mutableStateOf("") }
                var categoria by rememberSaveable { mutableStateOf(Catalogos.categoriasLocal.first()) }
                var tipoNuevo by rememberSaveable { mutableStateOf(TipoDirectorio.LOCAL_DELIVERY) }
                var telefono by rememberSaveable { mutableStateOf("") }
                var whatsapp by rememberSaveable { mutableStateOf("") }
                var direccion by rememberSaveable { mutableStateOf("") }
                var notas by rememberSaveable { mutableStateOf("") }

                FormCard("Agregar contacto al directorio") {
                    AppTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = "Nombre",
                    )
                    Spacer(Modifier.height(12.dp))
                    SelectorField(
                        label = "Tipo",
                        selected = tipoNuevo.label,
                        options = TipoDirectorio.entries.map { it.label },
                        onSelect = { elegido ->
                            tipoNuevo = TipoDirectorio.entries.firstOrNull { it.label == elegido }
                                ?: TipoDirectorio.LOCAL_DELIVERY
                            categoria = if (tipoNuevo == TipoDirectorio.LOCAL_DELIVERY) {
                                Catalogos.categoriasLocal.first()
                            } else {
                                Catalogos.categoriasServicio.first()
                            }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    val categorias = if (tipoNuevo == TipoDirectorio.LOCAL_DELIVERY) {
                        Catalogos.categoriasLocal
                    } else {
                        Catalogos.categoriasServicio
                    }
                    SelectorField(
                        label = "Categoría",
                        selected = categoria,
                        options = categorias,
                        onSelect = { categoria = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = if (tipoNuevo == TipoDirectorio.LOCAL_DELIVERY) {
                            "Teléfono"
                        } else {
                            "Teléfono del proveedor (solo staff)"
                        },
                    )
                    if (tipoNuevo == TipoDirectorio.LOCAL_DELIVERY) {
                        Spacer(Modifier.height(12.dp))
                        AppTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = "WhatsApp (número con código de país)",
                            placeholder = "51987100200",
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = direccion,
                        onValueChange = { direccion = it },
                        label = "Dirección (opcional)",
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = notas,
                        onValueChange = { notas = it },
                        label = "Notas (opcional)",
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        texto = "Guardar contacto",
                        onClick = {
                            val item = Directorio(
                                id = 0L,
                                nombre = nombre,
                                categoria = categoria,
                                telefono = telefono,
                                whatsapp = whatsapp,
                                direccion = direccion,
                                notas = notas,
                                tipo = tipoNuevo,
                            )
                            viewModel.guardarDirectorio(item) { ok ->
                                if (ok) {
                                    nombre = ""
                                    telefono = ""
                                    whatsapp = ""
                                    direccion = ""
                                    notas = ""
                                    Toast.makeText(context, "Contacto guardado", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo guardar el contacto", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = nombre.isNotBlank() && categoria.isNotBlank(),
                    )
                }
            }
        }

        if (contactos.isEmpty()) {
            item {
                AppCard {
                    EmptyState("Sin contactos en esta sección.", icono = Icons.Rounded.Storefront)
                }
            }
        }

        items(contactos, key = { it.id }) { item ->
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipEtiqueta(texto = item.categoria)
                    }
                    if (puedeGestionar) {
                        IconButton(
                            onClick = {
                                viewModel.eliminarDirectorio(item.id) { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) "Contacto eliminado" else "No se pudo eliminar",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar contacto",
                                tint = TextoSecundario,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                if (item.direccion.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "📍 ${item.direccion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }
                if (item.notas.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.notas,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                    )
                }

                if (item.tipo == TipoDirectorio.LOCAL_DELIVERY) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BotonDirectorio(
                            texto = "WhatsApp",
                            icono = Icons.Rounded.Chat,
                            onClick = {
                                val numero = soloDigitos(item.whatsapp).ifBlank { soloDigitos(item.telefono) }
                                if (numero.isBlank()) {
                                    Toast.makeText(context, "Sin WhatsApp registrado", Toast.LENGTH_SHORT).show()
                                } else {
                                    abrirIntent(
                                        context,
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero")),
                                    )
                                }
                            },
                            enabled = item.whatsapp.isNotBlank() || item.telefono.isNotBlank(),
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        BotonDirectorio(
                            texto = "Llamar",
                            icono = Icons.Rounded.Call,
                            onClick = {
                                val numero = soloDigitos(item.telefono)
                                if (numero.isBlank()) {
                                    Toast.makeText(context, "Sin teléfono registrado", Toast.LENGTH_SHORT).show()
                                } else {
                                    abrirIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero")))
                                }
                            },
                            enabled = item.telefono.isNotBlank(),
                            containerColor = Color(0xFFEFF6FF),
                            contentColor = Color(0xFF1D4ED8),
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    if (puedeGestionar) {
                        if (item.telefono.isNotBlank()) {
                            Text(
                                text = "Teléfono: ${item.telefono}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (item.whatsapp.isNotBlank()) {
                            Text(
                                text = "WhatsApp: ${item.whatsapp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoPrincipal,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = "Teléfono del proveedor gestionado por conserjería.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (puedeSolicitar) {
                        Spacer(Modifier.height(10.dp))
                        if (solicitudAbierta == item.id) {
                            HorizontalDivider(color = Borde)
                            Spacer(Modifier.height(10.dp))
                            SolicitudServicioForm(
                                servicio = item,
                                sesion = sesion,
                                viewModel = viewModel,
                                onCerrar = { solicitudAbierta = null },
                            )
                        } else {
                            SmallPrimaryButton(
                                texto = "Solicitar servicio",
                                onClick = { solicitudAbierta = item.id },
                            )
                        }
                    }
                }
            }
        }

        if (solicitudes.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Solicitudes de servicio",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(solicitudes, key = { "sol-${it.id}" }) { solicitud ->
                SolicitudCard(
                    solicitud = solicitud,
                    puedeGestionar = puedeGestionar,
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun BotonDirectorio(
    texto: String,
    icono: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.38f),
            disabledContentColor = contentColor.copy(alpha = 0.6f),
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SolicitudServicioForm(
    servicio: Directorio,
    sesion: Usuario,
    viewModel: CondominioViewModel,
    onCerrar: () -> Unit,
) {
    val context = LocalContext.current
    var detalle by rememberSaveable(servicio.id) { mutableStateOf("") }

    AppTextField(
        value = detalle,
        onValueChange = { detalle = it },
        label = "Detalle del servicio",
        placeholder = "Ej. Limpieza de departamento, urgencia de fuga…",
        singleLine = false,
        minLines = 2,
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallPrimaryButton(
            texto = "Enviar solicitud",
            onClick = {
                viewModel.solicitarServicio(servicio.id, sesion.depto.orEmpty(), detalle) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Solicitud enviada a conserjería" else "No se pudo enviar la solicitud",
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (ok) onCerrar()
                }
            },
            enabled = detalle.isNotBlank(),
        )
        SmallSecondaryButton(
            texto = "Cerrar",
            onClick = onCerrar,
        )
    }
}

@Composable
private fun SolicitudCard(
    solicitud: SolicitudServicio,
    puedeGestionar: Boolean,
    viewModel: CondominioViewModel,
) {
    val context = LocalContext.current
    val siguiente: EstadoSolicitud? = when (solicitud.estado) {
        EstadoSolicitud.PENDIENTE_CONTACTO -> EstadoSolicitud.EN_COORDINACION
        EstadoSolicitud.EN_COORDINACION -> EstadoSolicitud.PROGRAMADO
        EstadoSolicitud.PROGRAMADO -> EstadoSolicitud.FINALIZADO
        EstadoSolicitud.FINALIZADO -> null
    }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = solicitud.servicioNombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Depto. ${solicitud.depto}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = solicitud.detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoPrincipal,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Actualizado: ${solicitud.actualizado}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario,
                )
            }
            StatusPill(solicitud.estado.label)
        }
        if (puedeGestionar && siguiente != null) {
            Spacer(Modifier.height(10.dp))
            SmallPrimaryButton(
                texto = "Avanzar a: ${siguiente.label}",
                onClick = {
                    viewModel.cambiarEstadoSolicitud(solicitud.id, siguiente) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Estado actualizado" else "No se pudo actualizar",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }
    }
}
